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
  // Configure Inti Chakras' own repository URLs here once published.
  private const val VERSION_MANIFEST_URL = ""
  const val FALLBACK_APK_URL = ""

  suspend fun checkForUpdates(): UpdateCheckResult =
    withContext(Dispatchers.IO) {
      if (VERSION_MANIFEST_URL.isBlank()) {
        return@withContext UpdateCheckResult.Error(
          message =
            "Las actualizaciones automáticas de Inti Chakras aún no están configuradas en un repositorio propio.",
          fallbackUrl = "",
        )
      }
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

          if (remoteCode > BuildConfig.VERSION_CODE && apkUrl.isNotBlank()) {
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
