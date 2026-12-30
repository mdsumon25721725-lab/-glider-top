package com.example.data.repository

import com.example.data.model.AuthResult
import com.example.data.model.ConnectedAppRecord
import com.example.data.model.CreateDevAppResult
import com.example.data.model.DeveloperApp
import com.example.data.model.GliderAccount
import com.example.data.model.MailMessage
import com.example.data.model.OtpRequestResult
import com.example.data.model.OtpVerifyResult
import com.example.data.model.SendMailResult
import com.example.data.model.ThemeMode
import com.example.data.model.TokenOtpTestResult
import kotlinx.coroutines.flow.Flow

/**
 * Abstraction layer for Glider Mail (@glider.top), 6-Digit OTP Engine, and Connected Apps.
 *
 * FIREBASE MIGRATION GUIDE:
 * To move to production Firebase later:
 * 1. Create `FirebaseGliderAuthRepository : GliderAuthRepository`.
 * 2. Store emails under `users/{uid}/inbox/{messageId}` in Firestore (real-time snapshots).
 * 3. Generate & validate 6-digit OTP codes inside a Cloud Function or Firestore transaction under
 *    `users/{uid}/otpChallenges/{challengeId}`.
 * 4. Swap `LocalGliderAuthRepository` inside `AppContainer.kt`.
 */
interface GliderAuthRepository {
  val currentAccount: Flow<GliderAccount?>
  val savedAccounts: Flow<List<GliderAccount>>
  val connectedApps: Flow<List<ConnectedAppRecord>>
  val inboxMessages: Flow<List<MailMessage>>
  val verifiedOtpCount: Flow<Int>
  val developerApps: Flow<List<DeveloperApp>>
  val themeMode: Flow<ThemeMode>

  suspend fun isUsernameAvailable(rawUsername: String): Boolean

  suspend fun signUp(rawUsername: String, displayName: String, password: String): AuthResult

  suspend fun signIn(usernameOrEmail: String, password: String): AuthResult

  suspend fun switchAccount(accountId: String)

  suspend fun signOut()

  suspend fun updateDisplayName(newDisplayName: String): AuthResult

  suspend fun deleteCurrentAccount()

  // 6-Digit OTP Login & App Connection Engine
  suspend fun requestOtpForApp(appId: String, targetUsernameOrEmail: String): OtpRequestResult

  suspend fun verifyOtpAndConnect(appId: String, targetUsernameOrEmail: String, enteredCode: String): OtpVerifyResult

  suspend fun disconnectApp(appId: String)

  suspend fun recordAppLaunch(appId: String)

  // Mail Inbox Operations
  suspend fun markMessageRead(messageId: String, isRead: Boolean = true)

  suspend fun markAllMessagesRead()

  suspend fun toggleMessageStar(messageId: String)

  suspend fun deleteMessage(messageId: String)

  suspend fun sendLocalEmail(recipientOrEmail: String, subject: String, body: String): SendMailResult

  suspend fun setThemeMode(mode: ThemeMode)

  // Developer Apps & API Token Hub
  suspend fun createDeveloperApp(name: String): CreateDevAppResult

  suspend fun rotateDeveloperAppToken(appId: String): CreateDevAppResult

  suspend fun setDeveloperAppActive(appId: String, active: Boolean)

  suspend fun deleteDeveloperApp(appId: String)

  suspend fun sendOtpWithToken(appId: String, rawToken: String, targetUsernameOrEmail: String): TokenOtpTestResult
}
