package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.model.MailMessage
import com.example.ui.components.AuthModalSheet
import com.example.ui.components.GliderLogoMark
import com.example.ui.components.OtpLoginDialog
import com.example.ui.components.SimulatedAppDialog
import com.example.ui.screens.AppLauncherScreen
import com.example.ui.screens.MailDetailScreen
import com.example.ui.screens.MailInboxScreen
import com.example.ui.screens.SecurityDashboardScreen
import com.example.ui.state.AuthTab
import com.example.ui.state.GliderUiState
import com.example.ui.state.GliderViewModel
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.launch

private object GliderRoutes {
  const val INBOX = "inbox"
  const val APPS = "apps"
  const val SECURITY = "security"
}

private enum class TopDestination(
  val route: String,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
) {
  INBOX(
    route = GliderRoutes.INBOX,
    labelRes = R.string.nav_inbox,
    selectedIcon = Icons.Rounded.Mail,
    unselectedIcon = Icons.Outlined.MailOutline,
    testTag = "nav_inbox",
  ),
  APPS(
    route = GliderRoutes.APPS,
    labelRes = R.string.nav_apps,
    selectedIcon = Icons.Rounded.Apps,
    unselectedIcon = Icons.Outlined.Apps,
    testTag = "nav_apps",
  ),
  SECURITY(
    route = GliderRoutes.SECURITY,
    labelRes = R.string.nav_security,
    selectedIcon = Icons.Rounded.Shield,
    unselectedIcon = Icons.Outlined.Shield,
    testTag = "nav_security",
  ),
}

