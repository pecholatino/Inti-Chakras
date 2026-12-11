package com.example.licensing

import com.example.BuildConfig
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

sealed class UpdateCheckResult {
  data object Idle : UpdateCheckResult()
  data object Checking : UpdateCheckResult()
  data class UpToDate(val currentVersionName: String) : UpdateCheckResult()
  data class UpdateAvailable(
    val versionName: String,
    val notes: String,
    val apkUrl: String,
  ) : UpdateCheckResult()
  data class Error(val message: String, val fallbackUrl: String) : UpdateCheckResult()
}

object UpdateChecker {
  private const val VERSION_MANIFEST_URL =
    "https://raw.githubusercontent.com/pecholatino/sue-o/main/version.json"
  const val FALLBACK_APK_URL =
    "https://github.com/pecholatino/sue-o/releases/latest/download/TutaKilla.apk"

  suspend fun checkForUpdates(): UpdateCheckResult =
    withContext(Dispatchers.IO) {
      runCatching {
        val conn = (URL(VERSION_MANIFEST_URL).openConnection() as HttpURLConnection).apply {
          connectTimeout = 8000
          readTimeout = 8000
          requestMethod = "GET"
          setRequestProperty("Cache-Control", "no-cache")
        }
        try {
          val code = conn.responseCode
          if (code !in 200..299) {
            return@withContext UpdateCheckResult.Error(
              message = "No se pudo consultar ahora (código $code). Intenta de nuevo en un momento.",
              fallbackUrl = FALLBACK_APK_URL,
            )
          }
          val text = conn.inputStream.bufferedReader().use { it.readText() }
          val json = JSONObject(text)
          val remoteCode = json.optInt("versionCode", BuildConfig.VERSION_CODE)
          val remoteName = json.optString("versionName", BuildConfig.VERSION_NAME)
          val notes = json.optString("notes", "Nueva versión con mejoras.")
          val apkUrl = json.optString("apkUrl", FALLBACK_APK_URL)

          if (remoteCode > BuildConfig.VERSION_CODE) {
            UpdateCheckResult.UpdateAvailable(
              versionName = remoteName,
              notes = notes,
              apkUrl = apkUrl,
            )
          } else {
            UpdateCheckResult.UpToDate(BuildConfig.VERSION_NAME)
          }
        } finally {
          conn.disconnect()
        }
      }.getOrElse {
        UpdateCheckResult.Error(
          message = "Sin conexión a internet. Conéctate a Wi-Fi o datos para buscar actualizaciones.",
          fallbackUrl = FALLBACK_APK_URL,
        )
      }
    }
}
