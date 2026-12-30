package com.example.ui.screens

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.GLIDER_DOMAIN
import com.example.data.model.InboxFilter
import com.example.data.model.MailCategory
import com.example.data.model.MailMessage
import com.example.ui.components.GliderDomainPill
import com.example.ui.components.GliderLogoMark
import com.example.ui.components.UserAvatar
import com.example.ui.state.GliderUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutfitFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MailInboxScreen(
  uiState: GliderUiState,
  isDarkTheme: Boolean,
  onSearchChange: (String) -> Unit,
  onFilterSelected: (InboxFilter) -> Unit,
  onToggleTheme: () -> Unit,
  onProfileClick: () -> Unit,
  onOpenAuth: () -> Unit,
  onOpenAppsTab: () -> Unit,
  onMessageClick: (MailMessage) -> Unit,
  onToggleStar: (String) -> Unit,
  onCopyOtp: (String) -> Unit,
  onMarkAllRead: () -> Unit,
  onComposeClick: () -> Unit,
  onSendEmail: (recipient: String, subject: String, body: String) -> Unit,
  onDismissCompose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val clipboard = LocalClipboardManager.current
  val timeFormat = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(modifier = Modifier.fillMaxSize().widthIn(max = 860.dp)) {
      // Gmail-style floating pill search bar
      Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          GliderLogoMark(size = 32.dp)
          Spacer(modifier = Modifier.width(8.dp))
          Box(modifier = Modifier.weight(1f)) {
            androidx.compose.foundation.text.BasicTextField(
              value = uiState.mailSearchQuery,
              onValueChange = onSearchChange,
              singleLine = true,
              textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
              modifier = Modifier.fillMaxWidth().testTag("mail_search_input"),
              decorationBox = { inner ->
                if (uiState.mailSearchQuery.isEmpty()) {
                  Text(
                    text = stringResource(R.string.search_mail_placeholder),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                inner()
              },
            )
          }
          if (uiState.mailSearchQuery.isNotEmpty()) {
            IconButton(onClick = { onSearchChange("") }) {
              Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.content_desc_clear_search))
            }
          }
          IconButton(onClick = onToggleTheme, modifier = Modifier.testTag("mail_theme_toggle")) {
            Icon(
              imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
              contentDescription = stringResource(R.string.content_desc_theme_toggle),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Box(
            modifier =
              Modifier.size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onProfileClick)
                .testTag("mail_profile_button"),
            contentAlignment = Alignment.Center,
          ) {
            if (uiState.currentAccount != null) {
              UserAvatar(account = uiState.currentAccount, size = 34.dp, showRing = true)
            } else {
              Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(34.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.AlternateEmail,
                  contentDescription = stringResource(R.string.content_desc_profile),
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.padding(7.dp),
                )
              }
            }
          }
        }
      }

      if (uiState.currentAccount == null) {
        // Welcome onboarding card when not logged into a @glider.top mailbox yet
        Box(
          modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
          contentAlignment = Alignment.Center,
        ) {
          Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 480.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Column(
              modifier = Modifier.padding(28.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              GliderLogoMark(size = 64.dp)
              Text(
                text = "Glider Mail",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              GliderDomainPill()
              Text(
                text =
                  "No real Gmail needed. Create your own custom username@glider.top inbox to receive " +
                    "emails, security alerts, and 6-digit OTP verification codes from your apps.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Button(
                onClick = onOpenAuth,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("inbox_create_account_cta"),
              ) {
                Text("Create your $GLIDER_DOMAIN inbox", style = MaterialTheme.typography.labelLarge)
              }
              TextButton(
                onClick = onOpenAppsTab,
                modifier = Modifier.height(48.dp),
              ) {
                Text("Or explore connected apps")
              }
            }
          }
        }
      } else {
        // Active Mailbox Header + Filter Chips
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = "Inbox",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
              )
              if (uiState.unreadCount > 0) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                  Text(
                    text = "${uiState.unreadCount} new",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
              }
            }
            Text(
              text = uiState.currentAccount.gliderEmail,
              style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          if (uiState.unreadCount > 0) {
            TextButton(
              onClick = onMarkAllRead,
              modifier = Modifier.height(48.dp).testTag("mark_all_read_button"),
            ) {
              Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Read all")
            }
          }
        }

        LazyRow(
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(InboxFilter.entries) { filter ->
            val selected = filter == uiState.inboxFilter
            val icon =
              when (filter) {
                InboxFilter.ALL -> Icons.Rounded.MailOutline
                InboxFilter.OTP -> Icons.Rounded.Pin
                InboxFilter.SECURITY -> Icons.Rounded.Shield
                InboxFilter.STARRED -> Icons.Rounded.Star
              }
            FilterChip(
              selected = selected,
              onClick = { onFilterSelected(filter) },
              label = { Text(filter.label) },
              leadingIcon = {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp))
              },
              shape = CircleShape,
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                  selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
              modifier = Modifier.height(48.dp).testTag("inbox_filter_${filter.name.lowercase()}"),
            )
          }
        }

        if (uiState.filteredMessages.isEmpty()) {
          Box(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.MarkEmailRead,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(52.dp),
              )
              Text(
                text = "Nothing in this view",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "Open the Apps tab and request a 6-digit OTP to watch emails arrive live.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
              Button(
                onClick = onOpenAppsTab,
                shape = CircleShape,
                modifier = Modifier.height(48.dp),
              ) {
                Text("Test OTP Sign-In")
              }
            }
          }
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 96.dp),
          ) {
            items(uiState.filteredMessages, key = { it.id }) { msg ->
              MailRowItem(
                message = msg,
                formattedTime = timeFormat.format(Date(msg.createdAt)),
                onClick = { onMessageClick(msg) },
                onToggleStar = { onToggleStar(msg.id) },
                onCopyOtp = { code ->
                  clipboard.setText(AnnotatedString(code))
                  onCopyOtp(code)
                },
              )
              HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                modifier = Modifier.padding(start = 72.dp, end = 16.dp),
              )
            }
          }
        }
      }
    }

    // Gmail-style Compose FAB when signed in
    if (uiState.currentAccount != null) {
      ExtendedFloatingActionButton(
        onClick = onComposeClick,
        icon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
        text = { Text(stringResource(R.string.compose)) },
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier =
          Modifier.align(Alignment.BottomEnd)
            .padding(end = 20.dp, bottom = 18.dp)
            .testTag("mail_compose_fab"),
      )
    }
  }

  if (uiState.showComposeSheet && uiState.currentAccount != null) {
    ComposeMailSheet(
      senderEmail = uiState.currentAccount.gliderEmail,
      errorMessage = uiState.composeError,
      onSend = onSendEmail,
      onDismiss = onDismissCompose,
    )
  }
}