@Composable
fun GliderApp(
  viewModel: GliderViewModel,
  uiState: GliderUiState,
  isDarkTheme: Boolean,
  onGoogleSignOut: () -> Unit = {},
) {
  val navController = rememberNavController()
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val clipboard = LocalClipboardManager.current

  LaunchedEffect(viewModel) {
    viewModel.events.collect { message -> snackbarHostState.showSnackbar(message) }
  }

  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route
  val selectedMessage = uiState.selectedMessage

  fun navigateToTab(route: String) {
    viewModel.closeMessageDetail()
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  if (selectedMessage != null) {
    BackHandler { viewModel.closeMessageDetail() }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useRail = maxWidth >= 600.dp

      Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
          if (selectedMessage == null && !useRail) {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
              TopDestination.entries.forEach { dest ->
                val selected = currentRoute == dest.route
                val label = stringResource(dest.labelRes)
                NavigationBarItem(
                  selected = selected,
                  onClick = { navigateToTab(dest.route) },
                  icon = {
                    NavTabIcon(
                      dest = dest,
                      selected = selected,
                      unreadCount = uiState.unreadCount,
                      connectedCount = uiState.connectedApps.size,
                      label = label,
                    )
                  },
                  label = { Text(label) },
                  modifier = Modifier.testTag(dest.testTag),
                )
              }
            }
          }
        },
      ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          if (selectedMessage == null && useRail) {
            NavigationRail(
              containerColor = MaterialTheme.colorScheme.surface,
              header = {
                GliderLogoMark(size = 38.dp, modifier = Modifier.padding(top = 12.dp, bottom = 16.dp))
              },
              modifier = Modifier.fillMaxHeight(),
            ) {
              TopDestination.entries.forEach { dest ->
                val selected = currentRoute == dest.route
                val label = stringResource(dest.labelRes)
                NavigationRailItem(
                  selected = selected,
                  onClick = { navigateToTab(dest.route) },
                  icon = {
                    NavTabIcon(
                      dest = dest,
                      selected = selected,
                      unreadCount = uiState.unreadCount,
                      connectedCount = uiState.connectedApps.size,
                      label = label,
                    )
                  },
                  label = { Text(label) },
                  modifier = Modifier.testTag(dest.testTag),
                )
              }
            }
            Spacer(modifier = Modifier.width(1.dp))
          }

          if (selectedMessage != null) {
            MailDetailScreen(
              message = selectedMessage,
              onBack = viewModel::closeMessageDetail,
              onToggleStar = { viewModel.toggleStar(selectedMessage.id) },
              onMarkUnread = { viewModel.markMessageUnreadAndClose(selectedMessage.id) },
              onDelete = { viewModel.deleteMessage(selectedMessage.id) },
              onCopyOtp = viewModel::onOtpCopied,
              onOpenAppToEnterCode = { msg ->
                viewModel.jumpFromMailToOtp(msg)
                navigateToTab(GliderRoutes.APPS)
              },
              modifier = Modifier.weight(1f).fillMaxHeight(),
            )
          } else {
            NavHost(
              navController = navController,
              startDestination = GliderRoutes.INBOX,
              modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
              composable(GliderRoutes.INBOX) {
                MailInboxScreen(
                  uiState = uiState,
                  isDarkTheme = isDarkTheme,
                  onSearchChange = viewModel::onMailSearchChange,
                  onFilterSelected = viewModel::onInboxFilterSelected,
                  onToggleTheme = { viewModel.cycleThemeMode(isDarkTheme) },
                  onProfileClick = {
                    if (uiState.currentAccount != null) {
                      navigateToTab(GliderRoutes.SECURITY)
                    } else {
                      viewModel.openAuthSheet(AuthTab.SIGN_IN)
                    }
                  },
                  onOpenAuth = { viewModel.openAuthSheet(AuthTab.SIGN_UP) },
                  onOpenAppsTab = { navigateToTab(GliderRoutes.APPS) },
                  onMessageClick = viewModel::openMessage,
                  onToggleStar = viewModel::toggleStar,
                  onCopyOtp = viewModel::onOtpCopied,
                  onMarkAllRead = viewModel::markAllRead,
                  onComposeClick = viewModel::openComposeSheet,
                  onSendEmail = viewModel::sendLocalEmail,
                  onDismissCompose = viewModel::dismissComposeSheet,
                )
              }

              composable(GliderRoutes.APPS) {
                AppLauncherScreen(
                  uiState = uiState,
                  onToggleSplitMode = viewModel::setSplitTestMode,
                  onSelectAppForOtp = viewModel::startAppOtpFlow,
                  onAppAction = viewModel::onAppCardAction,
                  onOtpEmailChange = viewModel::updateOtpTargetEmail,
                  onOtpCodeChange = viewModel::updateOtpEnteredCode,
                  onSendOtp = viewModel::requestOtpCode,
                  onVerifyOtp = viewModel::verifyOtpCode,
                  onOpenConnectedApp = viewModel::openAppAfterVerify,
                  onCopyOtp = viewModel::onOtpCopied,
                  onMessageClick = viewModel::openMessage,
                  onOpenAuth = { viewModel.openAuthSheet(AuthTab.SIGN_UP) },
                )
              }

              composable(GliderRoutes.SECURITY) {
                SecurityDashboardScreen(
                  uiState = uiState,
                  onOpenAuth = { tab -> viewModel.openAuthSheet(tab) },
                  onSwitchAccount = viewModel::quickSwitchAccount,
                  onThemeModeSelected = viewModel::setThemeMode,
                  onUpdateDisplayName = viewModel::updateDisplayName,
                  onRevokeApp = viewModel::revokeAppAccess,
                  onSignOut = {
                    viewModel.signOut()
                    onGoogleSignOut()
                  },
                  onDeleteAccount = viewModel::deleteCurrentAccount,
                  onCreateDevApp = viewModel::createDeveloperApp,
                  onRotateDevToken = viewModel::rotateDeveloperAppToken,
                  onToggleDevAppActive = viewModel::toggleDeveloperAppActive,
                  onDeleteDevApp = viewModel::deleteDeveloperApp,
                  onTestTokenOtp = viewModel::sendOtpWithToken,
                  onDismissIssuedToken = viewModel::dismissIssuedDevToken,
                  onClearTokenFeedback = viewModel::clearTokenTestFeedback,
                  onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                )
              }
            }
          }
        }
      }
    }

    // Live floating incoming OTP email banner (real-time notification!)
    val alertMail = uiState.incomingMailAlert
    AnimatedVisibility(
      visible = alertMail != null,
      enter = slideInVertically { -it } + fadeIn(),
      exit = slideOutVertically { -it } + fadeOut(),
      modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 8.dp, start = 14.dp, end = 14.dp),
    ) {
      if (alertMail != null) {
        IncomingOtpNotificationBanner(
          message = alertMail,
          onCopyCode = { code ->
            clipboard.setText(AnnotatedString(code))
            viewModel.onOtpCopied(code)
            if (uiState.splitTestMode) {
              viewModel.updateOtpEnteredCode(code)
            }
          },
          onOpenMail = {
            viewModel.openMessage(alertMail)
          },
          onDismiss = viewModel::dismissIncomingAlert,
        )
      }
    }
  }

  // Standalone OTP Verification Dialog (when NOT in Split Test View!)
  val otpFlow = uiState.otpFlow
  if (otpFlow != null && !uiState.splitTestMode) {
    OtpLoginDialog(
      flow = otpFlow,
      suggestedEmail = uiState.currentAccount?.gliderEmail,
      copiedOtpHint = uiState.copiedOtpHint,
      onEmailChange = viewModel::updateOtpTargetEmail,
      onCodeChange = viewModel::updateOtpEnteredCode,
      onSendCode = viewModel::requestOtpCode,
      onVerify = viewModel::verifyOtpCode,
      onJumpToInbox = {
        viewModel.dismissOtpFlow()
        navigateToTab(GliderRoutes.INBOX)
      },
      onOpenConnectedApp = viewModel::openAppAfterVerify,
      onDismiss = viewModel::dismissOtpFlow,
    )
  }

  // Auth Sign-Up / Sign-In Modal Sheet
  if (uiState.showAuthSheet) {
    AuthModalSheet(
      activeTab = uiState.authTab,
      savedAccounts = uiState.savedAccounts,
      pendingAppId = null,
      usernameCheck = uiState.usernameCheck,
      errorMessage = uiState.authError,
      isLoading = uiState.authLoading,
      onTabSelected = viewModel::setAuthTab,
      onUsernameTyped = viewModel::checkUsernameAvailability,
      onSignUp = viewModel::signUp,
      onSignIn = viewModel::signIn,
      onQuickSwitch = viewModel::quickSwitchAccount,
      onDismiss = viewModel::dismissAuthSheet,
    )
  }

  // Simulated connected app session dialog
  val launchedApp = uiState.launchedApp
  val activeAccount = uiState.currentAccount
  if (launchedApp != null && activeAccount != null) {
    SimulatedAppDialog(
      app = launchedApp,
      account = activeAccount,
      connection = uiState.connectionRecord(launchedApp.id),
      onRevokeAndClose = { viewModel.revokeAppAccess(launchedApp.id) },
      onClose = viewModel::dismissLaunchedApp,
    )
  }
}

