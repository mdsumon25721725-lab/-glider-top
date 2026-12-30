package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GliderDao {
  // Accounts
  @Query("SELECT * FROM glider_accounts ORDER BY createdAt DESC")
  fun observeAllAccounts(): Flow<List<GliderAccountEntity>>

  @Query("SELECT * FROM glider_accounts WHERE id = :accountId LIMIT 1")
  fun observeAccountById(accountId: String): Flow<GliderAccountEntity?>

  @Query("SELECT * FROM glider_accounts WHERE id = :accountId LIMIT 1")
  suspend fun getAccountById(accountId: String): GliderAccountEntity?

  @Query("SELECT * FROM glider_accounts WHERE username = :username LIMIT 1")
  suspend fun getAccountByUsername(username: String): GliderAccountEntity?

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertAccount(account: GliderAccountEntity)

  @Query("UPDATE glider_accounts SET displayName = :displayName WHERE id = :accountId")
  suspend fun updateDisplayName(accountId: String, displayName: String)

  @Query("DELETE FROM glider_accounts WHERE id = :accountId")
  suspend fun deleteAccountById(accountId: String)

  // Connected Apps
  @Query("SELECT * FROM connected_apps WHERE accountId = :accountId ORDER BY connectedAt DESC")
  fun observeConnectedApps(accountId: String): Flow<List<ConnectedAppEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertConnectedApp(entity: ConnectedAppEntity)

  @Query("UPDATE connected_apps SET lastLaunchedAt = :timestamp WHERE accountId = :accountId AND appId = :appId")
  suspend fun updateLastLaunched(accountId: String, appId: String, timestamp: Long)

  @Query("DELETE FROM connected_apps WHERE accountId = :accountId AND appId = :appId")
  suspend fun disconnectApp(accountId: String, appId: String)

  // Mail Messages (Glider Mail Inbox)
  @Query("SELECT * FROM mail_messages WHERE accountId = :accountId ORDER BY createdAt DESC")
  fun observeMessages(accountId: String): Flow<List<MailMessageEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMessage(message: MailMessageEntity)

  @Query("UPDATE mail_messages SET isRead = :isRead WHERE id = :messageId")
  suspend fun setMessageRead(messageId: String, isRead: Boolean)

  @Query("UPDATE mail_messages SET isRead = 1 WHERE accountId = :accountId")
  suspend fun markAllRead(accountId: String)

  @Query("UPDATE mail_messages SET isStarred = NOT isStarred WHERE id = :messageId")
  suspend fun toggleMessageStar(messageId: String)

  @Query("DELETE FROM mail_messages WHERE id = :messageId")
  suspend fun deleteMessageById(messageId: String)

  // 6-Digit OTP Challenges
  @Query("SELECT * FROM otp_challenges WHERE accountId = :accountId ORDER BY createdAt DESC")
  fun observeOtpChallenges(accountId: String): Flow<List<OtpChallengeEntity>>

  @Query(
    "SELECT * FROM otp_challenges WHERE accountId = :accountId AND appId = :appId AND isUsed = 0 ORDER BY createdAt DESC LIMIT 1"
  )
  suspend fun getLatestActiveOtp(accountId: String, appId: String): OtpChallengeEntity?

  @Query("SELECT COUNT(*) FROM otp_challenges WHERE accountId = :accountId AND isUsed = 1")
  fun observeVerifiedOtpCount(accountId: String): Flow<Int>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertOtpChallenge(challenge: OtpChallengeEntity)

  @Query("UPDATE otp_challenges SET isUsed = 1 WHERE id = :challengeId")
  suspend fun markOtpUsed(challengeId: String)

  @Query("UPDATE otp_challenges SET isUsed = 1 WHERE accountId = :accountId AND appId = :appId AND isUsed = 0")
  suspend fun invalidateActiveOtps(accountId: String, appId: String)
}
