package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.example.model.IntroVoiceKey
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "SessionIntroVoice"
private const val TTS_TIMEOUT_MS = 40_000L
private const val LOCAL_TTS_INIT_TIMEOUT_MS = 6_000L

sealed interface IntroVoiceUiState {
  data object Idle : IntroVoiceUiState
  data object Preparing : IntroVoiceUiState
  data class Speaking(val detail: String = "Escuchando voz guía relajante...") : IntroVoiceUiState
  data class Error(val message: String) : IntroVoiceUiState
}

sealed interface PreparedIntroVoice {
  data class AudioFile(val file: File, val sourceLabel: String) : PreparedIntroVoice
  data class LocalMeditationSpeech(val key: IntroVoiceKey) : PreparedIntroVoice
}

/**
 * Provides warm, human-sounding Spanish meditation intro & closing voice clips:
 * 1) If the user recorded/imported their own human audio (MP3/WAV/M4A), plays it offline.
 * 2) When online with `GEMINI_API_KEY`, synthesizes a natural human female therapist voice via
 *    Gemini TTS (`gemini-2.5-flash-preview-tts` + `speechConfig` voice `"Aoede"`) and caches WAV
 *    locally for instant offline replay thereafter.
 * 3) When offline without cached WAV, uses Android's highest-quality Spanish neural voice with
 *    native un-shifted pitch (`1.0f`) and full-sentence prosody — avoiding robotic artifacts.
 */
class SessionIntroVoiceManager(private val context: Context) {

  private val cacheDir: File
    get() = File(context.filesDir, "intro_voices").apply { if (!exists()) mkdirs() }

  private val customIntroFile: File
    get() = File(cacheDir, "custom_intro_voice.audio")

