package com.example.data.repository

import android.content.Context
import android.util.Base64
import com.example.R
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
import com.example.data.model.OtpChallenge
import com.example.data.model.OtpRequestResult
import com.example.data.model.OtpVerifyResult
import com.example.data.model.SendMailResult
import com.example.data.model.ThemeMode
import com.example.data.model.TokenOtpTestResult
import com.example.data.model.UsernameValidator
import com.example.data.remote.FsConnectedApp
import com.example.data.remote.FsDeveloperApp
import com.example.data.remote.FsGliderHandle
import com.example.data.remote.FsMailMessage
import com.example.data.remote.FsOtpChallenge
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Production real-time Cloud Firestore implementation of [GliderAuthRepository].
 *
 * - Globally unique `@glider.top` handles via atomic transactions on `/handles/{username}`.
 *   Two different users or devices can NEVER claim the same `@glider.top` email.
 * - Real-time cross-device inbox delivery via Firestore `snapshots()` on `/mail`.
 * - Hashed 6-digit OTP challenges inside `/otpChallenges/{challengeId}` so plaintext OTPs
 *   only ever appear inside the mailbox owner's private `/mail` inbox.
 */
class FirestoreGliderRepository(
  private val db: FirebaseFirestore,
  private val sessionPreferences: SessionPreferences,
  private val currentUserId: String,
) : GliderAuthRepository {

  constructor(context: Context, sessionPreferences: SessionPreferences, currentUserId: String) : this(
    db =
      FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
      ),
    sessionPreferences = sessionPreferences,
    currentUserId = currentUserId,
  )

  private val auth = Firebase.auth
  private val secureRandom = SecureRandom()
  private val otpValidityMs = 10 * 60 * 1000L

  // Tracks the latest challenge ID requested during this session per appId
  private val sessionChallengeIds = ConcurrentHashMap<String, String>()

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

  private fun requireUserId(): String {
    val uid = auth.currentUser?.uid
    if (uid.isNullOrBlank()) {
      throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }
    return uid
  }

  private fun hashOtp(challengeId: String, code: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val bytes = digest.digest("$challengeId:$code".toByteArray(Charsets.UTF_8))
    return Base64.encodeToString(bytes, Base64.NO_WRAP)
  }

  private fun colorToHexLong(color: androidx.compose.ui.graphics.Color): Long {
    val a = (color.alpha * 255).toInt() and 0xFF
    val r = (color.red * 255).toInt() and 0xFF
    val g = (color.green * 255).toInt() and 0xFF
    val b = (color.blue * 255).toInt() and 0xFF
    return ((a.toLong() shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong())
  }

  override val savedAccounts: Flow<List<GliderAccount>> = flow {
    if (currentUserId.isBlank()) {
      emit(emptyList())
      return@flow
    }
    val path = "handles"
    emitAll(
      db.collection(path)
        .whereEqualTo("ownerUid", currentUserId)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(FsGliderHandle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .map { it.toDomain() }
            .sortedByDescending { it.createdAt }
        }
        .catch { error ->
          val fsErr =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (fsErr == null && error is CancellationException) throw error
          val toLog = fsErr ?: (error as? Exception)
          if (toLog != null && auth.currentUser?.uid == currentUserId) {
            handleFirestoreError(toLog, OperationType.LIST, path)
          }
          emit(emptyList())
        }
    )
  }

  override val currentAccount: Flow<GliderAccount?> =
    savedAccounts.map { list -> list.firstOrNull() }

  override val connectedApps: Flow<List<ConnectedAppRecord>> = flow {
    if (currentUserId.isBlank()) {
      emit(emptyList())
      return@flow
    }
    val path = "connectedApps"
    emitAll(
      db.collection(path)
        .whereEqualTo("userId", currentUserId)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(FsConnectedApp::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .map { it.toDomain() }
            .sortedByDescending { it.connectedAt }
        }
        .catch { error ->
          val fsErr =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (fsErr == null && error is CancellationException) throw error
          val toLog = fsErr ?: (error as? Exception)
          if (toLog != null && auth.currentUser?.uid == currentUserId) {
            handleFirestoreError(toLog, OperationType.LIST, path)
          }
          emit(emptyList())
        }
    )
  }

  override val inboxMessages: Flow<List<MailMessage>> = flow {
    if (currentUserId.isBlank()) {
      emit(emptyList())
      return@flow
    }
    val path = "mail"
    emitAll(
      db.collection(path)
        .whereEqualTo("recipientUid", currentUserId)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(FsMailMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .map { it.toDomain() }
            .sortedByDescending { it.createdAt }
        }
        .catch { error ->
          val fsErr =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (fsErr == null && error is CancellationException) throw error
          val toLog = fsErr ?: (error as? Exception)
          if (toLog != null && auth.currentUser?.uid == currentUserId) {
            handleFirestoreError(toLog, OperationType.LIST, path)
          }
          emit(emptyList())
        }
    )
  }

  override val verifiedOtpCount: Flow<Int> = flow {
    if (currentUserId.isBlank()) {
      emit(0)
      return@flow
    }
    val path = "otpChallenges"
    emitAll(
      db.collection(path)
        .whereEqualTo("ownerUid", currentUserId)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(FsOtpChallenge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .count { it.used }
        }
        .catch { error ->
          val fsErr =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (fsErr == null && error is CancellationException) throw error
          val toLog = fsErr ?: (error as? Exception)
          if (toLog != null && auth.currentUser?.uid == currentUserId) {
            handleFirestoreError(toLog, OperationType.LIST, path)
          }
          emit(0)
        }
    )
  }

  override val developerApps: Flow<List<DeveloperApp>> = flow {
    if (currentUserId.isBlank()) {
      emit(emptyList())
      return@flow
    }
    val path = "devApps"
    emitAll(
      db.collection(path)
        .whereEqualTo("ownerUid", currentUserId)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(FsDeveloperApp::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .map { it.toDomain() }
            .sortedByDescending { it.createdAt }
        }
        .catch { error ->
          val fsErr =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (fsErr == null && error is CancellationException) throw error
          val toLog = fsErr ?: (error as? Exception)
          if (toLog != null && auth.currentUser?.uid == currentUserId) {
            handleFirestoreError(toLog, OperationType.LIST, path)
          }
          emit(emptyList())
        }
    )
  }

  override val themeMode: Flow<ThemeMode> = sessionPreferences.themeMode

  override suspend fun isUsernameAvailable(rawUsername: String): Boolean {
    val clean = UsernameValidator.normalize(rawUsername)
    if (UsernameValidator.validate(clean) != null) return false
    val path = "handles/$clean"
    return try {
      requireUserId()
      val snap = db.collection("handles").document(clean).get().await()
      !snap.exists()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, path)
      false
    }
  }

  override suspend fun signUp(rawUsername: String, displayName: String, password: String): AuthResult {
    val cleanUsername = UsernameValidator.normalize(rawUsername)
    UsernameValidator.validate(cleanUsername)?.let { return AuthResult.Error(it) }

    val trimmedName = displayName.trim().ifEmpty {
      auth.currentUser?.displayName?.trim().orEmpty()
    }
    if (trimmedName.length < 2) {
      return AuthResult.Error("Display name must be at least 2 characters.")
    }

    val handlePath = "handles/$cleanUsername"
    return try {
      val uid = requireUserId()
      val handleRef = db.collection("handles").document(cleanUsername)
      val color = avatarPalette[kotlin.math.abs(cleanUsername.hashCode()) % avatarPalette.size]
      val fullEmail = "$cleanUsername$GLIDER_DOMAIN"

      // Atomic transaction guarantees NO TWO USERS can ever claim the same username@glider.top!
      db.runTransaction { tx ->
          val existing = tx.get(handleRef)
          if (existing.exists()) {
            throw IllegalStateException("TAKEN:$fullEmail")
          }
          val payload =
            mapOf(
              "ownerUid" to uid,
              "username" to cleanUsername,
              "gliderEmail" to fullEmail,
              "displayName" to trimmedName.take(60),
              "avatarColorHex" to color,
              "createdAt" to FieldValue.serverTimestamp(),
            )
          tx.set(handleRef, payload)
        }
        .await()

      // Deliver welcome + security alert mail into the newly claimed real-time inbox
      deliverSystemMail(
        recipientUid = uid,
        recipientEmail = fullEmail,
        senderName = "Glider Mail Team",
        senderEmail = "welcome@glider.top",
        senderColorHex = 0xFF0B63F6L,
        subject = "Welcome to Glider Mail — $fullEmail is exclusively yours!",
        body =
          "Hi $trimmedName,\n\n" +
            "Your custom address $fullEmail is now permanently reserved to your account across all devices.\n\n" +
            "• Globally unique: No one else can register $fullEmail.\n" +
            "• Real-time OTP inbox: Whenever you log into Glider Game Zone, Glider Tube, Glider Store, or another app with $fullEmail, your 6-digit verification code arrives here instantaneously.\n\n" +
            "Tip: Try the Apps tab → Split Test View to watch OTP delivery live!",
        category = MailCategory.PRIMARY,
      )
      deliverSystemMail(
        recipientUid = uid,
        recipientEmail = fullEmail,
        senderName = "Glider Security",
        senderEmail = "security@glider.top",
        senderColorHex = 0xFF00897BL,
        subject = "Security Alert: Real-time @glider.top handle claimed",
        body =
          "Hello $trimmedName,\n\n" +
            "$fullEmail has been verified and locked to your cloud account.\n" +
            "Only your signed-in account can read emails or revoke connected apps.",
        category = MailCategory.SECURITY,
      )

      AuthResult.Success(
        GliderAccount(
          id = uid,
          username = cleanUsername,
          gliderEmail = fullEmail,
          displayName = trimmedName,
          avatarColorHex = color,
          createdAt = System.currentTimeMillis(),
        )
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (e.message?.startsWith("TAKEN:") == true) {
        val takenEmail = e.message!!.removePrefix("TAKEN:")
        return AuthResult.Error("$takenEmail is already taken by another user. Choose a different username.")
      }
      handleFirestoreError(e, OperationType.CREATE, handlePath)
      val friendly =
        if (e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
          "$cleanUsername$GLIDER_DOMAIN is already claimed by another user."
        } else {
          e.localizedMessage ?: "Failed to reserve $cleanUsername$GLIDER_DOMAIN."
        }
      AuthResult.Error(friendly)
    }
  }

  override suspend fun signIn(usernameOrEmail: String, password: String): AuthResult {
    return AuthResult.Error("Your @glider.top inbox is synced automatically with your Google Sign-In account.")
  }

  override suspend fun switchAccount(accountId: String) {
    // Cloud handles are owned strictly by the authenticated Google user.
  }

  override suspend fun signOut() {
    // Managed by GoogleAuthHelper.signOutFirebase in UI layer.
  }

  override suspend fun updateDisplayName(newDisplayName: String): AuthResult {
    val trimmed = newDisplayName.trim()
    if (trimmed.length < 2 || trimmed.length > 60) {
      return AuthResult.Error("Display name must be between 2 and 60 characters.")
    }
    return try {
      val uid = requireUserId()
      val mine =
        db.collection("handles")
          .whereEqualTo("ownerUid", uid)
          .get()
          .await()
          .toObjects(FsGliderHandle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .firstOrNull()
          ?: return AuthResult.Error("Claim a @glider.top handle first.")

      db.collection("handles")
        .document(mine.username)
        .update(mapOf("displayName" to trimmed))
        .await()

      AuthResult.Success(mine.copy(displayName = trimmed).toDomain())
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "handles")
      AuthResult.Error(e.localizedMessage ?: "Failed to update display name.")
    }
  }

  override suspend fun deleteCurrentAccount() {
    try {
      val uid = requireUserId()
      val handles =
        db.collection("handles")
          .whereEqualTo("ownerUid", uid)
          .get()
          .await()
      for (doc in handles.documents) {
        doc.reference.delete().await()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "handles")
    }
  }

  override suspend fun requestOtpForApp(appId: String, targetUsernameOrEmail: String): OtpRequestResult {
    val app = AppCatalog.findById(appId) ?: return OtpRequestResult.Error("App not found.")
    val cleanUsername = UsernameValidator.normalize(targetUsernameOrEmail)
    if (cleanUsername.isBlank()) {
      return OtpRequestResult.Error("Enter the target @glider.top username.")
    }
    val handlePath = "handles/$cleanUsername"
    return try {
      val requesterUid = requireUserId()
      val handleSnap = db.collection("handles").document(cleanUsername).get().await()
      if (!handleSnap.exists()) {
        return OtpRequestResult.Error("No @glider.top mailbox exists for $cleanUsername$GLIDER_DOMAIN.")
      }
      val handle =
        handleSnap.toObject(FsGliderHandle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          ?: return OtpRequestResult.Error("Invalid mailbox record.")

      val now = System.currentTimeMillis()
      val challengeId = "otp_${UUID.randomUUID().toString().replace("-", "").take(20)}"
      val code = (100000 + secureRandom.nextInt(900000)).toString()
      val codeHash = hashOtp(challengeId, code)
      val expiresAt = now + otpValidityMs

      val challengePayload =
        mapOf(
          "ownerUid" to handle.ownerUid,
          "requesterUid" to requesterUid,
          "targetEmail" to handle.gliderEmail,
          "appId" to app.id,
          "appName" to app.name,
          "codeHash" to codeHash,
          "expiresAtMillis" to expiresAt,
          "used" to false,
          "createdAt" to FieldValue.serverTimestamp(),
        )
      db.collection("otpChallenges").document(challengeId).set(challengePayload).await()
      sessionChallengeIds[app.id] = challengeId

      val mailId = "msg_${UUID.randomUUID().toString().replace("-", "").take(20)}"
      val subject = "Your verification code for ${app.name} is $code"
      val body =
        "Hi ${handle.displayName},\n\n" +
          "Someone requested a sign-in to ${app.name} using ${handle.gliderEmail}.\n\n" +
          "6-Digit Verification Code: $code\n\n" +
          "This code expires in 10 minutes and works only once. If this wasn't you, ignore this message."

      val mailPayload =
        mapOf(
          "recipientUid" to handle.ownerUid,
          "senderUid" to requesterUid,
          "recipientEmail" to handle.gliderEmail,
          "senderName" to app.name,
          "senderEmail" to app.senderEmail,
          "senderColorHex" to colorToHexLong(app.accentColor),
          "subject" to subject,
          "body" to body,
          "category" to MailCategory.OTP.name,
          "otpCode" to code,
          "appId" to app.id,
          "appName" to app.name,
          "read" to false,
          "starred" to false,
          "createdAt" to FieldValue.serverTimestamp(),
        )
      db.collection("mail").document(mailId).set(mailPayload).await()

      val challengeDomain =
        OtpChallenge(
          id = challengeId,
          accountId = handle.ownerUid,
          targetEmail = handle.gliderEmail,
          appId = app.id,
          appName = app.name,
          code = code,
          expiresAt = expiresAt,
          isUsed = false,
          createdAt = now,
        )
      val mailDomain =
        MailMessage(
          id = mailId,
          accountId = handle.ownerUid,
          senderName = app.name,
          senderEmail = app.senderEmail,
          senderColorHex = colorToHexLong(app.accentColor),
          subject = subject,
          body = body,
          category = MailCategory.OTP,
          otpCode = if (handle.ownerUid == requesterUid) code else null,
          appId = app.id,
          appName = app.name,
          isRead = false,
          isStarred = false,
          createdAt = now,
        )
      OtpRequestResult.Sent(challengeDomain, mailDomain)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, handlePath)
      OtpRequestResult.Error(e.localizedMessage ?: "Failed to deliver real-time OTP.")
    }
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
    return try {
      val callerUid = requireUserId()
      val handleSnap = db.collection("handles").document(cleanUsername).get().await()
      val handle =
        handleSnap.toObject(FsGliderHandle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          ?: return OtpVerifyResult.Error("Account $cleanUsername$GLIDER_DOMAIN not found.")

      val trackedId = sessionChallengeIds[app.id]
      val challengeSnap =
        if (!trackedId.isNullOrBlank()) {
          db.collection("otpChallenges").document(trackedId).get().await()
        } else {
          db.collection("otpChallenges")
            .whereEqualTo("ownerUid", handle.ownerUid)
            .get()
            .await()
            .documents
            .filter {
              it.getString("appId") == app.id && (it.getBoolean("used") == false)
            }
            .maxByOrNull { it.getTimestamp("createdAt")?.toDate()?.time ?: 0L }
        }

      if (challengeSnap == null || !challengeSnap.exists()) {
        return OtpVerifyResult.Error("No active verification code found. Tap Send / Resend Code.")
      }

      val challenge =
        challengeSnap.toObject(FsOtpChallenge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          ?: return OtpVerifyResult.Error("Invalid OTP challenge.")

      if (challenge.used) {
        return OtpVerifyResult.Error("This code was already used. Request a fresh code.")
      }
      if (System.currentTimeMillis() > challenge.expiresAtMillis) {
        return OtpVerifyResult.Error("This code has expired. Tap Resend Code.")
      }

      val candidateHash = hashOtp(challengeSnap.id, cleanCode)
      if (candidateHash != challenge.codeHash) {
        return OtpVerifyResult.Error("Incorrect 6-digit code. Check Glider Mail Inbox and try again.")
      }

      // Mark challenge consumed (terminal one-way lock enforced by firestore.rules!)
      db.collection("otpChallenges")
        .document(challengeSnap.id)
        .update(mapOf("used" to true))
        .await()
      sessionChallengeIds.remove(app.id)

      // Link app to caller's connectedApps collection
      val connDocId = "${callerUid}_${app.id}"
      db.collection("connectedApps")
        .document(connDocId)
        .set(
          mapOf(
            "userId" to callerUid,
            "appId" to app.id,
            "grantedScopesCsv" to app.requestedScopes.joinToString(",") { it.id },
            "connectedAt" to FieldValue.serverTimestamp(),
            "lastLaunchedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()

      // Send real-time security alert email to mailbox owner
      deliverSystemMail(
        recipientUid = handle.ownerUid,
        recipientEmail = handle.gliderEmail,
        senderName = "Glider Security",
        senderEmail = "security@glider.top",
        senderColorHex = 0xFF00897BL,
        subject = "New sign-in to ${app.name} verified",
        body =
          "Hi ${handle.displayName},\n\n" +
            "${app.name} successfully verified a 6-digit OTP for ${handle.gliderEmail}.\n\n" +
            "You can revoke app access anytime from the Security tab.",
        category = MailCategory.SECURITY,
        appId = app.id,
        appName = app.name,
      )

      OtpVerifyResult.Verified(app.id, handle.toDomain())
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "otpChallenges")
      OtpVerifyResult.Error(e.localizedMessage ?: "Verification failed.")
    }
  }

  override suspend fun disconnectApp(appId: String) {
    try {
      val uid = requireUserId()
      val connDocId = "${uid}_${appId}"
      db.collection("connectedApps").document(connDocId).delete().await()

      val app = AppCatalog.findById(appId)
      val mine =
        db.collection("handles")
          .whereEqualTo("ownerUid", uid)
          .get()
          .await()
          .toObjects(FsGliderHandle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .firstOrNull()

      if (app != null && mine != null) {
        deliverSystemMail(
          recipientUid = uid,
          recipientEmail = mine.gliderEmail,
          senderName = "Glider Security",
          senderEmail = "security@glider.top",
          senderColorHex = 0xFFDC2626L,
          subject = "Access revoked for ${app.name}",
          body =
            "Hi ${mine.displayName},\n\n" +
              "You disconnected ${app.name} from ${mine.gliderEmail}. " +
              "Future sign-ins will require a new 6-digit OTP code.",
          category = MailCategory.SECURITY,
          appId = app.id,
          appName = app.name,
        )
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "connectedApps/$appId")
    }
  }

  override suspend fun recordAppLaunch(appId: String) {
    try {
      val uid = requireUserId()
      val connDocId = "${uid}_${appId}"
      db.collection("connectedApps")
        .document(connDocId)
        .update(mapOf("lastLaunchedAt" to FieldValue.serverTimestamp()))
        .await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "connectedApps/$appId")
    }
  }

  override suspend fun markMessageRead(messageId: String, isRead: Boolean) {
    try {
      requireUserId()
      db.collection("mail").document(messageId).update(mapOf("read" to isRead)).await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "mail/$messageId")
    }
  }

  override suspend fun markAllMessagesRead() {
    try {
      val uid = requireUserId()
      val docs =
        db.collection("mail")
          .whereEqualTo("recipientUid", uid)
          .get()
          .await()
          .documents
          .filter { it.getBoolean("read") == false }
      if (docs.isEmpty()) return
      val batch = db.batch()
      docs.forEach { batch.update(it.reference, mapOf("read" to true)) }
      batch.commit().await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "mail")
    }
  }

  override suspend fun toggleMessageStar(messageId: String) {
    try {
      requireUserId()
      val ref = db.collection("mail").document(messageId)
      db.runTransaction { tx ->
          val snap = tx.get(ref)
          val current = snap.getBoolean("starred") ?: false
          tx.update(ref, mapOf("starred" to !current))
        }
        .await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "mail/$messageId")
    }
  }

  override suspend fun deleteMessage(messageId: String) {
    try {
      requireUserId()
      db.collection("mail").document(messageId).delete().await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "mail/$messageId")
    }
  }

  override suspend fun sendLocalEmail(
    recipientOrEmail: String,
    subject: String,
    body: String,
  ): SendMailResult {
    val cleanRecipient = UsernameValidator.normalize(recipientOrEmail)
    if (cleanRecipient.isBlank()) return SendMailResult.Error("Enter a recipient @glider.top address.")
    if (subject.trim().isEmpty()) return SendMailResult.Error("Enter a subject line.")
    if (body.trim().isEmpty()) return SendMailResult.Error("Write a short message body.")

    return try {
      val senderUid = requireUserId()
      val recipientSnap = db.collection("handles").document(cleanRecipient).get().await()
      if (!recipientSnap.exists()) {
        return SendMailResult.Error("No @glider.top inbox found for $cleanRecipient$GLIDER_DOMAIN.")
      }
      val recipient =
        recipientSnap.toObject(FsGliderHandle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          ?: return SendMailResult.Error("Recipient mailbox unavailable.")

      val senderHandle =
        db.collection("handles")
          .whereEqualTo("ownerUid", senderUid)
          .get()
          .await()
          .toObjects(FsGliderHandle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .firstOrNull()

      deliverSystemMail(
        recipientUid = recipient.ownerUid,
        recipientEmail = recipient.gliderEmail,
        senderName = senderHandle?.displayName ?: auth.currentUser?.displayName ?: "Glider User",
        senderEmail = senderHandle?.gliderEmail ?: "member@glider.top",
        senderColorHex = senderHandle?.avatarColorHex ?: 0xFF0B63F6L,
        subject = subject.trim().take(200),
        body = body.trim().take(8000),
        category = MailCategory.PRIMARY,
      )
      SendMailResult.Sent(recipient.gliderEmail)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "mail")
      SendMailResult.Error(e.localizedMessage ?: "Failed to deliver email.")
    }
  }

  override suspend fun setThemeMode(mode: ThemeMode) {
    sessionPreferences.setThemeMode(mode)
  }

  override suspend fun createDeveloperApp(name: String): CreateDevAppResult {
    val cleanName = name.trim()
    if (cleanName.length < 2 || cleanName.length > 50) {
      return CreateDevAppResult.Error("App name must be between 2 and 50 characters.")
    }
    return try {
      val uid = requireUserId()
      val appId = DevTokenCrypto.generateAppId()
      val rawToken = DevTokenCrypto.generateRawToken()
      val tokenPrefix = DevTokenCrypto.prefixOf(rawToken)
      val tokenHash = DevTokenCrypto.hashToken(rawToken)
      val color = avatarPalette[kotlin.math.abs(cleanName.hashCode()) % avatarPalette.size]
      val now = System.currentTimeMillis()

      db.collection("devApps")
        .document(appId)
        .set(
          mapOf(
            "appId" to appId,
            "ownerUid" to uid,
            "name" to cleanName,
            "tokenPrefix" to tokenPrefix,
            "tokenHash" to tokenHash,
            "active" to true,
            "accentColorHex" to color,
            "otpSentCount" to 0,
            "createdAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()

      CreateDevAppResult.Success(
        app =
          DeveloperApp(
            appId = appId,
            ownerUid = uid,
            name = cleanName,
            tokenPrefix = tokenPrefix,
            tokenHash = tokenHash,
            active = true,
            accentColorHex = color,
            otpSentCount = 0,
            createdAt = now,
          ),
        rawToken = rawToken,
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "devApps")
      CreateDevAppResult.Error(e.localizedMessage ?: "Failed to create app token.")
    }
  }

  override suspend fun rotateDeveloperAppToken(appId: String): CreateDevAppResult {
    return try {
      requireUserId()
      val ref = db.collection("devApps").document(appId)
      val snap = ref.get().await()
      val existing =
        snap.toObject(FsDeveloperApp::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          ?: return CreateDevAppResult.Error("Developer app not found.")

      val rawToken = DevTokenCrypto.generateRawToken()
      val tokenPrefix = DevTokenCrypto.prefixOf(rawToken)
      val tokenHash = DevTokenCrypto.hashToken(rawToken)
      ref.update(
          mapOf(
            "tokenPrefix" to tokenPrefix,
            "tokenHash" to tokenHash,
            "active" to true,
          )
        )
        .await()

      CreateDevAppResult.Success(
        app = existing.toDomain().copy(tokenPrefix = tokenPrefix, tokenHash = tokenHash, active = true),
        rawToken = rawToken,
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "devApps/$appId")
      CreateDevAppResult.Error(e.localizedMessage ?: "Failed to rotate token.")
    }
  }

  override suspend fun setDeveloperAppActive(appId: String, active: Boolean) {
    try {
      requireUserId()
      db.collection("devApps").document(appId).update(mapOf("active" to active)).await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "devApps/$appId")
    }
  }

  override suspend fun deleteDeveloperApp(appId: String) {
    try {
      requireUserId()
      db.collection("devApps").document(appId).delete().await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "devApps/$appId")
    }
  }

  override suspend fun sendOtpWithToken(
    appId: String,
    rawToken: String,
    targetUsernameOrEmail: String,
  ): TokenOtpTestResult {
    val cleanToken = rawToken.trim()
    if (cleanToken.isBlank()) return TokenOtpTestResult.Error("Paste your API token first.")
    val cleanUsername = UsernameValidator.normalize(targetUsernameOrEmail)
    if (cleanUsername.isBlank()) return TokenOtpTestResult.Error("Enter the target @glider.top email.")

    return try {
      val callerUid = requireUserId()
      val devAppRef = db.collection("devApps").document(appId)
      val devSnap = devAppRef.get().await()
      val devApp =
        devSnap.toObject(FsDeveloperApp::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          ?: return TokenOtpTestResult.Error("Developer app not found.")

      if (!devApp.active) {
        return TokenOtpTestResult.Error("This app token is paused. Resume it first.")
      }
      if (DevTokenCrypto.hashToken(cleanToken) != devApp.tokenHash) {
        return TokenOtpTestResult.Error("Invalid API token for ${devApp.name}.")
      }

      val handleSnap = db.collection("handles").document(cleanUsername).get().await()
      if (!handleSnap.exists()) {
        return TokenOtpTestResult.Error("No @glider.top inbox exists for $cleanUsername$GLIDER_DOMAIN.")
      }
      val handle =
        handleSnap.toObject(FsGliderHandle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          ?: return TokenOtpTestResult.Error("Mailbox unavailable.")

      val now = System.currentTimeMillis()
      val challengeId = "otp_${UUID.randomUUID().toString().replace("-", "").take(20)}"
      val code = (100000 + secureRandom.nextInt(900000)).toString()
      val codeHash = hashOtp(challengeId, code)
      val expiresAt = now + otpValidityMs

      db.collection("otpChallenges")
        .document(challengeId)
        .set(
          mapOf(
            "ownerUid" to handle.ownerUid,
            "requesterUid" to callerUid,
            "targetEmail" to handle.gliderEmail,
            "appId" to devApp.appId,
            "appName" to devApp.name,
            "codeHash" to codeHash,
            "expiresAtMillis" to expiresAt,
            "used" to false,
            "createdAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()

      val mailId = "msg_${UUID.randomUUID().toString().replace("-", "").take(20)}"
      val subject = "Your verification code for ${devApp.name} is $code"
      val body =
        "Hi ${handle.displayName},\n\n" +
          "${devApp.name} (API Token verified) requested a sign-in for ${handle.gliderEmail}.\n\n" +
          "6-Digit Verification Code: $code\n\n" +
          "This code expires in 10 minutes and works only once."
      val senderEmail = "verify@${devApp.appId.lowercase()}.glider.top"

      db.collection("mail")
        .document(mailId)
        .set(
          mapOf(
            "recipientUid" to handle.ownerUid,
            "senderUid" to callerUid,
            "recipientEmail" to handle.gliderEmail,
            "senderName" to devApp.name,
            "senderEmail" to senderEmail,
            "senderColorHex" to devApp.accentColorHex,
            "subject" to subject,
            "body" to body,
            "category" to MailCategory.OTP.name,
            "otpCode" to code,
            "appId" to devApp.appId,
            "appName" to devApp.name,
            "read" to false,
            "starred" to false,
            "createdAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()

      devAppRef
        .update(
          mapOf(
            "otpSentCount" to devApp.otpSentCount + 1,
            "lastUsedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()

      TokenOtpTestResult.Sent(
        appName = devApp.name,
        targetEmail = handle.gliderEmail,
        message =
          MailMessage(
            id = mailId,
            accountId = handle.ownerUid,
            senderName = devApp.name,
            senderEmail = senderEmail,
            senderColorHex = devApp.accentColorHex,
            subject = subject,
            body = body,
            category = MailCategory.OTP,
            otpCode = if (handle.ownerUid == callerUid) code else null,
            appId = devApp.appId,
            appName = devApp.name,
            isRead = false,
            isStarred = false,
            createdAt = now,
          ),
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "devApps/$appId")
      TokenOtpTestResult.Error(e.localizedMessage ?: "Failed to deliver OTP with token.")
    }
  }

  private suspend fun deliverSystemMail(
    recipientUid: String,
    recipientEmail: String,
    senderName: String,
    senderEmail: String,
    senderColorHex: Long,
    subject: String,
    body: String,
    category: MailCategory,
    appId: String? = null,
    appName: String? = null,
  ) {
    val senderUid = requireUserId()
    val mailId = "msg_${UUID.randomUUID().toString().replace("-", "").take(20)}"
    val payload =
      mapOf(
          "recipientUid" to recipientUid,
          "senderUid" to senderUid,
          "recipientEmail" to recipientEmail,
          "senderName" to senderName.take(80),
          "senderEmail" to senderEmail.take(120),
          "senderColorHex" to senderColorHex,
          "subject" to subject.take(200),
          "body" to body.take(8000),
          "category" to category.name,
          "appId" to appId,
          "appName" to appName,
          "read" to false,
          "starred" to false,
          "createdAt" to FieldValue.serverTimestamp(),
        )
        .filterValues { it != null }
    db.collection("mail").document(mailId).set(payload).await()
  }
}
