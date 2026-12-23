package com.example.model

import com.example.ai.RecommendedProgramType
import com.example.licensing.LicenseCrypto
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.util.zip.Deflater
import java.util.zip.Inflater
import org.json.JSONObject

enum class PrescriptionSourceTab {
  QUICK_BASE,
  VITAL_HARMONY,
  CHAKRAS,
  TUTA_KILLA,
}

data class PatientPrescription(
  val rxId: String,
  val patientName: String,
  val therapistName: String,
  val therapistWhatsapp: String,
  val title: String,
  val programType: RecommendedProgramType,
  val frequencyId: String = "chakra_528",
  val vitalJourneyMode: VitalJourneyMode = VitalJourneyMode.SEVEN_CHAKRAS_ASC,
  val tutaKillaSession: SessionType = SessionType.SUENIO,
  val audioStyle: ChakraAudioStyle = ChakraAudioStyle.SOLFEGGIO_BINAURAL,
  val binauralPreset: BinauralWavePreset = BinauralWavePreset.THETA,
  val spatial8DSpeed: Spatial8DSpeed = Spatial8DSpeed.MEDIUM,
  val durationMinutes: Int = 15,
  val voiceRepeatSeconds: Int = 30,
  val mantraTitle: String = "",
  val mantraText: String = "",
  val guidanceNote: String = "",
  val totalDoses: Int = 5,
  val validDays: Int = 0, // 0 = únicamente por número de dosis
  val issuedAtMs: Long = System.currentTimeMillis(),
) {
  /**
   * Stable key for saving/reusing the patient's recorded voice on their own phone.
   * Renewing the same mantra or treatment preserves their previously recorded voice!
   */
  val voiceStorageKey: String
    get() {
      val basis = mantraText.trim().lowercase().ifEmpty { "${programType.name}|$frequencyId|${tutaKillaSession.name}" }
      val hash =
        MessageDigest.getInstance("SHA-256")
          .digest(basis.toByteArray(Charsets.UTF_8))
          .take(8)
          .joinToString("") { "%02x".format(it) }
      return "patient_rx_voice_$hash"
    }

  val requiresHeadphones: Boolean
    get() =
      programType == RecommendedProgramType.TUTA_KILLA ||
        audioStyle != ChakraAudioStyle.PURE_SOLFEGGIO

  val effectiveDurationMinutes: Int
    get() =
      when (programType) {
        RecommendedProgramType.TUTA_KILLA -> tutaKillaSession.durationMinutes
        RecommendedProgramType.VITAL_HARMONY ->
          vitalJourneyMode.sequence().size * durationMinutes.coerceIn(1, 5)
        RecommendedProgramType.CHAKRA -> durationMinutes.coerceIn(1, 60)
      }

  val technicalSummary: String
    get() =
      when (programType) {
        RecommendedProgramType.TUTA_KILLA ->
          "${tutaKillaSession.title} • ${tutaKillaSession.durationMinutes} min • Binaural progresivo"
        RecommendedProgramType.VITAL_HARMONY -> {
          val count = vitalJourneyMode.sequence().size
          val perChakra = durationMinutes.coerceIn(1, 5)
          val styleLabel =
            when (audioStyle) {
              ChakraAudioStyle.PURE_SOLFEGGIO -> "Solfeggio Puro"
              ChakraAudioStyle.SOLFEGGIO_BINAURAL -> binauralPreset.label
              ChakraAudioStyle.SOLFEGGIO_8D -> "8D ${spatial8DSpeed.label}"
            }
          "$count Chakras (${perChakra}m c/u) • ${count * perChakra} min • $styleLabel"
        }
        RecommendedProgramType.CHAKRA -> {
          val freq = ChakraCatalog.findById(frequencyId)
          val styleLabel =
            when (audioStyle) {
              ChakraAudioStyle.PURE_SOLFEGGIO -> "Tono Puro"
              ChakraAudioStyle.SOLFEGGIO_BINAURAL -> binauralPreset.label
              ChakraAudioStyle.SOLFEGGIO_8D -> "8D ${spatial8DSpeed.label}"
            }
          "${freq.hz} Hz (${freq.spanishName}) • ${durationMinutes.coerceIn(1, 60)} min • $styleLabel"
        }
      }
}

data class PatientActivePlan(
  val prescription: PatientPrescription,
  val dosesCompleted: Int,
  val activatedAtMs: Long,
  val lastSessionAtMs: Long? = null,
  val reminderEnabled: Boolean = false,
  val reminderHour: Int = 20,
  val reminderMinute: Int = 0,
) {
  val dosesRemaining: Int
    get() = (prescription.totalDoses - dosesCompleted).coerceAtLeast(0)

  val nextDoseNumber: Int
    get() = (dosesCompleted + 1).coerceAtMost(prescription.totalDoses)

  fun isDateExpired(nowMs: Long = System.currentTimeMillis()): Boolean {
    if (prescription.validDays <= 0) return false
    val expiresAt = activatedAtMs + prescription.validDays.toLong() * 24L * 60L * 60L * 1000L
    return nowMs > expiresAt
  }

  fun daysWindowRemaining(nowMs: Long = System.currentTimeMillis()): Int {
    if (prescription.validDays <= 0) return Int.MAX_VALUE
    val expiresAt = activatedAtMs + prescription.validDays.toLong() * 24L * 60L * 60L * 1000L
    val diff = expiresAt - nowMs
    if (diff <= 0L) return 0
    return ((diff + 86_399_999L) / 86_400_000L).toInt().coerceAtLeast(1)
  }

  fun isLocked(nowMs: Long = System.currentTimeMillis()): Boolean =
    dosesRemaining <= 0 || isDateExpired(nowMs)
}

