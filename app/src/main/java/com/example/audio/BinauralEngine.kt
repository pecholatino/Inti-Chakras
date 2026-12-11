package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Clean, zero-distortion stereo PCM sine synthesizer supporting:
 * 1) Classic Tuta Killa binaural entrainment (200 Hz left / 200 + beat Hz right).
 * 2) Pure Solfeggio tones (174..963 Hz equal in both ears).
 * 3) Centered Solfeggio + Binaural pulse (solfeggio - beat/2 left, solfeggio + beat/2 right).
 *
 * Applies continuous phase accumulation, smooth fade-in, and equal-loudness attenuation
 * so higher Solfeggio frequencies (741, 852, 963 Hz) sound warm and gentle without clipping.
 */
class BinauralEngine {
  private val sampleRate = 44100
  private val defaultBaseFreqHz = 200.0
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

  @Volatile private var targetLeftHz: Double = 200.0
  @Volatile private var targetRightHz: Double = 214.0
  @Volatile private var targetAmplitudeScale: Double = 0.58
  @Volatile private var isPaused: Boolean = false
  @Volatile private var isRunning: Boolean = false

  private var audioTrack: AudioTrack? = null
  private var generatorJob: Job? = null

  /** Classic Tuta Killa mode: 200 Hz left carrier + (200 + beatHz) right carrier. */
  fun start(initialBeatHz: Double = 14.0) {
    val safeBeat = initialBeatHz.coerceIn(0.5, 40.0)
    startStereo(
      leftHz = defaultBaseFreqHz,
      rightHz = defaultBaseFreqHz + safeBeat,
      amplitudeScale = loudnessAdjustedScale(defaultBaseFreqHz),
    )
  }

  /**
   * Solfeggio / Chakra mode:
   * - When [binauralBeatHz] <= 0.0 -> pure Solfeggio sine wave in both channels.
   * - When [binauralBeatHz] > 0.0 -> centered binaural split around [solfeggioHz].
   */
  fun startSolfeggio(solfeggioHz: Double, binauralBeatHz: Double = 0.0) {
    val safeCarrier = solfeggioHz.coerceIn(80.0, 1200.0)
    val safeBeat = binauralBeatHz.coerceIn(0.0, 40.0)
    val left = if (safeBeat > 0.0) safeCarrier - (safeBeat / 2.0) else safeCarrier
    val right = if (safeBeat > 0.0) safeCarrier + (safeBeat / 2.0) else safeCarrier
    startStereo(
      leftHz = left,
      rightHz = right,
      amplitudeScale = loudnessAdjustedScale(safeCarrier),
    )
  }

  private fun startStereo(leftHz: Double, rightHz: Double, amplitudeScale: Double) {
    stop()
    targetLeftHz = leftHz
    targetRightHz = rightHz
    targetAmplitudeScale = amplitudeScale.coerceIn(0.18, 0.60)
    isPaused = false
    isRunning = true

    val minBufferBytes =
      AudioTrack.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_OUT_STEREO,
        AudioFormat.ENCODING_PCM_16BIT,
      )
    val bufferBytes = maxOf(minBufferBytes, sampleRate / 5 * 4)

    val track =
      AudioTrack.Builder()
        .setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        )
        .setAudioFormat(
          AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(sampleRate)
            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
            .build()
        )
        .setBufferSizeInBytes(bufferBytes)
        .setTransferMode(AudioTrack.MODE_STREAM)
        .build()

    audioTrack = track
    runCatching { track.play() }

    generatorJob =
      scope.launch {
        val framesPerChunk = 1024
        val pcmBuffer = ShortArray(framesPerChunk * 2)
        var phaseLeft = 0.0
        var phaseRight = 0.0
        val twoPi = 2.0 * PI
        var currentGain = 0.0
        var smoothLeftHz = targetLeftHz
        var smoothRightHz = targetRightHz

        while (isActive && isRunning) {
          if (isPaused) {
            delay(50)
            continue
          }

          val desiredLeft = targetLeftHz
          val desiredRight = targetRightHz
          val maxAmplitude = targetAmplitudeScale * Short.MAX_VALUE

          for (i in 0 until framesPerChunk) {
            if (currentGain < 1.0) {
              currentGain = (currentGain + 0.00045).coerceAtMost(1.0)
            }
            // Gentle frequency smoothing avoids clicks when beat Hz updates
            smoothLeftHz += (desiredLeft - smoothLeftHz) * 0.002
            smoothRightHz += (desiredRight - smoothRightHz) * 0.002

            val phaseIncLeft = twoPi * smoothLeftHz / sampleRate
            val phaseIncRight = twoPi * smoothRightHz / sampleRate

            val sampleL = (sin(phaseLeft) * maxAmplitude * currentGain).roundToInt().toShort()
            val sampleR = (sin(phaseRight) * maxAmplitude * currentGain).roundToInt().toShort()
            pcmBuffer[i * 2] = sampleL
            pcmBuffer[i * 2 + 1] = sampleR

            phaseLeft += phaseIncLeft
            if (phaseLeft >= twoPi) phaseLeft -= twoPi
            phaseRight += phaseIncRight
            if (phaseRight >= twoPi) phaseRight -= twoPi
          }

          runCatching {
            track.write(pcmBuffer, 0, pcmBuffer.size, AudioTrack.WRITE_BLOCKING)
          }
        }
      }
  }

  /** Updates beat frequency for classic Tuta Killa 200 Hz carrier mode. */
  fun updateBeatHz(hz: Double) {
    val safeBeat = hz.coerceIn(0.5, 40.0)
    targetLeftHz = defaultBaseFreqHz
    targetRightHz = defaultBaseFreqHz + safeBeat
  }

  /**
   * Psychoacoustic loudness curve so higher Solfeggio frequencies (639–963 Hz) stay soft and
   * comfortable in headphones while low frequencies (174–285 Hz) remain warm and audible.
   */
  private fun loudnessAdjustedScale(freqHz: Double): Double =
    when {
      freqHz <= 210.0 -> 0.58
      freqHz <= 300.0 -> 0.50
      freqHz <= 430.0 -> 0.42
      freqHz <= 550.0 -> 0.36
      freqHz <= 660.0 -> 0.31
      freqHz <= 770.0 -> 0.27
      freqHz <= 880.0 -> 0.24
      else -> 0.21
    }

  fun pause() {
    isPaused = true
    runCatching { audioTrack?.pause() }
  }

  fun resume() {
    isPaused = false
    runCatching { audioTrack?.play() }
  }

  fun stop() {
    isRunning = false
    isPaused = false
    generatorJob?.cancel()
    generatorJob = null
    runCatching {
      audioTrack?.let { track ->
        if (track.playState == AudioTrack.PLAYSTATE_PLAYING ||
          track.playState == AudioTrack.PLAYSTATE_PAUSED
        ) {
          track.pause()
          track.flush()
          track.stop()
        }
        track.release()
      }
    }
    audioTrack = null
  }

  fun release() {
    stop()
    scope.cancel()
  }
}
