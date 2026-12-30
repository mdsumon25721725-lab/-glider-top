package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AppCatalog
import com.example.data.model.DeveloperApp
import com.example.data.model.GLIDER_DOMAIN
import com.example.data.model.StoreApp
import com.example.data.model.ThemeMode
import com.example.ui.components.AppIconTile
import com.example.ui.components.CreateDeveloperAppDialog
import com.example.ui.components.GliderDomainPill
import com.example.ui.components.IssuedTokenRevealSheet
import com.example.ui.components.TokenOtpTestDialog
import com.example.ui.components.UserAvatar
import com.example.ui.state.AuthTab
import com.example.ui.state.GliderUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SecurityDashboardScreen(
  uiState: GliderUiState,
  onOpenAuth: (AuthTab) -> Unit,
  onSwitchAccount: (String) -> Unit,
  onThemeModeSelected: (ThemeMode) -> Unit,
  onUpdateDisplayName: (String) -> Unit,
  onRevokeApp: (String) -> Unit,
  onSignOut: () -> Unit,
  onDeleteAccount: () -> Unit,
  onCreateDevApp: (String) -> Unit,
  onRotateDevToken: (String) -> Unit,
  onToggleDevAppActive: (String, Boolean) -> Unit,
  onDeleteDevApp: (String) -> Unit,
  onTestTokenOtp: (appId: String, rawToken: String, targetEmail: String) -> Unit,
  onDismissIssuedToken: () -> Unit,
  onClearTokenFeedback: () -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val clipboard = LocalClipboardManager.current
  val account = uiState.currentAccount
  val dateFormat = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }

  var showEditNameDialog by remember { mutableStateOf(false) }
  var showDeleteDialog by remember { mutableStateOf(false) }
  var pendingRevokeApp by remember { mutableStateOf<StoreApp?>(null) }
  var showDevGuide by remember { mutableStateOf(false) }
  var showCreateDevAppDialog by remember { mutableStateOf(false) }
  var testingDevApp by remember { mutableStateOf<Pair<DeveloperApp, String>?>(null) }

  val vaultPreviewPainter =
    if (LocalInspectionMode.current) painterResource(R.drawable.img_sso_vault) else null

  val integrationSnippet =
    remember {
      """
      // 1) Atomic unique handle check in Firestore:
      /handles/{username}  // ownerUid == request.auth.uid (fails if taken!)

      // 2) Send real-time 6-digit OTP to the handle owner's inbox:
      /otpChallenges/{id}  // stores SHA-256 hash only (one-way used lock)
      /mail/{messageId}    // delivered live via snapshots() to recipientUid

      // Kotlin repository call inside Glider Mail:
      repository.requestOtpForApp("game_zone", "mdsumon@glider.top")
      repository.verifyOtpAndConnect("game_zone", "mdsumon@glider.top", code)
      """.trimIndent()
    }

  val linkedItems =
    remember(uiState.connectedApps) {
      uiState.connectedApps.mapNotNull { rec ->
        AppCatalog.findById(rec.appId)?.let { app -> app to rec }
      }
    }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 780.dp),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      item(key = "title") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Security & Account",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
          )
          GliderDomainPill(compact = true)
        }
      }

      // Hero SSO Identity Vault Card
      item(key = "profile_card") {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(26.dp),
          color = MaterialTheme.colorScheme.surface,
          tonalElevation = 2.dp,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column {
            Box(modifier = Modifier.fillMaxWidth().height(126.dp)) {
              AsyncImage(
                model = R.drawable.img_sso_vault,
                contentDescription = "Glider Security Shield",
                placeholder = vaultPreviewPainter,
                error = vaultPreviewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
              Box(
                modifier =
                  Modifier.fillMaxSize()
                    .background(
                      Brush.verticalGradient(listOf(Color(0x66090F1B), Color(0xD9090F1B)))
                    )
              )
              Row(
                modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                if (account != null) {
                  UserAvatar(account = account, size = 56.dp, showRing = true)
                  Spacer(modifier = Modifier.width(14.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = account.displayName,
                      style = MaterialTheme.typography.titleLarge,
                      color = Color.White,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = account.gliderEmail,
                      style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                      color = Color(0xFF93C5FD),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  IconButton(onClick = { showEditNameDialog = true }) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit display name", tint = Color.White)
                  }
                } else {
                  Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.2f),
                    modifier = Modifier.size(52.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Shield,
                      contentDescription = null,
                      tint = Color.White,
                      modifier = Modifier.padding(12.dp),
                    )
                  }
                  Spacer(modifier = Modifier.width(14.dp))
                  Column {
                    Text("Your Security Hub", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Text(
                      "Create a custom $GLIDER_DOMAIN inbox",
                      style = MaterialTheme.typography.bodySmall,
                      color = Color(0xFFCBD5E1),
                    )
                  }
                }
              }
            }

            if (account != null) {
              Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                  modifier =
                    Modifier.fillMaxWidth()
                      .clip(RoundedCornerShape(14.dp))
                      .clickable {
                        clipboard.setText(AnnotatedString(account.gliderEmail))
                        onShowMessage("Copied ${account.gliderEmail}")
                      }
                      .testTag("security_copy_id"),
                  shape = RoundedCornerShape(14.dp),
                  color = MaterialTheme.colorScheme.surfaceContainerLow,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(
                      Icons.Rounded.VerifiedUser,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.secondary,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text = account.gliderEmail,
                      style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                      modifier = Modifier.weight(1f),
                    )
                    Icon(
                      Icons.Rounded.ContentCopy,
                      contentDescription = stringResource(R.string.content_desc_copy_id),
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                }

                // 3-stat Security Summary Strip
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  SecurityStatTile(
                    value = linkedItems.size.toString(),
                    label = "Connected",
                    modifier = Modifier.weight(1f),
                  )
                  SecurityStatTile(
                    value = uiState.unreadCount.toString(),
                    label = "Unread Mail",
                    modifier = Modifier.weight(1f),
                  )
                  SecurityStatTile(
                    value = uiState.verifiedOtpCount.toString(),
                    label = "OTPs Verified",
                    modifier = Modifier.weight(1f),
                  )
                }
              }
            } else {
              Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Button(
                  onClick = { onOpenAuth(AuthTab.SIGN_UP) },
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.weight(1.2f).height(48.dp).testTag("security_signup_button"),
                ) {
                  Text("Create Account")
                }
                OutlinedButton(
                  onClick = { onOpenAuth(AuthTab.SIGN_IN) },
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.weight(1f).height(48.dp).testTag("security_signin_button"),
                ) {
                  Text("Sign In")
                }
              }
            }
          }
        }
      }

      // Connected Apps & Login Timestamps
      item(key = "connected_apps") {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(22.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
              text = "Connected Apps & Sessions",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            if (linkedItems.isEmpty()) {
              Text(
                text = "No apps connected yet. Sign into an app from the Apps tab using your 6-digit OTP code.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              linkedItems.forEachIndexed { idx, (app, rec) ->
                if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Row(
                  modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  AppIconTile(app = app, size = 44.dp)
                  Spacer(modifier = Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(app.name, style = MaterialTheme.typography.titleSmall)
                    Text(
                      text = "Verified ${dateFormat.format(Date(rec.connectedAt))}",
                      style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                      color = MaterialTheme.colorScheme.secondary,
                    )
                  }
                  TextButton(
                    onClick = { pendingRevokeApp = app },
                    modifier = Modifier.height(48.dp).testTag("security_revoke_${app.id}"),
                  ) {
                    Icon(
                      Icons.Rounded.LinkOff,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.error,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Revoke", color = MaterialTheme.colorScheme.error)
                  }
                }
              }
            }
          }
        }
      }

      // Appearance Toggle
      item(key = "appearance") {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(22.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Appearance", style = MaterialTheme.typography.titleMedium)
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              ThemeMode.entries.forEach { mode ->
                val selected = mode == uiState.themeMode
                val icon =
                  when (mode) {
                    ThemeMode.SYSTEM -> Icons.Rounded.SettingsBrightness
                    ThemeMode.LIGHT -> Icons.Rounded.LightMode
                    ThemeMode.DARK -> Icons.Rounded.DarkMode
                  }
                Surface(
                  modifier =
                    Modifier.weight(1f)
                      .height(48.dp)
                      .clip(RoundedCornerShape(14.dp))
                      .clickable { onThemeModeSelected(mode) }
                      .testTag("theme_mode_${mode.name.lowercase()}"),
                  shape = RoundedCornerShape(14.dp),
                  color =
                    if (selected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                  border =
                    BorderStroke(
                      1.dp,
                      if (selected) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.outlineVariant,
                    ),
                ) {
                  Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(
                      imageVector = icon,
                      contentDescription = null,
                      tint =
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = mode.label,
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Saved Local @glider.top Accounts Switcher
      item(key = "accounts") {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(22.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text("Your @glider.top Cloud Handle", style = MaterialTheme.typography.titleMedium)
              TextButton(
                onClick = { onOpenAuth(AuthTab.SIGN_UP) },
                modifier = Modifier.height(48.dp),
              ) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Claim")
              }
            }
            if (uiState.savedAccounts.isEmpty()) {
              Text(
                text = "Reserve your globally unique @glider.top address. Once claimed, nobody else can register it.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              uiState.savedAccounts.forEachIndexed { idx, acc ->
                val active = acc.id == account?.id
                if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Row(
                  modifier =
                    Modifier.fillMaxWidth()
                      .clip(RoundedCornerShape(12.dp))
                      .clickable(enabled = !active) { onSwitchAccount(acc.id) }
                      .padding(vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  UserAvatar(account = acc, size = 38.dp, showRing = active)
                  Spacer(modifier = Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(acc.displayName, style = MaterialTheme.typography.titleSmall)
                    Text(
                      acc.gliderEmail,
                      style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Text(
                    text = if (active) "Active" else "Switch",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                  )
                }
              }
            }
          }
        }
      }

      // Developer Apps & API Token Manager
      item(key = "dev_apps_tokens") {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(22.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        ) {
          Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(40.dp),
              ) {
                Icon(
                  Icons.Rounded.Key,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.padding(9.dp),
                )
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text("Developer Apps & API Tokens", style = MaterialTheme.typography.titleMedium)
                Text(
                  "Connect external apps using a token",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            if (uiState.developerApps.isEmpty()) {
              Text(
                text = "Add any custom app name to generate an App ID & secret API Token (gld_live_...). Paste it into your other apps to send 6-digit OTPs straight into Glider Mail.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              uiState.developerApps.forEachIndexed { idx, devApp ->
                if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Box(
                      modifier =
                        Modifier.size(38.dp)
                          .clip(RoundedCornerShape(11.dp))
                          .background(Color(devApp.accentColorHex)),
                      contentAlignment = Alignment.Center,
                    ) {
                      Text(
                        text = devApp.name.take(1).uppercase(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                      )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                          text = devApp.name,
                          style = MaterialTheme.typography.titleSmall,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        Surface(
                          shape = CircleShape,
                          color =
                            if (devApp.active) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                          Text(
                            text = if (devApp.active) "Active" else "Paused",
                            style = MaterialTheme.typography.labelSmall,
                            color =
                              if (devApp.active) MaterialTheme.colorScheme.onSecondaryContainer
                              else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                          )
                        }
                      }
                      Text(
                        text = "${devApp.appId} • ${devApp.tokenPrefix}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = "OTPs sent: ${devApp.otpSentCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                      )
                    }
                    IconButton(
                      onClick = {
                        clipboard.setText(AnnotatedString(devApp.appId))
                        onShowMessage("Copied App ID: ${devApp.appId}")
                      },
                    ) {
                      Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy App ID", modifier = Modifier.size(18.dp))
                    }
                  }

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    OutlinedButton(
                      onClick = {
                        onClearTokenFeedback()
                        testingDevApp = devApp to ""
                      },
                      shape = RoundedCornerShape(12.dp),
                      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                      modifier = Modifier.weight(1f).height(48.dp).testTag("dev_app_test_${devApp.appId}"),
                    ) {
                      Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(3.dp))
                      Text("Test", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                    OutlinedButton(
                      onClick = { onRotateDevToken(devApp.appId) },
                      shape = RoundedCornerShape(12.dp),
                      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                      modifier = Modifier.weight(1f).height(48.dp).testTag("dev_app_rotate_${devApp.appId}"),
                    ) {
                      Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(3.dp))
                      Text("Rotate", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                    IconButton(
                      onClick = { onToggleDevAppActive(devApp.appId, !devApp.active) },
                      modifier = Modifier.size(48.dp),
                    ) {
                      Icon(
                        imageVector = if (devApp.active) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (devApp.active) "Pause token" else "Resume token",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    IconButton(
                      onClick = { onDeleteDevApp(devApp.appId) },
                      modifier = Modifier.size(48.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete app",
                        tint = MaterialTheme.colorScheme.error,
                      )
                    }
                  }
                }
              }
            }

            Button(
              onClick = {
                onClearTokenFeedback()
                showCreateDevAppDialog = true
              },
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("create_dev_app_button"),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Create App & Generate Token")
            }
          }
        }
      }

      // Developer OTP API Integration Guide
      item(key = "dev_guide") {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(22.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column {
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clickable { showDevGuide = !showDevGuide }
                  .padding(18.dp)
                  .testTag("security_dev_guide_toggle"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(40.dp),
              ) {
                Icon(
                  Icons.Rounded.Code,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.padding(9.dp),
                )
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text("OTP Integration Guide", style = MaterialTheme.typography.titleMedium)
                Text(
                  "Real-time Cloud Firestore schema & Kotlin hooks",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Icon(
                if (showDevGuide) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
              )
            }
            AnimatedVisibility(visible = showDevGuide) {
              Column(
                modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = MaterialTheme.colorScheme.surfaceContainerLow,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text(
                    text = integrationSnippet,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(12.dp),
                  )
                }
                OutlinedButton(
                  onClick = {
                    clipboard.setText(AnnotatedString(integrationSnippet))
                    onShowMessage("Copied OTP API snippet")
                  },
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.height(48.dp),
                ) {
                  Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Copy snippet")
                }
              }
            }
          }
        }
      }

      if (account != null) {
        item(key = "sign_out_row") {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = onSignOut,
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier.weight(1f).height(50.dp).testTag("security_signout_button"),
            ) {
              Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(stringResource(R.string.sign_out))
            }
            OutlinedButton(
              onClick = { showDeleteDialog = true },
              shape = RoundedCornerShape(16.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
              modifier = Modifier.weight(1f).height(50.dp).testTag("security_delete_button"),
            ) {
              Icon(
                Icons.Rounded.DeleteForever,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Delete ID", color = MaterialTheme.colorScheme.error)
            }
          }
        }
      }
    }
  }

  pendingRevokeApp?.let { target ->
    AlertDialog(
      onDismissRequest = { pendingRevokeApp = null },
      title = { Text("Disconnect ${target.name}?") },
      text = {
        Text("This revokes ${target.name}'s access and sends a security alert to ${account?.gliderEmail ?: GLIDER_DOMAIN}.")
      },
      confirmButton = {
        Button(
          onClick = {
            onRevokeApp(target.id)
            pendingRevokeApp = null
          },
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError,
            ),
        ) {
          Text("Revoke Access")
        }
      },
      dismissButton = {
        OutlinedButton(onClick = { pendingRevokeApp = null }) { Text("Cancel") }
      },
    )
  }

  if (showEditNameDialog && account != null) {
    var draft by remember(account.displayName) { mutableStateOf(account.displayName) }
    AlertDialog(
      onDismissRequest = { showEditNameDialog = false },
      title = { Text("Edit display name") },
      text = {
        OutlinedTextField(
          value = draft,
          onValueChange = { draft = it },
          label = { Text("Display name") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onUpdateDisplayName(draft)
            showEditNameDialog = false
          }
        ) {
          Text(stringResource(R.string.save))
        }
      },
      dismissButton = {
        OutlinedButton(onClick = { showEditNameDialog = false }) { Text(stringResource(R.string.cancel)) }
      },
    )
  }

  if (showDeleteDialog && account != null) {
    AlertDialog(
      onDismissRequest = { showDeleteDialog = false },
      title = { Text("Release ${account.gliderEmail}?") },
      text = { Text("This frees your globally unique @glider.top handle in Cloud Firestore so someone else could claim it later.") },
      confirmButton = {
        Button(
          onClick = {
            showDeleteDialog = false
            onDeleteAccount()
          },
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError,
            ),
        ) {
          Text(stringResource(R.string.delete_account))
        }
      },
      dismissButton = {
        OutlinedButton(onClick = { showDeleteDialog = false }) { Text(stringResource(R.string.cancel)) }
      },
    )
  }

  if (showCreateDevAppDialog) {
    CreateDeveloperAppDialog(
      isLoading = uiState.tokenActionLoading,
      errorMessage = uiState.tokenTestError,
      onCreate = { appName ->
        onCreateDevApp(appName)
        showCreateDevAppDialog = false
      },
      onDismiss = {
        onClearTokenFeedback()
        showCreateDevAppDialog = false
      },
    )
  }

  uiState.issuedDevToken?.let { issued ->
    IssuedTokenRevealSheet(
      issued = issued,
      onCopy = { label, _ -> onShowMessage("Copied $label") },
      onTestNow = { devApp, rawToken ->
        onClearTokenFeedback()
        testingDevApp = devApp to rawToken
      },
      onDismiss = onDismissIssuedToken,
    )
  }

  testingDevApp?.let { (devApp, prefilledToken) ->
    TokenOtpTestDialog(
      app = devApp,
      prefilledToken = prefilledToken,
      defaultEmail = uiState.currentAccount?.gliderEmail.orEmpty(),
      isLoading = uiState.tokenActionLoading,
      errorMessage = uiState.tokenTestError,
      successMessage = uiState.tokenTestSuccess,
      onSend = onTestTokenOtp,
      onDismiss = {
        onClearTokenFeedback()
        testingDevApp = null
      },
    )
  }
}

@Composable
private fun SecurityStatTile(
  value: String,
  label: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
    }
  }
}