data class GeneratedPrescriptionRecord(
  val rxId: String,
  val encodedCode: String,
  val patientName: String,
  val title: String,
  val totalDoses: Int,
  val validDays: Int,
  val createdAtMs: Long,
)

data class TherapistPackSummary(
  val therapistName: String,
  val therapistWhatsapp: String,
  val creditsRemaining: Int,
  val totalAcquiredTreatments: Int,
  val totalSentCount: Int,
  val courtesyGranted: Boolean,
  val history: List<GeneratedPrescriptionRecord>,
)

object PatientPrescriptionCodec {
  const val PREFIX = "ICRX1:"

  sealed class DecodeOutcome {
    data class Valid(val prescription: PatientPrescription) : DecodeOutcome()
    data object InvalidFormat : DecodeOutcome()
    data object TamperedOrWrongKey : DecodeOutcome()
  }

  fun encode(prescription: PatientPrescription): String {
    val json = toJson(prescription).toString().toByteArray(Charsets.UTF_8)
    val compressed = deflate(json)
    val payloadB64 = encodeBase64Url(compressed)
    val sig = LicenseCrypto.hmacHex("ICRX1|$payloadB64").take(12).uppercase()
    return "$PREFIX$payloadB64.$sig"
  }

  fun decode(rawInput: String): DecodeOutcome {
    val trimmed = extractTokenFromText(rawInput) ?: return DecodeOutcome.InvalidFormat
    if (!trimmed.startsWith(PREFIX)) return DecodeOutcome.InvalidFormat
    val body = trimmed.removePrefix(PREFIX)
    val dotIdx = body.lastIndexOf('.')
    if (dotIdx <= 0 || dotIdx >= body.length - 1) return DecodeOutcome.InvalidFormat

    val payloadB64 = body.substring(0, dotIdx)
    val sig = body.substring(dotIdx + 1).uppercase()
    val expectedSig = LicenseCrypto.hmacHex("ICRX1|$payloadB64").take(12).uppercase()
    if (!constantTimeEquals(sig, expectedSig)) {
      return DecodeOutcome.TamperedOrWrongKey
    }

    return runCatching {
      val compressed = decodeBase64Url(payloadB64) ?: return@runCatching DecodeOutcome.InvalidFormat
      val jsonBytes = inflate(compressed)
      val obj = JSONObject(String(jsonBytes, Charsets.UTF_8))
      DecodeOutcome.Valid(fromJson(obj))
    }.getOrElse { DecodeOutcome.InvalidFormat }
  }

  private fun extractTokenFromText(raw: String): String? {
    val startIdx = raw.indexOf(PREFIX)
    if (startIdx < 0) return null
    val sub = raw.substring(startIdx).trim()
    val endIdx = sub.indexOfFirst { it.isWhitespace() }
    val candidate = if (endIdx > 0) sub.substring(0, endIdx) else sub
    return candidate.trimEnd { ch ->
      !(ch.isLetterOrDigit() || ch == '.' || ch == '_' || ch == '-' || ch == ':')
    }
  }

  fun toJson(p: PatientPrescription): JSONObject =
    JSONObject().apply {
      put("id", p.rxId)
      put("pn", p.patientName.take(28))
      put("tn", p.therapistName.take(36))
      put("tw", p.therapistWhatsapp.filter { it.isDigit() }.take(18))
      put("ti", p.title.take(48))
      put("pt", p.programType.ordinal)
      put("fid", p.frequencyId)
      put("vj", p.vitalJourneyMode.ordinal)
      put("tk", p.tutaKillaSession.ordinal)
      put("as", p.audioStyle.ordinal)
      put("bp", p.binauralPreset.ordinal)
      put("sp", p.spatial8DSpeed.ordinal)
      put("du", p.durationMinutes)
      put("vr", p.voiceRepeatSeconds)
      put("mt", p.mantraTitle.take(42))
      put("mx", p.mantraText.take(200))
      put("gn", p.guidanceNote.take(140))
      put("ds", p.totalDoses.coerceIn(1, 90))
      put("vd", p.validDays.coerceIn(0, 365))
      put("ts", p.issuedAtMs)
    }

