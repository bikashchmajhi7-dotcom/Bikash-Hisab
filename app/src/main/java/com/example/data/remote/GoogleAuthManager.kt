package com.example.data.remote

import android.accounts.Account
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentSender
import android.net.Uri
import android.util.Base64
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val AUTH_PREFS_NAME = "bikash_gmail_session"
private const val KEY_UID = "uid"
private const val KEY_DISPLAY_NAME = "display_name"
private const val KEY_EMAIL = "email"
private const val KEY_PHOTO_URL = "photo_url"
private const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"
private const val SCOPE_OPENID = "openid"
private const val SCOPE_EMAIL = "email"
private const val SCOPE_PROFILE = "profile"
private const val RECENT_DRIVE_TOKEN_TTL_MS = 5 * 60 * 1000L

@Immutable
data class GmailAccountUser(
    val uid: String,
    val displayName: String? = null,
    val email: String? = null,
    val photoUrl: Uri? = null
)

class DriveAuthorizationRequiredException(
    message: String = "DRIVE_PERMISSION_REQUIRED"
) : IllegalStateException(message)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
    addOnCompleteListener { task ->
        if (task.isCanceled) {
            cont.cancel()
        } else {
            val ex = task.exception
            if (ex != null) {
                cont.resumeWithException(ex)
            } else {
                cont.resume(task.result)
            }
        }
    }
}

