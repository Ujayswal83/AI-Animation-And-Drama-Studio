package com.example.core

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

// Tracks whether a real debug token was explicitly delivered via launch Intent
// so sideloaded DEBUG APKs on physical phones don't generate an unregistered random UUID.
private const val APPCHECK_META_PREFS = "studio_appcheck_meta"
private const val KEY_HAS_HARNESS_TOKEN = "has_harness_debug_token"

enum class AppCheckTokenStatus {
    UNKNOWN,
    CHECKING,
    OK,
    ERROR
}

data class AppCheckDiagState(
    val providerMode: String = "UNINITIALIZED",
    val hasIntentToken: Boolean = false,
    val storedDebugSecret: String = "",
    val status: AppCheckTokenStatus = AppCheckTokenStatus.UNKNOWN,
    val lastError: String = "",
    val lastCheckedAtMs: Long = 0L,
    val projectId: String = ""
)

object AppCheckDiagnostics {
    private val _state = MutableStateFlow(AppCheckDiagState())
    val state: StateFlow<AppCheckDiagState> = _state.asStateFlow()

    internal fun update(transform: (AppCheckDiagState) -> AppCheckDiagState) {
        _state.value = transform(_state.value)
    }

    fun maskedSecret(secret: String): String {
        if (secret.isBlank()) return ""
        if (secret.length <= 12) return secret
        return "${secret.take(6)}…${secret.takeLast(6)}"
    }
}

private fun hasSavedHarnessToken(context: Context): Boolean = runCatching {
    context.getSharedPreferences(APPCHECK_META_PREFS, Context.MODE_PRIVATE)
        .getBoolean(KEY_HAS_HARNESS_TOKEN, false)
}.getOrDefault(false)

private fun markHasHarnessToken(context: Context) {
    runCatching {
        context.getSharedPreferences(APPCHECK_META_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_HAS_HARNESS_TOKEN, true)
            .commit()
    }
}

private fun readStoredDebugSecret(context: Context): String {
    if (!BuildConfig.DEBUG) return ""
    return runCatching {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        val prefs = context.getSharedPreferences(
            "$DEBUG_STORE_PREFIX$persistenceKey",
            Context.MODE_PRIVATE
        )
        prefs.getString(DEBUG_SECRET_KEY, "").orEmpty()
    }.getOrDefault("")
}

private fun resolveRecaptchaSiteKey(context: Context): String {
    val resId = context.resources.getIdentifier(
        RECAPTCHA_SITE_KEY_RES,
        "string",
        context.packageName
    )
    if (resId == 0) return ""
    return runCatching { context.getString(resId).trim() }.getOrDefault("")
}

fun persistAppCheckDebugTokenIfPresent(context: Context, intent: Intent?): Boolean {
    if (!BuildConfig.DEBUG) return false
    return try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)?.trim()
        if (!debugToken.isNullOrEmpty()) {
            val persistenceKey = FirebaseApp.getInstance().persistenceKey
            val prefs = context.getSharedPreferences(
                "$DEBUG_STORE_PREFIX$persistenceKey",
                Context.MODE_PRIVATE
            )
            val existing = prefs.getString(DEBUG_SECRET_KEY, null)
            val updated = existing != debugToken
            if (updated) {
                // Must use commit() synchronously so DebugAppCheckProviderFactory reads the secret immediately.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret updated.")
            } else {
                Log.d(TAG, "App Check debug secret already matches.")
            }
            markHasHarnessToken(context)
            AppCheckDiagnostics.update {
                it.copy(
                    hasIntentToken = true,
                    storedDebugSecret = debugToken
                )
            }
            updated
        } else {
            val stored = readStoredDebugSecret(context)
            AppCheckDiagnostics.update {
                it.copy(
                    hasIntentToken = false,
                    storedDebugSecret = stored
                )
            }
            Log.w(TAG, "No debug token found in Intent extra.")
            false
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to persist Firebase App Check debug token", e)
        AppCheckDiagnostics.update {
            it.copy(
                status = AppCheckTokenStatus.ERROR,
                lastError = "Debug token error: ${e.message}"
            )
        }
        false
    }
}

