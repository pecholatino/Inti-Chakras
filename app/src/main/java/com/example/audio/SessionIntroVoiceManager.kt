package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

private const val TAG = "SessionIntroVoice"
private const val TTS_TIMEOUT_MS = 40_000L

sealed interface IntroVoiceUiState {
  data object Idle : IntroVoiceUiState
  data object Preparing : IntroVoiceUiState
  data object Speaking : IntroVoiceUiState
  data class Error(val message: String) : IntroVoiceUiState
}

/**
 * Generates and caches natural, deeply soothing Spanish meditation intro voice clips
 * using Firebase AI Logic (`gemini-3.1-flash-tts-preview`), completely avoiding robotic
 * synthetic voices. Once synthesized for a sound mode, the WAV file is cached locally
 * so subsequent sessions start speaking instantaneously even offline.
 */
class SessionIntroVoiceManager(private val context: Context) {

  private val cacheDir: File
    get() = File(context.filesDir, "intro_voices").apply { if (!exists()) mkdirs() }

  @Volatile
  private var cachedTtsModel: GenerativeModel? = null

  private fun getOrCreateTtsModel(): GenerativeModel {
    cachedTtsModel?.let { return it }
    val firebaseApp =
      ensureFirebaseAndAppCheck(context)
        ?: throw IllegalStateException(
          "No se pudo iniciar el motor de voz automáticamente. Verifica la configuración de Firebase de la compilación."
        )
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

  private var mediaPlayer: MediaPlayer? = null
  private var isPaused: Boolean = false

  fun cachedFile(key: IntroVoiceKey): File = File(cacheDir, key.cacheFileName)

  fun hasCachedVoice(key: IntroVoiceKey): Boolean {
    val file = cachedFile(key)
    return file.exists() && file.length() > 1024L
  }

  /**
   * Returns a ready-to-play local WAV/audio file for [key], synthesizing via Gemini 3.1 Flash TTS
   * on first use and caching locally for instant offline replay thereafter.
   */
  suspend fun ensureVoiceFile(key: IntroVoiceKey): Result<File> =
    withContext(Dispatchers.IO) {
      val target = cachedFile(key)
      if (target.exists() && target.length() > 1024L) {
        return@withContext Result.success(target)
      }

      try {
        val model = getOrCreateTtsModel()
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
        Result.success(target)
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

  fun stop() {
    isPaused = false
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
