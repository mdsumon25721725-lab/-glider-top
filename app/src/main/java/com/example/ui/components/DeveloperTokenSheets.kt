package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DeveloperApp
import com.example.data.model.GLIDER_DOMAIN
import com.example.ui.state.IssuedDevToken
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun CreateDeveloperAppDialog(
  isLoading: Boolean,
  errorMessage: String?,
  onCreate: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var name by remember { mutableStateOf("") }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Rounded.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text("New App & API Token")
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Give your external app a name. We will generate a unique App ID and secret API Token to send 6-digit OTPs into Glider Mail.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = name,
          onValueChange = { name = it.take(50) },
          label = { Text("App name") },
          placeholder = { Text("My Ludo Game") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("dev_app_name_input"),
        )
        if (!errorMessage.isNullOrBlank()) {
          Text(
            text = errorMessage,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onCreate(name) },
        enabled = !isLoading && name.trim().length >= 2,
        modifier = Modifier.testTag("dev_app_create_confirm"),
      ) {
        if (isLoading) {
          CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
        } else {
          Text("Generate Token")
        }
      }
    },
    dismissButton = {
      OutlinedButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IssuedTokenRevealSheet(
  issued: IssuedDevToken,
  onCopy: (label: String, value: String) -> Unit,
  onTestNow: (DeveloperApp, String) -> Unit,
  onDismiss: () -> Unit,
) {
  val clipboard = LocalClipboardManager.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedTab by remember { mutableStateOf("cURL") }

  val snippet =
    remember(selectedTab, issued.app.appId, issued.rawToken) {
      val endpoint = "https://YOUR_REGION-gen-lang-client-0675218252.cloudfunctions.net/requestOtp"
      when (selectedTab) {
        "Kotlin" ->
          """
          // OkHttp POST from any Android app:
          val json = JSONObject()
            .put("email", "mdsumon@glider.top")
          val req = Request.Builder()
            .url("$endpoint")
            .addHeader("x-glider-app-id", "${issued.app.appId}")
            .addHeader("x-glider-token", "${issued.rawToken}")
            .post(json.toString().toRequestBody("application/json".toMediaType()))
            .build()
          """.trimIndent()
        "JS" ->
          """
          await fetch("$endpoint", {
            method: "POST",
            headers: {
              "Content-Type": "application/json",
              "x-glider-app-id": "${issued.app.appId}",
              "x-glider-token": "${issued.rawToken}"
            },
            body: JSON.stringify({ email: "mdsumon@glider.top" })
          });
          """.trimIndent()
        else ->
          """
          curl -X POST "$endpoint" \
            -H "Content-Type: application/json" \
            -H "x-glider-app-id: ${issued.app.appId}" \
            -H "x-glider-token: ${issued.rawToken}" \
            -d '{"email":"mdsumon@glider.top"}'
          """.trimIndent()
      }
    }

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
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.secondaryContainer,
          modifier = Modifier.size(40.dp),
        ) {
          Icon(
            Icons.Rounded.Security,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.padding(9.dp),
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (issued.rotated) "New Token Generated" else "${issued.app.name} Ready!",
            style = MaterialTheme.typography.titleLarge,
          )
          Text(
            text = "Save this token now — it is hashed and shown only once.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(Icons.Rounded.Close, contentDescription = "Close")
        }
      }

      CopyValueBox(
        label = "App ID",
        value = issued.app.appId,
        onCopy = {
          clipboard.setText(AnnotatedString(issued.app.appId))
          onCopy("App ID", issued.app.appId)
        },
        testTag = "copy_dev_app_id",
      )

      CopyValueBox(
        label = "Secret API Token (paste in your external app)",
        value = issued.rawToken,
        onCopy = {
          clipboard.setText(AnnotatedString(issued.rawToken))
          onCopy("API Token", issued.rawToken)
        },
        testTag = "copy_dev_raw_token",
      )

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("cURL", "Kotlin", "JS").forEach { tab ->
          FilterChip(
            selected = selectedTab == tab,
            onClick = { selectedTab = tab },
            label = { Text(tab) },
            modifier = Modifier.height(40.dp),
          )
        }
      }

      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = snippet,
          style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.horizontalScroll(rememberScrollState()).padding(12.dp),
        )
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(
          onClick = {
            clipboard.setText(AnnotatedString(snippet))
            onCopy("$selectedTab snippet", snippet)
          },
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f).height(48.dp),
        ) {
          Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Copy Code")
        }
        Button(
          onClick = {
            val app = issued.app
            val raw = issued.rawToken
            onDismiss()
            onTestNow(app, raw)
          },
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f).height(48.dp).testTag("test_issued_token_button"),
        ) {
          Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Test OTP")
        }
      }
    }
  }
}

@Composable
private fun CopyValueBox(
  label: String,
  value: String,
  onCopy: () -> Unit,
  testTag: String,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = value,
          style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      IconButton(onClick = onCopy, modifier = Modifier.testTag(testTag)) {
        Icon(
          Icons.Rounded.ContentCopy,
          contentDescription = "Copy $label",
          tint = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}

@Composable
fun TokenOtpTestDialog(
  app: DeveloperApp,
  prefilledToken: String,
  defaultEmail: String,
  isLoading: Boolean,
  errorMessage: String?,
  successMessage: String?,
  onSend: (appId: String, rawToken: String, targetEmail: String) -> Unit,
  onDismiss: () -> Unit,
) {
  var token by remember(app.appId, prefilledToken) { mutableStateOf(prefilledToken) }
  var email by remember(defaultEmail) { mutableStateOf(defaultEmail) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Test ${app.name} Token") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "App ID: ${app.appId}",
          style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
          color = MaterialTheme.colorScheme.primary,
        )
        OutlinedTextField(
          value = token,
          onValueChange = { token = it.trim() },
          label = { Text("Paste Secret Token") },
          placeholder = { Text("gld_live_...") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("test_token_input"),
        )
        OutlinedTextField(
          value = email,
          onValueChange = { email = it.replace(" ", "").lowercase() },
          label = { Text("Target $GLIDER_DOMAIN email") },
          placeholder = { Text("mdsumon$GLIDER_DOMAIN") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("test_token_email_input"),
        )
        if (!errorMessage.isNullOrBlank()) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(errorMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
          }
        }
        if (!successMessage.isNullOrBlank()) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(successMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSend(app.appId, token, email) },
        enabled = !isLoading && token.isNotBlank() && email.isNotBlank(),
        modifier = Modifier.testTag("test_token_send_button"),
      ) {
        if (isLoading) {
          CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
        } else {
          Text("Send OTP")
        }
      }
    },
    dismissButton = {
      OutlinedButton(onClick = onDismiss) { Text("Close") }
    },
  )
}
