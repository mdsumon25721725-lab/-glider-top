package com.example.data.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

const val EXPECTED_FIREBASE_SHA1 = "BA:5E:56:FA:00:CB:79:A0:88:43:8D:81:63:FA:C8:BC:D4:98:A5:8A"

tailrec fun Context?.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }

/**
 * Safely checks whether Firebase was initialized (i.e. `app/google-services.json` was
 * included when building the APK). Prevents launch crashes if built without Firebase config.
 */
fun isFirebaseInitialized(context: Context): Boolean =
  try {
    val appCtx = context.applicationContext
    FirebaseApp.getApps(appCtx).isNotEmpty() || FirebaseApp.initializeApp(appCtx) != null
  } catch (t: Throwable) {
    Log.w("Auth", "Firebase is not initialized in this build: ${t.message}")
    false
  }

fun safeFirebaseAuth(context: Context): FirebaseAuth? {
  if (!isFirebaseInitialized(context)) return null
  return try {
    Firebase.auth
  } catch (t: Throwable) {
    Log.w("Auth", "FirebaseAuth unavailable: ${t.message}")
    null
  }
}

/** Reads the running APK's signing SHA-1 fingerprint for diagnosing Google Sign-In mismatches. */
fun getApkSha1(context: Context): String? =
  try {
    val pm = context.packageManager
    val sigBytes =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        val signingInfo = info.signingInfo
        val sig =
          if (signingInfo?.hasMultipleSigners() == true) {
            signingInfo.apkContentsSigners.firstOrNull()
          } else {
            signingInfo?.signingCertificateHistory?.firstOrNull()
          }
        sig?.toByteArray()
      } else {
        @Suppress("DEPRECATION")
        val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
        @Suppress("DEPRECATION")
        info.signatures?.firstOrNull()?.toByteArray()
      }
    sigBytes?.let { bytes ->
      val md = MessageDigest.getInstance("SHA-1")
      md.digest(bytes).joinToString(":") { "%02X".format(it) }
    }
  } catch (_: Throwable) {
    null
  }

@Suppress("DiscouragedApi")
private fun resolveWebClientId(context: Context): String? {
  val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
  if (resId == 0) return null
  return try {
    context.getString(resId).takeIf { it.isNotBlank() }
  } catch (_: Exception) {
    null
  }
}

fun hasSha1Mismatch(context: Context): Boolean {
  val apkSha1 = getApkSha1(context) ?: return false
  return !apkSha1.equals(EXPECTED_FIREBASE_SHA1, ignoreCase = true)
}

private fun isGenuineUserCancel(e: GetCredentialCancellationException, context: Context): Boolean {
  if (hasSha1Mismatch(context)) return false
  val msg = e.message?.lowercase().orEmpty()
  if (msg.isBlank()) return true
  val failureHints = listOf("developer", "console", "10:", "16:", "28444", "not set up", "mismatch", "sha", "config", "reauth", "failed")
  return failureHints.none { msg.contains(it) }
}

private fun buildAuthDiagnostic(context: Context, error: Throwable): String {
  val rawMsg = error.localizedMessage?.takeIf { it.isNotBlank() } ?: error.javaClass.simpleName
  val apkSha1 = getApkSha1(context)
  val shaMismatch = apkSha1 != null && !apkSha1.equals(EXPECTED_FIREBASE_SHA1, ignoreCase = true)
  return buildString {
    if (shaMismatch) {
      append("Blocked by SHA-1 mismatch! Add this APK's SHA-1 in Firebase Console (gen-lang-client-0675218252 → Project Settings → com.aistudio.gliderstore.vqpmlx) and wait 2 minutes, OR rebuild on GitHub with DEBUG_KEYSTORE_BASE64:")
      append("\n\n$apkSha1")
      append("\n\nDetails: $rawMsg")
    } else {
      append("Sign-In failed: ")
      append(rawMsg)
      if (apkSha1 != null && (rawMsg.contains("28444") || rawMsg.contains("developer", true) || rawMsg.contains("10"))) {
        append("\n\nPackage: ${context.packageName}\nAPK SHA-1: $apkSha1")
      }
    }
  }
}

fun attemptAutoSignIn(
  context: Context,
  credentialManager: CredentialManager?,
  onAuthSuccess: () -> Unit,
  onUnauthenticated: () -> Unit,
  scope: CoroutineScope,
) {
  val auth = safeFirebaseAuth(context) ?: run {
    onUnauthenticated()
    return
  }
  if (auth.currentUser != null) {
    onAuthSuccess()
    return
  }
  val manager = credentialManager ?: run {
    onUnauthenticated()
    return
  }
  val activity = context.findActivity() ?: run {
    onUnauthenticated()
    return
  }
  val clientId =
    resolveWebClientId(context) ?: run {
      onUnauthenticated()
      return
    }
  val googleIdOption =
    GetGoogleIdOption.Builder()
      .setFilterByAuthorizedAccounts(true)
      .setServerClientId(clientId)
      .setAutoSelectEnabled(true)
      .build()
  val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
  scope.launch {
    try {
      val cred = manager.getCredential(activity, request).credential
      if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
        onAuthSuccess()
      } else {
        onUnauthenticated()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      onUnauthenticated()
    }
  }
}

