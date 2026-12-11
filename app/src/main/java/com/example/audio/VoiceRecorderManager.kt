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
import kotlin.math.sqrt

/**
 * Records clean 44.1 kHz 16-bit mono PCM audio via [AudioRecord] and automatically processes
 * the recording on stop using [AudioDspProcessor]:
 * - Detects real voice start and end above -40 dB
 * - Trims leading/trailing silences with natural breathing margins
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
      latestAmplitude = 0.04f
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
                var sumSq = 0.0
                for (i in 0 until read) {
                  val v = chunk[i].toDouble()
                  sumSq += v * v
                }
                val rms = sqrt(sumSq / read.toDouble()).toFloat()
                latestAmplitude = (rms / 9000f).coerceIn(0.04f, 1f)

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

  fun getNormalizedAmplitude(): Float = if (isRecordingFlag) latestAmplitude else 0f

  /**
   * Stops capture, detects real start/end above -40 dB, trims silences, applies fade-in and
   * fade-out at the real end, and writes the final WAV file.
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
                .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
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
}