  private val httpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(35, TimeUnit.SECONDS)
      .writeTimeout(15, TimeUnit.SECONDS)
      .build()
  }

  private var mediaPlayer: MediaPlayer? = null
  private var isPaused: Boolean = false

  private val mainHandler = Handler(Looper.getMainLooper())

  @Volatile
  private var localTts: TextToSpeech? = null
  @Volatile
  private var localTtsReady: Boolean = false
  @Volatile
  private var activeFinalUtteranceId: String? = null
  @Volatile
  private var localTtsOnCompleted: (() -> Unit)? = null
  @Volatile
  private var localTtsOnError: ((String) -> Unit)? = null
  @Volatile
  private var activeAwaitDeferred: CompletableDeferred<Boolean>? = null

  fun cachedFile(key: IntroVoiceKey): File = File(cacheDir, key.cacheFileName)

  fun hasCachedVoice(key: IntroVoiceKey): Boolean {
    val file = cachedFile(key)
    return file.exists() && file.length() > 1024L
  }

  fun hasCustomIntroAudio(): Boolean {
    val file = customIntroFile
    return file.exists() && file.length() > 1024L
  }

  suspend fun importCustomIntroAudio(uri: Uri): Result<File> =
    withContext(Dispatchers.IO) {
      runCatching {
        val target = customIntroFile
        val temp = File(cacheDir, "custom_intro_voice.tmp")
        context.contentResolver.openInputStream(uri)?.use { input ->
          FileOutputStream(temp).use { output ->
            input.copyTo(output)
            output.flush()
          }
        } ?: throw IllegalStateException("No se pudo leer el archivo de audio seleccionado.")

        if (temp.length() <= 1024L) {
          temp.delete()
          throw IllegalStateException("El archivo de audio está vacío o es demasiado corto.")
        }
        if (target.exists()) target.delete()
        if (!temp.renameTo(target)) {
          temp.copyTo(target, overwrite = true)
          temp.delete()
        }
        target
      }
    }

  fun deleteCustomIntroAudio(): Boolean {
    stop()
    return !customIntroFile.exists() || customIntroFile.delete()
  }

  private fun fetchGeminiTtsAudioBytes(
    apiKey: String,
    promptText: String,
  ): Pair<String, ByteArray>? {
    val attempts =
      listOf(
        "gemini-2.5-flash-preview-tts" to "Aoede",
        "gemini-2.5-flash-preview-tts" to "Leda",
        "gemini-2.5-pro-preview-tts" to "Aoede",
      )
    for ((modelName, voiceName) in attempts) {
      val speechConfig =
        JSONObject().put(
          "voiceConfig",
          JSONObject().put(
            "prebuiltVoiceConfig",
            JSONObject().put("voiceName", voiceName),
          ),
        )
      val payload =
        JSONObject()
          .put(
            "contents",
            JSONArray().put(
              JSONObject()
                .put("role", "user")
                .put("parts", JSONArray().put(JSONObject().put("text", promptText)))
            ),
          )
          .put(
            "generationConfig",
            JSONObject()
              .put("responseModalities", JSONArray().put("AUDIO"))
              .put("speechConfig", speechConfig),
          )
      val request =
        Request.Builder()
          .url("https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent")
          .addHeader("x-goog-api-key", apiKey)
          .addHeader("Content-Type", "application/json")
          .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
          .build()

      val responsePair =
        runCatching {
          httpClient.newCall(request).execute().use { res ->
            res.code to res.body?.string().orEmpty()
          }
        }.getOrNull() ?: continue

      val (code, bodyStr) = responsePair
      if (code !in 200..299 || bodyStr.isBlank()) {
        Log.w(TAG, "Gemini TTS $modelName ($voiceName) HTTP $code; trying fallback")
        continue
      }

      val parts =
        runCatching {
          JSONObject(bodyStr)
            .optJSONArray("candidates")
            ?.optJSONObject(0)
            ?.optJSONObject("content")
            ?.optJSONArray("parts")
        }.getOrNull() ?: continue

      val out = ByteArrayOutputStream()
      var mimeType = "audio/L16;rate=24000"
      for (i in 0 until parts.length()) {
        val inline = parts.optJSONObject(i)?.optJSONObject("inlineData") ?: continue
        val m = inline.optString("mimeType")
        val b64 = inline.optString("data")
        if (m.startsWith("audio/", ignoreCase = true) && b64.isNotBlank()) {
          mimeType = m
          runCatching { Base64.decode(b64, Base64.DEFAULT) }
            .getOrNull()
            ?.let { out.write(it) }
        }
      }
      val bytes = out.toByteArray()
      if (bytes.isNotEmpty()) {
        return mimeType to bytes
      }
    }
    return null
  }

  /**
   * Resolves the best ready-to-play intro voice source for [key]:
   * - User's custom real human audio if imported
   * - Cached Gemini AI WAV if already generated
   * - Fresh Gemini TTS synthesis via `BuildConfig.GEMINI_API_KEY` when available online
   * - Automatic local soothing Spanish meditation voice if offline or key unavailable
   */
  suspend fun prepareIntroVoice(key: IntroVoiceKey): Result<PreparedIntroVoice> =
    withContext(Dispatchers.IO) {
      if (key != IntroVoiceKey.SESSION_CLOSING && hasCustomIntroAudio()) {
        return@withContext Result.success(
          PreparedIntroVoice.AudioFile(
            file = customIntroFile,
            sourceLabel = "Tu audio guía personalizado...",
          )
        )
      }

      val target = cachedFile(key)
      if (target.exists() && target.length() > 1024L) {
        return@withContext Result.success(
          PreparedIntroVoice.AudioFile(
            file = target,
            sourceLabel = "Escuchando voz guía relajante...",
          )
        )
      }

      val apiKey = BuildConfig.GEMINI_API_KEY.trim()
      if (apiKey.isEmpty() || apiKey == "GEMINI_API_KEY_DEFAULT_VALUE" || !isInternetAvailable()) {
        Log.d(TAG, "Using local Spanish meditation voice (offline or no GEMINI_API_KEY).")
        return@withContext Result.success(PreparedIntroVoice.LocalMeditationSpeech(key))
      }

      try {
        val styleNote =
          if (key == IntroVoiceKey.SESSION_CLOSING) {
            "Audio Style: Voz humana femenina latinoamericana real, muy cálida, dulce, " +
              "serena y reconfortante, como una terapeuta holística cerrando una sesión con ternura. " +
              "Entonación orgánica con pausas suaves para respirar, nada robótica ni rígida."
          } else {
            "Audio Style: Voz humana femenina latinoamericana real, cálida, cercana, dulce y " +
              "profundamente relajante, como una maestra de meditación guiando en consulta. " +
              "Habla con ritmo pausado, respiración natural y serenidad, sin tono de locutor ni robótico."
          }
        val prompt =
          "$styleNote\nLee exactamente el siguiente texto en español sin añadir ni cambiar palabras:\n\n" +
            key.spokenScript

        val audioPair =
          withTimeout(TTS_TIMEOUT_MS) {
            fetchGeminiTtsAudioBytes(apiKey, prompt)
          }

        if (audioPair == null) {
          Log.w(TAG, "Gemini TTS returned no audio; falling back seamlessly to local meditation speech")
          return@withContext Result.success(PreparedIntroVoice.LocalMeditationSpeech(key))
        }

        val (mimeType, combinedBytes) = audioPair
        val finalBytes =
          if (isRawPcmMime(mimeType)) {
            val sampleRate = parseSampleRate(mimeType) ?: 24000
            wrapPcmAsWav(combinedBytes, sampleRate = sampleRate, channels = 1, bitsPerSample = 16)
          } else {
            combinedBytes
          }

        val tempFile = File(cacheDir, "${key.cacheFileName}.tmp")
        FileOutputStream(tempFile).use { fos ->
          fos.write(finalBytes)
          fos.flush()
        }
        if (target.exists()) target.delete()
        if (!tempFile.renameTo(target)) {
          tempFile.copyTo(target, overwrite = true)
          tempFile.delete()
        }

        Log.d(TAG, "Cached Gemini TTS intro voice ${key.cacheFileName} (${target.length()} bytes, mime=$mimeType)")
        Result.success(
          PreparedIntroVoice.AudioFile(
            file = target,
            sourceLabel = "Escuchando voz guía relajante...",
          )
        )
      } catch (e: TimeoutCancellationException) {
        Log.w(TAG, "Gemini TTS timed out for ${key.name}; falling back to local meditation speech", e)
        Result.success(PreparedIntroVoice.LocalMeditationSpeech(key))
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.w(TAG, "Gemini TTS failed for ${key.name}; falling back to local meditation speech", e)
        Result.success(PreparedIntroVoice.LocalMeditationSpeech(key))
      }
    }

  suspend fun playPrepared(
    prepared: PreparedIntroVoice,
    volume: Float = 0.96f,
    onStarted: (String) -> Unit = {},
    onCompleted: () -> Unit = {},
    onError: (String) -> Unit = {},
  ) {
    when (prepared) {
      is PreparedIntroVoice.AudioFile -> {
        withContext(Dispatchers.Main) {
          onStarted(prepared.sourceLabel)
          playFile(
            file = prepared.file,
            volume = volume,
            onCompleted = onCompleted,
            onError = onError,
          )
        }
      }

      is PreparedIntroVoice.LocalMeditationSpeech -> {
        playLocalMeditationVoice(
          key = prepared.key,
          volume = volume,
          onStarted = { onStarted("Voz guía serena local activa...") },
          onCompleted = onCompleted,
          onError = onError,
        )
      }
    }
  }

  /**
   * Plays [prepared] intro voice and suspends until it finishes naturally (or is stopped/cancelled).
   */
  suspend fun playPreparedAndAwait(
    prepared: PreparedIntroVoice,
    volume: Float = 1.0f,
    onStarted: (String) -> Unit = {},
    onError: (String) -> Unit = {},
  ): Boolean {
    // Cancel any previous playback BEFORE registering the new awaitable deferred
    stop()
    val deferred = CompletableDeferred<Boolean>()
    activeAwaitDeferred = deferred
    when (prepared) {
      is PreparedIntroVoice.AudioFile -> {
        withContext(Dispatchers.Main) {
          onStarted(prepared.sourceLabel)
          playFileInternal(
            file = prepared.file,
            volume = volume,
            onCompleted = { deferred.complete(true) },
            onError = { err ->
              onError(err)
              deferred.complete(false)
            },
          )
        }
      }
      is PreparedIntroVoice.LocalMeditationSpeech -> {
        playLocalMeditationVoice(
          key = prepared.key,
          volume = volume,
          onStarted = { onStarted("Voz guía serena local activa...") },
          onCompleted = { deferred.complete(true) },
          onError = { err ->
            onError(err)
            deferred.complete(false)
          },
        )
      }
    }
    return try {
      deferred.await()
    } finally {
      if (activeAwaitDeferred === deferred) {
        activeAwaitDeferred = null
      }
      if (!deferred.isCompleted) {
        stopPlaybackEnginesOnly()
      }
    }
  }

  private suspend fun initTtsEngine(enginePackage: String? = null): TextToSpeech? =
    withContext(Dispatchers.Main) {
      val statusDeferred = CompletableDeferred<Int>()
      val engine =
        runCatching {
          if (enginePackage == null) {
            TextToSpeech(context.applicationContext) { status ->
              statusDeferred.complete(status)
            }
          } else {
            TextToSpeech(
              context.applicationContext,
              { status -> statusDeferred.complete(status) },
              enginePackage,
            )
          }
        }.getOrNull() ?: return@withContext null

      val status = withTimeoutOrNull(LOCAL_TTS_INIT_TIMEOUT_MS) { statusDeferred.await() }
      if (status == TextToSpeech.SUCCESS) {
        configureSoothingSpanishVoice(engine)
        engine
      } else {
        runCatching { engine.shutdown() }
        null
      }
    }

  private suspend fun ensureLocalTts(): TextToSpeech? {
    val existing = localTts
    if (existing != null && localTtsReady) return existing

    // Prefer Google Speech Services (com.google.android.tts) first for natural neural female
    // Spanish voices instead of robotic OEM defaults; fall back to system default if unavailable.
    val googleEngine = initTtsEngine("com.google.android.tts")
    val engine =
      if (googleEngine != null && hasAnySpanishVoice(googleEngine)) {
        googleEngine
      } else {
        runCatching { googleEngine?.shutdown() }
        initTtsEngine(null)
      }
    if (engine != null) {
      localTts = engine
      localTtsReady = true
    }
    return engine
  }

  private fun hasAnySpanishVoice(tts: TextToSpeech): Boolean {
    val voices = runCatching { tts.voices }.getOrNull().orEmpty()
    if (voices.any { it.locale?.language.equals("es", ignoreCase = true) }) return true
    val avail = runCatching { tts.isLanguageAvailable(Locale.forLanguageTag("es-US")) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
    return avail >= TextToSpeech.LANG_AVAILABLE
  }

  private fun isInternetAvailable(): Boolean =
    runCatching {
      val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        ?: return false
      val network = cm.activeNetwork ?: return false
      val caps = cm.getNetworkCapabilities(network) ?: return false
      caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }.getOrDefault(false)

  private fun configureSoothingSpanishVoice(tts: TextToSpeech) {
    runCatching {
      tts.setAudioAttributes(
        AudioAttributes.Builder()
          .setUsage(AudioAttributes.USAGE_MEDIA)
          .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
          .build()
      )

      val bestVoice = selectBestSoothingSpanishVoice(tts, allowNetwork = isInternetAvailable())
      if (bestVoice != null) {
        runCatching { tts.setLanguage(bestVoice.locale) }
        tts.voice = bestVoice
        Log.d(
          TAG,
          "Selected female Spanish voice: ${bestVoice.name} (quality=${bestVoice.quality}, network=${bestVoice.isNetworkConnectionRequired})",
        )
      } else {
        val preferredLocales =
          listOf(
            Locale.forLanguageTag("es-US"),
            Locale.forLanguageTag("es-MX"),
            Locale.forLanguageTag("es-ES"),
          )
        for (locale in preferredLocales) {
          val res = tts.setLanguage(locale)
          if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
            break
          }
        }
      }

      // Preserve native un-shifted pitch (1.0f) and smooth calm rate (0.92f) so Android TTS
      // stays natural and never introduces metallic/robotic pitch-shifting artifacts.
      tts.setSpeechRate(0.92f)
      tts.setPitch(1.0f)
    }.onFailure {
      Log.w(TAG, "Could not apply custom voice tuning to local TTS", it)
    }
  }

  private fun selectBestSoothingSpanishVoice(
    tts: TextToSpeech,
    allowNetwork: Boolean,
  ): Voice? {
    val allSpanishVoices =
      runCatching { tts.voices }
        .getOrNull()
        .orEmpty()
        .filter { voice ->
          voice.locale?.language.equals("es", ignoreCase = true) &&
            !voice.features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
        }
    if (allSpanishVoices.isEmpty()) return null

    val usableVoices =
      if (allowNetwork) {
        allSpanishVoices
      } else {
        allSpanishVoices.filter { !it.isNetworkConnectionRequired }.ifEmpty { allSpanishVoices }
      }

    // Verified Google Android TTS (com.google.android.tts) female Spanish voice IDs:
    // es-US: sfb (warm LatAm female), esf (soft LatAm female)
    // es-ES: eea (soft female), eec (warm female), eee (gentle female), ana (female)
    val confirmedGoogleFemaleIds = listOf("-x-sfb", "-x-esf", "-x-eea", "-x-eec", "-x-eee", "-x-ana")
    val otherFemaleHints =
      listOf(
        "smtf", "f00", "f01", "f02", "smtl01", "smtl02", "female", "mujer",
        "paulina", "monica", "elena", "laura", "sabina", "dalia", "paloma",
        "lucia", "sofia", "carmen", "marisol", "isabella", "valentina", "camila", "maria",
      )
    // Verified MALE voice IDs (including Google es-us-x-esd / esc / sfd and es-es-x-eeb / eed / eef)
    val confirmedMaleHints =
      listOf(
        "-x-esd", "-x-esc", "-x-sfd", "-x-sfe", "-x-eeb", "-x-eed", "-x-eef",
        "smtm", "m00", "m01", "m02", "male", "hombre",
        "jorge", "diego", "carlos", "antonio", "raul", "miguel", "pablo", "mateo", "enrique", "sergio", "alvaro",
      )
    val latamCountries = setOf("US", "MX", "CO", "AR", "PE", "CL", "EC", "VE")

    return usableVoices.maxByOrNull { voice ->
      val lowerName = voice.name.lowercase()
      val lowerFeatures = voice.features.orEmpty().joinToString(" ").lowercase()
      val combined = "$lowerName $lowerFeatures"

      var score = 0

      // Strongly prioritize confirmed female voices and strictly reject male voices
      val isConfirmedMale =
        confirmedMaleHints.any { hint ->
          if (hint == "male") {
            // Avoid matching "female" when checking for "male"
            Regex("(?<!fe)\\bmale\\b").containsMatchIn(combined)
          } else {
            hint in combined
          }
        }
      val isGoogleFemale = confirmedGoogleFemaleIds.any { it in lowerName }
      val isOtherFemale = otherFemaleHints.any { it in combined }

      when {
        isConfirmedMale -> score -= 400
        isGoogleFemale -> score += 160
        isOtherFemale -> score += 100
      }

      // Avoid generic legacy/robotic fallback packs
      if (
        lowerName.endsWith("-language") ||
          "compact" in lowerName ||
          "espeak" in lowerName ||
          "pico" in lowerName
      ) {
        score -= 120
      }

      // Favor Google's HD Neural/WaveNet network female voices when online (far smoother than local)
      if (allowNetwork && voice.isNetworkConnectionRequired && (isGoogleFemale || isOtherFemale)) {
        score += 45
      } else if (!allowNetwork && !voice.isNetworkConnectionRequired) {
        score += 35
      }

      // Prefer specific smoothest female voices first: es-us-x-sfb / es-us-x-esf / es-es-x-eea
      if ("-x-sfb" in lowerName) score += 28
      else if ("-x-esf" in lowerName) score += 26
      else if ("-x-eea" in lowerName) score += 22
      else if ("-x-eec" in lowerName) score += 18

      score +=
        when {
          voice.quality >= Voice.QUALITY_VERY_HIGH -> 35
          voice.quality >= Voice.QUALITY_HIGH -> 25
          voice.quality >= Voice.QUALITY_NORMAL -> 10
          else -> -30
        }

      if (voice.locale?.country?.uppercase() in latamCountries) score += 12
      else if (voice.locale?.country?.equals("ES", ignoreCase = true) == true) score += 8

      score
    }
  }

  private suspend fun playLocalMeditationVoice(
    key: IntroVoiceKey,
    volume: Float,
    onStarted: () -> Unit,
    onCompleted: () -> Unit,
    onError: (String) -> Unit,
  ) {
    stopPlaybackEnginesOnly()
    val tts = ensureLocalTts()
    if (tts == null) {
      withContext(Dispatchers.Main) {
        onError("No se encontró motor de voz instalado en el teléfono. Puedes cargar tu propio audio MP3.")
      }
      return
    }

    withContext(Dispatchers.Main) {
      configureSoothingSpanishVoice(tts)
      val phrases =
        key.spokenScript
          .replace("...", ", ")
          .split(Regex("[.!?]+"))
          .map { it.trim() }
          .filter { it.isNotEmpty() }

      if (phrases.isEmpty()) {
        onCompleted()
        return@withContext
      }

      val batchId = UUID.randomUUID().toString()
      val finalId = "${batchId}_phrase_${phrases.lastIndex}"
      activeFinalUtteranceId = finalId
      localTtsOnCompleted = onCompleted
      localTtsOnError = onError

      tts.setOnUtteranceProgressListener(
        object : UtteranceProgressListener() {
          override fun onStart(utteranceId: String?) {}

          override fun onDone(utteranceId: String?) {
            if (utteranceId == activeFinalUtteranceId) {
              activeFinalUtteranceId = null
              val callback = localTtsOnCompleted
              localTtsOnCompleted = null
              localTtsOnError = null
              mainHandler.post { callback?.invoke() }
            }
          }

          @Deprecated("Deprecated in Java")
          override fun onError(utteranceId: String?) {
            if (activeFinalUtteranceId != null) {
              activeFinalUtteranceId = null
              val callback = localTtsOnError
              localTtsOnCompleted = null
              localTtsOnError = null
              mainHandler.post { callback?.invoke("No se pudo reproducir la voz guía local.") }
            }
          }

          override fun onError(utteranceId: String?, errorCode: Int) {
            if (activeFinalUtteranceId != null) {
              activeFinalUtteranceId = null
              val callback = localTtsOnError
              localTtsOnCompleted = null
              localTtsOnError = null
              mainHandler.post { callback?.invoke("No se pudo reproducir la voz guía local.") }
            }
          }
        }
      )

      val params =
        Bundle().apply {
          putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume.coerceIn(0.2f, 1.0f))
        }

      onStarted()
      phrases.forEachIndexed { index, phrase ->
        val mode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        val utteranceId = "${batchId}_phrase_$index"
        tts.speak(phrase, mode, params, utteranceId)
        if (index < phrases.lastIndex) {
          val pauseMs = if (index == phrases.lastIndex - 1) 750L else 480L
          tts.playSilentUtterance(pauseMs, TextToSpeech.QUEUE_ADD, "${batchId}_pause_$index")
        }
      }
    }
  }

  fun playFile(
    file: File,
    volume: Float = 0.96f,
    onCompleted: () -> Unit = {},
    onError: (String) -> Unit = {},
  ) {
    stop()
    playFileInternal(
      file = file,
      volume = volume,
      onCompleted = onCompleted,
      onError = onError,
    )
  }

  private fun playFileInternal(
    file: File,
    volume: Float = 0.96f,
    onCompleted: () -> Unit = {},
    onError: (String) -> Unit = {},
  ) {
    stopPlaybackEnginesOnly()
    if (!file.exists() || file.length() <= 1024L) {
      onError("Archivo de voz guía no disponible.")
      return
    }
    try {
      val mp =
        MediaPlayer().apply {
          setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_MEDIA)
              .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
              .build()
          )
          setDataSource(file.absolutePath)
          setVolume(volume, volume)
          setOnCompletionListener {
            isPaused = false
            stopPlaybackEnginesOnly()
            onCompleted()
          }
          setOnErrorListener { _, _, _ ->
            isPaused = false
            stopPlaybackEnginesOnly()
            onError("No se pudo reproducir la voz guía.")
            true
          }
          prepare()
          start()
        }
      mediaPlayer = mp
      isPaused = false
    } catch (e: Exception) {
      Log.e(TAG, "MediaPlayer failed for intro voice", e)
      stopPlaybackEnginesOnly()
      onError("Error al reproducir la voz guía.")
    }
  }

  fun pause() {
    runCatching {
      mediaPlayer?.let { mp ->
        if (mp.isPlaying) {
          mp.pause()
          isPaused = true
        }
      }
    }
    // Local TTS cannot resume mid-sentence cleanly; if local TTS was active, complete await cleanly
    if (activeFinalUtteranceId != null) {
      stopLocalTtsOnly()
      val pending = activeAwaitDeferred
      if (pending != null && !pending.isCompleted) {
        pending.complete(false)
      }
    }
  }

  fun resume() {
    runCatching {
      mediaPlayer?.let { mp ->
        if (isPaused) {
          mp.start()
          isPaused = false
        }
      }
    }
  }

  private fun stopLocalTtsOnly() {
    activeFinalUtteranceId = null
    localTtsOnCompleted = null
    localTtsOnError = null
    runCatching {
      localTts?.stop()
    }
  }

  private fun stopPlaybackEnginesOnly() {
    isPaused = false
    stopLocalTtsOnly()
    runCatching {
      mediaPlayer?.let { mp ->
        if (mp.isPlaying) mp.stop()
        mp.reset()
        mp.release()
      }
    }
    mediaPlayer = null
  }

  fun stop() {
    val pending = activeAwaitDeferred
    activeAwaitDeferred = null
    if (pending != null && !pending.isCompleted) {
      pending.complete(false)
    }
    stopPlaybackEnginesOnly()
  }

  fun release() {
    stop()
    runCatching {
      localTts?.shutdown()
    }
    localTts = null
    localTtsReady = false
  }

  private fun isRawPcmMime(mimeType: String): Boolean {
    val lower = mimeType.lowercase()
    return lower.contains("pcm") || lower.contains("l16")
  }

  private fun parseSampleRate(mimeType: String): Int? {
    val match = Regex("rate=(\\d+)", RegexOption.IGNORE_CASE).find(mimeType)
    return match?.groupValues?.getOrNull(1)?.toIntOrNull()
  }

  private fun wrapPcmAsWav(
    pcmData: ByteArray,
    sampleRate: Int,
    channels: Int,
    bitsPerSample: Int,
  ): ByteArray {
    val byteRate = sampleRate * channels * bitsPerSample / 8
    val blockAlign = channels * bitsPerSample / 8
    val dataSize = pcmData.size
    val chunkSize = 36 + dataSize

    val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
    header.put("RIFF".toByteArray(Charsets.US_ASCII))
    header.putInt(chunkSize)
    header.put("WAVE".toByteArray(Charsets.US_ASCII))
    header.put("fmt ".toByteArray(Charsets.US_ASCII))
    header.putInt(16) // PCM subchunk size
    header.putShort(1.toShort()) // AudioFormat = PCM
    header.putShort(channels.toShort())
    header.putInt(sampleRate)
    header.putInt(byteRate)
    header.putShort(blockAlign.toShort())
    header.putShort(bitsPerSample.toShort())
    header.put("data".toByteArray(Charsets.US_ASCII))
    header.putInt(dataSize)

    return ByteArray(44 + dataSize).apply {
      System.arraycopy(header.array(), 0, this, 0, 44)
      System.arraycopy(pcmData, 0, this, 44, dataSize)
    }
  }
}