  fun fromJson(obj: JSONObject): PatientPrescription {
    val ptIdx = obj.optInt("pt", 0).coerceIn(0, RecommendedProgramType.entries.lastIndex)
    val vjIdx = obj.optInt("vj", 0).coerceIn(0, VitalJourneyMode.entries.lastIndex)
    val tkIdx = obj.optInt("tk", 0).coerceIn(0, SessionType.entries.lastIndex)
    val asIdx = obj.optInt("as", 1).coerceIn(0, ChakraAudioStyle.entries.lastIndex)
    val bpIdx = obj.optInt("bp", 1).coerceIn(0, BinauralWavePreset.entries.lastIndex)
    val spIdx = obj.optInt("sp", 1).coerceIn(0, Spatial8DSpeed.entries.lastIndex)
    return PatientPrescription(
      rxId = obj.optString("id", "").ifBlank { "RX000001" },
      patientName = obj.optString("pn", ""),
      therapistName = obj.optString("tn", "Centro Terapéutico Inti Chakras"),
      therapistWhatsapp = obj.optString("tw", ""),
      title = obj.optString("ti", "Tratamiento Personalizado"),
      programType = RecommendedProgramType.entries[ptIdx],
      frequencyId = obj.optString("fid", "chakra_528"),
      vitalJourneyMode = VitalJourneyMode.entries[vjIdx],
      tutaKillaSession = SessionType.entries[tkIdx],
      audioStyle = ChakraAudioStyle.entries[asIdx],
      binauralPreset = BinauralWavePreset.entries[bpIdx],
      spatial8DSpeed = Spatial8DSpeed.entries[spIdx],
      durationMinutes = obj.optInt("du", 15).coerceIn(1, 60),
      voiceRepeatSeconds = obj.optInt("vr", 30).coerceIn(15, 90),
      mantraTitle = obj.optString("mt", ""),
      mantraText = obj.optString("mx", ""),
      guidanceNote = obj.optString("gn", ""),
      totalDoses = obj.optInt("ds", 5).coerceIn(1, 90),
      validDays = obj.optInt("vd", 0).coerceIn(0, 365),
      issuedAtMs = obj.optLong("ts", System.currentTimeMillis()),
    )
  }

  private fun constantTimeEquals(a: String, b: String): Boolean {
    if (a.length != b.length) return false
    var diff = 0
    for (i in a.indices) {
      diff = diff or (a[i].code xor b[i].code)
    }
    return diff == 0
  }

  private fun deflate(input: ByteArray): ByteArray {
    val deflater = Deflater(Deflater.BEST_COMPRESSION, false)
    deflater.setInput(input)
    deflater.finish()
    val out = ByteArrayOutputStream(input.size)
    val buffer = ByteArray(256)
    while (!deflater.finished()) {
      val count = deflater.deflate(buffer)
      if (count > 0) out.write(buffer, 0, count)
    }
    deflater.end()
    return out.toByteArray()
  }

  private fun inflate(input: ByteArray): ByteArray {
    val inflater = Inflater(false)
    inflater.setInput(input)
    val out = ByteArrayOutputStream(input.size * 2)
    val buffer = ByteArray(256)
    var guard = 0
    while (!inflater.finished() && guard < 128) {
      val count = inflater.inflate(buffer)
      if (count == 0) {
        if (inflater.needsInput() || inflater.needsDictionary()) break
      } else {
        out.write(buffer, 0, count)
      }
      guard++
    }
    inflater.end()
    return out.toByteArray()
  }

  private const val B64_URL =
    "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

  private fun encodeBase64Url(data: ByteArray): String {
    val out = StringBuilder((data.size * 4 + 2) / 3)
    var i = 0
    while (i < data.size) {
      val b0 = data[i].toInt() and 0xFF
      val has1 = i + 1 < data.size
      val has2 = i + 2 < data.size
      val b1 = if (has1) data[i + 1].toInt() and 0xFF else 0
      val b2 = if (has2) data[i + 2].toInt() and 0xFF else 0

      out.append(B64_URL[(b0 ushr 2) and 0x3F])
      out.append(B64_URL[((b0 and 0x03) shl 4) or ((b1 ushr 4) and 0x0F)])
      if (has1) out.append(B64_URL[((b1 and 0x0F) shl 2) or ((b2 ushr 6) and 0x03)])
      if (has2) out.append(B64_URL[b2 and 0x3F])
      i += 3
    }
    return out.toString()
  }

  private fun decodeBase64Url(input: String): ByteArray? {
    val clean = input.trim().trimEnd('=')
    if (clean.isEmpty()) return ByteArray(0)
    val lookup = IntArray(128) { -1 }
    for (idx in B64_URL.indices) lookup[B64_URL[idx].code] = idx

    val out = ByteArrayOutputStream((clean.length * 3) / 4)
    var buffer = 0
    var bitsLeft = 0
    for (ch in clean) {
      val code = ch.code
      if (code >= 128) return null
      val v = lookup[code]
      if (v < 0) return null
      buffer = (buffer shl 6) or v
      bitsLeft += 6
      if (bitsLeft >= 8) {
        out.write((buffer ushr (bitsLeft - 8)) and 0xFF)
        bitsLeft -= 8
      }
    }
    return out.toByteArray()
  }
}
