package com.example.data.model

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

const val GLIDER_DOMAIN = "@glider.top"

enum class ThemeMode(val label: String) {
  SYSTEM("System"),
  LIGHT("Light"),
  DARK("Dark"),
}

enum class MailCategory(val label: String) {
  PRIMARY("Primary"),
  OTP("Verification"),
  SECURITY("Security"),
}

enum class InboxFilter(val label: String) {
  ALL("All Mail"),
  OTP("OTP Codes"),
  SECURITY("Security"),
  STARRED("Starred"),
}

enum class AppCategory(val label: String) {
  ALL("All"),
  GAMES("Games"),
  MEDIA("Media"),
  TOOLS("Tools"),
  SOCIAL("Social"),
  PRODUCTIVITY("Productivity"),
}

enum class AppScope(
  val id: String,
  val title: String,
  val description: String,
  val required: Boolean = false,
) {
  GLIDER_ID(
    id = "glider_id",
    title = "Your @glider.top ID",
    description = "Verify your unique account identity with 6-digit OTP",
    required = true,
  ),
  BASIC_PROFILE(
    id = "profile",
    title = "Display name & avatar",
    description = "Personalize your in-app profile and greetings",
    required = true,
  ),
  CLOUD_SYNC(
    id = "cloud_sync",
    title = "App preferences & save sync",
    description = "Keep settings, saved items, and progress ready",
  ),
  LEADERBOARDS(
    id = "leaderboards",
    title = "Achievements & leaderboards",
    description = "Share game scores and badges with your Glider profile",
  ),
}

data class StoreApp(
  val id: String,
  val name: String,
  val developer: String,
  val category: AppCategory,
  val tagline: String,
  val description: String,
  val rating: Float,
  val reviewCount: String,
  val downloads: String,
  val sizeLabel: String,
  val version: String,
  val senderEmail: String,
  val accentColor: Color,
  val secondaryColor: Color,
  val icon: ImageVector,
  val requestedScopes: List<AppScope>,
  val highlights: List<String>,
  val isFeatured: Boolean = false,
  @param:DrawableRes val heroBannerRes: Int? = null,
)

data class GliderAccount(
  val id: String,
  val username: String,
  val gliderEmail: String,
  val displayName: String,
  val avatarColorHex: Long,
  val createdAt: Long,
) {
  val initials: String
    get() =
      displayName
        .trim()
        .split(Regex("\\s+"))
        .filter { it.isNotEmpty() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifEmpty { username.take(2).uppercase() }
}

data class ConnectedAppRecord(
  val accountId: String,
  val appId: String,
  val grantedScopes: List<String>,
  val connectedAt: Long,
  val lastLaunchedAt: Long?,
)

data class MailMessage(
  val id: String,
  val accountId: String,
  val senderName: String,
  val senderEmail: String,
  val senderColorHex: Long,
  val subject: String,
  val body: String,
  val category: MailCategory,
  val otpCode: String?,
  val appId: String?,
  val appName: String?,
  val isRead: Boolean,
  val isStarred: Boolean,
  val createdAt: Long,
) {
  val senderInitials: String
    get() =
      senderName
        .trim()
        .split(Regex("\\s+"))
        .filter { it.isNotEmpty() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifEmpty { "G" }
}

data class OtpChallenge(
  val id: String,
  val accountId: String,
  val targetEmail: String,
  val appId: String,
  val appName: String,
  val code: String,
  val expiresAt: Long,
  val isUsed: Boolean,
  val createdAt: Long,
)

sealed interface AuthResult {
  data class Success(val account: GliderAccount) : AuthResult
  data class Error(val message: String) : AuthResult
}

sealed interface OtpRequestResult {
  data class Sent(val challenge: OtpChallenge, val message: MailMessage) : OtpRequestResult
  data class Error(val message: String) : OtpRequestResult
}

sealed interface OtpVerifyResult {
  data class Verified(val appId: String, val account: GliderAccount) : OtpVerifyResult
  data class Error(val message: String) : OtpVerifyResult
}

sealed interface SendMailResult {
  data class Sent(val recipientEmail: String) : SendMailResult
  data class Error(val message: String) : SendMailResult
}

data class DeveloperApp(
  val appId: String,
  val ownerUid: String,
  val name: String,
  val tokenPrefix: String,
  val tokenHash: String,
  val active: Boolean,
  val accentColorHex: Long,
  val otpSentCount: Int,
  val createdAt: Long,
  val lastUsedAt: Long? = null,
)

sealed interface CreateDevAppResult {
  data class Success(val app: DeveloperApp, val rawToken: String) : CreateDevAppResult
  data class Error(val message: String) : CreateDevAppResult
}

sealed interface TokenOtpTestResult {
  data class Sent(val appName: String, val targetEmail: String, val message: MailMessage) : TokenOtpTestResult
  data class Error(val message: String) : TokenOtpTestResult
}

sealed interface UsernameCheck {
  data object Idle : UsernameCheck
  data object Checking : UsernameCheck
  data class Available(val fullEmail: String) : UsernameCheck
  data class Unavailable(val reason: String) : UsernameCheck
}

object UsernameValidator {
  private val validRegex = Regex("^[a-z0-9][a-z0-9._]{1,22}[a-z0-9]$")
  private val reservedNames =
    setOf("admin", "root", "system", "support", "glider", "help", "security", "official", "mod", "verify", "noreply")

  fun normalize(input: String): String {
    return input.trim().lowercase().removeSuffix(GLIDER_DOMAIN).trim()
  }

  fun validate(rawInput: String): String? {
    val clean = normalize(rawInput)
    if (clean.isEmpty()) return "Enter a username to claim your @glider.top ID."
    if (clean.length < 3) return "Username must be at least 3 characters."
    if (clean.length > 24) return "Username must be 24 characters or fewer."
    if (clean.contains("..") || clean.contains("__") || clean.contains("._") || clean.contains("_.")) {
      return "Avoid consecutive dots or underscores."
    }
    if (!validRegex.matches(clean)) {
      return "Use lowercase letters, numbers, dots, or underscores only."
    }
    if (clean in reservedNames) {
      return "'$clean' is reserved. Try another username."
    }
    return null
  }
}
