package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaRecorder
import android.os.Build
import java.io.File

class VoiceRecorderManager(private val context: Context) {

  private var recorder: MediaRecorder? = null
  private val audioManager: AudioManager by lazy {
    context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
  }
  private var focusRequest: AudioFocusRequest? = null

  fun startRecording(outputFile: File): Result<Unit> {
    stopAndRelease()
    return runCatching {
      outputFile.parentFile?.mkdirs()
      if (outputFile.exists()) outputFile.delete()

      requestAudioFocus()

      val mr =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          MediaRecorder(context)
        } else {
          @Suppress("DEPRECATION")
          MediaRecorder()
        }

      try {
        mr.setAudioSource(MediaRecorder.AudioSource.MIC)
        mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        mr.setAudioSamplingRate(44100)
        mr.setAudioEncodingBitRate(128000)
        mr.setAudioChannels(1)
        mr.setOutputFile(outputFile.absolutePath)
        mr.prepare()
        mr.start()
        recorder = mr
      } catch (t: Throwable) {
        runCatching { mr.reset() }
        runCatching { mr.release() }
        abandonAudioFocus()
        throw t
      }
    }
  }

  fun getNormalizedAmplitude(): Float {
    val mr = recorder ?: return 0f
    return runCatching {
      val maxAmp = mr.maxAmplitude
      // Typical speech maxAmplitude ranges from ~500 to ~22000
      (maxAmp / 18000f).coerceIn(0.04f, 1f)
    }.getOrDefault(0f)
  }

  fun stopRecording(): Result<Unit> {
    val mr = recorder ?: return Result.success(Unit)
    recorder = null
    return try {
      runCatching { mr.stop() }
      runCatching { mr.reset() }
      runCatching { mr.release() }
      abandonAudioFocus()
      Result.success(Unit)
    } catch (t: Throwable) {
      runCatching { mr.release() }
      abandonAudioFocus()
      Result.failure(t)
    }
  }

  fun stopAndRelease() {
    val mr = recorder
    recorder = null
    if (mr != null) {
      runCatching { mr.stop() }
      runCatching { mr.reset() }
      runCatching { mr.release() }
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
