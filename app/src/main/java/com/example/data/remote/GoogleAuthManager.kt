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
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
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
import org.json.JSONObject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val AUTH_PREFS_NAME = "bikash_gmail_session"
private const val KEY_UID = "uid"
private const val KEY_DISPLAY_NAME = "display_name"
private const val KEY_EMAIL = "email"
private const val KEY_PHOTO_URL = "photo_url"
private const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"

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

    suspend fun signInWithGoogle(activityContext: Context): Result<GmailAccountUser> {
        return try {
            val activity = activityContext.findActivity()
                ?: return Result.failure(IllegalStateException("Unable to launch Google Sign-In from this screen"))

            val serverClientId = activity.getString(R.string.default_web_client_id)
            if (serverClientId.isBlank()) {
                return Result.failure(IllegalStateException("Google Sign-In client ID is missing"))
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
                onSuccess = {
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
            Log.w("GoogleAuthManager", "No Google credentials available on device", e)
            Result.failure(IllegalStateException("No Google account found on device. Please add a Gmail account in Android Settings."))
        } catch (e: GoogleIdTokenParsingException) {
            Log.e("GoogleAuthManager", "Invalid Google ID token response", e)
            Result.failure(IllegalStateException("Failed to verify Google ID token"))
        } catch (e: GetCredentialException) {
            Log.e("GoogleAuthManager", "Credential Manager error: ${e.message}", e)
            val msg = if (isTransientInternalError(e)) {
                "Google Play Services had a temporary error. Please check your internet connection and tap Sign in again."
            } else {
                e.localizedMessage ?: "Google Sign-In failed"
            }
            Result.failure(IllegalStateException(msg))
        } catch (e: Exception) {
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
        return requestDriveTokenForEmail(
            email = email,
            allowInteractiveConsent = allowInteractiveConsent
        )
    }

    private suspend fun requestDriveTokenForEmail(
        email: String,
        allowInteractiveConsent: Boolean
    ): Result<String> = authConsentMutex.withLock {
        try {
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(DRIVE_APPDATA_SCOPE)))
                .setAccount(Account(email, "com.google"))
                .build()

            val authClient = Identity.getAuthorizationClient(appContext)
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
        withContext(Dispatchers.IO) {
            try {
                GoogleAuthUtil.clearToken(appContext, token)
            } catch (e: Exception) {
                Log.w("GoogleAuthManager", "clearToken warning: ${e.message}")
            }
        }
    }

    suspend fun signOut(context: Context) {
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
