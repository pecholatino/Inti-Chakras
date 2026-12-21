package com.example.audio

import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioDspProcessorTest {

  @Test
  fun trimsLeadingAndTrailingSilenceUsingMinus40DbThresholdAndAppliesFades() {
    val sampleRate = 16000
    // 1.0s silence + 1.2s loud voice (~-6 dBFS sine) + 1.5s trailing silence = 3.7s total
    val leadSilence = ShortArray(sampleRate * 1) { 0 }
    val voice =
      ShortArray((sampleRate * 1.2).roundToInt()) { i ->
        (16000.0 * sin(2.0 * PI * 440.0 * i / sampleRate)).roundToInt().toShort()
      }
    val trailSilence = ShortArray((sampleRate * 1.5).roundToInt()) { 20 } // ~ -64 dB noise floor

    val combined = ShortArray(leadSilence.size + voice.size + trailSilence.size)
    System.arraycopy(leadSilence, 0, combined, 0, leadSilence.size)
    System.arraycopy(voice, 0, combined, leadSilence.size, voice.size)
    System.arraycopy(trailSilence, 0, combined, leadSilence.size + voice.size, trailSilence.size)

    val result =
      AudioDspProcessor.trimSilenceAndApplyFades(
        samples = combined,
        sampleRate = sampleRate,
        channels = 1,
        thresholdDb = -40.0,
        leadMarginMs = 150,
        trailMarginMs = 250,
        fadeInMs = 120,
        fadeOutMs = 320,
      )

    // Detected start near 1000 ms, detected end near 2200 ms
    assertTrue("Expected start near 1000ms, was ${result.detectedStartMs}", result.detectedStartMs in 980L..1020L)
    assertTrue("Expected end near 2200ms, was ${result.detectedEndMs}", result.detectedEndMs in 2180L..2220L)

    // Final duration should be ~1.2s + 150ms lead + 250ms trail = ~1600ms (trimmed from 3700ms)
    assertTrue(
      "Expected final duration ~1600ms, was ${result.finalDurationMs}",
      result.finalDurationMs in 1540L..1660L,
    )

    // First sample and last sample must smoothly start/end at 0 due to cosine fade-in & fade-out
    assertEquals(0, result.samples.first().toInt())
    assertEquals(0, result.samples.last().toInt())

    // Middle of voice must retain full amplitude (fade-out ONLY at detected real end!)
    val midPeak = result.samples.slice(sampleRate / 2 until sampleRate).maxOf { abs(it.toInt()) }
    assertTrue("Expected strong mid-voice peak > 14000, was $midPeak", midPeak > 14000)
    assertEquals("Already loud voice should not be amplified", 1.0, result.appliedGain, 0.001)
  }

  @Test
  fun wavWriteAndReadRoundTripPreservesSamplesAndMetadata() {
    val sampleRate = 44100
    val samples =
      ShortArray(4410) { i ->
        (12000.0 * sin(2.0 * PI * 528.0 * i / sampleRate)).roundToInt().toShort()
      }
    val tmp = File.createTempFile("inti_dsp_test_", ".wav")
    try {
      AudioDspProcessor.writeWavFile(samples, sampleRate, channels = 1, destFile = tmp)
      val decoded = AudioDspProcessor.readWavFile(tmp)
      assertNotNull(decoded)
      assertEquals(sampleRate, decoded!!.sampleRate)
      assertEquals(1, decoded.channels)
      assertEquals(samples.size, decoded.samples.size)
      assertEquals(samples[100], decoded.samples[100])
      assertEquals(samples[2000], decoded.samples[2000])
    } finally {
      tmp.delete()
    }
  }

  @Test
  fun quietVoiceIsAmplifiedWithoutClippingAndSilenceIsNotAmplified() {
    val sampleRate = 16000
    // Quiet speech-like tone (amplitude 900 => RMS ~636, ~-34 dBFS)
    val quiet =
      ShortArray(sampleRate) { i ->
        (900.0 * sin(2.0 * PI * 300.0 * i / sampleRate)).roundToInt().toShort()
      }
    val beforeRms = rmsOf(quiet)
    val trimmed =
      AudioDspProcessor.trimSilenceAndApplyFades(
        samples = quiet,
        sampleRate = sampleRate,
        channels = 1,
        normalizeVoice = true,
      )
    val afterRms = rmsOf(trimmed.samples.sliceArray(sampleRate / 4 until (sampleRate * 3) / 4))
    val afterPeak = trimmed.samples.maxOf { abs(it.toInt()) }

    assertTrue("Expected gain > 5x, was ${trimmed.appliedGain}", trimmed.appliedGain > 5.0)
    assertTrue("Expected boosted RMS ($afterRms) >> before ($beforeRms)", afterRms > 5000.0)
    assertTrue("Expected no clipping, peak was $afterPeak", afterPeak <= AudioDspProcessor.SOFT_KNEE_CEILING.toInt())

    // Pure silence / tiny noise floor must NOT be amplified
    val silence = ShortArray(sampleRate / 2) { i -> (if (i % 2 == 0) 20 else -20).toShort() }
    val silenceCopy = silence.copyOf()
    val silenceGain = AudioDspProcessor.normalizeVoiceInPlace(silenceCopy, sampleRate, 1)
    assertEquals("Silence must not be amplified", 1.0, silenceGain, 0.0001)
    assertArrayEquals(silence, silenceCopy)
  }

  @Test
  fun boostExistingVoiceIfQuietBoostsLowWavAndIsIdempotent() {
    val sampleRate = 16000
    val quiet =
      ShortArray(sampleRate) { i ->
        (1000.0 * sin(2.0 * PI * 260.0 * i / sampleRate)).roundToInt().toShort()
      }
    val tmp = File.createTempFile("inti_dsp_boost_", ".wav")
    try {
      AudioDspProcessor.writeWavFile(quiet, sampleRate, channels = 1, destFile = tmp)

      val firstBoosted = AudioDspProcessor.boostExistingVoiceIfQuiet(tmp)
      assertTrue("Expected first call to boost quiet WAV", firstBoosted)
      val afterFirst = AudioDspProcessor.readWavFile(tmp)!!
      val firstRms = rmsOf(afterFirst.samples.sliceArray(sampleRate / 4 until (sampleRate * 3) / 4))
      assertTrue("Expected boosted RMS > 5000, was $firstRms", firstRms > 5000.0)

      val secondBoosted = AudioDspProcessor.boostExistingVoiceIfQuiet(tmp)
      assertFalse("Expected second call to be idempotent no-op", secondBoosted)
      val afterSecond = AudioDspProcessor.readWavFile(tmp)!!
      assertArrayEquals(afterFirst.samples, afterSecond.samples)
    } finally {
      tmp.delete()
    }
  }

  @Test
  fun softLimiterPreventsClippingWhenQuietVoiceHasLoudTransientSpike() {
    val sampleRate = 16000
    // 1.0s quiet voice body (amp 900 => RMS ~636) with a brief loud spike at 500ms
    val samples =
      ShortArray(sampleRate) { i ->
        (900.0 * sin(2.0 * PI * 320.0 * i / sampleRate)).roundToInt().toShort()
      }
    for (i in 8000 until 8040) {
      samples[i] = if (i % 2 == 0) 24000 else -24000
    }

    val gain = AudioDspProcessor.normalizeVoiceInPlace(samples, sampleRate, 1)
    assertTrue("Quiet body must still be strongly boosted despite brief spike, gain=$gain", gain > 4.0)

    val maxPeak = samples.maxOf { abs(it.toInt()) }
    assertTrue(
      "Expected spike to engage soft limiter (> ${AudioDspProcessor.SOFT_KNEE_START.toInt()}), was $maxPeak",
      maxPeak > AudioDspProcessor.SOFT_KNEE_START.toInt(),
    )
    assertTrue(
      "Soft limiter must keep peak <= ${AudioDspProcessor.SOFT_KNEE_CEILING.toInt()}, was $maxPeak",
      maxPeak <= AudioDspProcessor.SOFT_KNEE_CEILING.toInt(),
    )

    // Quiet body region away from spike should now be loud and clear
    val bodyRms = rmsOf(samples.sliceArray(2000 until 6000))
    assertTrue("Expected boosted quiet body RMS > 2800, was $bodyRms", bodyRms > 2800.0)
  }

  @Test
  fun voiceMeterRespondsLogarithmicallyAcrossDynamicRange() {
    fun rmsFromDb(db: Double): Double = 32768.0 * 10.0.pow(db / 20.0)

    val silence = VoiceRecorderManager.computeNormalizedVoiceMeter(0.0)
    val floor = VoiceRecorderManager.computeNormalizedVoiceMeter(rmsFromDb(-58.0))
    val belowFloor = VoiceRecorderManager.computeNormalizedVoiceMeter(rmsFromDb(-70.0))
    val quiet = VoiceRecorderManager.computeNormalizedVoiceMeter(rmsFromDb(-35.0))
    val normal = VoiceRecorderManager.computeNormalizedVoiceMeter(rmsFromDb(-24.0))
    val loud = VoiceRecorderManager.computeNormalizedVoiceMeter(rmsFromDb(-14.0))
    val veryLoud = VoiceRecorderManager.computeNormalizedVoiceMeter(rmsFromDb(-6.0))

    assertEquals(0.04f, silence, 0.001f)
    assertEquals(0.04f, belowFloor, 0.001f)
    assertEquals(0.04f, floor, 0.001f)
    assertTrue("Expected -35 dBFS meter near 0.50 (0.45..0.58), was $quiet", quiet in 0.45f..0.58f)
    assertTrue("Expected monotonic response: quiet=$quiet < normal=$normal < loud=$loud", quiet < normal && normal < loud)
    assertEquals(1.0f, loud, 0.001f)
    assertEquals(1.0f, veryLoud, 0.001f)
  }

  private fun rmsOf(samples: ShortArray): Double {
    if (samples.isEmpty()) return 0.0
    var sumSq = 0.0
    for (s in samples) {
      val v = s.toDouble()
      sumSq += v * v
    }
    return sqrt(sumSq / samples.size.toDouble())
  }
}
