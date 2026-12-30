package com.example.di

import android.content.Context
import com.example.data.local.SessionPreferences
import com.example.data.repository.FirestoreGliderRepository
import com.example.data.repository.GliderAuthRepository

/**
 * Manual dependency container for Glider Mail.
 *
 * Uses real-time Cloud Firestore scoped to the authenticated Google Sign-In user.
 */
class AppContainer(private val context: Context) {
  val sessionPreferences: SessionPreferences = SessionPreferences(context)

  fun createCloudRepository(userId: String): GliderAuthRepository =
    FirestoreGliderRepository(
      context = context,
      sessionPreferences = sessionPreferences,
      currentUserId = userId,
    )
}
