package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.GLIDER_DOMAIN
import com.example.ui.state.OtpFlowState
import com.example.ui.state.OtpStep
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay

@Composable
fun OtpLoginDialog(
  flow: OtpFlowState,
  suggestedEmail: String?,
  copiedOtpHint: String?,
  onEmailChange: (String) -> Unit,
  onCodeChange: (String) -> Unit,
  onSendCode: () -> Unit,
  onVerify: (String?) -> Unit,
  onJumpToInbox: () -> Unit,
  onOpenConnectedApp: () -> Unit,
  onDismiss: () -> Unit,
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
      shape = RoundedCornerShape(28.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
      OtpLoginPanel(
        flow = flow,
        suggestedEmail = suggestedEmail,
        copiedOtpHint = copiedOtpHint,
        showCloseButton = true,
        onEmailChange = onEmailChange,
        onCodeChange = onCodeChange,
        onSendCode = onSendCode,
        onVerify = onVerify,
        onJumpToInbox = onJumpToInbox,
        onOpenConnectedApp = onOpenConnectedApp,
        onDismiss = onDismiss,
      )
    }
  }
}

@Composable
fun OtpLoginPanel(
  flow: OtpFlowState,
  suggestedEmail: String?,
  copiedOtpHint: String?,
  showCloseButton: Boolean,
  onEmailChange: (String) -> Unit,
  onCodeChange: (String) -> Unit,
  onSendCode: () -> Unit,
  onVerify: (String?) -> Unit,
  onJumpToInbox: () -> Unit,
  onOpenConnectedApp: () -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val clipboard = LocalClipboardManager.current
  val app = flow.app

  var resendCountdown by remember(flow.sentAtMillis) { mutableIntStateOf(30) }
  LaunchedEffect(flow.step, flow.sentAtMillis) {
    if (flow.step == OtpStep.ENTER_CODE && flow.sentAtMillis != null) {
      resendCountdown = 30
      while (resendCountdown > 0) {
        delay(1000)
        resendCountdown--
      }
    }
  }

  Column(modifier = modifier.fillMaxWidth()) {
    // Stylized App Banner Header
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .background(Brush.linearGradient(listOf(app.accentColor, app.secondaryColor)))
          .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = Color.White.copy(alpha = 0.22f),
          modifier = Modifier.size(44.dp),
        ) {
          Icon(
            imageVector = app.icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.padding(10.dp),
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = app.name,
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
          )
          Text(
            text = "2-Step Verification with $GLIDER_DOMAIN",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.88f),
          )
        }
        if (showCloseButton) {
          IconButton(onClick = onDismiss, modifier = Modifier.testTag("otp_close_button")) {
            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
          }
        }
      }
    }

    AnimatedContent(
      targetState = flow.step,
      transitionSpec = { fadeIn() togetherWith fadeOut() },
      label = "otp_step_transition",
      modifier = Modifier.padding(18.dp),
    ) { step ->
      when (step) {
        OtpStep.ENTER_EMAIL -> {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
              text = "Sign in to ${app.name}",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "Enter your @glider.top ID. We'll send a 6-digit verification code straight to your Glider Mail Inbox.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
              value = flow.targetEmail,
              onValueChange = { onEmailChange(it.replace(" ", "").lowercase()) },
              label = { Text("Your @glider.top ID") },
              placeholder = { Text("mdsumon@glider.top") },
              leadingIcon = { Icon(Icons.Rounded.AlternateEmail, contentDescription = null) },
              suffix = {
                if (!flow.targetEmail.endsWith(GLIDER_DOMAIN)) {
                  Text(
                    text = GLIDER_DOMAIN,
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
              keyboardActions = KeyboardActions(onDone = { onSendCode() }),
              modifier = Modifier.fillMaxWidth().testTag("otp_email_input"),
            )

            if (!suggestedEmail.isNullOrBlank() && flow.targetEmail != suggestedEmail) {
              Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.clickable { onEmailChange(suggestedEmail) },
              ) {
                Text(
                  text = "Use $suggestedEmail",
                  style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
              }
            }

            if (!flow.errorMessage.isNullOrBlank()) {
              OtpErrorBanner(message = flow.errorMessage)
            }

            Button(
              onClick = onSendCode,
              enabled = !flow.isLoading,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("otp_send_button"),
            ) {
              if (flow.isLoading) {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  strokeWidth = 2.dp,
                  color = MaterialTheme.colorScheme.onPrimary,
                )
              } else {
                Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Send 6-Digit Code")
              }
            }
          }
        }

        OtpStep.ENTER_CODE -> {
          Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Surface(
              shape = CircleShape,
              color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Rounded.MarkEmailRead,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.secondary,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Sent to ${flow.targetEmail}",
                  style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
              }
            }

            Text(
              text = "Enter 6-Digit Verification Code",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
              textAlign = TextAlign.Center,
            )

            // 6 Individual OTP Digit Boxes backed by a single BasicTextField
            BasicTextField(
              value = flow.enteredCode,
              onValueChange = onCodeChange,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
              keyboardActions = KeyboardActions(onDone = { onVerify(null) }),
              modifier = Modifier.fillMaxWidth().testTag("otp_code_input"),
              decorationBox = {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                ) {
                  repeat(6) { index ->
                    val char = flow.enteredCode.getOrNull(index)
                    val isFocused = index == flow.enteredCode.length
                    Box(
                      modifier =
                        Modifier.weight(1f)
                          .height(54.dp)
                          .background(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(12.dp),
                          )
                          .border(
                            width = if (isFocused) 2.dp else 1.dp,
                            color =
                              when {
                                !flow.errorMessage.isNullOrBlank() -> MaterialTheme.colorScheme.error
                                isFocused -> MaterialTheme.colorScheme.primary
                                char != null -> MaterialTheme.colorScheme.secondary
                                else -> MaterialTheme.colorScheme.outlineVariant
                              },
                            shape = RoundedCornerShape(12.dp),
                          ),
                      contentAlignment = Alignment.Center,
                    ) {
                      Text(
                        text = char?.toString().orEmpty(),
                        style =
                          MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 22.sp,
                          ),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                      )
                    }
                  }
                }
              },
            )

            // Convenience paste / copied OTP button
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              OutlinedButton(
                onClick = {
                  val clipDigits = clipboard.getText()?.text?.filter { it.isDigit() }?.take(6)
                  val fill = clipDigits?.takeIf { it.length == 6 } ?: copiedOtpHint
                  if (!fill.isNullOrBlank()) onCodeChange(fill)
                },
                shape = CircleShape,
                modifier = Modifier.height(48.dp).testTag("otp_paste_button"),
              ) {
                Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (!copiedOtpHint.isNullOrBlank()) "Paste $copiedOtpHint" else "Paste Code")
              }
              if (showCloseButton) {
                TextButton(
                  onClick = onJumpToInbox,
                  modifier = Modifier.height(48.dp).testTag("otp_open_inbox_button"),
                ) {
                  Text("Check Inbox")
                }
              }
            }

            if (!flow.errorMessage.isNullOrBlank()) {
              OtpErrorBanner(message = flow.errorMessage)
            }

            Button(
              onClick = { onVerify(null) },
              enabled = !flow.isLoading && flow.enteredCode.length == 6,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("otp_verify_button"),
            ) {
              if (flow.isLoading) {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  strokeWidth = 2.dp,
                  color = MaterialTheme.colorScheme.onPrimary,
                )
              } else {
                Text("Verify & Connect ${app.name}")
              }
            }

            TextButton(
              onClick = onSendCode,
              enabled = resendCountdown == 0 && !flow.isLoading,
              modifier = Modifier.height(48.dp).testTag("otp_resend_button"),
            ) {
              Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(if (resendCountdown > 0) "Resend code in ${resendCountdown}s" else "Resend 6-digit code")
            }
          }
        }

        OtpStep.VERIFIED -> {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Surface(
              shape = CircleShape,
              color = MaterialTheme.colorScheme.secondaryContainer,
              modifier = Modifier.size(64.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(14.dp),
              )
            }
            Text(
              text = "Successfully Connected!",
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              textAlign = TextAlign.Center,
            )
            Text(
              text = "${app.name} verified ${flow.targetEmail} and sent a security confirmation to your Glider Mail Inbox.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              if (showCloseButton) {
                OutlinedButton(
                  onClick = onDismiss,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.weight(1f).height(48.dp),
                ) {
                  Text("Done")
                }
              }
              Button(
                onClick = onOpenConnectedApp,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1.2f).height(48.dp).testTag("otp_launch_connected_button"),
              ) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Open ${app.name}")
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun OtpErrorBanner(message: String) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.errorContainer,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Rounded.ErrorOutline,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.error,
        modifier = Modifier.size(16.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = message,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onErrorContainer,
      )
    }
  }
}
