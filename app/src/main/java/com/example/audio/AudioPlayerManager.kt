package com.example.audio

import android.media.AudioAttributes
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class AudioPlayerManager {

  @Volatile private var mediaPlayer: MediaPlayer? = null
  @Volatile private var activeCompletionDeferred: CompletableDeferred<Boolean>? = null

  fun playFile(
    file: File,
    volume: Float = 1.0f,
    looping: Boolean = false,
    onCompletion: () -> Unit = {},
    onError: (String) -> Unit = {},
  ) {
    stop()
    startMediaPlayerInternal(
      file = file,
      volume = volume,
      looping = looping,
      onCompletion = onCompletion,
      onError = onError,
    )
  }

  private fun startMediaPlayerInternal(
    file: File,
    volume: Float,
    looping: Boolean,
    onCompletion: () -> Unit,
    onError: (String) -> Unit,
  ) {
    releaseMediaPlayerOnly()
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
      val safeVol = volume.coerceIn(0f, 1f)
      mp.setVolume(safeVol, safeVol)
      mp.setOnCompletionListener {
        if (!looping) {
          releaseMediaPlayerOnly()
          onCompletion()
        }
      }
      mp.setOnErrorListener { _, _, _ ->
        releaseMediaPlayerOnly()
        onError("No se pudo reproducir el audio. Revisa el volumen del teléfono.")
        true
      }
      mp.prepare()
      mp.start()
      mediaPlayer = mp
    }.onFailure {
      releaseMediaPlayerOnly()
      onError("No se pudo reproducir el audio. Revisa el volumen del teléfono.")
    }
  }

  /**
   * Plays [file] once at [volume] and suspends until playback reaches its exact natural end
   * (or stops cleanly if cancelled or interrupted via [stop]).
   * Returns true if playback completed naturally, false on error or interruption.
   */
  suspend fun playFileAndAwaitCompletion(
    file: File,
    volume: Float = 1.0f,
  ): Boolean {
    // Clean up any previous playback BEFORE registering the new completion deferred
    stop()
    val deferred = CompletableDeferred<Boolean>()
    activeCompletionDeferred = deferred

    withContext(Dispatchers.Main) {
      startMediaPlayerInternal(
        file = file,
        volume = volume,
        looping = false,
        onCompletion = { deferred.complete(true) },
        onError = { deferred.complete(false) },
      )
    }

    return try {
      deferred.await()
    } finally {
      if (activeCompletionDeferred === deferred) {
        activeCompletionDeferred = null
      }
      if (!deferred.isCompleted) {
        releaseMediaPlayerOnly()
      }
    }
  }

  fun setVolume(volume: Float) {
    val safeVol = volume.coerceIn(0f, 1f)
    runCatching {
      mediaPlayer?.setVolume(safeVol, safeVol)
    }
  }

  suspend fun fadeVolume(
    from: Float,
    to: Float,
    durationMs: Long = 1500L,
    steps: Int = 30,
  ) {
    val safeSteps = steps.coerceAtLeast(1)
    val stepDelay = (durationMs / safeSteps).coerceAtLeast(16L)
    val startVol = from.coerceIn(0f, 1f)
    val endVol = to.coerceIn(0f, 1f)
    for (i in 0..safeSteps) {
      val t = i.toFloat() / safeSteps.toFloat()
      val v = startVol + (endVol - startVol) * t
      setVolume(v)
      if (i < safeSteps) delay(stepDelay)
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

  private fun releaseMediaPlayerOnly() {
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

  fun stop() {
    val pending = activeCompletionDeferred
    activeCompletionDeferred = null
    if (pending != null && !pending.isCompleted) {
      pending.complete(false)
    }
    releaseMediaPlayerOnly()
  }

  companion object {
    /** Reads the duration in milliseconds of any WAV/MP3/M4A file safely. */
    fun getAudioDurationMs(file: File): Long {
      if (!file.exists() || file.length() <= 44L) return 0L
      val wav = AudioDspProcessor.readWavFile(file)
      if (wav != null && wav.sampleRate > 0 && wav.channels > 0) {
        val frames = wav.samples.size / wav.channels
        return (frames * 1000L) / wav.sampleRate
      }
      val retriever = MediaMetadataRetriever()
      return try {
        retriever.setDataSource(file.absolutePath)
        retriever
          .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
          ?.toLongOrNull()
          ?: 0L
      } catch (_: Exception) {
        0L
      } finally {
        runCatching { retriever.release() }
      }
    }
  }
}