fun onGoogleSignInClicked(
  context: Context,
  credentialManager: CredentialManager?,
  onAuthSuccess: () -> Unit,
  onAuthError: (String) -> Unit,
  scope: CoroutineScope,
  onAuthCancelled: () -> Unit = {},
) {
  val auth = safeFirebaseAuth(context) ?: run {
    onAuthError("Firebase is not configured in this APK build. Add GOOGLE_SERVICES_JSON in GitHub Secrets and rebuild.")
    return
  }
  val manager = credentialManager ?: run {
    onAuthError("Google Sign-In service (Credential Manager) is unavailable on this device.")
    return
  }
  val activity =
    context.findActivity() ?: run {
      onAuthError("Unable to launch Google Sign-In without an Activity context")
      return
    }
  val clientId =
    resolveWebClientId(context) ?: run {
      onAuthError("default_web_client_id is missing! Add GOOGLE_SERVICES_JSON in GitHub Secrets and rebuild.")
      return
    }

  scope.launch {
    val primaryOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val primaryRequest = GetCredentialRequest.Builder().addCredentialOption(primaryOption).build()
    try {
      val cred = manager.getCredential(activity, primaryRequest).credential
      completeGoogleCredentialSignIn(auth, cred, context, onAuthSuccess, onAuthError)
    } catch (e: GetCredentialCancellationException) {
      Log.w("Auth", "GetSignInWithGoogleOption cancelled: ${e.message}", e)
      if (isGenuineUserCancel(e, context)) {
        onAuthCancelled()
      } else {
        onAuthError(buildAuthDiagnostic(context, e))
      }
    } catch (e: CancellationException) {
      throw e
    } catch (primaryErr: GetCredentialException) {
      Log.w("Auth", "Primary Google Sign-In failed, trying GetGoogleIdOption fallback", primaryErr)
      try {
        val fallbackOption =
          GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(false)
            .build()
        val fallbackRequest = GetCredentialRequest.Builder().addCredentialOption(fallbackOption).build()
        val cred = manager.getCredential(activity, fallbackRequest).credential
        completeGoogleCredentialSignIn(auth, cred, context, onAuthSuccess, onAuthError)
      } catch (e: GetCredentialCancellationException) {
        if (isGenuineUserCancel(e, context)) {
          onAuthCancelled()
        } else {
          onAuthError(buildAuthDiagnostic(context, e))
        }
      } catch (e: CancellationException) {
        throw e
      } catch (fallbackErr: Exception) {
        Log.e("Auth", "Google Sign-In fallback also failed", fallbackErr)
        onAuthError(buildAuthDiagnostic(context, fallbackErr))
      }
    } catch (e: Exception) {
      Log.e("Auth", "Google Sign-In failed", e)
      onAuthError(buildAuthDiagnostic(context, e))
    }
  }
}

private suspend fun completeGoogleCredentialSignIn(
  auth: FirebaseAuth,
  cred: androidx.credentials.Credential,
  context: Context,
  onAuthSuccess: () -> Unit,
  onAuthError: (String) -> Unit,
) {
  if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
    try {
      val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
      auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
      onAuthSuccess()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e("Auth", "Firebase signInWithCredential failed", e)
      onAuthError(buildAuthDiagnostic(context, e))
    }
  } else {
    onAuthError("Unexpected credential type: ${cred.type}")
  }
}

fun signOutFirebase(
  context: Context,
  credentialManager: CredentialManager?,
  scope: CoroutineScope,
  onSignOutComplete: () -> Unit = {},
) {
  scope.launch {
    withContext(NonCancellable) {
      try {
        credentialManager?.clearCredentialState(ClearCredentialStateRequest())
      } catch (e: Exception) {
        Log.w("Auth", "Failed to clear credential state: ${e.message}")
      } finally {
        try {
          safeFirebaseAuth(context)?.signOut()
        } catch (e: Exception) {
          Log.w("Auth", "Failed to sign out FirebaseAuth: ${e.message}")
        }
        onSignOutComplete()
      }
    }
  }
}

@Composable
fun GoogleSignInButton(
  onAuthSuccess: () -> Unit,
  onAuthError: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) {
    runCatching { CredentialManager.create(context) }.getOrNull()
  }
  var isLoading by remember { mutableStateOf(false) }

  Button(
    onClick = {
      isLoading = true
      onGoogleSignInClicked(
        context = context,
        credentialManager = credentialManager,
        onAuthSuccess = {
          isLoading = false
          onAuthSuccess()
        },
        onAuthError = { msg ->
          isLoading = false
          onAuthError(msg)
        },
        scope = scope,
        onAuthCancelled = { isLoading = false },
      )
    },
    enabled = !isLoading,
    shape = RoundedCornerShape(16.dp),
    modifier = modifier.fillMaxWidth().height(54.dp).testTag("google_sign_in_button"),
  ) {
    if (isLoading) {
      CircularProgressIndicator(
        modifier = Modifier.size(22.dp),
        color = MaterialTheme.colorScheme.onPrimary,
        strokeWidth = 2.dp,
      )
    } else {
      Icon(
        imageVector = Icons.Rounded.AccountCircle,
        contentDescription = null,
        modifier = Modifier.size(22.dp),
      )
      Spacer(modifier = Modifier.width(10.dp))
      Text(
        text = "Continue with Google",
        style = MaterialTheme.typography.titleSmall,
      )
    }
  }
}
