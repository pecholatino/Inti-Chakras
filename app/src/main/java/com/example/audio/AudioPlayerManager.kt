package com.example.audio

import android.media.AudioAttributes
import android.media.MediaPlayer
import java.io.File

class AudioPlayerManager {

  private var mediaPlayer: MediaPlayer? = null

  fun playFile(
    file: File,
    volume: Float = 1.0f,
    looping: Boolean = false,
    onCompletion: () -> Unit = {},
    onError: (String) -> Unit = {},
  ) {
    stop()
    if (!file.exists() || file.length() <= 0L) {
      onError("No se encontró el audio guardado.")
      return
    }

    runCatching {
      val mp = MediaPlayer()
      mp.setAudioAttributes(
        AudioAttributes.Builder()
          .setUsage(AudioAttributes.USAGE_MEDIA)
          .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
          .build()
      )
      mp.setDataSource(file.absolutePath)
      mp.isLooping = looping
      mp.setVolume(volume, volume)
      mp.setOnCompletionListener {
        if (!looping) {
          stop()
          onCompletion()
        }
      }
      mp.setOnErrorListener { _, _, _ ->
        stop()
        onError("No se pudo reproducir el audio. Revisa el volumen del teléfono.")
        true
      }
      mp.prepare()
      mp.start()
      mediaPlayer = mp
    }.onFailure {
      stop()
      onError("No se pudo reproducir el audio. Revisa el volumen del teléfono.")
    }
  }

  fun pause() {
    runCatching {
      mediaPlayer?.let {
        if (it.isPlaying) it.pause()
      }
    }
  }

  fun resume() {
    runCatching {
      mediaPlayer?.let {
        if (!it.isPlaying) it.start()
      }
    }
  }

  fun progressFraction(): Float {
    val mp = mediaPlayer ?: return 0f
    return runCatching {
      val dur = mp.duration
      if (dur > 0) (mp.currentPosition.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f
    }.getOrDefault(0f)
  }

  fun isPlaying(): Boolean =
    runCatching { mediaPlayer?.isPlaying == true }.getOrDefault(false)

  fun stop() {
    val mp = mediaPlayer
    mediaPlayer = null
    if (mp != null) {
      runCatching {
        if (mp.isPlaying) mp.stop()
      }
      runCatching { mp.reset() }
      runCatching { mp.release() }
    }
  }
}