@Volatile
private var isFactoryInstalled = false

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        val projectId = runCatching { FirebaseApp.getInstance().options.projectId.orEmpty() }.getOrDefault("")
        AppCheckDiagnostics.update { it.copy(projectId = projectId) }

        if (BuildConfig.DEBUG) {
            val tokenUpdated = persistAppCheckDebugTokenIfPresent(context, intent)
            val hasIntentToken = !intent?.getStringExtra(DEBUG_TOKEN_EXTRA)?.trim().isNullOrEmpty()
            val savedHarness = hasSavedHarnessToken(context)
            val siteKey = resolveRecaptchaSiteKey(context)

            if (hasIntentToken || savedHarness) {
                val currentSecret = readStoredDebugSecret(context)
                val providerMode = if (hasIntentToken) "DEBUG_INTENT_TOKEN" else "DEBUG_SAVED_TOKEN"
                AppCheckDiagnostics.update {
                    it.copy(
                        providerMode = providerMode,
                        storedDebugSecret = currentSecret
                    )
                }
                if (!isFactoryInstalled || tokenUpdated) {
                    val appCheck = FirebaseAppCheck.getInstance()
                    appCheck.installAppCheckProviderFactory(
                        DebugAppCheckProviderFactory.getInstance()
                    )
                    isFactoryInstalled = true
                    Log.d(TAG, "DebugAppCheckProviderFactory installed (mode=$providerMode, tokenUpdated=$tokenUpdated).")
                    refreshAppCheckToken(context, forceRefresh = tokenUpdated)
                }
            } else if (siteKey.isNotBlank()) {
                // Physical device / sideloaded DEBUG APK without AI Studio Intent debug token:
                // use real reCAPTCHA Enterprise instead of generating an unregistered random UUID.
                if (!isFactoryInstalled) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    isFactoryInstalled = true
                    AppCheckDiagnostics.update {
                        it.copy(
                            providerMode = "RECAPTCHA_ENTERPRISE",
                            storedDebugSecret = ""
                        )
                    }
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed (no harness debug token).")
                    refreshAppCheckToken(context, forceRefresh = false)
                }
            } else {
                // No intent token and no reCAPTCHA key — fall back to DebugAppCheckProviderFactory and log secret.
                if (!isFactoryInstalled) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        DebugAppCheckProviderFactory.getInstance()
                    )
                    isFactoryInstalled = true
                    val currentSecret = readStoredDebugSecret(context)
                    AppCheckDiagnostics.update {
                        it.copy(
                            providerMode = "DEBUG_AUTO_SECRET",
                            storedDebugSecret = currentSecret
                        )
                    }
                    Log.d(TAG, "DebugAppCheckProviderFactory installed (fallback auto secret).")
                    refreshAppCheckToken(context, forceRefresh = false)
                }
            }
        } else if (!isFactoryInstalled) {
            val siteKey = resolveRecaptchaSiteKey(context)
            if (siteKey.isNotBlank()) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                )
                isFactoryInstalled = true
                AppCheckDiagnostics.update { it.copy(providerMode = "RECAPTCHA_ENTERPRISE") }
                Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                refreshAppCheckToken(context, forceRefresh = false)
            } else {
                Log.e(TAG, "recaptcha_site_key string resource missing or blank.")
                AppCheckDiagnostics.update {
                    it.copy(
                        providerMode = "RECAPTCHA_MISSING",
                        status = AppCheckTokenStatus.ERROR,
                        lastError = "recaptcha_site_key resource missing or blank."
                    )
                }
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
        AppCheckDiagnostics.update {
            it.copy(
                status = AppCheckTokenStatus.ERROR,
                lastError = "App Check init failed: ${e.message}"
            )
        }
        CrashReportStore.recordNonFatal(context, TAG, e)
    }
}

fun refreshAppCheckToken(context: Context, forceRefresh: Boolean = true) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        val provider = AppCheckDiagnostics.state.value.providerMode
        AppCheckDiagnostics.update {
            it.copy(
                status = AppCheckTokenStatus.CHECKING,
                lastError = "",
                storedDebugSecret = if (provider.startsWith("DEBUG")) readStoredDebugSecret(context) else ""
            )
        }
        val appCheck = FirebaseAppCheck.getInstance()
        appCheck.getAppCheckToken(forceRefresh)
            .addOnSuccessListener {
                Log.d(TAG, "App Check token verified (forceRefresh=$forceRefresh, provider=$provider).")
                AppCheckDiagnostics.update {
                    it.copy(
                        status = AppCheckTokenStatus.OK,
                        lastError = "",
                        lastCheckedAtMs = System.currentTimeMillis(),
                        storedDebugSecret = if (provider.startsWith("DEBUG")) readStoredDebugSecret(context) else ""
                    )
                }
            }
            .addOnFailureListener { err ->
                val rawMsg = err.message.orEmpty()
                val friendly = when {
                    rawMsg.contains("invalid", ignoreCase = true) ||
                        rawMsg.contains("403", ignoreCase = true) ||
                        rawMsg.contains("attestation", ignoreCase = true) ->
                        if (provider.startsWith("DEBUG")) {
                            "App Check token rejected ($rawMsg). Register this Debug Token in Firebase Console → App Check, or use a Release APK."
                        } else {
                            "App Check token rejected ($rawMsg). Make sure this device has Google Play Services & internet, and reCAPTCHA Enterprise is enabled for this package."
                        }
                    rawMsg.contains("400", ignoreCase = true) ->
                        "App Check HTTP 400 (bad or unregistered token). Refresh or check Firebase Console → App Check."
                    rawMsg.contains("network", ignoreCase = true) || rawMsg.contains("unable to resolve", ignoreCase = true) ->
                        "Network error while fetching App Check token. Check internet connection."
                    else -> rawMsg.ifBlank { "Unable to fetch Firebase App Check token." }
                }
                Log.w(TAG, "App Check token refresh failed ($provider): $rawMsg")
                AppCheckDiagnostics.update {
                    it.copy(
                        status = AppCheckTokenStatus.ERROR,
                        lastError = friendly,
                        lastCheckedAtMs = System.currentTimeMillis(),
                        storedDebugSecret = if (provider.startsWith("DEBUG")) readStoredDebugSecret(context) else ""
                    )
                }
                CrashReportStore.recordNonFatal(context, "AppCheckToken", err)
            }
    } catch (e: Exception) {
        Log.e(TAG, "Exception requesting App Check token", e)
        AppCheckDiagnostics.update {
            it.copy(
                status = AppCheckTokenStatus.ERROR,
                lastError = e.message ?: "App Check error",
                lastCheckedAtMs = System.currentTimeMillis()
            )
        }
    }
}
