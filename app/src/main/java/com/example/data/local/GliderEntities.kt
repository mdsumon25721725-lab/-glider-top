package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.ConnectedAppRecord
import com.example.data.model.GliderAccount
import com.example.data.model.MailCategory
import com.example.data.model.MailMessage
import com.example.data.model.OtpChallenge

@Entity(
  tableName = "glider_accounts",
  indices = [Index(value = ["username"], unique = true), Index(value = ["gliderEmail"], unique = true)],
)
data class GliderAccountEntity(
  @PrimaryKey val id: String,
  val username: String,
  val gliderEmail: String,
  val displayName: String,
  val passwordSalt: String,
  val passwordHash: String,
  val avatarColorHex: Long,
  val createdAt: Long,
) {
  fun toDomain(): GliderAccount =
    GliderAccount(
      id = id,
      username = username,
      gliderEmail = gliderEmail,
      displayName = displayName,
      avatarColorHex = avatarColorHex,
      createdAt = createdAt,
    )
}

@Entity(
  tableName = "connected_apps",
  primaryKeys = ["accountId", "appId"],
  foreignKeys =
    [
      ForeignKey(
        entity = GliderAccountEntity::class,
        parentColumns = ["id"],
        childColumns = ["accountId"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index(value = ["accountId"])],
)
data class ConnectedAppEntity(
  val accountId: String,
  val appId: String,
  val grantedScopesCsv: String,
  val connectedAt: Long,
  val lastLaunchedAt: Long? = null,
) {
  fun toDomain(): ConnectedAppRecord =
    ConnectedAppRecord(
      accountId = accountId,
      appId = appId,
      grantedScopes = grantedScopesCsv.split(",").filter { it.isNotBlank() },
      connectedAt = connectedAt,
      lastLaunchedAt = lastLaunchedAt,
    )
}

@Entity(
  tableName = "mail_messages",
  foreignKeys =
    [
      ForeignKey(
        entity = GliderAccountEntity::class,
        parentColumns = ["id"],
        childColumns = ["accountId"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index(value = ["accountId"]), Index(value = ["createdAt"])],
)
data class MailMessageEntity(
  @PrimaryKey val id: String,
  val accountId: String,
  val senderName: String,
  val senderEmail: String,
  val senderColorHex: Long,
  val subject: String,
  val body: String,
  val category: String,
  val otpCode: String?,
  val appId: String?,
  val appName: String?,
  val isRead: Boolean,
  val isStarred: Boolean,
  val createdAt: Long,
) {
  fun toDomain(): MailMessage =
    MailMessage(
      id = id,
      accountId = accountId,
      senderName = senderName,
      senderEmail = senderEmail,
      senderColorHex = senderColorHex,
      subject = subject,
      body = body,
      category = runCatching { MailCategory.valueOf(category) }.getOrDefault(MailCategory.PRIMARY),
      otpCode = otpCode,
      appId = appId,
      appName = appName,
      isRead = isRead,
      isStarred = isStarred,
      createdAt = createdAt,
    )
}

@Entity(
  tableName = "otp_challenges",
  foreignKeys =
    [
      ForeignKey(
        entity = GliderAccountEntity::class,
        parentColumns = ["id"],
        childColumns = ["accountId"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index(value = ["accountId", "appId"])],
)
data class OtpChallengeEntity(
  @PrimaryKey val id: String,
  val accountId: String,
  val targetEmail: String,
  val appId: String,
  val appName: String,
  val code: String,
  val expiresAt: Long,
  val isUsed: Boolean,
  val createdAt: Long,
) {
  fun toDomain(): OtpChallenge =
    OtpChallenge(
      id = id,
      accountId = accountId,
      targetEmail = targetEmail,
      appId = appId,
      appName = appName,
      code = code,
      expiresAt = expiresAt,
      isUsed = isUsed,
      createdAt = createdAt,
    )
}
