package com.example.data.remote

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

private const val APP_CHECK_TAG = "AppCheckInit"

// App Check contract keys defined by the Firebase SDK and runtime harness.
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val TOKEN_STORE_PREFIX = "com.google.firebase.appcheck.store."
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

// Dedicated metadata store so we can distinguish a real harness-supplied debug token
// from an unregistered random UUID generated locally when sideloading a debug APK on a phone.
private const val META_PREFS_NAME = "bikash_app_check_meta"
private const val KEY_HARNESS_DEBUG_TOKEN = "harness_debug_token"

enum class AppCheckProviderMode {
    UNINITIALIZED,
    DEBUG_HARNESS,
    DEBUG_HARNESS_CACHED,
    RECAPTCHA
}

@Volatile
private var activeProviderMode: AppCheckProviderMode = AppCheckProviderMode.UNINITIALIZED

fun currentAppCheckProviderMode(): AppCheckProviderMode = activeProviderMode

private fun resolveRecaptchaSiteKey(context: Context): String? {
    val resId = context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
    if (resId == 0) return null
    return context.getString(resId).trim().takeIf { it.isNotBlank() }
}

private fun clearCachedAppCheckTokens(context: Context, persistenceKey: String, clearDebugSecret: Boolean = false) {
    context.getSharedPreferences(
        "$TOKEN_STORE_PREFIX$persistenceKey",
        Context.MODE_PRIVATE
    ).edit().clear().commit()

    if (clearDebugSecret) {
        context.getSharedPreferences(
            "$DEBUG_STORE_PREFIX$persistenceKey",
            Context.MODE_PRIVATE
        ).edit().clear().commit()
    }
}

/**
 * Configures Firebase App Check before any Compose UI, ViewModel, or Firebase AI Logic call.
 *
 * - Debug builds WITH a harness `FIREBASE_APPCHECK_DEBUG_TOKEN` (current Intent extra or previously
 *   delivered by AI Studio on this emulator): synchronously `.commit()`s the debug secret and
 *   installs `DebugAppCheckProviderFactory`.
 * - Debug builds sideloaded directly on a physical phone (no harness debug token ever supplied):
 *   clears any stale/unregistered local debug UUID and installs `RecaptchaAppCheckProviderFactory`
 *   using `recaptcha_site_key` so real devices pass Firebase App Check attestation instead of
 *   failing with HTTP 403 ("Firebase App Check token is invalid").
 * - Release builds: installs `RecaptchaAppCheckProviderFactory` using `recaptcha_site_key`.
 */
fun configureAppCheck(context: Context, intent: Intent? = null) {
    try {
        // 1. Ensure FirebaseApp is initialized
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        val metaPrefs = context.getSharedPreferences(META_PREFS_NAME, Context.MODE_PRIVATE)

        if (BuildConfig.DEBUG) {
            val intentDebugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)?.trim()
            val savedHarnessToken = metaPrefs.getString(KEY_HARNESS_DEBUG_TOKEN, null)?.trim()

            if (!intentDebugToken.isNullOrEmpty()) {
                val debugPrefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                val previousSecret = debugPrefs.getString(DEBUG_SECRET_KEY, null)

                // CRITICAL: synchronous commit() guarantees DebugAppCheckProviderFactory reads this exact secret.
                debugPrefs.edit()
                    .putString(DEBUG_SECRET_KEY, intentDebugToken)
                    .commit()

                metaPrefs.edit()
                    .putString(KEY_HARNESS_DEBUG_TOKEN, intentDebugToken)
                    .commit()

                if (previousSecret != intentDebugToken) {
                    clearCachedAppCheckTokens(context, persistenceKey, clearDebugSecret = false)
                }

                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                activeProviderMode = AppCheckProviderMode.DEBUG_HARNESS
                Log.d(APP_CHECK_TAG, "DebugAppCheckProviderFactory installed with harness token.")
                return
            }

            if (!savedHarnessToken.isNullOrEmpty()) {
                val debugPrefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                if (debugPrefs.getString(DEBUG_SECRET_KEY, null) != savedHarnessToken) {
                    debugPrefs.edit()
                        .putString(DEBUG_SECRET_KEY, savedHarnessToken)
                        .commit()
                    clearCachedAppCheckTokens(context, persistenceKey, clearDebugSecret = false)
                }

                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                activeProviderMode = AppCheckProviderMode.DEBUG_HARNESS_CACHED
                Log.d(APP_CHECK_TAG, "DebugAppCheckProviderFactory installed with cached harness token.")
                return
            }

            // No harness debug token exists (e.g. debug APK installed directly on a physical Android phone).
            // Prefer RecaptchaAppCheckProviderFactory so real devices obtain valid App Check tokens.
            val siteKey = resolveRecaptchaSiteKey(context)
            if (siteKey != null) {
                clearCachedAppCheckTokens(context, persistenceKey, clearDebugSecret = true)
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                )
                activeProviderMode = AppCheckProviderMode.RECAPTCHA
                Log.d(APP_CHECK_TAG, "No harness debug token; RecaptchaAppCheckProviderFactory installed for device attestation.")
            } else {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                activeProviderMode = AppCheckProviderMode.DEBUG_HARNESS_CACHED
                Log.w(APP_CHECK_TAG, "No harness debug token and no recaptcha_site_key; falling back to DebugAppCheckProviderFactory.")
            }
        } else {
            // Release build: always use RecaptchaAppCheckProviderFactory with recaptcha_site_key
            val siteKey = resolveRecaptchaSiteKey(context)
            if (siteKey != null) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                )
                activeProviderMode = AppCheckProviderMode.RECAPTCHA
                Log.d(APP_CHECK_TAG, "RecaptchaAppCheckProviderFactory installed for release build.")
            } else {
                Log.e(APP_CHECK_TAG, "recaptcha_site_key string resource not found or blank.")
            }
        }
    } catch (e: Exception) {
        Log.e(APP_CHECK_TAG, "Failed to initialize Firebase App Check", e)
    }
}

