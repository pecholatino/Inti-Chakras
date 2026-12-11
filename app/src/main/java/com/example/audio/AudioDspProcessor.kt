package com.example.audio

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.util.Log
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

private const val TAG = "AudioDspProcessor"

data class AudioTrimResult(
  val samples: ShortArray,
  val sampleRate: Int,
  val channels: Int,
  val detectedStartMs: Long,
  val detectedEndMs: Long,
  val finalDurationMs: Long,
)

data class DecodedPcm(
  val samples: ShortArray,
  val sampleRate: Int,
  val channels: Int,
)

/**
 * Real-time PCM 16-bit DSP processor for Inti Chakras recordings and uploaded voice clips:
 * - Measures true RMS volume in 10 ms windows in dBFS (`20 * log10(rms / 32768)`).
 * - Detects true speech start and real speech end using the `> -40 dB` threshold.
 * - Trims leading and trailing silence while keeping natural breath safety margins
 *   (~150 ms before first sound and ~250 ms after final sound).
 * - Applies a smooth cosine fade-in at the start and a smooth cosine fade-out ONLY at
 *   the detected real end so voices never enter or exit abruptly.
 */
object AudioDspProcessor {

  const val DEFAULT_THRESHOLD_DB: Double = -40.0
  const val DEFAULT_LEAD_MARGIN_MS: Int = 150
  const val DEFAULT_TRAIL_MARGIN_MS: Int = 250
  const val DEFAULT_FADE_IN_MS: Int = 120
  const val DEFAULT_FADE_OUT_MS: Int = 320

  // Safety cap for decoding uploaded MP3/M4A into memory (~4 min mono 44.1 kHz ~= 21 MB)
  private const val MAX_DECODE_SAMPLES = 44100 * 240

  /**
   * Trims leading/trailing silence below [thresholdDb] and applies smooth cosine fade-in
   * and fade-out at the detected real end. Pure Kotlin for deterministic unit testing.
   */
  fun trimSilenceAndApplyFades(
    samples: ShortArray,
    sampleRate: Int,
    channels: Int = 1,
    thresholdDb: Double = DEFAULT_THRESHOLD_DB,
    leadMarginMs: Int = DEFAULT_LEAD_MARGIN_MS,
    trailMarginMs: Int = DEFAULT_TRAIL_MARGIN_MS,
    fadeInMs: Int = DEFAULT_FADE_IN_MS,
    fadeOutMs: Int = DEFAULT_FADE_OUT_MS,
  ): AudioTrimResult {
    val safeChannels = channels.coerceAtLeast(1)
    val safeRate = sampleRate.coerceAtLeast(8000)
    val totalFrames = samples.size / safeChannels
    if (totalFrames <= 0) {
      return AudioTrimResult(
        samples = ShortArray(0),
        sampleRate = safeRate,
        channels = safeChannels,
        detectedStartMs = 0L,
        detectedEndMs = 0L,
        finalDurationMs = 0L,
      )
    }

    val windowFrames = max(1, (safeRate * 10) / 1000) // 10 ms RMS windows
    val numWindows = (totalFrames + windowFrames - 1) / windowFrames

    var firstActiveWindow = -1
    var lastActiveWindow = -1

    for (w in 0 until numWindows) {
      val frameStart = w * windowFrames
      val frameEnd = min(totalFrames, frameStart + windowFrames)
      val sampleStart = frameStart * safeChannels
      val sampleEnd = frameEnd * safeChannels
      val count = sampleEnd - sampleStart
      if (count <= 0) continue

      var sumSq = 0.0
      for (i in sampleStart until sampleEnd) {
        val v = samples[i].toDouble()
        sumSq += v * v
      }
      val rms = sqrt(sumSq / count.toDouble())
      val db = if (rms <= 1e-6) -120.0 else 20.0 * log10(rms / 32768.0)

      if (db > thresholdDb) {
        if (firstActiveWindow == -1) firstActiveWindow = w
        lastActiveWindow = w
      }
    }

    val detectedStartFrame: Int
    val detectedEndFrame: Int
    if (firstActiveWindow == -1 || lastActiveWindow == -1) {
      // Recording stayed very quiet (below -40 dB): keep original safely with fades.
      detectedStartFrame = 0
      detectedEndFrame = totalFrames
    } else {
      detectedStartFrame = firstActiveWindow * windowFrames
      detectedEndFrame = min(totalFrames, (lastActiveWindow + 1) * windowFrames)
    }

    val leadFrames = ((leadMarginMs.toLong() * safeRate) / 1000L).toInt()
    val trailFrames = ((trailMarginMs.toLong() * safeRate) / 1000L).toInt()

    val startFrame = max(0, detectedStartFrame - leadFrames)
    val endFrame = min(totalFrames, detectedEndFrame + trailFrames)
    val outFrames = (endFrame - startFrame).coerceAtLeast(1)

    val outSamples = ShortArray(outFrames * safeChannels)
    System.arraycopy(
      samples,
      startFrame * safeChannels,
      outSamples,
      0,
      outFrames * safeChannels,
    )

    // Smooth raised-cosine fade-in at the trimmed start
    val desiredFadeInFrames = ((fadeInMs.toLong() * safeRate) / 1000L).toInt()
    val actualFadeInFrames = min(desiredFadeInFrames, outFrames / 3)
    if (actualFadeInFrames > 1) {
      for (f in 0 until actualFadeInFrames) {
        val t = f.toDouble() / (actualFadeInFrames - 1).toDouble()
        val gain = 0.5 * (1.0 - cos(PI * t))
        val base = f * safeChannels
        for (c in 0 until safeChannels) {
          outSamples[base + c] =
            (outSamples[base + c] * gain)
              .roundToInt()
              .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
              .toShort()
        }
      }
    }

    // Smooth raised-cosine fade-out ONLY at the detected real end
    val desiredFadeOutFrames = ((fadeOutMs.toLong() * safeRate) / 1000L).toInt()
    val actualFadeOutFrames = min(desiredFadeOutFrames, outFrames / 2)
    if (actualFadeOutFrames > 1) {
      val fadeStartFrame = outFrames - actualFadeOutFrames
      for (i in 0 until actualFadeOutFrames) {
        val f = fadeStartFrame + i
        val t = i.toDouble() / (actualFadeOutFrames - 1).toDouble()
        val gain = 0.5 * (1.0 + cos(PI * t))
        val base = f * safeChannels
        for (c in 0 until safeChannels) {
          outSamples[base + c] =
            (outSamples[base + c] * gain)
              .roundToInt()
              .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
              .toShort()
        }
      }
    }

    return AudioTrimResult(
      samples = outSamples,
      sampleRate = safeRate,
      channels = safeChannels,
      detectedStartMs = (detectedStartFrame.toLong() * 1000L) / safeRate,
      detectedEndMs = (detectedEndFrame.toLong() * 1000L) / safeRate,
      finalDurationMs = (outFrames.toLong() * 1000L) / safeRate,
    )
  }

