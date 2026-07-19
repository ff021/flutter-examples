package com.langcoach.call.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** User-facing configuration for the LLM stage. */
data class AppSettings(
    val baseUrl: String = "",
    val apiKey: String = "",
    val model: String = "",
    // Language the other party speaks (what we translate FROM / practice listening).
    val targetLang: String = "English",
    // The learner's own language (what we translate INTO).
    val myLang: String = "Chinese",
)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/**
 * Persists [AppSettings] via Jetpack DataStore.
 *
 * NOTE: the API key is stored as plain text here for the first cut. Before
 * release, move it to EncryptedSharedPreferences / Jetpack Security so the
 * token is encrypted at rest. Tracked as a TODO.
 */
class SettingsRepository(private val context: Context) {

    private object Keys {
        val BASE_URL = stringPreferencesKey("base_url")
        val API_KEY = stringPreferencesKey("api_key")
        val MODEL = stringPreferencesKey("model")
        val TARGET_LANG = stringPreferencesKey("target_lang")
        val MY_LANG = stringPreferencesKey("my_lang")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            baseUrl = prefs[Keys.BASE_URL].orEmpty(),
            apiKey = prefs[Keys.API_KEY].orEmpty(),
            model = prefs[Keys.MODEL].orEmpty(),
            targetLang = prefs[Keys.TARGET_LANG] ?: "English",
            myLang = prefs[Keys.MY_LANG] ?: "Chinese",
        )
    }

    suspend fun save(settings: AppSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BASE_URL] = settings.baseUrl
            prefs[Keys.API_KEY] = settings.apiKey
            prefs[Keys.MODEL] = settings.model
            prefs[Keys.TARGET_LANG] = settings.targetLang
            prefs[Keys.MY_LANG] = settings.myLang
        }
    }
}