@Composable
fun MailRowItem(
  message: MailMessage,
  formattedTime: String,
  onClick: () -> Unit,
  onToggleStar: () -> Unit,
  onCopyOtp: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val bgColor =
    if (!message.isRead) {
      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.16f)
    } else {
      Color.Transparent
    }
  val senderColor = Color(message.senderColorHex)

  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .background(bgColor)
        .clickable(onClick = onClick)
        .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp)
        .testTag("mail_row_${message.id}"),
    verticalAlignment = Alignment.Top,
  ) {
    // Sender circular avatar
    Box(
      modifier =
        Modifier.padding(top = 2.dp)
          .size(44.dp)
          .clip(CircleShape)
          .background(Brush.linearGradient(listOf(senderColor, senderColor.copy(alpha = 0.78f)))),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = message.senderInitials,
        style = MaterialTheme.typography.titleSmall.copy(fontFamily = OutfitFontFamily),
        fontWeight = FontWeight.Bold,
        color = Color.White,
      )
    }

    Spacer(modifier = Modifier.width(12.dp))

    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = message.senderName,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = if (!message.isRead) FontWeight.Bold else FontWeight.Medium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = formattedTime,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = if (!message.isRead) FontWeight.Bold else FontWeight.Normal,
          color =
            if (!message.isRead) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Text(
        text = message.subject,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = if (!message.isRead) FontWeight.Bold else FontWeight.Normal,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )

      Text(
        text = message.body.replace("\n", " "),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )

      if (!message.otpCode.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(4.dp))
        Surface(
          modifier =
            Modifier.clip(CircleShape)
              .clickable { onCopyOtp(message.otpCode) }
              .testTag("mail_otp_chip_${message.otpCode}"),
          shape = CircleShape,
          color = MaterialTheme.colorScheme.secondaryContainer,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Pin,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Code: ${message.otpCode}",
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
              imageVector = Icons.Rounded.ContentCopy,
              contentDescription = stringResource(R.string.content_desc_copy_otp),
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(13.dp),
            )
          }
        }
      } else if (message.category == MailCategory.SECURITY) {
        Spacer(modifier = Modifier.height(3.dp))
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
        ) {
          Text(
            text = "Security alert",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
          )
        }
      }
    }

    IconButton(onClick = onToggleStar, modifier = Modifier.testTag("mail_star_${message.id}")) {
      Icon(
        imageVector = if (message.isStarred) Icons.Rounded.Star else Icons.Rounded.StarOutline,
        contentDescription = if (message.isStarred) "Remove star" else "Star email",
        tint =
          if (message.isStarred) MaterialTheme.colorScheme.tertiary
          else MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ComposeMailSheet(
  senderEmail: String,
  errorMessage: String?,
  onSend: (recipient: String, subject: String, body: String) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var to by remember { mutableStateOf("") }
  var subject by remember { mutableStateOf("") }
  var body by remember { mutableStateOf("") }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 24.dp)
          .navigationBarsPadding()
          .imePadding()
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column {
          Text("New Message", style = MaterialTheme.typography.titleLarge)
          Text(
            text = "From $senderEmail",
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cancel))
        }
      }

      OutlinedTextField(
        value = to,
        onValueChange = { to = it.replace(" ", "").lowercase() },
        label = { Text("To (any @glider.top account)") },
        placeholder = { Text("mdsumon") },
        suffix = {
          if (!to.endsWith(GLIDER_DOMAIN)) {
            Text(
              text = GLIDER_DOMAIN,
              style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
              color = MaterialTheme.colorScheme.primary,
            )
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("compose_to_input"),
      )

      OutlinedTextField(
        value = subject,
        onValueChange = { subject = it },
        label = { Text("Subject") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("compose_subject_input"),
      )

      OutlinedTextField(
        value = body,
        onValueChange = { body = it },
        label = { Text("Message") },
        minLines = 4,
        maxLines = 8,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("compose_body_input"),
      )

      if (!errorMessage.isNullOrBlank()) {
        Text(
          text = errorMessage,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
        )
      }

      Button(
        onClick = { onSend(to, subject, body) },
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("compose_send_button"),
      ) {
        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Send via Glider Mail")
      }
    }
  }
}