  /** Writes 16-bit signed PCM shorts as a standard RIFF WAVE file. */
  fun writeWavFile(
    samples: ShortArray,
    sampleRate: Int,
    channels: Int,
    destFile: File,
  ): File {
    destFile.parentFile?.mkdirs()
    val dataSize = samples.size * 2
    val byteRate = sampleRate * channels * 2
    val blockAlign = channels * 2
    val chunkSize = 36 + dataSize

    val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
    header.put("RIFF".toByteArray(Charsets.US_ASCII))
    header.putInt(chunkSize)
    header.put("WAVE".toByteArray(Charsets.US_ASCII))
    header.put("fmt ".toByteArray(Charsets.US_ASCII))
    header.putInt(16)
    header.putShort(1.toShort()) // PCM
    header.putShort(channels.toShort())
    header.putInt(sampleRate)
    header.putInt(byteRate)
    header.putShort(blockAlign.toShort())
    header.putShort(16.toShort())
    header.put("data".toByteArray(Charsets.US_ASCII))
    header.putInt(dataSize)

    val pcmBytes = ByteArray(dataSize)
    ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(samples)

    val temp = File(destFile.parentFile, "${destFile.name}.dsp.tmp")
    FileOutputStream(temp).use { fos ->
      fos.write(header.array())
      fos.write(pcmBytes)
      fos.flush()
    }
    if (destFile.exists()) destFile.delete()
    if (!temp.renameTo(destFile)) {
      temp.copyTo(destFile, overwrite = true)
      temp.delete()
    }
    return destFile
  }

