package com.example.di

import android.content.Context
import com.example.data.local.GliderDatabase
import com.example.data.local.SessionPreferences
import com.example.data.repository.FirestoreGliderRepository
import com.example.data.repository.GliderAuthRepository
import com.example.data.repository.LocalGliderAuthRepository

/**
 * Manual dependency container for Glider Mail.
 *
 * Uses real-time Cloud Firestore when Firebase is configured (`app/google-services.json`),
 * and provides a safe offline Room-backed fallback so builds without Firebase config never crash.
 */
class AppContainer(private val context: Context) {
  val sessionPreferences: SessionPreferences = SessionPreferences(context)

  fun createCloudRepository(userId: String): GliderAuthRepository =
    FirestoreGliderRepository(
      context = context,
      sessionPreferences = sessionPreferences,
      currentUserId = userId,
    )

  fun createLocalRepository(): GliderAuthRepository =
    LocalGliderAuthRepository(
      dao = GliderDatabase.getInstance(context).gliderDao(),
      sessionPreferences = sessionPreferences,
    )
}
