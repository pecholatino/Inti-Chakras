package com.example.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.log10
import kotlin.math.sqrt

/**
 * Records clean 44.1 kHz 16-bit mono PCM audio via [AudioRecord] and automatically processes
 * the recording on stop using [AudioDspProcessor]:
 * - Detects real voice start and end above -40 dB (after DC removal + 75 Hz high-pass)
 * - Trims leading/trailing silences with natural breathing margins
 * - Upward-normalizes quiet voice recordings toward ~-14 dBFS with soft limiting
 * - Applies smooth cosine fade-in at the start and fade-out ONLY at the detected real end
 * - Saves a clean standard WAV file ready for zero-gap solo playback
 */
class VoiceRecorderManager(private val context: Context) {

  private val sampleRate = 44100
  private val audioManager: AudioManager by lazy {
    context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
  }
  private var focusRequest: AudioFocusRequest? = null

  @Volatile private var isRecordingFlag: Boolean = false
  @Volatile private var latestAmplitude: Float = 0f
  @Volatile private var heldPeakAmplitude: Float = 0f

  private var audioRecord: AudioRecord? = null
  private var captureThread: Thread? = null
  private var pcmBufferStream: ByteArrayOutputStream? = null
  private var targetOutputFile: File? = null

  @Volatile var lastTrimResult: AudioTrimResult? = null
    private set

  @SuppressLint("MissingPermission")
  fun startRecording(outputFile: File): Result<Unit> {
    stopAndRelease()
    return runCatching {
      outputFile.parentFile?.mkdirs()
      if (outputFile.exists()) outputFile.delete()

      requestAudioFocus()

      val minBufBytes =
        AudioRecord.getMinBufferSize(
          sampleRate,
          AudioFormat.CHANNEL_IN_MONO,
          AudioFormat.ENCODING_PCM_16BIT,
        )
      require(minBufBytes > 0) { "No se pudo inicializar el micrófono en este dispositivo." }
      val bufferBytes = maxOf(minBufBytes * 2, sampleRate / 5 * 2)

      val ar =
        AudioRecord(
          MediaRecorder.AudioSource.MIC,
          sampleRate,
          AudioFormat.CHANNEL_IN_MONO,
          AudioFormat.ENCODING_PCM_16BIT,
          bufferBytes,
        )
      if (ar.state != AudioRecord.STATE_INITIALIZED) {
        runCatching { ar.release() }
        abandonAudioFocus()
        throw IllegalStateException("No se pudo iniciar la grabación de micrófono.")
      }

      val stream = ByteArrayOutputStream(sampleRate * 2 * 10)
      audioRecord = ar
      pcmBufferStream = stream
      targetOutputFile = outputFile
      lastTrimResult = null
      latestAmplitude = MIN_METER_LEVEL
      heldPeakAmplitude = MIN_METER_LEVEL
      isRecordingFlag = true

      ar.startRecording()

      val thread =
        Thread(
          {
            val chunk = ShortArray(2048)
            val byteChunk = ByteArray(chunk.size * 2)
            while (isRecordingFlag) {
              val read = ar.read(chunk, 0, chunk.size)
              if (read > 0) {
                var sum = 0.0
                for (i in 0 until read) {
                  sum += chunk[i].toDouble()
                }
                val mean = sum / read.toDouble()

                var sumSq = 0.0
                for (i in 0 until read) {
                  val centered = chunk[i].toDouble() - mean
                  sumSq += centered * centered
                }
                val rms = sqrt(sumSq / read.toDouble())
                val rawMeter = computeNormalizedVoiceMeter(rms)
                val current = latestAmplitude
                val smoothed =
                  if (rawMeter >= current) {
                    current + (rawMeter - current) * ATTACK_SMOOTHING
                  } else {
                    current + (rawMeter - current) * DECAY_SMOOTHING
                  }.coerceIn(MIN_METER_LEVEL, 1.0f)
                latestAmplitude = smoothed
                if (smoothed > heldPeakAmplitude) {
                  heldPeakAmplitude = smoothed
                }

                ByteBuffer.wrap(byteChunk, 0, read * 2)
                  .order(ByteOrder.LITTLE_ENDIAN)
                  .asShortBuffer()
                  .put(chunk, 0, read)
                synchronized(stream) {
                  stream.write(byteChunk, 0, read * 2)
                }
              }
            }
          },
          "IntiChakras-VoiceCapture",
        )
      captureThread = thread
      thread.start()
    }
  }

