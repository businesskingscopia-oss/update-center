package com.example.ota

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.otaSettingsDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "ota_settings")

class OtaSettingsStore(private val context: Context) {
  private object Keys {
    val MANIFEST_URL = stringPreferencesKey("manifest_url")
  }

  val manifestUrlFlow: Flow<String> =
    context.otaSettingsDataStore.data.map { prefs ->
      prefs[Keys.MANIFEST_URL]?.takeIf { it.isNotBlank() } ?: BuildConfig.OTA_MANIFEST_URL
    }

  suspend fun saveManifestUrl(url: String) {
    val sanitized = url.trim()
    context.otaSettingsDataStore.edit { prefs ->
      if (sanitized.isEmpty()) {
        prefs.remove(Keys.MANIFEST_URL)
      } else {
        prefs[Keys.MANIFEST_URL] = sanitized
      }
    }
  }

  suspend fun resetToDefault() {
    context.otaSettingsDataStore.edit { prefs -> prefs.remove(Keys.MANIFEST_URL) }
  }

  companion object {
    fun isPlaceholderUrl(url: String): Boolean {
      return url.contains("YOUR_ORG/YOUR_REPO", ignoreCase = true)
    }
  }
}
