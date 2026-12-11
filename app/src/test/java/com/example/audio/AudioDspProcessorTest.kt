package com.example.audio

import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import org.junit.Assert.assertEquals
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
}
