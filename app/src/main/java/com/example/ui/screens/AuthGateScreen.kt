package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.auth.GoogleSignInButton
import com.example.data.model.GLIDER_DOMAIN
import com.example.ui.components.GliderDomainPill
import com.example.ui.components.GliderLogoMark

@Composable
fun AuthGateScreen(
  isFirebaseReady: Boolean = true,
  onAuthSuccess: () -> Unit,
  onContinueOffline: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  var errorMessage by remember { mutableStateOf<String?>(null) }
  val heroPreviewPainter =
    if (LocalInspectionMode.current) painterResource(R.drawable.img_sso_vault) else null

  Box(
    modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .safeDrawingPadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 24.dp, vertical = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Surface(
        modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp),
        shape = RoundedCornerShape(30.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column {
          Box(modifier = Modifier.fillMaxWidth().height(168.dp)) {
            AsyncImage(
              model = R.drawable.img_sso_vault,
              contentDescription = "Glider Mail Security Vault",
              placeholder = heroPreviewPainter,
              error = heroPreviewPainter,
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
            Box(
              modifier =
                Modifier.fillMaxSize()
                  .background(
                    Brush.verticalGradient(
                      listOf(Color(0x33071022), Color(0xCC071022))
                    )
                  )
            )
            Column(
              modifier = Modifier.align(Alignment.BottomStart).padding(20.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              GliderLogoMark(size = 46.dp)
              Text(
                text = "Glider Mail",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
              )
            }
            Box(modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)) {
              GliderDomainPill(compact = true)
            }
          }

          Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = "Unique $GLIDER_DOMAIN Inbox & Live OTP",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text =
                  if (isFirebaseReady) {
                    "Sign in with Google to reserve a globally unique $GLIDER_DOMAIN email and receive real-time 6-digit verification codes from any connected app or device."
                  } else {
                    "This APK was built without app/google-services.json, so Cloud Sign-In is paused. You can use Glider Mail locally right now or add GOOGLE_SERVICES_JSON in GitHub Secrets and rebuild for live cloud sync."
                  },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            if (isFirebaseReady) {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FeatureBulletRow(
                  icon = Icons.Rounded.AlternateEmail,
                  title = "One unique email per person",
                  subtitle = "Claimed handles are locked globally so no two users can share the same address.",
                )
                FeatureBulletRow(
                  icon = Icons.Rounded.Bolt,
                  title = "Real-time 6-digit OTP delivery",
                  subtitle = "Codes arrive instantly with chime & alert banner when apps request sign-in.",
                )
                FeatureBulletRow(
                  icon = Icons.Rounded.VerifiedUser,
                  title = "Zero-trust cloud security",
                  subtitle = "Only you can read your inbox, copy codes, or revoke connected apps.",
                )
              }
            } else {
              Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.CloudOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(20.dp),
                  )
                  Spacer(modifier = Modifier.width(10.dp))
                  Text(
                    text = "Offline mode works on this phone immediately: create @glider.top handles, receive 6-digit OTPs, and test Split View without crashing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                  )
                }
              }
            }

            val ctx = androidx.compose.ui.platform.LocalContext.current
            val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
            val apkSha1 = remember(ctx) { com.example.data.auth.getApkSha1(ctx) }
            val shaMismatch = remember(ctx) { com.example.data.auth.hasSha1Mismatch(ctx) }
            var shaCopied by remember { mutableStateOf(false) }

            if (isFirebaseReady && shaMismatch) {
              Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)),
              ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Text(
                    text = "SHA-1 Mismatch (Fix Required for Gmail Login)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                  )
                  Text(
                    text = "Gmail sign-in is blocked because this APK was signed without debug.keystore.base64.\n\nQuick fix (no rebuild): Tap Copy APK SHA-1 below, then add it in Firebase Console → gen-lang-client-0675218252 → Project Settings → com.aistudio.gliderstore.vqpmlx.\n\nPermanent fix: Add DEBUG_KEYSTORE_BASE64 in GitHub Secrets and rebuild.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                  )
                  Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Text(
                      text = apkSha1.orEmpty(),
                      style = MaterialTheme.typography.labelSmall.copy(fontFamily = com.example.ui.theme.JetBrainsMonoFontFamily),
                      color = MaterialTheme.colorScheme.onSurface,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                  }
                  Button(
                    onClick = {
                      clipboard.setText(androidx.compose.ui.text.AnnotatedString(apkSha1.orEmpty()))
                      shaCopied = true
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                      containerColor = MaterialTheme.colorScheme.tertiary,
                      contentColor = MaterialTheme.colorScheme.onTertiary,
                    ),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("copy_apk_sha1_mismatch_button"),
                  ) {
                    Text(
                      text = if (shaCopied) "SHA-1 Copied!" else "Copy APK SHA-1",
                      style = MaterialTheme.typography.labelLarge,
                    )
                  }
                }
              }
            }

            AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
              Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer,
              ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Row(verticalAlignment = Alignment.Top) {
                    Icon(
                      imageVector = Icons.Rounded.ErrorOutline,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.error,
                      modifier = Modifier.padding(top = 2.dp).size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text = errorMessage.orEmpty(),
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                  }
                  if (apkSha1 != null) {
                    Button(
                      onClick = {
                        clipboard.setText(androidx.compose.ui.text.AnnotatedString(apkSha1))
                        shaCopied = true
                      },
                      shape = RoundedCornerShape(10.dp),
                      colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                      ),
                      modifier = Modifier.height(48.dp).testTag("copy_apk_sha1_error_button"),
                    ) {
                      Text(
                        text = if (shaCopied) "SHA-1 Copied!" else "Copy SHA-1",
                        style = MaterialTheme.typography.labelLarge,
                      )
                    }
                  }
                }
              }
            }

            if (isFirebaseReady) {
              GoogleSignInButton(
                onAuthSuccess = {
                  errorMessage = null
                  onAuthSuccess()
                },
                onAuthError = { msg -> errorMessage = msg },
              )
              OutlinedButton(
                onClick = onContinueOffline,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("continue_offline_button"),
              ) {
                Text("Use Offline Mode instead")
              }
              Text(
                text = "Protected by Google Sign-In & Cloud Firestore real-time rules.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
              )
            } else {
              Button(
                onClick = onContinueOffline,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("continue_offline_button"),
              ) {
                Text("Open Glider Mail (Offline Mode)", style = MaterialTheme.typography.titleSmall)
              }
              Text(
                text = "Add GOOGLE_SERVICES_JSON to GitHub Secrets & rebuild for live Cloud Sync.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun FeatureBulletRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
) {
  Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
    Surface(
      shape = CircleShape,
      color = MaterialTheme.colorScheme.primaryContainer,
      modifier = Modifier.size(36.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(8.dp),
      )
    }
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
