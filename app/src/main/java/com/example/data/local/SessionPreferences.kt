package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.gliderDataStore by preferencesDataStore(name = "glider_session_prefs")

class SessionPreferences(private val context: Context) {
  private val activeAccountKey = stringPreferencesKey("active_account_id")
  private val themeModeKey = stringPreferencesKey("theme_mode")

  val activeAccountId: Flow<String?> =
    context.gliderDataStore.data.map { prefs -> prefs[activeAccountKey] }

  val themeMode: Flow<ThemeMode> =
    context.gliderDataStore.data.map { prefs ->
      when (prefs[themeModeKey]) {
        ThemeMode.LIGHT.name -> ThemeMode.LIGHT
        ThemeMode.DARK.name -> ThemeMode.DARK
        else -> ThemeMode.SYSTEM
      }
    }

  suspend fun setActiveAccountId(accountId: String?) {
    context.gliderDataStore.edit { prefs ->
      if (accountId == null) {
        prefs.remove(activeAccountKey)
      } else {
        prefs[activeAccountKey] = accountId
      }
    }
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.gliderDataStore.edit { prefs -> prefs[themeModeKey] = mode.name }
  }
}
