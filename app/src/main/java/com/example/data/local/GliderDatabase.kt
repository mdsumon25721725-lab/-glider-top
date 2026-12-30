package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities =
    [
      GliderAccountEntity::class,
      ConnectedAppEntity::class,
      MailMessageEntity::class,
      OtpChallengeEntity::class,
    ],
  version = 2,
  exportSchema = false,
)
abstract class GliderDatabase : RoomDatabase() {
  abstract fun gliderDao(): GliderDao

  companion object {
    @Volatile private var instance: GliderDatabase? = null

    fun getInstance(context: Context): GliderDatabase {
      return instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                GliderDatabase::class.java,
                "glider_mail.db",
              )
              .fallbackToDestructiveMigration(dropAllTables = true)
              .build()
              .also { instance = it }
        }
    }
  }
}
