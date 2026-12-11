package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.example.ai.ensureFirebaseAndAppCheck
import com.example.model.IntroVoiceKey
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.generationConfig
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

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
 * Provides soothing Spanish meditation intro voice clips at session start:
 * 1) If the user imported their own real human audio recording (MP3/WAV/M4A), plays it offline.
 * 2) When Firebase is configured in the APK, generates and caches a natural warm voice using
 *    Firebase AI Logic (`gemini-3.1-flash-tts-preview`) for instant offline replay thereafter.
 * 3) When an external build (e.g., GitHub Actions without `google-services.json`) has no
 *    Firebase configuration bundled, automatically uses Android's highest-quality local Spanish
 *    voice tuned to slow, warm meditative pacing with gentle breathing pauses — zero user setup.
 */
class SessionIntroVoiceManager(private val context: Context) {

  private val cacheDir: File
    get() = File(context.filesDir, "intro_voices").apply { if (!exists()) mkdirs() }

  private val customIntroFile: File
    get() = File(cacheDir, "custom_intro_voice.audio")

  @Volatile
  private var cachedTtsModel: GenerativeModel? = null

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

  private fun getOrCreateTtsModel(): GenerativeModel? {
    cachedTtsModel?.let { return it }
    val firebaseApp = ensureFirebaseAndAppCheck(context) ?: return null
    val model =
      Firebase.ai(app = firebaseApp).generativeModel(
        modelName = "gemini-3.1-flash-tts-preview",
        generationConfig =
          generationConfig {
            responseModalities = listOf(ResponseModality.AUDIO)
          },
      )
    cachedTtsModel = model
    return model
  }

  /**
   * Resolves the best ready-to-play intro voice source for [key]:
   * - User's custom real human audio if imported
   * - Cached Gemini AI WAV if already generated
   * - Fresh Gemini 3.1 Flash TTS synthesis if Firebase is configured in this APK
   * - Automatic local soothing Spanish meditation voice if Firebase is not bundled in this build
   */
  suspend fun prepareIntroVoice(key: IntroVoiceKey): Result<PreparedIntroVoice> =
    withContext(Dispatchers.IO) {
      if (hasCustomIntroAudio()) {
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

      val model = getOrCreateTtsModel()
      if (model == null) {
        // APK was compiled without google-services.json (e.g., external GitHub Actions build).
        // Activate the local soothing meditation voice automatically with zero user setup.
        Log.w(TAG, "Firebase not configured in this APK build; activating automatic local meditation voice.")
        return@withContext Result.success(PreparedIntroVoice.LocalMeditationSpeech(key))
      }

      try {
        val prompt =
          "Habla en español latinoamericano con una voz humana femenina muy cálida, dulce, " +
            "susurrante, pausada y profundamente relajante, como una maestra experta en " +
            "meditación guiada y sanación holística. Respeta las pausas con serenidad y " +
            "ternura. Lee únicamente el siguiente mensaje exacto, sin añadir ni quitar palabras:\n\n" +
            key.spokenScript

        val response =
          withTimeout(TTS_TIMEOUT_MS) {
            model.generateContent(prompt)
          }

        val audioParts =
          response.candidates
            .firstOrNull()
            ?.content
            ?.parts
            ?.filterIsInstance<InlineDataPart>()
            ?.filter { it.mimeType.startsWith("audio/", ignoreCase = true) && it.inlineData.isNotEmpty() }
            .orEmpty()

        if (audioParts.isEmpty()) {
          val msg = "No se recibió audio de voz guía. Intenta nuevamente con conexión a internet."
          Log.e(TAG, "Gemini TTS returned no audio inline parts for ${key.name}")
          return@withContext Result.failure(IllegalStateException(msg))
        }

        val mimeType = audioParts.first().mimeType
        val combinedBytes =
          ByteArrayOutputStream().use { out ->
            audioParts.forEach { out.write(it.inlineData) }
            out.toByteArray()
          }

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
        Log.e(TAG, "Gemini TTS timed out for ${key.name}", e)
        Result.failure(Exception("La voz guía tardó demasiado en prepararse. Verifica tu conexión."))
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Gemini TTS failed for ${key.name}", e)
        Result.failure(
          Exception(e.localizedMessage ?: "No se pudo generar la voz guía en este momento.")
        )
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

    val engine = initTtsEngine(null) ?: initTtsEngine("com.google.android.tts")
    if (engine != null) {
      localTts = engine
      localTtsReady = true
    }
    return engine
  }

  private fun configureSoothingSpanishVoice(tts: TextToSpeech) {
    runCatching {
      tts.setAudioAttributes(
        AudioAttributes.Builder()
          .setUsage(AudioAttributes.USAGE_MEDIA)
          .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
          .build()
      )

      val bestVoice = selectBestSoothingSpanishVoice(tts)
      if (bestVoice != null) {
        tts.voice = bestVoice
        Log.d(TAG, "Selected soothing local Spanish voice: ${bestVoice.name} (quality=${bestVoice.quality})")
      } else {
        val preferredLocales =
          listOf(
            Locale.forLanguageTag("es-MX"),
            Locale.forLanguageTag("es-US"),
            Locale.forLanguageTag("es-ES"),
          )
        for (locale in preferredLocales) {
          val res = tts.setLanguage(locale)
          if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
            break
          }
        }
      }

      // Slow, gentle, serene cadence — distinctly warmer and calmer than default GPS voice.
      tts.setSpeechRate(0.76f)
      tts.setPitch(0.92f)
    }.onFailure {
      Log.w(TAG, "Could not apply custom voice tuning to local TTS", it)
    }
  }

  private fun selectBestSoothingSpanishVoice(tts: TextToSpeech): Voice? {
    val spanishVoices =
      runCatching { tts.voices }
        .getOrNull()
        .orEmpty()
        .filter { voice ->
          voice.locale?.language.equals("es", ignoreCase = true) &&
            !voice.features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
        }
    if (spanishVoices.isEmpty()) return null

    val femaleHints = listOf("sfb", "eef", "sfs", "esd", "esf", "f00", "female", "paulina", "monica", "elena", "laura", "sabina", "dalia", "paloma", "ana")
    val maleHints = listOf("male", "jorge", "diego", "carlos", "sfd", "esb", "m00", "antonio", "raul")
    val latamCountries = setOf("MX", "CO", "US", "AR", "PE", "CL", "EC", "VE")

    return spanishVoices.maxByOrNull { voice ->
      val lowerName = voice.name.lowercase()
      var score = 0
      score +=
        when {
          voice.quality >= Voice.QUALITY_VERY_HIGH -> 45
          voice.quality >= Voice.QUALITY_HIGH -> 30
          voice.quality >= Voice.QUALITY_NORMAL -> 10
          else -> -25
        }
      if (!voice.isNetworkConnectionRequired) score += 20
      if (femaleHints.any { it in lowerName }) score += 22
      if (maleHints.any { it in lowerName }) score -= 25
      if (voice.locale?.country?.uppercase() in latamCountries) score += 10
      else if (voice.locale?.country?.equals("ES", ignoreCase = true) == true) score += 6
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
    stop()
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
          .split(Regex("(\\.\\.\\.|\\.)"))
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
          val pauseMs = if (index == phrases.lastIndex - 1) 950L else 680L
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
            stop()
            onCompleted()
          }
          setOnErrorListener { _, _, _ ->
            isPaused = false
            stop()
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
      stop()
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
    // Local TTS cannot resume mid-sentence cleanly, so stop it calmly on pause.
    stopLocalTtsOnly()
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

  fun stop() {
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
