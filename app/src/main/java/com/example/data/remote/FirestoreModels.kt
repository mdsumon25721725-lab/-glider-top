package com.example.data.remote

import androidx.annotation.Keep
import com.example.data.model.ConnectedAppRecord
import com.example.data.model.DeveloperApp
import com.example.data.model.GliderAccount
import com.example.data.model.MailCategory
import com.example.data.model.MailMessage
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FsGliderHandle(
  @DocumentId val id: String = "",
  val ownerUid: String = "",
  val username: String = "",
  val gliderEmail: String = "",
  val displayName: String = "",
  val avatarColorHex: Long = 0xFF0B63F6L,
  @ServerTimestamp val createdAt: Timestamp? = null,
) {
  fun toDomain(): GliderAccount =
    GliderAccount(
      id = ownerUid.ifBlank { username },
      username = username.ifBlank { id },
      gliderEmail = gliderEmail.ifBlank { "$id@glider.top" },
      displayName = displayName.ifBlank { username },
      avatarColorHex = avatarColorHex,
      createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    )
}

@Keep
@IgnoreExtraProperties
data class FsMailMessage(
  @DocumentId val id: String = "",
  val recipientUid: String = "",
  val senderUid: String = "",
  val recipientEmail: String = "",
  val senderName: String = "",
  val senderEmail: String = "",
  val senderColorHex: Long = 0xFF0B63F6L,
  val subject: String = "",
  val body: String = "",
  val category: String = MailCategory.PRIMARY.name,
  val otpCode: String? = null,
  val appId: String? = null,
  val appName: String? = null,
  val read: Boolean = false,
  val starred: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
) {
  fun toDomain(): MailMessage =
    MailMessage(
      id = id,
      accountId = recipientUid,
      senderName = senderName,
      senderEmail = senderEmail,
      senderColorHex = senderColorHex,
      subject = subject,
      body = body,
      category = enumValues<MailCategory>().firstOrNull { it.name == category } ?: MailCategory.PRIMARY,
      otpCode = otpCode,
      appId = appId,
      appName = appName,
      isRead = read,
      isStarred = starred,
      createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    )
}

@Keep
@IgnoreExtraProperties
data class FsOtpChallenge(
  @DocumentId val id: String = "",
  val ownerUid: String = "",
  val requesterUid: String = "",
  val targetEmail: String = "",
  val appId: String = "",
  val appName: String = "",
  val codeHash: String = "",
  val expiresAtMillis: Long = 0L,
  val used: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FsConnectedApp(
  @DocumentId val id: String = "",
  val userId: String = "",
  val appId: String = "",
  val grantedScopesCsv: String = "",
  @ServerTimestamp val connectedAt: Timestamp? = null,
  @ServerTimestamp val lastLaunchedAt: Timestamp? = null,
) {
  fun toDomain(): ConnectedAppRecord =
    ConnectedAppRecord(
      accountId = userId,
      appId = appId,
      grantedScopes = grantedScopesCsv.split(",").filter { it.isNotBlank() },
      connectedAt = connectedAt?.toDate()?.time ?: System.currentTimeMillis(),
      lastLaunchedAt = lastLaunchedAt?.toDate()?.time,
    )
}

@Keep
@IgnoreExtraProperties
data class FsDeveloperApp(
  @DocumentId val id: String = "",
  val appId: String = "",
  val ownerUid: String = "",
  val name: String = "",
  val tokenPrefix: String = "",
  val tokenHash: String = "",
  val active: Boolean = true,
  val accentColorHex: Long = 0xFF0B63F6L,
  val otpSentCount: Int = 0,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val lastUsedAt: Timestamp? = null,
) {
  fun toDomain(): DeveloperApp =
    DeveloperApp(
      appId = appId.ifBlank { id },
      ownerUid = ownerUid,
      name = name,
      tokenPrefix = tokenPrefix,
      tokenHash = tokenHash,
      active = active,
      accentColorHex = accentColorHex,
      otpSentCount = otpSentCount,
      createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
      lastUsedAt = lastUsedAt?.toDate()?.time,
    )
}
