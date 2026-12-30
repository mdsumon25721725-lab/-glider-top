package com.example.data.repository

import com.example.data.local.ConnectedAppEntity
import com.example.data.local.GliderAccountEntity
import com.example.data.local.GliderDao
import com.example.data.local.MailMessageEntity
import com.example.data.local.OtpChallengeEntity
import com.example.data.local.PasswordHasher
import com.example.data.local.SessionPreferences
import com.example.data.model.AppCatalog
import com.example.data.model.AuthResult
import com.example.data.model.ConnectedAppRecord
import com.example.data.model.CreateDevAppResult
import com.example.data.model.DevTokenCrypto
import com.example.data.model.DeveloperApp
import com.example.data.model.GLIDER_DOMAIN
import com.example.data.model.GliderAccount
import com.example.data.model.MailCategory
import com.example.data.model.MailMessage
import com.example.data.model.OtpRequestResult
import com.example.data.model.OtpVerifyResult
import com.example.data.model.SendMailResult
import com.example.data.model.ThemeMode
import com.example.data.model.TokenOtpTestResult
import com.example.data.model.UsernameValidator
import java.security.SecureRandom
import java.util.UUID
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalCoroutinesApi::class)
class LocalGliderAuthRepository(
  private val dao: GliderDao,
  private val sessionPreferences: SessionPreferences,
) : GliderAuthRepository {

  private val secureRandom = SecureRandom()
  private val otpValidityMs = 10 * 60 * 1000L // 10 minutes

  private val avatarPalette =
    listOf(
      0xFF0B63F6L,
      0xFF00897BL,
      0xFF2563EBL,
      0xFFD97706L,
      0xFF059669L,
      0xFF0284C7L,
      0xFFEA580CL,
      0xFF0F766EL,
    )

  override val currentAccount: Flow<GliderAccount?> =
    sessionPreferences.activeAccountId.flatMapLatest { id ->
      if (id.isNullOrBlank()) flowOf(null) else dao.observeAccountById(id).map { it?.toDomain() }
    }

  override val savedAccounts: Flow<List<GliderAccount>> =
    dao.observeAllAccounts().map { entities -> entities.map { it.toDomain() } }

  override val connectedApps: Flow<List<ConnectedAppRecord>> =
    sessionPreferences.activeAccountId.flatMapLatest { id ->
      if (id.isNullOrBlank()) flowOf(emptyList())
      else dao.observeConnectedApps(id).map { entities -> entities.map { it.toDomain() } }
    }

  override val inboxMessages: Flow<List<MailMessage>> =
    sessionPreferences.activeAccountId.flatMapLatest { id ->
      if (id.isNullOrBlank()) flowOf(emptyList())
      else dao.observeMessages(id).map { entities -> entities.map { it.toDomain() } }
    }

  override val verifiedOtpCount: Flow<Int> =
    sessionPreferences.activeAccountId.flatMapLatest { id ->
      if (id.isNullOrBlank()) flowOf(0) else dao.observeVerifiedOtpCount(id)
    }

  override val developerApps: Flow<List<DeveloperApp>> = sessionPreferences.localDeveloperApps

  override val themeMode: Flow<ThemeMode> = sessionPreferences.themeMode

  override suspend fun isUsernameAvailable(rawUsername: String): Boolean {
    val clean = UsernameValidator.normalize(rawUsername)
    if (UsernameValidator.validate(clean) != null) return false
    return dao.getAccountByUsername(clean) == null
  }

  override suspend fun signUp(rawUsername: String, displayName: String, password: String): AuthResult {
    val cleanUsername = UsernameValidator.normalize(rawUsername)
    UsernameValidator.validate(cleanUsername)?.let { return AuthResult.Error(it) }

    val trimmedName = displayName.trim()
    if (trimmedName.length < 2) {
      return AuthResult.Error("Display name must be at least 2 characters.")
    }
    if (password.isNotEmpty() && password.length < 6) {
      return AuthResult.Error("Password must be at least 6 characters.")
    }

    if (dao.getAccountByUsername(cleanUsername) != null) {
      return AuthResult.Error("$cleanUsername$GLIDER_DOMAIN is already claimed. Try another username.")
    }

    val effectivePassword = password.ifEmpty { UUID.randomUUID().toString() }
    val now = System.currentTimeMillis()
    val salt = PasswordHasher.generateSalt()
    val hash = PasswordHasher.hash(effectivePassword, salt)
    val id = UUID.randomUUID().toString()
    val color = avatarPalette[kotlin.math.abs(cleanUsername.hashCode()) % avatarPalette.size]
    val entity =
      GliderAccountEntity(
        id = id,
        username = cleanUsername,
        gliderEmail = "$cleanUsername$GLIDER_DOMAIN",
        displayName = trimmedName,
        passwordSalt = salt,
        passwordHash = hash,
        avatarColorHex = color,
        createdAt = now,
      )

    dao.insertAccount(entity)
    sessionPreferences.setActiveAccountId(entity.id)

    // Deliver rich welcome + security alert emails so the Gmail-style inbox feels immediately alive
    dao.insertMessage(
      MailMessageEntity(
        id = UUID.randomUUID().toString(),
        accountId = entity.id,
        senderName = "Glider Mail Team",
        senderEmail = "welcome@glider.top",
        senderColorHex = 0xFF0B63F6L,
        subject = "Welcome to Glider Mail — your new ${entity.gliderEmail} inbox",
        body =
          "Hi ${entity.displayName},\n\n" +
            "Your custom @glider.top inbox is ready!\n\n" +
            "Address: ${entity.gliderEmail}\n\n" +
            "Use this address to sign into Glider Game Zone, Glider Tube, Glider Store, and your other connected apps. " +
            "Whenever an app asks for verification, your 6-digit OTP code will arrive right here instantly.\n\n" +
            "Tip: Open the Apps tab and switch on Split Test View to watch the OTP arrive live while signing in!",
        category = MailCategory.PRIMARY.name,
        otpCode = null,
        appId = null,
        appName = null,
        isRead = false,
        isStarred = true,
        createdAt = now,
      )
    )
    dao.insertMessage(
      MailMessageEntity(
        id = UUID.randomUUID().toString(),
        accountId = entity.id,
        senderName = "Glider Security",
        senderEmail = "security@glider.top",
        senderColorHex = 0xFF00897BL,
        subject = "Security Alert: New @glider.top account created",
        body =
          "Hello ${entity.displayName},\n\n" +
            "A new Glider Mail & 2-Step Verification hub was created for ${entity.gliderEmail}.\n\n" +
            "• Verification method: 6-digit one-time passcode (OTP)\n" +
            "• Password storage: Salted SHA-256 on this device\n" +
            "• App access control: You can revoke any linked app anytime from the Security tab.\n\n" +
            "If you did not create this account, remove it in Security settings.",
        category = MailCategory.SECURITY.name,
        otpCode = null,
        appId = null,
        appName = null,
        isRead = false,
        isStarred = false,
        createdAt = now + 100L,
      )
    )

    return AuthResult.Success(entity.toDomain())
  }

  override suspend fun signIn(usernameOrEmail: String, password: String): AuthResult {
    val cleanUsername = UsernameValidator.normalize(usernameOrEmail)
    if (cleanUsername.isBlank()) return AuthResult.Error("Enter your username or @glider.top ID.")
    if (password.isEmpty()) return AuthResult.Error("Enter your password to sign in.")

    val entity =
      dao.getAccountByUsername(cleanUsername)
        ?: return AuthResult.Error("No account found for $cleanUsername$GLIDER_DOMAIN.")

    if (!PasswordHasher.verify(password, entity.passwordSalt, entity.passwordHash)) {
      return AuthResult.Error("Incorrect password for ${entity.gliderEmail}.")
    }

    sessionPreferences.setActiveAccountId(entity.id)
    return AuthResult.Success(entity.toDomain())
  }

  override suspend fun switchAccount(accountId: String) {
    val exists = dao.getAccountById(accountId) ?: return
    sessionPreferences.setActiveAccountId(exists.id)
  }

  override suspend fun signOut() {
    sessionPreferences.setActiveAccountId(null)
  }

  override suspend fun updateDisplayName(newDisplayName: String): AuthResult {
    val trimmed = newDisplayName.trim()
    if (trimmed.length < 2) return AuthResult.Error("Display name must be at least 2 characters.")
    val activeId =
      sessionPreferences.activeAccountId.first()
        ?: return AuthResult.Error("You must be signed in to update your profile.")
    dao.updateDisplayName(activeId, trimmed)
    val updated = dao.getAccountById(activeId) ?: return AuthResult.Error("Account not found.")
    return AuthResult.Success(updated.toDomain())
  }

  override suspend fun deleteCurrentAccount() {
    val activeId = sessionPreferences.activeAccountId.first() ?: return
    dao.deleteAccountById(activeId)
    sessionPreferences.setActiveAccountId(null)
  }

  override suspend fun requestOtpForApp(appId: String, targetUsernameOrEmail: String): OtpRequestResult {
    val app = AppCatalog.findById(appId) ?: return OtpRequestResult.Error("App not found.")
    val cleanUsername = UsernameValidator.normalize(targetUsernameOrEmail)
    if (cleanUsername.isBlank()) {
      return OtpRequestResult.Error("Enter your @glider.top username first.")
    }
    val targetAccount =
      dao.getAccountByUsername(cleanUsername)
        ?: return OtpRequestResult.Error("No inbox found for $cleanUsername$GLIDER_DOMAIN. Create an account first!")

    // Make sure user is viewing the matching inbox if desired? Keep targetAccount exact!
    val now = System.currentTimeMillis()
    dao.invalidateActiveOtps(targetAccount.id, app.id)

    val code = (100000 + secureRandom.nextInt(900000)).toString()
    val challengeEntity =
      OtpChallengeEntity(
        id = UUID.randomUUID().toString(),
        accountId = targetAccount.id,
        targetEmail = targetAccount.gliderEmail,
        appId = app.id,
        appName = app.name,
        code = code,
        expiresAt = now + otpValidityMs,
        isUsed = false,
        createdAt = now,
      )
    dao.insertOtpChallenge(challengeEntity)

    val messageEntity =
      MailMessageEntity(
        id = UUID.randomUUID().toString(),
        accountId = targetAccount.id,
        senderName = app.name,
        senderEmail = app.senderEmail,
        senderColorHex = colorToHexLong(app.accentColor),
        subject = "Your verification code for ${app.name} is $code",
        body =
          "Hi ${targetAccount.displayName},\n\n" +
            "We received a sign-in request for ${app.name} using your account ${targetAccount.gliderEmail}.\n\n" +
            "Enter the 6-digit verification code below to finish connecting:\n\n" +
            "Verification Code: $code\n\n" +
            "This code expires in 10 minutes and can only be used once. If you did not try to sign in, you can safely ignore this email.",
        category = MailCategory.OTP.name,
        otpCode = code,
        appId = app.id,
        appName = app.name,
        isRead = false,
        isStarred = false,
        createdAt = now,
      )
    dao.insertMessage(messageEntity)

    return OtpRequestResult.Sent(challengeEntity.toDomain(), messageEntity.toDomain())
  }

  override suspend fun verifyOtpAndConnect(
    appId: String,
    targetUsernameOrEmail: String,
    enteredCode: String,
  ): OtpVerifyResult {
    val app = AppCatalog.findById(appId) ?: return OtpVerifyResult.Error("App not found.")
    val cleanCode = enteredCode.filter { it.isDigit() }
    if (cleanCode.length != 6) {
      return OtpVerifyResult.Error("Please enter the full 6-digit verification code.")
    }

    val cleanUsername = UsernameValidator.normalize(targetUsernameOrEmail)
    val account =
      dao.getAccountByUsername(cleanUsername)
        ?: return OtpVerifyResult.Error("Account $cleanUsername$GLIDER_DOMAIN not found.")

    val latest =
      dao.getLatestActiveOtp(account.id, app.id)
        ?: return OtpVerifyResult.Error("No active code found. Tap Resend Code to get a new one.")

    if (System.currentTimeMillis() > latest.expiresAt) {
      dao.markOtpUsed(latest.id)
      return OtpVerifyResult.Error("This code has expired. Tap Resend Code to receive a fresh code.")
    }

    if (latest.code != cleanCode) {
      return OtpVerifyResult.Error("Incorrect 6-digit code. Check your Glider Mail Inbox and try again.")
    }

    // Success: mark OTP used, link app, switch active session to that account if needed, send security alert!
    val now = System.currentTimeMillis()
    dao.markOtpUsed(latest.id)
    dao.upsertConnectedApp(
      ConnectedAppEntity(
        accountId = account.id,
        appId = app.id,
        grantedScopesCsv = app.requestedScopes.joinToString(",") { it.id },
        connectedAt = now,
        lastLaunchedAt = now,
      )
    )

    dao.insertMessage(
      MailMessageEntity(
        id = UUID.randomUUID().toString(),
        accountId = account.id,
        senderName = "Glider Security",
        senderEmail = "security@glider.top",
        senderColorHex = 0xFF00897BL,
        subject = "New sign-in to ${app.name} verified",
        body =
          "Hi ${account.displayName},\n\n" +
            "${app.name} is now connected to ${account.gliderEmail} after successful 6-digit OTP verification.\n\n" +
            "Permissions granted:\n" +
            app.requestedScopes.joinToString("\n") { "• ${it.title}" } +
            "\n\nYou can disconnect ${app.name} anytime from the Security tab.",
        category = MailCategory.SECURITY.name,
        otpCode = null,
        appId = app.id,
        appName = app.name,
        isRead = false,
        isStarred = false,
        createdAt = now,
      )
    )

    sessionPreferences.setActiveAccountId(account.id)
    return OtpVerifyResult.Verified(app.id, account.toDomain())
  }

  override suspend fun disconnectApp(appId: String) {
    val activeId = sessionPreferences.activeAccountId.first() ?: return
    val account = dao.getAccountById(activeId) ?: return
    val app = AppCatalog.findById(appId)
    dao.disconnectApp(activeId, appId)

    if (app != null) {
      dao.insertMessage(
        MailMessageEntity(
          id = UUID.randomUUID().toString(),
          accountId = activeId,
          senderName = "Glider Security",
          senderEmail = "security@glider.top",
          senderColorHex = 0xFFDC2626L,
          subject = "Access revoked for ${app.name}",
          body =
            "Hi ${account.displayName},\n\n" +
              "You removed ${app.name}'s access to ${account.gliderEmail}.\n\n" +
              "Next time you open ${app.name}, you will be asked to verify with a new 6-digit OTP code.",
          category = MailCategory.SECURITY.name,
          otpCode = null,
          appId = app.id,
          appName = app.name,
          isRead = false,
          isStarred = false,
          createdAt = System.currentTimeMillis(),
        )
      )
    }
  }

  override suspend fun recordAppLaunch(appId: String) {
    val activeId = sessionPreferences.activeAccountId.first() ?: return
    dao.updateLastLaunched(activeId, appId, System.currentTimeMillis())
  }

  override suspend fun markMessageRead(messageId: String, isRead: Boolean) {
    dao.setMessageRead(messageId, isRead)
  }

  override suspend fun markAllMessagesRead() {
    val activeId = sessionPreferences.activeAccountId.first() ?: return
    dao.markAllRead(activeId)
  }

  override suspend fun toggleMessageStar(messageId: String) {
    dao.toggleMessageStar(messageId)
  }

  override suspend fun deleteMessage(messageId: String) {
    dao.deleteMessageById(messageId)
  }

  override suspend fun sendLocalEmail(
    recipientOrEmail: String,
    subject: String,
    body: String,
  ): SendMailResult {
    val activeId =
      sessionPreferences.activeAccountId.first()
        ?: return SendMailResult.Error("Sign in first to send emails.")
    val sender = dao.getAccountById(activeId) ?: return SendMailResult.Error("Account not found.")
    val cleanRecipient = UsernameValidator.normalize(recipientOrEmail)
    if (cleanRecipient.isBlank()) return SendMailResult.Error("Enter a recipient @glider.top address.")
    if (subject.trim().isEmpty()) return SendMailResult.Error("Enter a subject line.")
    if (body.trim().isEmpty()) return SendMailResult.Error("Write a short message body.")

    val recipientAccount =
      dao.getAccountByUsername(cleanRecipient)
        ?: return SendMailResult.Error("No local mailbox found for $cleanRecipient$GLIDER_DOMAIN.")

    dao.insertMessage(
      MailMessageEntity(
        id = UUID.randomUUID().toString(),
        accountId = recipientAccount.id,
        senderName = sender.displayName,
        senderEmail = sender.gliderEmail,
        senderColorHex = sender.avatarColorHex,
        subject = subject.trim(),
        body = body.trim(),
        category = MailCategory.PRIMARY.name,
        otpCode = null,
        appId = null,
        appName = null,
        isRead = false,
        isStarred = false,
        createdAt = System.currentTimeMillis(),
      )
    )
    return SendMailResult.Sent(recipientAccount.gliderEmail)
  }

  override suspend fun setThemeMode(mode: ThemeMode) {
    sessionPreferences.setThemeMode(mode)
  }

  override suspend fun createDeveloperApp(name: String): CreateDevAppResult {
    val cleanName = name.trim()
    if (cleanName.length < 2 || cleanName.length > 50) {
      return CreateDevAppResult.Error("App name must be between 2 and 50 characters.")
    }
    val appId = DevTokenCrypto.generateAppId()
    val rawToken = DevTokenCrypto.generateRawToken()
    val app =
      DeveloperApp(
        appId = appId,
        ownerUid = "local",
        name = cleanName,
        tokenPrefix = DevTokenCrypto.prefixOf(rawToken),
        tokenHash = DevTokenCrypto.hashToken(rawToken),
        active = true,
        accentColorHex = avatarPalette[kotlin.math.abs(cleanName.hashCode()) % avatarPalette.size],
        otpSentCount = 0,
        createdAt = System.currentTimeMillis(),
      )
    val updated = listOf(app) + sessionPreferences.localDeveloperApps.first()
    sessionPreferences.saveLocalDeveloperApps(updated)
    return CreateDevAppResult.Success(app, rawToken)
  }

  override suspend fun rotateDeveloperAppToken(appId: String): CreateDevAppResult {
    val current = sessionPreferences.localDeveloperApps.first()
    val existing = current.firstOrNull { it.appId == appId }
      ?: return CreateDevAppResult.Error("Developer app not found.")
    val rawToken = DevTokenCrypto.generateRawToken()
    val rotated =
      existing.copy(
        tokenPrefix = DevTokenCrypto.prefixOf(rawToken),
        tokenHash = DevTokenCrypto.hashToken(rawToken),
        active = true,
      )
    sessionPreferences.saveLocalDeveloperApps(current.map { if (it.appId == appId) rotated else it })
    return CreateDevAppResult.Success(rotated, rawToken)
  }

  override suspend fun setDeveloperAppActive(appId: String, active: Boolean) {
    val current = sessionPreferences.localDeveloperApps.first()
    sessionPreferences.saveLocalDeveloperApps(
      current.map { if (it.appId == appId) it.copy(active = active) else it }
    )
  }

  override suspend fun deleteDeveloperApp(appId: String) {
    val current = sessionPreferences.localDeveloperApps.first()
    sessionPreferences.saveLocalDeveloperApps(current.filterNot { it.appId == appId })
  }

  override suspend fun sendOtpWithToken(
    appId: String,
    rawToken: String,
    targetUsernameOrEmail: String,
  ): TokenOtpTestResult {
    val cleanToken = rawToken.trim()
    if (cleanToken.isBlank()) return TokenOtpTestResult.Error("Paste your API token first.")
    val current = sessionPreferences.localDeveloperApps.first()
    val devApp = current.firstOrNull { it.appId == appId }
      ?: return TokenOtpTestResult.Error("Developer app not found.")
    if (!devApp.active) {
      return TokenOtpTestResult.Error("This app token is paused. Resume it first.")
    }
    if (DevTokenCrypto.hashToken(cleanToken) != devApp.tokenHash) {
      return TokenOtpTestResult.Error("Invalid API token for ${devApp.name}.")
    }
    val cleanUsername = UsernameValidator.normalize(targetUsernameOrEmail)
    val recipient = dao.getAccountByUsername(cleanUsername)
      ?: return TokenOtpTestResult.Error("No local mailbox found for $cleanUsername$GLIDER_DOMAIN.")

    val now = System.currentTimeMillis()
    val code = (100000 + secureRandom.nextInt(900000)).toString()
    val mailId = UUID.randomUUID().toString()
    val subject = "Your verification code for ${devApp.name} is $code"
    val body =
      "Hi ${recipient.displayName},\n\n" +
        "${devApp.name} (API Token verified) requested a sign-in for ${recipient.gliderEmail}.\n\n" +
        "6-Digit Verification Code: $code\n\n" +
        "This code expires in 10 minutes and works only once."
    val senderEmail = "verify@${devApp.appId.lowercase()}.glider.top"

    dao.insertMessage(
      MailMessageEntity(
        id = mailId,
        accountId = recipient.id,
        senderName = devApp.name,
        senderEmail = senderEmail,
        senderColorHex = devApp.accentColorHex,
        subject = subject,
        body = body,
        category = MailCategory.OTP.name,
        otpCode = code,
        appId = devApp.appId,
        appName = devApp.name,
        isRead = false,
        isStarred = false,
        createdAt = now,
      )
    )
    sessionPreferences.saveLocalDeveloperApps(
      current.map {
        if (it.appId == appId) it.copy(otpSentCount = it.otpSentCount + 1, lastUsedAt = now) else it
      }
    )
    return TokenOtpTestResult.Sent(
      appName = devApp.name,
      targetEmail = recipient.gliderEmail,
      message =
        MailMessage(
          id = mailId,
          accountId = recipient.id,
          senderName = devApp.name,
          senderEmail = senderEmail,
          senderColorHex = devApp.accentColorHex,
          subject = subject,
          body = body,
          category = MailCategory.OTP,
          otpCode = code,
          appId = devApp.appId,
          appName = devApp.name,
          isRead = false,
          isStarred = false,
          createdAt = now,
        ),
    )
  }

  private fun colorToHexLong(color: androidx.compose.ui.graphics.Color): Long {
    val a = (color.alpha * 255).toInt() and 0xFF
    val r = (color.red * 255).toInt() and 0xFF
    val g = (color.green * 255).toInt() and 0xFF
    val b = (color.blue * 255).toInt() and 0xFF
    return ((a.toLong() shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong())
  }
}