  fun getNormalizedAmplitude(): Float {
    if (!isRecordingFlag) return 0f
    val current = latestAmplitude
    val peak = maxOf(current, heldPeakAmplitude)
    heldPeakAmplitude = current
    return peak
  }

  /**
   * Stops capture, detects real start/end above -40 dB, trims silences, normalizes quiet voice
   * levels, applies fade-in and fade-out at the real end, and writes the final WAV file.
   */
  fun stopRecording(): Result<Unit> {
    val ar = audioRecord
    val thread = captureThread
    val stream = pcmBufferStream
    val outFile = targetOutputFile

    isRecordingFlag = false
    audioRecord = null
    captureThread = null
    pcmBufferStream = null
    targetOutputFile = null
    latestAmplitude = 0f
    heldPeakAmplitude = 0f

    return try {
      if (ar != null) {
        runCatching { ar.stop() }
      }
      runCatching { thread?.join(1200L) }
      if (ar != null) {
        runCatching { ar.release() }
      }
      abandonAudioFocus()

      if (stream != null && outFile != null) {
        val rawBytes = synchronized(stream) { stream.toByteArray() }
        val numShorts = rawBytes.size / 2
        if (numShorts > 0) {
          val rawSamples = ShortArray(numShorts)
          ByteBuffer.wrap(rawBytes, 0, numShorts * 2)
            .order(ByteOrder.LITTLE_ENDIAN)
            .asShortBuffer()
            .get(rawSamples)

          val trimmed =
            AudioDspProcessor.trimSilenceAndApplyFades(
              samples = rawSamples,
              sampleRate = sampleRate,
              channels = 1,
              thresholdDb = AudioDspProcessor.DEFAULT_THRESHOLD_DB,
              normalizeVoice = true,
            )
          lastTrimResult = trimmed
          AudioDspProcessor.writeWavFile(
            samples = trimmed.samples,
            sampleRate = trimmed.sampleRate,
            channels = trimmed.channels,
            destFile = outFile,
          )
        }
      }
      Result.success(Unit)
    } catch (t: Throwable) {
      runCatching { ar?.release() }
      abandonAudioFocus()
      Result.failure(t)
    }
  }

  fun stopAndRelease() {
    isRecordingFlag = false
    val ar = audioRecord
    val thread = captureThread
    audioRecord = null
    captureThread = null
    pcmBufferStream = null
    targetOutputFile = null
    latestAmplitude = 0f
    heldPeakAmplitude = 0f
    if (ar != null) {
      runCatching { ar.stop() }
      runCatching { thread?.join(600L) }
      runCatching { ar.release() }
    }
    abandonAudioFocus()
  }

  private fun requestAudioFocus() {
    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val req =
          AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(
              AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
            )
            .build()
        focusRequest = req
        audioManager.requestAudioFocus(req)
      } else {
        @Suppress("DEPRECATION")
        audioManager.requestAudioFocus(
          null,
          AudioManager.STREAM_MUSIC,
          AudioManager.AUDIOFOCUS_GAIN_TRANSIENT,
        )
      }
    }
  }

  private fun abandonAudioFocus() {
    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        focusRequest = null
      } else {
        @Suppress("DEPRECATION")
        audioManager.abandonAudioFocus(null)
      }
    }
  }

  companion object {
    private const val MIN_METER_LEVEL: Float = 0.04f
    private const val METER_FLOOR_DB: Double = -58.0
    private const val METER_CEIL_DB: Double = -14.0
    private const val ATTACK_SMOOTHING: Float = 0.78f
    private const val DECAY_SMOOTHING: Float = 0.24f

    /**
     * Maps raw 16-bit PCM RMS onto a logarithmic dBFS meter scale:
     * - `<= -58 dBFS` -> `0.04f`
     * - `-35 dBFS` -> `~0.52f`
     * - `>= -14 dBFS` -> `1.00f`
     */
    fun computeNormalizedVoiceMeter(rms: Double): Float {
      if (rms <= 1e-6) return MIN_METER_LEVEL
      val db = 20.0 * log10(rms / 32768.0)
      val norm = (db - METER_FLOOR_DB) / (METER_CEIL_DB - METER_FLOOR_DB)
      return norm.coerceIn(MIN_METER_LEVEL.toDouble(), 1.0).toFloat()
    }
  }
}
