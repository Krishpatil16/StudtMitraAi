package com.example.core

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private val authHttpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
}

private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Checks the locally persisted Cloudflare D1 session, refreshing profile metadata when reachable,
 * or falls back silently to Credential Manager Google Sign-In when no session exists yet.
 */
suspend fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope,
) {
    val sessionStore = CloudflareSessionStore(context.applicationContext)
    val existing = runCatching { sessionStore.getCurrentSession() }.getOrNull()
    if (existing != null && existing.isSignedIn) {
        val validation = validateExistingSession(existing.token)
        when {
            validation.unauthorized -> {
                runCatching { sessionStore.clearSession() }
            }
            validation.session != null -> {
                runCatching { sessionStore.saveSession(validation.session.copy(token = existing.token)) }
                onAuthSuccess()
                return
            }
            else -> {
                // Keep locally cached session active when temporarily offline
                onAuthSuccess()
                return
            }
        }
    }

    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val webClientId = runCatching { context.getString(R.string.default_web_client_id) }.getOrDefault("")
    if (webClientId.isBlank()) {
        onUnauthenticated()
        return
    }

    scope.launch {
        try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val result = credentialManager.getCredential(request = request, context = activity)
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                exchangeGoogleTokenWithCloudflare(context.applicationContext, googleCred.idToken)
                    .onSuccess { onAuthSuccess() }
                    .onFailure { onUnauthenticated() }
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: NoCredentialException) {
            onUnauthenticated()
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
    scope: CoroutineScope,
) {
    val activity = context.findActivity() ?: run {
        onError("Unable to open sign-in dialog from current screen.")
        return
    }
    val webClientId = runCatching { context.getString(R.string.default_web_client_id) }.getOrDefault("")
    if (webClientId.isBlank()) {
        onError("Google Sign-In client ID is not configured in this build. Use Instant Access or Email Sign-In below.")
        return
    }

    scope.launch {
        try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(false)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val result = credentialManager.getCredential(request = request, context = activity)
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                exchangeGoogleTokenWithCloudflare(context.applicationContext, googleCred.idToken)
                    .onSuccess { onSuccess() }
                    .onFailure { err ->
                        onError(err.localizedMessage ?: "Cloudflare Google sign-in failed.")
                    }
            } else {
                onError("Unexpected credential type received. Try Email Sign-In or Instant Access.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: GetCredentialCancellationException) {
            onError("Google sign-in was cancelled.")
        } catch (e: Exception) {
            val msg = e.localizedMessage.orEmpty()
            val friendly = if (msg.contains("10", ignoreCase = true) || msg.contains("Developer", ignoreCase = true)) {
                "Google Play credential check failed on this debug APK. Use Instant Student Access or Email Sign-In below."
            } else {
                msg.ifBlank { "Google Sign-In unavailable. Use Instant Access or Email Sign-In." }
            }
            onError(friendly)
        }
    }
}

suspend fun signInAsGuest(
    context: Context,
    displayName: String = "Student",
): Result<SessionState> = postAuthEndpoint(
    context = context.applicationContext,
    path = "/api/auth/guest",
    payload = JSONObject().put("displayName", displayName.ifBlank { "Student" }),
)

suspend fun registerWithEmail(
    context: Context,
    email: String,
    password: String,
    displayName: String,
): Result<SessionState> = postAuthEndpoint(
    context = context.applicationContext,
    path = "/api/auth/register",
    payload = JSONObject()
        .put("email", email.trim())
        .put("password", password)
        .put("displayName", displayName.trim().ifBlank { "Student" }),
)

suspend fun loginWithEmail(
    context: Context,
    email: String,
    password: String,
): Result<SessionState> = postAuthEndpoint(
    context = context.applicationContext,
    path = "/api/auth/login",
    payload = JSONObject()
        .put("email", email.trim())
        .put("password", password),
)

suspend fun exchangeGoogleTokenWithCloudflare(
    context: Context,
    idToken: String,
): Result<SessionState> = postAuthEndpoint(
    context = context.applicationContext,
    path = "/api/auth/google",
    payload = JSONObject().put("idToken", idToken),
)

fun signOutUser(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
) {
    val appCtx = context.applicationContext
    scope.launch {
        val store = CloudflareSessionStore(appCtx)
        val token = runCatching { store.getSessionToken() }.getOrDefault("")
        if (token.isNotBlank()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val req = Request.Builder()
                        .url("${CloudflareSessionStore.BASE_URL}/api/auth/logout")
                        .header("Authorization", "Bearer $token")
                        .post("{}".toRequestBody(jsonMediaType))
                        .build()
                    authHttpClient.newCall(req).execute().close()
                }
            }
        }
        runCatching { store.clearSession() }
        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (_: Exception) {
        }
    }
}

private data class SessionValidationResult(
    val session: SessionState? = null,
    val unauthorized: Boolean = false,
)

private suspend fun validateExistingSession(token: String): SessionValidationResult = withContext(Dispatchers.IO) {
    try {
        val req = Request.Builder()
            .url("${CloudflareSessionStore.BASE_URL}/api/auth/me")
            .header("Authorization", "Bearer $token")
            .get()
            .build()
        authHttpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (resp.code == 401) {
                return@withContext SessionValidationResult(unauthorized = true)
            }
            if (!resp.isSuccessful || raw.isBlank()) {
                return@withContext SessionValidationResult()
            }
            val json = JSONObject(raw)
            val userObj = json.optJSONObject("user") ?: return@withContext SessionValidationResult()
            SessionValidationResult(session = parseSessionUser(token, userObj))
        }
    } catch (_: Exception) {
        SessionValidationResult()
    }
}

private suspend fun postAuthEndpoint(
    context: Context,
    path: String,
    payload: JSONObject,
): Result<SessionState> = withContext(Dispatchers.IO) {
    try {
        val req = Request.Builder()
            .url("${CloudflareSessionStore.BASE_URL}$path")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        authHttpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            val json = runCatching { JSONObject(raw) }.getOrNull() ?: JSONObject()
            if (!resp.isSuccessful) {
                val errMsg = json.optString("error")
                    .ifBlank { "Authentication failed (HTTP ${resp.code})" }
                return@withContext Result.failure(IllegalStateException(errMsg))
            }
            val token = json.optString("token")
            val userObj = json.optJSONObject("user")
            if (token.isBlank() || userObj == null) {
                return@withContext Result.failure(IllegalStateException("Malformed session response from server."))
            }
            val session = parseSessionUser(token, userObj)
            CloudflareSessionStore(context).saveSession(session)
            Result.success(session)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}

private fun JSONObject.optCleanString(key: String, fallback: String = ""): String =
    if (isNull(key)) fallback else optString(key, fallback).ifBlank { fallback }

private fun parseSessionUser(token: String, userObj: JSONObject): SessionState = SessionState(
    token = token,
    uid = userObj.optCleanString("uid").ifBlank { userObj.optCleanString("id") },
    email = userObj.optCleanString("email"),
    authProvider = userObj.optCleanString("authProvider", "guest"),
    displayName = userObj.optCleanString("displayName", "Student"),
    photoUrl = userObj.optCleanString("photoUrl"),
)
