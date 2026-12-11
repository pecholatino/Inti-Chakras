package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.cos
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
 * 4) 8D Spatial Envolvente (360° equal-power panning + interaural phase ITD + front/back depth
 *    envelope + gentle sub-octave harmonic warmth around the exact Solfeggio frequency).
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
  @Volatile private var targetDuckGain: Double = 1.0
  @Volatile private var targetEnvelopeGain: Double = 1.0
  @Volatile private var envelopeStepPerSample: Double = 1.0 / (44100.0 * 1.6)
  @Volatile private var isSpatial8DMode: Boolean = false
  @Volatile private var targetOrbitHz: Double = 1.0 / 8.0
  @Volatile private var isPaused: Boolean = false
  @Volatile private var isRunning: Boolean = false

  private var audioTrack: AudioTrack? = null
  private var generatorJob: Job? = null

  /** Classic Tuta Killa mode: 200 Hz left carrier + (200 + beatHz) right carrier. */
  fun start(initialBeatHz: Double = 14.0, startSilently: Boolean = false) {
    val safeBeat = initialBeatHz.coerceIn(0.5, 40.0)
    isSpatial8DMode = false
    startStereo(
      leftHz = defaultBaseFreqHz,
      rightHz = defaultBaseFreqHz + safeBeat,
      amplitudeScale = loudnessAdjustedScale(defaultBaseFreqHz),
      startSilently = startSilently,
    )
  }

  /**
   * Solfeggio / Chakra mode:
   * - When [binauralBeatHz] <= 0.0 -> pure Solfeggio sine wave in both channels.
   * - When [binauralBeatHz] > 0.0 -> centered binaural split around [solfeggioHz].
   */
  fun startSolfeggio(
    solfeggioHz: Double,
    binauralBeatHz: Double = 0.0,
    startSilently: Boolean = false,
  ) {
    val safeCarrier = solfeggioHz.coerceIn(80.0, 1200.0)
    val safeBeat = binauralBeatHz.coerceIn(0.0, 40.0)
    isSpatial8DMode = false
    val left = if (safeBeat > 0.0) safeCarrier - (safeBeat / 2.0) else safeCarrier
    val right = if (safeBeat > 0.0) safeCarrier + (safeBeat / 2.0) else safeCarrier
    startStereo(
      leftHz = left,
      rightHz = right,
      amplitudeScale = loudnessAdjustedScale(safeCarrier),
      startSilently = startSilently,
    )
  }

  /**
   * 8D Envolvente mode:
   * Orbits the exact [solfeggioHz] frequency 360° around the listener's head using:
   * - Constant-power stereo panning (velvety L/R sweep with soft presence floor)
   * - Exact Interaural Time Difference (ITD ~0.35 ms max) via continuous phase offset
   * - Front-to-back acoustic warmth modulation + subtle sub-octave harmonic body (14%)
   */
  fun startSolfeggio8D(
    solfeggioHz: Double,
    orbitCycleSeconds: Double = 8.0,
    startSilently: Boolean = false,
  ) {
    val safeCarrier = solfeggioHz.coerceIn(80.0, 1200.0)
    val safeCycle = orbitCycleSeconds.coerceIn(3.0, 20.0)
    isSpatial8DMode = true
    targetOrbitHz = 1.0 / safeCycle
    startStereo(
      leftHz = safeCarrier,
      rightHz = safeCarrier,
      amplitudeScale = loudnessAdjustedScale(safeCarrier),
      startSilently = startSilently,
    )
  }

  private fun startStereo(
    leftHz: Double,
    rightHz: Double,
    amplitudeScale: Double,
    startSilently: Boolean = false,
  ) {
    stop()
    targetLeftHz = leftHz
    targetRightHz = rightHz
    targetAmplitudeScale = amplitudeScale.coerceIn(0.18, 0.60)
    targetDuckGain = 1.0
    targetEnvelopeGain = if (startSilently) 0.0 else 1.0
    envelopeStepPerSample = 1.0 / (sampleRate * 0.65)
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
        var subPhase = 0.0
        var orbitPhase = 0.0
        val twoPi = 2.0 * PI
        val halfPi = PI / 2.0
        var smoothEnvelopeGain = 0.0
        var smoothLeftHz = targetLeftHz
        var smoothRightHz = targetRightHz
        var smoothAmpScale = targetAmplitudeScale
        var smoothDuckGain = targetDuckGain

        while (isActive && isRunning) {
          if (isPaused) {
            delay(50)
            continue
          }

          val desiredLeft = targetLeftHz
          val desiredRight = targetRightHz
          val desiredAmpScale = targetAmplitudeScale
          val desiredDuck = targetDuckGain
          val desiredEnvelope = targetEnvelopeGain
          val envStep = envelopeStepPerSample
          val spatial8D = isSpatial8DMode
          val orbitInc = twoPi * targetOrbitHz / sampleRate

          for (i in 0 until framesPerChunk) {
            if (smoothEnvelopeGain < desiredEnvelope) {
              smoothEnvelopeGain = (smoothEnvelopeGain + envStep).coerceAtMost(desiredEnvelope)
            } else if (smoothEnvelopeGain > desiredEnvelope) {
              smoothEnvelopeGain = (smoothEnvelopeGain - envStep).coerceAtLeast(desiredEnvelope)
            }
            // Cosine S-curve shaping for velvety fade-in / fade-out without clicks
            val shapedEnvelope = 0.5 * (1.0 - cos(PI * smoothEnvelopeGain.coerceIn(0.0, 1.0)))

            smoothLeftHz += (desiredLeft - smoothLeftHz) * 0.0008
            smoothRightHz += (desiredRight - smoothRightHz) * 0.0008
            smoothAmpScale += (desiredAmpScale - smoothAmpScale) * 0.0004
            smoothDuckGain += (desiredDuck - smoothDuckGain) * 0.00018
            val maxAmplitude = smoothAmpScale * smoothDuckGain * shapedEnvelope * Short.MAX_VALUE

            if (spatial8D) {
              // 8D 360° spatial orbit around the listener's head
              val pan = sin(orbitPhase)   // -1 (Left) .. +1 (Right)
              val depth = cos(orbitPhase) // +1 (Front) .. -1 (Back)

              // Equal-power panning mapped softly to [0.10, 0.90] so wrap-around feels enveloping
              val panNorm = 0.5 + 0.40 * pan
              val gainL = cos(panNorm * halfPi)
              val gainR = sin(panNorm * halfPi)

              // Front-to-back acoustic envelope (warmer/softer behind head, brighter in front)
              val depthEnv = 0.80 + 0.20 * depth

              // Pure mathematical Interaural Time Difference (max ±0.35 ms) as exact phase offset
              val maxItdSec = 0.00035
              val itdRad = twoPi * smoothLeftHz * (maxItdSec * pan)

              // Normalized Solfeggio fundamental (86%) + warm sub-octave body (14%) -> peak <= 1.0
              val subMix = 0.10 + 0.04 * (1.0 - depth) * 0.5
              val fundMix = 1.0 - subMix

              val waveL = fundMix * sin(phaseLeft + itdRad) + subMix * sin(subPhase + itdRad * 0.5)
              val waveR = fundMix * sin(phaseLeft - itdRad) + subMix * sin(subPhase - itdRad * 0.5)

              val sampleL = (waveL * gainL * depthEnv * maxAmplitude)
                .roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
              val sampleR = (waveR * gainR * depthEnv * maxAmplitude)
                .roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()

              pcmBuffer[i * 2] = sampleL
              pcmBuffer[i * 2 + 1] = sampleR

              val phaseInc = twoPi * smoothLeftHz / sampleRate
              phaseLeft += phaseInc
              if (phaseLeft >= twoPi) phaseLeft -= twoPi
              subPhase += phaseInc * 0.5
              if (subPhase >= twoPi) subPhase -= twoPi
              orbitPhase += orbitInc
              if (orbitPhase >= twoPi) orbitPhase -= twoPi
            } else {
              val phaseIncLeft = twoPi * smoothLeftHz / sampleRate
              val phaseIncRight = twoPi * smoothRightHz / sampleRate

              val sampleL = (sin(phaseLeft) * maxAmplitude).roundToInt().toShort()
              val sampleR = (sin(phaseRight) * maxAmplitude).roundToInt().toShort()
              pcmBuffer[i * 2] = sampleL
              pcmBuffer[i * 2 + 1] = sampleR

              phaseLeft += phaseIncLeft
              if (phaseLeft >= twoPi) phaseLeft -= twoPi
              phaseRight += phaseIncRight
              if (phaseRight >= twoPi) phaseRight -= twoPi
            }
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
   * Smoothly glides to the next Chakra Solfeggio frequency without restarting AudioTrack
   * (zero clicks or gaps during Armonización Vital multi-chakra journeys).
   */
  fun updateSolfeggioTarget(
    solfeggioHz: Double,
    binauralBeatHz: Double = 0.0,
    is8D: Boolean = false,
    orbitCycleSeconds: Double = 8.0,
  ) {
    val safeCarrier = solfeggioHz.coerceIn(80.0, 1200.0)
    val safeBeat = binauralBeatHz.coerceIn(0.0, 40.0)
    isSpatial8DMode = is8D
    if (is8D) {
      targetOrbitHz = 1.0 / orbitCycleSeconds.coerceIn(3.0, 20.0)
      targetLeftHz = safeCarrier
      targetRightHz = safeCarrier
    } else {
      targetLeftHz = if (safeBeat > 0.0) safeCarrier - (safeBeat / 2.0) else safeCarrier
      targetRightHz = if (safeBeat > 0.0) safeCarrier + (safeBeat / 2.0) else safeCarrier
    }
    targetAmplitudeScale = loudnessAdjustedScale(safeCarrier)
  }

  /** Gently lowers background frequency bed while secondary audio plays. */
  fun setDucked(ducked: Boolean) {
    targetDuckGain = if (ducked) 0.36 else 1.0
  }

  /**
   * Smoothly ramps the master frequency envelope to [targetGain] (0.0 = total silence,
   * 1.0 = full program loudness) over [durationMs] using a cosine S-curve.
   */
  fun fadeTo(targetGain: Double, durationMs: Long = 1600L) {
    val safeMs = durationMs.coerceAtLeast(80L)
    envelopeStepPerSample = 1.0 / (sampleRate * (safeMs / 1000.0))
    targetEnvelopeGain = targetGain.coerceIn(0.0, 1.0)
  }

  fun fadeIn(durationMs: Long = 1600L) {
    fadeTo(1.0, durationMs)
  }

  fun fadeOut(durationMs: Long = 1600L) {
    fadeTo(0.0, durationMs)
  }

  suspend fun fadeOutAndWait(durationMs: Long = 1600L) {
    fadeOut(durationMs)
    delay(durationMs + 80L)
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