class GoogleAuthManager(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(AUTH_PREFS_NAME, Context.MODE_PRIVATE)
    private val _authState = MutableStateFlow(loadSavedUser())

    private val authConsentMutex = Mutex()
    private val consentLock = Any()
    @Volatile
    private var consentLauncher: ((IntentSender) -> Unit)? = null
    private var pendingConsentDeferred: CompletableDeferred<Result<String>>? = null

    @Volatile
    private var cachedDriveTokenEmail: String? = null
    @Volatile
    private var cachedDriveTokenValue: String? = null
    @Volatile
    private var cachedDriveTokenExpiresAtMillis: Long = 0L

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15L, TimeUnit.SECONDS)
            .readTimeout(15L, TimeUnit.SECONDS)
            .build()
    }

    fun observeAuthState(): StateFlow<GmailAccountUser?> = _authState.asStateFlow()

    fun currentUser(): GmailAccountUser? = _authState.value

    fun registerConsentLauncher(launcher: ((IntentSender) -> Unit)?) {
        synchronized(consentLock) {
            consentLauncher = launcher
        }
    }

    fun onAuthorizationIntentResult(resultCode: Int, data: Intent?) {
        val deferred = synchronized(consentLock) {
            val current = pendingConsentDeferred
            pendingConsentDeferred = null
            current
        } ?: return

        if (resultCode != Activity.RESULT_OK || data == null) {
            deferred.complete(Result.failure(IllegalStateException("DRIVE_CONSENT_CANCELLED")))
            return
        }

        try {
            val authResult = Identity.getAuthorizationClient(appContext)
                .getAuthorizationResultFromIntent(data)
            val token = authResult.accessToken
            if (!token.isNullOrBlank()) {
                deferred.complete(Result.success(token))
            } else {
                deferred.complete(Result.failure(IllegalStateException("Google Drive permission was not granted.")))
            }
        } catch (e: Exception) {
            deferred.complete(Result.failure(e))
        }
    }

    private fun loadSavedUser(): GmailAccountUser? {
        val uid = prefs.getString(KEY_UID, null)?.takeIf { it.isNotBlank() } ?: return null
        val email = prefs.getString(KEY_EMAIL, null)?.takeIf { it.isNotBlank() } ?: return null
        val displayName = prefs.getString(KEY_DISPLAY_NAME, null)?.takeIf { it.isNotBlank() }
        val photoUri = prefs.getString(KEY_PHOTO_URL, null)
            ?.takeIf { it.isNotBlank() }
            ?.let { runCatching { Uri.parse(it) }.getOrNull() }
        return GmailAccountUser(
            uid = uid,
            displayName = displayName,
            email = email,
            photoUrl = photoUri
        )
    }

    private fun persistUser(user: GmailAccountUser?) {
        if (user == null) {
            prefs.edit().clear().apply()
        } else {
            prefs.edit()
                .putString(KEY_UID, user.uid)
                .putString(KEY_DISPLAY_NAME, user.displayName)
                .putString(KEY_EMAIL, user.email)
                .putString(KEY_PHOTO_URL, user.photoUrl?.toString())
                .apply()
        }
        _authState.value = user
    }

    private fun extractGoogleSubAndEmail(credential: GoogleIdTokenCredential): Pair<String, String> {
        var sub: String? = null
        var emailFromJwt: String? = null
        try {
            val parts = credential.idToken.split('.')
            if (parts.size >= 2) {
                val decoded = Base64.decode(
                    parts[1],
                    Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
                )
                val payload = JSONObject(String(decoded, Charsets.UTF_8))
                sub = payload.optString("sub").takeIf { it.isNotBlank() }
                emailFromJwt = payload.optString("email").takeIf { it.isNotBlank() }
            }
        } catch (_: Exception) {
        }
        val email = emailFromJwt ?: credential.id.trim()
        val uid = sub ?: email
        return uid to email
    }

    internal fun isDeveloperConsoleOrCredentialConfigError(error: Throwable): Boolean {
        if (error is GetCredentialProviderConfigurationException ||
            error is GetCredentialUnsupportedException
        ) {
            return true
        }
        var current: Throwable? = error
        var depth = 0
        while (current != null && depth < 6) {
            if (current is ApiException && current.statusCode == CommonStatusCodes.DEVELOPER_ERROR) {
                return true
            }
            val msg = current.message.orEmpty().lowercase()
            if ("28444" in msg ||
                "developer console" in msg ||
                "developer_error" in msg ||
                "apiexception: 10" in msg ||
                "statuscode=10" in msg ||
                "developer error" in msg
            ) {
                return true
            }
            current = current.cause
            depth++
        }
        return false
    }

    internal fun parseUserInfoJson(rawJson: String): GmailAccountUser? {
        return try {
            val json = JSONObject(rawJson)
            val email = json.optString("email").trim().takeIf { it.isNotBlank() } ?: return null
            val uid = json.optString("sub").trim().takeIf { it.isNotBlank() }
                ?: json.optString("id").trim().takeIf { it.isNotBlank() }
                ?: email
            val displayName = json.optString("name").trim().takeIf { it.isNotBlank() }
            val photoUrl = json.optString("picture").trim()
                .takeIf { it.isNotBlank() }
                ?.let { runCatching { Uri.parse(it) }.getOrNull() }
            GmailAccountUser(
                uid = uid,
                displayName = displayName,
                email = email,
                photoUrl = photoUrl
            )
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun fetchGoogleUserInfo(accessToken: String): Result<GmailAccountUser> =
        withContext(Dispatchers.IO) {
            val endpoints = listOf(
                "https://www.googleapis.com/oauth2/v3/userinfo",
                "https://www.googleapis.com/oauth2/v2/userinfo"
            )
            var lastError: Throwable? = null
            for (endpoint in endpoints) {
                try {
                    val request = Request.Builder()
                        .url(endpoint)
                        .get()
                        .header("Authorization", "Bearer $accessToken")
                        .header("Accept", "application/json")
                        .build()

                    httpClient.newCall(request).execute().use { response ->
                        val body = response.body?.string().orEmpty()
                        if (response.isSuccessful) {
                            val user = parseUserInfoJson(body)
                            if (user != null) {
                                return@withContext Result.success(user)
                            }
                            lastError = IllegalStateException(
                                "Google profile response did not include an email address."
                            )
                        } else {
                            lastError = IllegalStateException(
                                "Failed to verify Google account info (HTTP ${response.code})."
                            )
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    lastError = e
                }
            }
            Result.failure(lastError ?: IllegalStateException("Failed to verify Google account profile."))
        }

    private fun cacheDriveAccessToken(email: String?, token: String) {
        if (email.isNullOrBlank() || token.isBlank()) return
        cachedDriveTokenEmail = email.trim().lowercase()
        cachedDriveTokenValue = token
        cachedDriveTokenExpiresAtMillis = System.currentTimeMillis() + RECENT_DRIVE_TOKEN_TTL_MS
    }

    private fun clearCachedDriveToken(matchingToken: String? = null) {
        if (matchingToken == null || cachedDriveTokenValue == matchingToken) {
            cachedDriveTokenEmail = null
            cachedDriveTokenValue = null
            cachedDriveTokenExpiresAtMillis = 0L
        }
    }

    private fun isTransientInternalError(error: Throwable): Boolean {
        val msg = error.message.orEmpty().lowercase()
        return "internal error" in msg ||
            "internal_error" in msg ||
            "network" in msg ||
            "timeout" in msg ||
            "temporarily unavailable" in msg ||
            "service unavailable" in msg
    }

    private suspend fun requestGoogleCredentialWithRetry(
        activity: Activity,
        request: GetCredentialRequest
    ): GetCredentialResponse {
        val credentialManager = CredentialManager.create(activity)
        return try {
            credentialManager.getCredential(
                context = activity,
                request = request
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            throw e
        } catch (e: NoCredentialException) {
            throw e
        } catch (e: GetCredentialException) {
            if (!isTransientInternalError(e)) throw e
            Log.w("GoogleAuthManager", "Transient CredentialManager internal error; retrying once: ${e.message}")
            delay(350L)
            credentialManager.getCredential(
                context = activity,
                request = request
            )
        }
    }

    private suspend fun signInViaAuthorizationClient(activity: Activity): Result<GmailAccountUser> {
        Log.i("GoogleAuthManager", "Using Google AuthorizationClient fallback for Google Drive sign-in")
        val scopes = listOf(
            Scope(DRIVE_APPDATA_SCOPE),
            Scope(SCOPE_OPENID),
            Scope(SCOPE_EMAIL),
            Scope(SCOPE_PROFILE)
        )
        val tokenResult = requestAuthorizationToken(
            clientContext = activity,
            scopes = scopes,
            account = null,
            allowInteractiveConsent = true
        )

        return tokenResult.fold(
            onSuccess = { accessToken ->
                fetchGoogleUserInfo(accessToken).fold(
                    onSuccess = { user ->
                        cacheDriveAccessToken(user.email, accessToken)
                        persistUser(user)
                        Result.success(user)
                    },
                    onFailure = { profileError ->
                        Log.e("GoogleAuthManager", "UserInfo lookup failed after Drive consent: ${profileError.message}", profileError)
                        Result.failure(
                            IllegalStateException(
                                profileError.localizedMessage
                                    ?: "Could not load Gmail profile after Google Drive authorization."
                            )
                        )
                    }
                )
            },
            onFailure = { authError ->
                when {
                    authError.message == "DRIVE_CONSENT_CANCELLED" -> {
                        Result.failure(IllegalStateException("Sign-in cancelled"))
                    }
                    isDeveloperConsoleOrCredentialConfigError(authError) -> {
                        Result.failure(
                            IllegalStateException(
                                "Google OAuth client for ${activity.packageName} does not match this build's SHA-1 certificate or consent screen configuration. (${authError.localizedMessage ?: "DEVELOPER_ERROR"})"
                            )
                        )
                    }
                    else -> Result.failure(authError)
                }
            }
        )
    }

    suspend fun signInWithGoogle(activityContext: Context): Result<GmailAccountUser> {
        val activity = activityContext.findActivity()
            ?: return Result.failure(IllegalStateException("Unable to launch Google Sign-In from this screen"))

        return try {
            val serverClientId = activity.getString(R.string.default_web_client_id)
            if (serverClientId.isBlank()) {
                return signInViaAuthorizationClient(activity)
            }

            val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(serverClientId)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInWithGoogleOption)
                .build()

            val result = requestGoogleCredentialWithRetry(activity, request)
            val credential = result.credential
            if (credential !is CustomCredential ||
                credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                return Result.failure(IllegalStateException("Unexpected credential type received"))
            }

            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            val (uid, email) = extractGoogleSubAndEmail(googleIdTokenCredential)
            val candidateUser = GmailAccountUser(
                uid = uid,
                displayName = googleIdTokenCredential.displayName,
                email = email,
                photoUrl = googleIdTokenCredential.profilePictureUri
            )

            // Immediately authorize hidden Google Drive appDataFolder access for this Gmail account
            val tokenResult = requestDriveTokenForEmail(
                email = email,
                allowInteractiveConsent = true
            )
            tokenResult.fold(
                onSuccess = { token ->
                    cacheDriveAccessToken(email, token)
                    persistUser(candidateUser)
                    Result.success(candidateUser)
                },
                onFailure = { authError ->
                    runCatching {
                        withTimeoutOrNull(1_500L) {
                            CredentialManager.create(activity).clearCredentialState(ClearCredentialStateRequest())
                        }
                    }
                    if (authError.message == "DRIVE_CONSENT_CANCELLED") {
                        Result.failure(IllegalStateException("Sign-in cancelled"))
                    } else {
                        Result.failure(authError)
                    }
                }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            Log.i("GoogleAuthManager", "Google Sign-In cancelled by user", e)
            Result.failure(IllegalStateException("Sign-in cancelled"))
        } catch (e: NoCredentialException) {
            if (isDeveloperConsoleOrCredentialConfigError(e)) {
                Log.w("GoogleAuthManager", "CredentialManager developer console config error; falling back to AuthorizationClient", e)
                return signInViaAuthorizationClient(activity)
            }
            Log.w("GoogleAuthManager", "No Google credentials available on device", e)
            Result.failure(IllegalStateException("No Google account found on device. Please add a Gmail account in Android Settings."))
        } catch (e: GoogleIdTokenParsingException) {
            Log.e("GoogleAuthManager", "Invalid Google ID token response", e)
            Result.failure(IllegalStateException("Failed to verify Google ID token"))
        } catch (e: GetCredentialException) {
            if (isDeveloperConsoleOrCredentialConfigError(e)) {
                Log.w("GoogleAuthManager", "CredentialManager developer console error (${e.message}); falling back to AuthorizationClient")
                return signInViaAuthorizationClient(activity)
            }
            Log.e("GoogleAuthManager", "Credential Manager error: ${e.message}", e)
            val msg = if (isTransientInternalError(e)) {
                "Google Play Services had a temporary error. Please check your internet connection and tap Sign in again."
            } else {
                e.localizedMessage ?: "Google Sign-In failed"
            }
            Result.failure(IllegalStateException(msg))
        } catch (e: Exception) {
            if (isDeveloperConsoleOrCredentialConfigError(e)) {
                Log.w("GoogleAuthManager", "Developer console error during sign-in (${e.message}); falling back to AuthorizationClient")
                return signInViaAuthorizationClient(activity)
            }
            Log.e("GoogleAuthManager", "Unexpected sign-in failure: ${e.message}", e)
            val msg = if (isTransientInternalError(e)) {
                "Temporary sign-in connection issue. Please check internet/Google Play Services and try again."
            } else {
                e.localizedMessage ?: "Sign-in failed"
            }
            Result.failure(IllegalStateException(msg))
        }
    }

    suspend fun obtainDriveAccessToken(allowInteractiveConsent: Boolean = true): Result<String> {
        val email = currentUser()?.email?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Please sign in with Google first."))
        val cached = cachedDriveTokenValue
        if (!cached.isNullOrBlank() &&
            cachedDriveTokenEmail == email.trim().lowercase() &&
            System.currentTimeMillis() < cachedDriveTokenExpiresAtMillis
        ) {
            return Result.success(cached)
        }
        return requestDriveTokenForEmail(
            email = email,
            allowInteractiveConsent = allowInteractiveConsent
        ).onSuccess { token ->
            cacheDriveAccessToken(email, token)
        }
    }

    private suspend fun requestDriveTokenForEmail(
        email: String,
        allowInteractiveConsent: Boolean
    ): Result<String> = requestAuthorizationToken(
        clientContext = appContext,
        scopes = listOf(Scope(DRIVE_APPDATA_SCOPE)),
        account = Account(email, "com.google"),
        allowInteractiveConsent = allowInteractiveConsent
    )

    private suspend fun requestAuthorizationToken(
        clientContext: Context,
        scopes: List<Scope>,
        account: Account?,
        allowInteractiveConsent: Boolean
    ): Result<String> = authConsentMutex.withLock {
        try {
            val requestBuilder = AuthorizationRequest.builder()
                .setRequestedScopes(scopes)
            if (account != null) {
                requestBuilder.setAccount(account)
            }
            val request = requestBuilder.build()

            val authClient = Identity.getAuthorizationClient(clientContext)
            val authResult = try {
                authClient.authorize(request).awaitTask()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isTransientInternalError(e)) throw e
                Log.w("GoogleAuthManager", "Transient AuthorizationClient error; retrying once: ${e.message}")
                delay(350L)
                authClient.authorize(request).awaitTask()
            }

            if (!authResult.hasResolution()) {
                val token = authResult.accessToken
                if (!token.isNullOrBlank()) {
                    return@withLock Result.success(token)
                }
                return@withLock Result.failure(IllegalStateException("Google Drive authorization returned no access token."))
            }

            if (!allowInteractiveConsent) {
                return@withLock Result.failure(DriveAuthorizationRequiredException())
            }

            val pendingIntent = authResult.pendingIntent
                ?: return@withLock Result.failure(DriveAuthorizationRequiredException())
            val launcher = synchronized(consentLock) { consentLauncher }
                ?: return@withLock Result.failure(DriveAuthorizationRequiredException())

            val deferred = CompletableDeferred<Result<String>>()
            synchronized(consentLock) {
                pendingConsentDeferred?.cancel()
                pendingConsentDeferred = deferred
            }

            withContext(Dispatchers.Main) {
                launcher.invoke(pendingIntent.intentSender)
            }

            return@withLock try {
                deferred.await()
            } catch (e: CancellationException) {
                synchronized(consentLock) {
                    if (pendingConsentDeferred === deferred) pendingConsentDeferred = null
                }
                throw e
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("GoogleAuthManager", "Drive authorization error: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun invalidateAccessToken(token: String) {
        if (token.isBlank()) return
        clearCachedDriveToken(token)
        withContext(Dispatchers.IO) {
            try {
                GoogleAuthUtil.clearToken(appContext, token)
            } catch (e: Exception) {
                Log.w("GoogleAuthManager", "clearToken warning: ${e.message}")
            }
        }
    }

    suspend fun signOut(context: Context) {
        clearCachedDriveToken()
        synchronized(consentLock) {
            pendingConsentDeferred?.cancel()
            pendingConsentDeferred = null
        }
        try {
            withContext(Dispatchers.IO) {
                withTimeoutOrNull(1_500L) {
                    CredentialManager.create(context).clearCredentialState(
                        ClearCredentialStateRequest()
                    )
                }
            }
        } catch (e: Exception) {
            Log.w("GoogleAuthManager", "Credential clear failed: ${e.message}")
        } finally {
            withContext(NonCancellable) {
                persistUser(null)
            }
        }
    }
}
