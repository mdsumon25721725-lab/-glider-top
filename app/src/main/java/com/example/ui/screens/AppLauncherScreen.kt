package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerticalSplit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppCatalog
import com.example.data.model.GLIDER_DOMAIN
import com.example.data.model.MailMessage
import com.example.data.model.StoreApp
import com.example.ui.components.AppIconTile
import com.example.ui.components.OtpLoginPanel
import com.example.ui.state.GliderUiState
import com.example.ui.state.OtpFlowState
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AppLauncherScreen(
  uiState: GliderUiState,
  onToggleSplitMode: (Boolean) -> Unit,
  onSelectAppForOtp: (StoreApp) -> Unit,
  onAppAction: (StoreApp) -> Unit,
  onOtpEmailChange: (String) -> Unit,
  onOtpCodeChange: (String) -> Unit,
  onSendOtp: () -> Unit,
  onVerifyOtp: (String?) -> Unit,
  onOpenConnectedApp: () -> Unit,
  onCopyOtp: (String) -> Unit,
  onMessageClick: (MailMessage) -> Unit,
  onOpenAuth: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxSize()) {
    // Header + Mode Switcher ("Launcher" vs "Split Test View")
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "My Apps & OTP Lab",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = "Test 6-digit $GLIDER_DOMAIN login with live inbox preview",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Clean Segmented Switch: Apps Launcher | Split Test View
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
      ) {
        Row(modifier = Modifier.padding(4.dp)) {
          ModeSegmentButton(
            label = "Apps Launcher",
            icon = Icons.Rounded.Apps,
            selected = !uiState.splitTestMode,
            onClick = { onToggleSplitMode(false) },
            testTag = "mode_apps_launcher",
            modifier = Modifier.weight(1f),
          )
          ModeSegmentButton(
            label = "Split Test View",
            icon = Icons.Rounded.VerticalSplit,
            selected = uiState.splitTestMode,
            onClick = { onToggleSplitMode(true) },
            testTag = "mode_split_test",
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    if (uiState.splitTestMode) {
      SplitTestView(
        uiState = uiState,
        onSelectAppForOtp = onSelectAppForOtp,
        onOtpEmailChange = onOtpEmailChange,
        onOtpCodeChange = onOtpCodeChange,
        onSendOtp = onSendOtp,
        onVerifyOtp = onVerifyOtp,
        onOpenConnectedApp = onOpenConnectedApp,
        onCopyOtp = onCopyOtp,
        onMessageClick = onMessageClick,
        onOpenAuth = onOpenAuth,
        modifier = Modifier.weight(1f),
      )
    } else {
      AppsLauncherGrid(
        uiState = uiState,
        onAppAction = onAppAction,
        onStartOtp = onSelectAppForOtp,
        onOpenSplitMode = { onToggleSplitMode(true) },
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun ModeSegmentButton(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier =
      modifier
        .height(48.dp)
        .clip(RoundedCornerShape(11.dp))
        .clickable(onClick = onClick)
        .testTag(testTag),
    shape = RoundedCornerShape(11.dp),
    color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
    tonalElevation = if (selected) 2.dp else 0.dp,
  ) {
    Row(
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(horizontal = 8.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(17.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun AppsLauncherGrid(
  uiState: GliderUiState,
  onAppAction: (StoreApp) -> Unit,
  onStartOtp: (StoreApp) -> Unit,
  onOpenSplitMode: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 860.dp),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Tip Banner for Split Test View
      item(key = "split_tip") {
        Surface(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(20.dp))
              .clickable(onClick = onOpenSplitMode)
              .testTag("launcher_split_tip_banner"),
          shape = RoundedCornerShape(20.dp),
          color = Color.Transparent,
        ) {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .background(
                  Brush.linearGradient(
                    listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
                  )
                )
                .padding(16.dp)
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.2f),
                modifier = Modifier.size(44.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.VerticalSplit,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.padding(10.dp),
                )
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Try Split Test View",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                )
                Text(
                  text = "See the App OTP Login screen & live Glider Mail Inbox together.",
                  style = MaterialTheme.typography.bodySmall,
                  color = Color.White.copy(alpha = 0.9f),
                )
              }
            }
          }
        }
      }

      items(uiState.allApps, key = { it.id }) { app ->
        val isConnected = uiState.isConnected(app.id)
        Surface(
          modifier = Modifier.fillMaxWidth().testTag("launcher_app_${app.id}"),
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surface,
          tonalElevation = 1.dp,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            AppIconTile(app = app, size = 54.dp)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = app.name,
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f, fill = false),
                )
                if (isConnected) {
                  Spacer(modifier = Modifier.width(6.dp))
                  Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Connected",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
              Text(
                text = app.tagline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = app.senderEmail,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (isConnected) {
              FilledTonalButton(
                onClick = { onAppAction(app) },
                shape = CircleShape,
                colors =
                  ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                  ),
                modifier = Modifier.height(48.dp).testTag("launcher_open_${app.id}"),
              ) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Open")
              }
            } else {
              Button(
                onClick = { onStartOtp(app) },
                shape = CircleShape,
                modifier = Modifier.height(48.dp).testTag("launcher_login_${app.id}"),
              ) {
                Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("OTP")
              }
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }
}

@Composable
private fun SplitTestView(
  uiState: GliderUiState,
  onSelectAppForOtp: (StoreApp) -> Unit,
  onOtpEmailChange: (String) -> Unit,
  onOtpCodeChange: (String) -> Unit,
  onSendOtp: () -> Unit,
  onVerifyOtp: (String?) -> Unit,
  onOpenConnectedApp: () -> Unit,
  onCopyOtp: (String) -> Unit,
  onMessageClick: (MailMessage) -> Unit,
  onOpenAuth: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val activeFlow =
    uiState.otpFlow
      ?: OtpFlowState(
        app = AppCatalog.items.first(),
        targetEmail = uiState.currentAccount?.gliderEmail.orEmpty(),
      )

  Column(modifier = modifier.fillMaxSize()) {
    // App picker chips for instant switching in Split View
    LazyRow(
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(uiState.allApps.take(5), key = { "pick_${it.id}" }) { app ->
        val selected = activeFlow.app.id == app.id
        FilterChip(
          selected = selected,
          onClick = { onSelectAppForOtp(app) },
          label = { Text(app.name, maxLines = 1) },
          shape = CircleShape,
          modifier = Modifier.height(48.dp).testTag("split_pick_${app.id}"),
        )
      }
    }

    BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
      val sideBySide = maxWidth >= 700.dp

      if (sideBySide) {
        Row(
          modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          Surface(
            modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            OtpLoginPanel(
              flow = activeFlow,
              suggestedEmail = uiState.currentAccount?.gliderEmail,
              copiedOtpHint = uiState.copiedOtpHint,
              showCloseButton = false,
              onEmailChange = onOtpEmailChange,
              onCodeChange = onOtpCodeChange,
              onSendCode = onSendOtp,
              onVerify = onVerifyOtp,
              onJumpToInbox = {},
              onOpenConnectedApp = onOpenConnectedApp,
              onDismiss = {},
            )
          }

          LiveInboxPane(
            uiState = uiState,
            onCopyOtp = { code ->
              onCopyOtp(code)
              onOtpCodeChange(code)
            },
            onMessageClick = onMessageClick,
            onOpenAuth = onOpenAuth,
            modifier = Modifier.weight(1f).fillMaxHeight(),
          )
        }
      } else {
        // Mobile vertical split view: App Login top + Live Inbox bottom!
        Column(
          modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 6.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Surface(
            modifier = Modifier.fillMaxWidth().weight(1.12f),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Box(modifier = Modifier.verticalScroll(rememberScrollState())) {
              OtpLoginPanel(
                flow = activeFlow,
                suggestedEmail = uiState.currentAccount?.gliderEmail,
                copiedOtpHint = uiState.copiedOtpHint,
                showCloseButton = false,
                onEmailChange = onOtpEmailChange,
                onCodeChange = onOtpCodeChange,
                onSendCode = onSendOtp,
                onVerify = onVerifyOtp,
                onJumpToInbox = {},
                onOpenConnectedApp = onOpenConnectedApp,
                onDismiss = {},
              )
            }
          }

          LiveInboxPane(
            uiState = uiState,
            onCopyOtp = { code ->
              onCopyOtp(code)
              onOtpCodeChange(code)
            },
            onMessageClick = onMessageClick,
            onOpenAuth = onOpenAuth,
            modifier = Modifier.fillMaxWidth().weight(0.88f),
          )
        }
      }
    }
  }
}

@Composable
private fun LiveInboxPane(
  uiState: GliderUiState,
  onCopyOtp: (String) -> Unit,
  onMessageClick: (MailMessage) -> Unit,
  onOpenAuth: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val clipboard = LocalClipboardManager.current
  val timeFormat = remember { SimpleDateFormat("h:mm:ss a", Locale.getDefault()) }

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Rounded.MailOutline,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Live Glider Mail Inbox",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.weight(1f),
        )
        if (uiState.unreadCount > 0) {
          Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
            Text(
              text = "${uiState.unreadCount} unread",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
        }
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      if (uiState.currentAccount == null) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
          Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Create a @glider.top account to receive live OTP emails.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onOpenAuth, shape = CircleShape, modifier = Modifier.height(48.dp)) {
              Text("Create Account")
            }
          }
        }
      } else if (uiState.inboxMessages.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
          Text(
            text = "Tap Send 6-Digit Code above — the email will appear right here!",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
          items(uiState.inboxMessages.take(8), key = { "live_${it.id}" }) { msg ->
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .background(
                    if (!msg.isRead) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.16f)
                    else Color.Transparent
                  )
                  .clickable { onMessageClick(msg) }
                  .padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = msg.senderName,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = if (!msg.isRead) FontWeight.Bold else FontWeight.Medium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = msg.subject,
                  style = MaterialTheme.typography.bodySmall,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = timeFormat.format(Date(msg.createdAt)),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (!msg.otpCode.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                  modifier =
                    Modifier.clip(CircleShape)
                      .clickable {
                        clipboard.setText(AnnotatedString(msg.otpCode))
                        onCopyOtp(msg.otpCode)
                      }
                      .testTag("split_autofill_${msg.otpCode}"),
                  shape = CircleShape,
                  color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(
                      Icons.Rounded.Pin,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.secondary,
                      modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                      text = msg.otpCode,
                      style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                      Icons.Rounded.ContentCopy,
                      contentDescription = "Copy & fill code",
                      tint = MaterialTheme.colorScheme.secondary,
                      modifier = Modifier.size(13.dp),
                    )
                  }
                }
              }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
          }
        }
      }
    }
  }
}