  /** Reads a standard 16-bit PCM WAV file into [DecodedPcm], or null if unsupported. */
  fun readWavFile(file: File): DecodedPcm? {
    if (!file.exists() || file.length() < 44L) return null
    return runCatching {
      val bytes = FileInputStream(file).use { it.readBytes() }
      if (bytes.size < 44) return null
      val riff = String(bytes, 0, 4, Charsets.US_ASCII)
      val wave = String(bytes, 8, 4, Charsets.US_ASCII)
      if (riff != "RIFF" || wave != "WAVE") return null

      var pos = 12
      var sampleRate = 44100
      var channels = 1
      var bitsPerSample = 16
      var audioFormat = 1
      var dataOffset = -1
      var dataLength = 0

      while (pos + 8 <= bytes.size) {
        val chunkId = String(bytes, pos, 4, Charsets.US_ASCII)
        val chunkSize =
          ByteBuffer.wrap(bytes, pos + 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
        val contentStart = pos + 8
        if (chunkSize < 0 || contentStart + chunkSize > bytes.size) break
        when (chunkId) {
          "fmt " -> {
            if (chunkSize >= 16) {
              val bb = ByteBuffer.wrap(bytes, contentStart, 16).order(ByteOrder.LITTLE_ENDIAN)
              audioFormat = bb.short.toInt() and 0xFFFF
              channels = bb.short.toInt() and 0xFFFF
              sampleRate = bb.int
              bb.int // byteRate
              bb.short // blockAlign
              bitsPerSample = bb.short.toInt() and 0xFFFF
            }
          }
          "data" -> {
            dataOffset = contentStart
            dataLength = chunkSize
          }
        }
        pos = contentStart + chunkSize + (chunkSize and 1)
      }

      if (audioFormat != 1 || bitsPerSample != 16 || dataOffset < 0 || dataLength <= 0) {
        return null
      }
      val numShorts = dataLength / 2
      val shorts = ShortArray(numShorts)
      ByteBuffer.wrap(bytes, dataOffset, numShorts * 2)
        .order(ByteOrder.LITTLE_ENDIAN)
        .asShortBuffer()
        .get(shorts)
      DecodedPcm(samples = shorts, sampleRate = sampleRate, channels = channels)
    }.getOrNull()
  }

  /**
   * Decodes any Android-supported audio file (WAV, MP3, M4A, AAC, OGG), trims silences
   * using `> -40 dB`, applies fade-in and fade-out at the real detected end, and writes
   * the cleaned WAV to [destFile]. Returns `true` if DSP succeeded, `false` if caller
   * should keep the raw file as-is.
   */
  fun processAudioFileToCleanWav(
    sourceFile: File,
    destFile: File,
    thresholdDb: Double = DEFAULT_THRESHOLD_DB,
  ): AudioTrimResult? {
    val decoded = readWavFile(sourceFile) ?: decodeWithMediaCodec(sourceFile) ?: return null
    if (decoded.samples.isEmpty()) return null
    val trimmed =
      trimSilenceAndApplyFades(
        samples = decoded.samples,
        sampleRate = decoded.sampleRate,
        channels = decoded.channels,
        thresholdDb = thresholdDb,
      )
    if (trimmed.samples.isEmpty()) return null
    writeWavFile(
      samples = trimmed.samples,
      sampleRate = trimmed.sampleRate,
      channels = trimmed.channels,
      destFile = destFile,
    )
    return trimmed
  }

  private fun decodeWithMediaCodec(file: File): DecodedPcm? {
    var extractor: MediaExtractor? = null
    var codec: MediaCodec? = null
    return try {
      extractor = MediaExtractor()
      extractor.setDataSource(file.absolutePath)

      var audioTrackIndex = -1
      var trackFormat: MediaFormat? = null
      for (i in 0 until extractor.trackCount) {
        val fmt = extractor.getTrackFormat(i)
        val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
        if (mime.startsWith("audio/")) {
          audioTrackIndex = i
          trackFormat = fmt
          break
        }
      }
      if (audioTrackIndex < 0 || trackFormat == null) return null

      extractor.selectTrack(audioTrackIndex)
      val mime = trackFormat.getString(MediaFormat.KEY_MIME) ?: return null
      var sampleRate =
        if (trackFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
          trackFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        } else 44100
      var channels =
        if (trackFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
          trackFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        } else 1

      codec = MediaCodec.createDecoderByType(mime)
      codec.configure(trackFormat, null, null, 0)
      codec.start()

      val pcmOut = ByteArrayOutputStream()
      val bufferInfo = MediaCodec.BufferInfo()
      var inputDone = false
      var outputDone = false
      var totalShorts = 0
      val maxBytes = MAX_DECODE_SAMPLES * 2 * channels.coerceAtLeast(1)

      while (!outputDone && pcmOut.size() < maxBytes) {
        if (!inputDone) {
          val inIndex = codec.dequeueInputBuffer(10_000L)
          if (inIndex >= 0) {
            val inBuf = codec.getInputBuffer(inIndex)
            if (inBuf != null) {
              val sampleSize = extractor.readSampleData(inBuf, 0)
              if (sampleSize < 0) {
                codec.queueInputBuffer(inIndex, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                inputDone = true
              } else {
                codec.queueInputBuffer(inIndex, 0, sampleSize, extractor.sampleTime, 0)
                extractor.advance()
              }
            }
          }
        }

        val outIndex = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
        when {
          outIndex >= 0 -> {
            val outBuf = codec.getOutputBuffer(outIndex)
            if (outBuf != null && bufferInfo.size > 0) {
              val chunk = ByteArray(bufferInfo.size)
              outBuf.position(bufferInfo.offset)
              outBuf.get(chunk)
              pcmOut.write(chunk)
              totalShorts += bufferInfo.size / 2
            }
            codec.releaseOutputBuffer(outIndex, false)
            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
              outputDone = true
            }
          }
          outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
            val outFmt = codec.outputFormat
            if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
              sampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            }
            if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
              channels = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            }
          }
        }
      }

      val allBytes = pcmOut.toByteArray()
      val shortCount = allBytes.size / 2
      if (shortCount <= 0) return null
      val shorts = ShortArray(shortCount)
      ByteBuffer.wrap(allBytes, 0, shortCount * 2)
        .order(ByteOrder.LITTLE_ENDIAN)
        .asShortBuffer()
        .get(shorts)
      DecodedPcm(samples = shorts, sampleRate = sampleRate, channels = channels)
    } catch (t: Throwable) {
      Log.w(TAG, "MediaCodec decode skipped for ${file.name}: ${t.message}")
      null
    } finally {
      runCatching { codec?.stop() }
      runCatching { codec?.release() }
      runCatching { extractor?.release() }
    }
  }
}