/**
 * Attempts automatic recovery when Firebase reports an invalid App Check token (HTTP 403).
 * Clears stale cached tokens and switches stale cached debug mode to reCAPTCHA Enterprise when possible.
 */
fun recoverAppCheckOnInvalidToken(context: Context): Boolean {
    return try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        val siteKey = resolveRecaptchaSiteKey(context)

        when (activeProviderMode) {
            AppCheckProviderMode.DEBUG_HARNESS_CACHED -> {
                // Cached debug token may be expired or belong to a previous session; switch to reCAPTCHA if available.
                if (siteKey != null) {
                    context.getSharedPreferences(META_PREFS_NAME, Context.MODE_PRIVATE)
                        .edit()
                        .remove(KEY_HARNESS_DEBUG_TOKEN)
                        .commit()
                    clearCachedAppCheckTokens(context, persistenceKey, clearDebugSecret = true)
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    activeProviderMode = AppCheckProviderMode.RECAPTCHA
                    Log.w(APP_CHECK_TAG, "Switched from stale cached debug token to RecaptchaAppCheckProviderFactory.")
                    true
                } else {
                    clearCachedAppCheckTokens(context, persistenceKey, clearDebugSecret = false)
                    true
                }
            }

            AppCheckProviderMode.RECAPTCHA -> {
                // Do NOT re-install RecaptchaAppCheckProviderFactory here: tearing down the active
                // RecaptchaClient mid-warmup cancels Google Play Services attestation. Simply clear
                // any stale cached JWT so the next getAppCheckToken(forceRefresh = true) succeeds.
                clearCachedAppCheckTokens(context, persistenceKey, clearDebugSecret = false)
                Log.d(APP_CHECK_TAG, "Cleared cached App Check JWT; keeping active RecaptchaAppCheckProviderFactory warm.")
                true
            }

            AppCheckProviderMode.DEBUG_HARNESS -> {
                clearCachedAppCheckTokens(context, persistenceKey, clearDebugSecret = false)
                Log.d(APP_CHECK_TAG, "Cleared cached App Check JWT for active harness debug provider.")
                true
            }

            AppCheckProviderMode.UNINITIALIZED -> {
                configureAppCheck(context, null)
                activeProviderMode != AppCheckProviderMode.UNINITIALIZED
            }
        }
    } catch (e: Exception) {
        Log.e(APP_CHECK_TAG, "App Check recovery failed", e)
        false
    }
}

fun isAppCheckErrorMessage(message: String?): Boolean {
    val msg = message.orEmpty().lowercase()
    return "app check" in msg ||
        "attestation" in msg ||
        "403" in msg ||
        ("token" in msg && "invalid" in msg)
}

/**
 * Fetches or force-refreshes a Firebase App Check token before running AI calls.
 */
suspend fun fetchAppCheckToken(forceRefresh: Boolean = false): Result<String> {
    return try {
        val result = withTimeoutOrNull(12_000L) {
            suspendCancellableCoroutine<Result<String>> { cont ->
                FirebaseAppCheck.getInstance()
                    .getAppCheckToken(forceRefresh)
                    .addOnSuccessListener { tokenResult ->
                        if (cont.isActive) {
                            cont.resume(Result.success(tokenResult.token))
                        }
                    }
                    .addOnFailureListener { err ->
                        Log.w(APP_CHECK_TAG, "App Check token fetch failed (forceRefresh=$forceRefresh): ${err.message}")
                        if (cont.isActive) {
                            cont.resume(Result.failure(err))
                        }
                    }
            }
        }
        result ?: Result.failure(IllegalStateException("App Check token request timed out"))
    } catch (e: Exception) {
        Log.e(APP_CHECK_TAG, "Unexpected error fetching App Check token", e)
        Result.failure(e)
    }
}
