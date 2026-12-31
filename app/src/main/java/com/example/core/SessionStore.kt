package com.example.core

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore by preferencesDataStore(name = "campusmind_session")

data class SessionState(
    val token: String = "",
    val uid: String = "",
    val email: String = "",
    val authProvider: String = "guest",
    val displayName: String = "Student",
    val photoUrl: String = "",
) {
    val isSignedIn: Boolean get() = token.isNotBlank() && uid.isNotBlank()
}

/**
 * Persists the Cloudflare D1 authentication session and selected Workers AI model locally.
 */
class CloudflareSessionStore(private val context: Context) {

    companion object {
        const val BASE_URL = "https://campusmind.krishpatil.workers.dev"
        const val DEFAULT_CLOUDFLARE_MODEL = "@cf/google/gemma-4-26b-a4b-it"

        private val KEY_TOKEN = stringPreferencesKey("session_token")
        private val KEY_UID = stringPreferencesKey("session_uid")
        private val KEY_EMAIL = stringPreferencesKey("session_email")
        private val KEY_AUTH_PROVIDER = stringPreferencesKey("session_auth_provider")
        private val KEY_DISPLAY_NAME = stringPreferencesKey("session_display_name")
        private val KEY_PHOTO_URL = stringPreferencesKey("session_photo_url")
        private val KEY_CLOUDFLARE_MODEL = stringPreferencesKey("cloudflare_ai_model")
    }

    val sessionFlow: Flow<SessionState?> = context.sessionDataStore.data.map { prefs ->
        val token = prefs[KEY_TOKEN].orEmpty()
        val uid = prefs[KEY_UID].orEmpty()
        if (token.isNotBlank() && uid.isNotBlank()) {
            SessionState(
                token = token,
                uid = uid,
                email = prefs[KEY_EMAIL].orEmpty(),
                authProvider = prefs[KEY_AUTH_PROVIDER].orEmpty().ifBlank { "guest" },
                displayName = prefs[KEY_DISPLAY_NAME].orEmpty().ifBlank { "Student" },
                photoUrl = prefs[KEY_PHOTO_URL].orEmpty(),
            )
        } else {
            null
        }
    }

    val cloudflareModelFlow: Flow<String> = context.sessionDataStore.data.map { prefs ->
        prefs[KEY_CLOUDFLARE_MODEL].orEmpty().ifBlank { DEFAULT_CLOUDFLARE_MODEL }
    }

    suspend fun getSessionToken(): String =
        context.sessionDataStore.data.first()[KEY_TOKEN].orEmpty()

    suspend fun getCurrentSession(): SessionState? {
        val prefs = context.sessionDataStore.data.first()
        val token = prefs[KEY_TOKEN].orEmpty()
        val uid = prefs[KEY_UID].orEmpty()
        return if (token.isNotBlank() && uid.isNotBlank()) {
            SessionState(
                token = token,
                uid = uid,
                email = prefs[KEY_EMAIL].orEmpty(),
                authProvider = prefs[KEY_AUTH_PROVIDER].orEmpty().ifBlank { "guest" },
                displayName = prefs[KEY_DISPLAY_NAME].orEmpty().ifBlank { "Student" },
                photoUrl = prefs[KEY_PHOTO_URL].orEmpty(),
            )
        } else {
            null
        }
    }

    suspend fun saveSession(session: SessionState) {
        context.sessionDataStore.edit { prefs ->
            prefs[KEY_TOKEN] = session.token
            prefs[KEY_UID] = session.uid
            prefs[KEY_EMAIL] = session.email
            prefs[KEY_AUTH_PROVIDER] = session.authProvider
            prefs[KEY_DISPLAY_NAME] = session.displayName
            prefs[KEY_PHOTO_URL] = session.photoUrl
        }
    }

    suspend fun updateSessionProfile(displayName: String, photoUrl: String? = null) {
        context.sessionDataStore.edit { prefs ->
            if (displayName.isNotBlank()) {
                prefs[KEY_DISPLAY_NAME] = displayName
            }
            if (photoUrl != null) {
                prefs[KEY_PHOTO_URL] = photoUrl
            }
        }
    }

    suspend fun setCloudflareModel(model: String) {
        context.sessionDataStore.edit { prefs ->
            prefs[KEY_CLOUDFLARE_MODEL] = model.ifBlank { DEFAULT_CLOUDFLARE_MODEL }
        }
    }

    suspend fun clearSession() {
        context.sessionDataStore.edit { prefs ->
            prefs.remove(KEY_TOKEN)
            prefs.remove(KEY_UID)
            prefs.remove(KEY_EMAIL)
            prefs.remove(KEY_AUTH_PROVIDER)
            prefs.remove(KEY_DISPLAY_NAME)
            prefs.remove(KEY_PHOTO_URL)
        }
    }
}
