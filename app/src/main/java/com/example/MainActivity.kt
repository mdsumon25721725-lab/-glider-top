package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.auth.attemptAutoSignIn
import com.example.data.auth.safeFirebaseAuth
import com.example.data.auth.signOutFirebase
import com.example.data.model.ThemeMode
import com.example.di.AppContainer
import com.example.ui.GliderApp
import com.example.ui.screens.AuthGateScreen
import com.example.ui.state.GliderViewModel
import com.example.ui.theme.GliderTheme
import com.google.firebase.auth.FirebaseAuth

class MainActivity : ComponentActivity() {
  private lateinit var appContainer: AppContainer

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    appContainer = AppContainer(applicationContext)
    enableEdgeToEdge()

    setContent {
      val scope = rememberCoroutineScope()
      val credentialManager = remember {
        runCatching { CredentialManager.create(this) }.getOrNull()
      }
      val firebaseAuth = remember { safeFirebaseAuth(this) }
      val isFirebaseReady = firebaseAuth != null

      val themeMode by
        appContainer.sessionPreferences.themeMode.collectAsStateWithLifecycle(
          initialValue = ThemeMode.SYSTEM
        )
      var currentUser by remember(firebaseAuth) { mutableStateOf(firebaseAuth?.currentUser) }
      var useLocalMode by remember { mutableStateOf(false) }

      DisposableEffect(firebaseAuth) {
        if (firebaseAuth == null) {
          onDispose {}
        } else {
          val listener =
            FirebaseAuth.AuthStateListener { auth ->
              currentUser = auth.currentUser
            }
          firebaseAuth.addAuthStateListener(listener)
          onDispose { firebaseAuth.removeAuthStateListener(listener) }
        }
      }

      LaunchedEffect(firebaseAuth) {
        if (firebaseAuth != null && currentUser == null && !useLocalMode) {
          attemptAutoSignIn(
            context = this@MainActivity,
            credentialManager = credentialManager,
            onAuthSuccess = { currentUser = firebaseAuth.currentUser },
            onUnauthenticated = {},
            scope = scope,
          )
        }
      }

      val systemDark = isSystemInDarkTheme()
      val isDarkTheme =
        when (themeMode) {
          ThemeMode.SYSTEM -> systemDark
          ThemeMode.LIGHT -> false
          ThemeMode.DARK -> true
        }

      SideEffect {
        val barStyle =
          if (isDarkTheme) {
            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
          } else {
            SystemBarStyle.light(
              android.graphics.Color.TRANSPARENT,
              android.graphics.Color.TRANSPARENT,
            )
          }
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
      }

      GliderTheme(darkTheme = isDarkTheme) {
        val signedInUser = currentUser
        when {
          signedInUser != null && firebaseAuth != null -> {
            val uid = signedInUser.uid
            key(uid) {
              val repo = remember(uid) { appContainer.createCloudRepository(uid) }
              val viewModel: GliderViewModel =
                viewModel(key = uid, factory = GliderViewModel.Factory(repo))
              val uiState by viewModel.uiState.collectAsStateWithLifecycle()

              GliderApp(
                viewModel = viewModel,
                uiState = uiState,
                isDarkTheme = isDarkTheme,
                onGoogleSignOut = {
                  signOutFirebase(
                    context = this@MainActivity,
                    credentialManager = credentialManager,
                    scope = scope,
                    onSignOutComplete = {
                      currentUser = null
                      useLocalMode = false
                    },
                  )
                },
              )
            }
          }
          useLocalMode -> {
            key("local_offline_mode") {
              val repo = remember { appContainer.createLocalRepository() }
              val viewModel: GliderViewModel =
                viewModel(key = "local_offline_mode", factory = GliderViewModel.Factory(repo))
              val uiState by viewModel.uiState.collectAsStateWithLifecycle()

              GliderApp(
                viewModel = viewModel,
                uiState = uiState,
                isDarkTheme = isDarkTheme,
                onGoogleSignOut = { useLocalMode = false },
              )
            }
          }
          else -> {
            AuthGateScreen(
              isFirebaseReady = isFirebaseReady,
              onAuthSuccess = {
                currentUser = firebaseAuth?.currentUser
                useLocalMode = false
              },
              onContinueOffline = { useLocalMode = true },
            )
          }
        }
      }
    }
  }
}
