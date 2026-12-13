package com.example.ai

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import java.util.UUID

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

private val initLock = Any()

@Volatile
private var appCheckConfigured: Boolean = false

@Volatile
private var launchedWithIntentDebugToken: Boolean = false

@Volatile
private var activeLocalDebugToken: String? = null

fun wasLaunchedWithIntentDebugToken(): Boolean = launchedWithIntentDebugToken

fun hasRecaptchaSiteKey(context: Context): Boolean =
  !resolveStringResource(context.applicationContext ?: context, RECAPTCHA_SITE_KEY_RES).isNullOrBlank()

/**
 * Returns the persistent App Check debug UUID stored on this device when running an external
 * debug APK (e.g. GitHub Actions build) without an AI Studio Intent token or reCAPTCHA site key.
 */
fun getOrCreateLocalDebugToken(context: Context): String? {
  val appContext = context.applicationContext ?: context
  val firebaseApp = ensureFirebaseInitialized(appContext) ?: return activeLocalDebugToken
  val prefs =
    appContext.getSharedPreferences(
      "$DEBUG_STORE_PREFIX${firebaseApp.persistenceKey}",
      Context.MODE_PRIVATE,
    )
  val existing = prefs.getString(DEBUG_SECRET_KEY, null)?.takeIf { it.isNotBlank() }
  if (existing != null) {
    activeLocalDebugToken = existing
    return existing
  }
  val generated = UUID.randomUUID().toString()
  prefs.edit().putString(DEBUG_SECRET_KEY, generated).commit()
  activeLocalDebugToken = generated
  return generated
}

/**
 * Ensures the default [FirebaseApp] is automatically initialized with zero user intervention.
 * Checks existing instances first, then standard [FirebaseApp.initializeApp], and finally
 * resolves the Google Services generated string resources explicitly across both the
 * applicationId package and the module namespace.
 */
fun ensureFirebaseInitialized(context: Context): FirebaseApp? {
  val appContext = context.applicationContext ?: context
  synchronized(initLock) {
    runCatching {
      if (FirebaseApp.getApps(appContext).isNotEmpty()) {
        return FirebaseApp.getInstance()
      }
    }

    val standardApp =
      runCatching { FirebaseApp.initializeApp(appContext) }
        .onFailure { Log.w(TAG, "Standard FirebaseApp.initializeApp failed", it) }
        .getOrNull()
    if (standardApp != null) {
      return standardApp
    }

    val options = buildFirebaseOptionsFromResources(appContext)
    if (options != null) {
      return runCatching { FirebaseApp.initializeApp(appContext, options) }
        .onSuccess { Log.d(TAG, "FirebaseApp initialized automatically from explicit resources.") }
        .onFailure { Log.e(TAG, "Explicit FirebaseApp.initializeApp(options) failed", it) }
        .getOrNull()
    }

    Log.e(TAG, "Firebase resource options (google_app_id / google_api_key) not found in package.")
    return null
  }
}

private fun resolveStringResource(context: Context, name: String): String? {
  val candidatePackages =
    linkedSetOf(context.packageName, BuildConfig.APPLICATION_ID, "com.example")
  for (pkg in candidatePackages) {
    if (pkg.isBlank()) continue
    val resId = context.resources.getIdentifier(name, "string", pkg)
    if (resId != 0) {
      val value = runCatching { context.getString(resId) }.getOrNull()
      if (!value.isNullOrBlank()) return value
    }
  }
  return null
}

private fun buildFirebaseOptionsFromResources(context: Context): FirebaseOptions? {
  val appId = resolveStringResource(context, "google_app_id") ?: return null
  val apiKey = resolveStringResource(context, "google_api_key") ?: return null
  val projectId = resolveStringResource(context, "project_id")
  val gcmSenderId = resolveStringResource(context, "gcm_defaultSenderId")
  val storageBucket = resolveStringResource(context, "google_storage_bucket")

  val builder =
    FirebaseOptions.Builder()
      .setApplicationId(appId)
      .setApiKey(apiKey)
  if (!projectId.isNullOrBlank()) builder.setProjectId(projectId)
  if (!gcmSenderId.isNullOrBlank()) builder.setGcmSenderId(gcmSenderId)
  if (!storageBucket.isNullOrBlank()) builder.setStorageBucket(storageBucket)
  return builder.build()
}

fun configureAppCheck(context: Context, intent: Intent?) {
  try {
    val appContext = context.applicationContext ?: context
    val firebaseApp = ensureFirebaseInitialized(appContext)
    if (firebaseApp == null) {
      Log.e(TAG, "Skipping App Check configuration because FirebaseApp could not be initialized.")
      return
    }

    val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
    val siteKey = resolveStringResource(appContext, RECAPTCHA_SITE_KEY_RES)

    if (BuildConfig.DEBUG && !debugToken.isNullOrEmpty()) {
      launchedWithIntentDebugToken = true
      val persistenceKey = firebaseApp.persistenceKey
      val prefs =
        appContext.getSharedPreferences(
          "$DEBUG_STORE_PREFIX$persistenceKey",
          Context.MODE_PRIVATE,
        )
      // Synchronous commit() ensures DebugAppCheckProviderFactory reads the secret immediately.
      prefs.edit().putString(DEBUG_SECRET_KEY, debugToken).commit()
      activeLocalDebugToken = debugToken
      Log.d(TAG, "App Check debug secret configured successfully from intent extra.")

      synchronized(initLock) {
        if (!appCheckConfigured) {
          FirebaseAppCheck.getInstance(firebaseApp)
            .installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
          appCheckConfigured = true
          Log.d(TAG, "DebugAppCheckProviderFactory installed for AI Studio preview.")
        }
      }
    } else if (!siteKey.isNullOrBlank()) {
      synchronized(initLock) {
        if (!appCheckConfigured) {
          FirebaseAppCheck.getInstance(firebaseApp)
            .installAppCheckProviderFactory(RecaptchaAppCheckProviderFactory.getInstance(siteKey))
          appCheckConfigured = true
          Log.d(TAG, "RecaptchaAppCheckProviderFactory installed with siteKey.")
        }
      }
    } else {
      // Standalone debug APK (e.g. GitHub Actions): ensure a stable, readable UUID debug token
      // is persisted synchronously before DebugAppCheckProviderFactory initializes.
      val localToken = getOrCreateLocalDebugToken(appContext)
      synchronized(initLock) {
        if (!appCheckConfigured) {
          FirebaseAppCheck.getInstance(firebaseApp)
            .installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
          appCheckConfigured = true
          Log.d(TAG, "Standalone DebugAppCheckProviderFactory installed (token=${localToken?.take(8)}...).")
        }
      }
    }
  } catch (e: Exception) {
    Log.e(TAG, "Failed to initialize Firebase App Check", e)
  }
}

/**
 * Guarantees both [FirebaseApp] and App Check are ready before any Firebase AI Logic call.
 */
fun ensureFirebaseAndAppCheck(context: Context): FirebaseApp? {
  val app = ensureFirebaseInitialized(context) ?: return null
  if (!appCheckConfigured) {
    configureAppCheck(context, null)
  }
  return app
}
