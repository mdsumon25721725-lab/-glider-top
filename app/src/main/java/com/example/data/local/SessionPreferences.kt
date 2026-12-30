package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.DeveloperApp
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.gliderDataStore by preferencesDataStore(name = "glider_session_prefs")

class SessionPreferences(private val context: Context) {
  private val activeAccountKey = stringPreferencesKey("active_account_id")
  private val themeModeKey = stringPreferencesKey("theme_mode")
  private val localDevAppsKey = stringPreferencesKey("local_dev_apps_json")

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

  val localDeveloperApps: Flow<List<DeveloperApp>> =
    context.gliderDataStore.data.map { prefs ->
      decodeDevApps(prefs[localDevAppsKey].orEmpty())
    }

  suspend fun saveLocalDeveloperApps(apps: List<DeveloperApp>) {
    context.gliderDataStore.edit { prefs ->
      prefs[localDevAppsKey] = encodeDevApps(apps)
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

  private fun encodeDevApps(apps: List<DeveloperApp>): String {
    val arr = JSONArray()
    apps.forEach { app ->
      arr.put(
        JSONObject().apply {
          put("appId", app.appId)
          put("ownerUid", app.ownerUid)
          put("name", app.name)
          put("tokenPrefix", app.tokenPrefix)
          put("tokenHash", app.tokenHash)
          put("active", app.active)
          put("accentColorHex", app.accentColorHex)
          put("otpSentCount", app.otpSentCount)
          put("createdAt", app.createdAt)
          if (app.lastUsedAt != null) put("lastUsedAt", app.lastUsedAt)
        }
      )
    }
    return arr.toString()
  }

  private fun decodeDevApps(json: String): List<DeveloperApp> {
    if (json.isBlank()) return emptyList()
    return runCatching {
      val arr = JSONArray(json)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.getJSONObject(i)
          add(
            DeveloperApp(
              appId = obj.getString("appId"),
              ownerUid = obj.optString("ownerUid", "local"),
              name = obj.getString("name"),
              tokenPrefix = obj.getString("tokenPrefix"),
              tokenHash = obj.getString("tokenHash"),
              active = obj.optBoolean("active", true),
              accentColorHex = obj.optLong("accentColorHex", 0xFF0B63F6L),
              otpSentCount = obj.optInt("otpSentCount", 0),
              createdAt = obj.optLong("createdAt", 0L),
              lastUsedAt = if (obj.has("lastUsedAt")) obj.optLong("lastUsedAt") else null,
            )
          )
        }
      }
    }.getOrDefault(emptyList())
  }
}