@Composable
private fun IncomingOtpNotificationBanner(
  message: MailMessage,
  onCopyCode: (String) -> Unit,
  onOpenMail: () -> Unit,
  onDismiss: () -> Unit,
) {
  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(20.dp))
        .clickable(onClick = onOpenMail)
        .testTag("incoming_otp_banner"),
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.inverseSurface,
    tonalElevation = 8.dp,
    shadowElevation = 6.dp,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(38.dp),
      ) {
        Icon(
          Icons.Rounded.NotificationsActive,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onPrimary,
          modifier = Modifier.padding(9.dp),
        )
      }
      Spacer(modifier = Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = "New mail from ${message.senderName}",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.inverseOnSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = message.subject,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.85f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      if (!message.otpCode.isNullOrBlank()) {
        Spacer(modifier = Modifier.width(6.dp))
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primaryContainer,
          modifier =
            Modifier.clip(CircleShape)
              .clickable { onCopyCode(message.otpCode) }
              .testTag("banner_copy_otp"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = message.otpCode,
              style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
              Icons.Rounded.ContentCopy,
              contentDescription = "Copy OTP",
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.size(13.dp),
            )
          }
        }
      }
      IconButton(onClick = onDismiss) {
        Icon(
          Icons.Rounded.Close,
          contentDescription = "Dismiss",
          tint = MaterialTheme.colorScheme.inverseOnSurface,
        )
      }
    }
  }
}

@Composable
private fun NavTabIcon(
  dest: TopDestination,
  selected: Boolean,
  unreadCount: Int,
  connectedCount: Int,
  label: String,
) {
  val icon = if (selected) dest.selectedIcon else dest.unselectedIcon
  val badgeCount =
    when (dest) {
      TopDestination.INBOX -> unreadCount
      TopDestination.SECURITY -> connectedCount
      else -> 0
    }
  if (badgeCount > 0) {
    BadgedBox(badge = { Badge { Text(if (badgeCount > 99) "99+" else badgeCount.toString()) } }) {
      Icon(imageVector = icon, contentDescription = label)
    }
  } else {
    Icon(imageVector = icon, contentDescription = label)
  }
}
