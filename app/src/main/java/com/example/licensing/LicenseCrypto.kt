package com.example.licensing

import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

enum class LicensePlan(val code: Int, val displayName: String) {
  BASIC(1, "Plan Básico"),
  PRO(2, "Plan PRO"),
}

enum class PackOption(val code: Int, val treatmentsCount: Int, val label: String) {
  PACK_5(1, 5, "5 envíos (Cortesía / Prueba)"),
  PACK_15(2, 15, "15 tratamientos (Pack Inicio)"),
  PACK_25(3, 25, "25 tratamientos (Pack Consulta)"),
  PACK_50(4, 50, "50 tratamientos (Pack Centro)"),
  PACK_100(5, 100, "100 tratamientos (Pack Avanzado)"),
  PACK_150(6, 150, "150 guías (Pack Centro Holístico)");

  companion object {
    fun fromCode(code: Int): PackOption? = entries.firstOrNull { it.code == code }
  }
}

enum class LicenseDuration(val code: Int, val days: Int?, val label: String) {
  DAYS_3(7, 3, "3 días (Regalo encuesta)"),
  DAYS_7(1, 7, "7 días"),
  DAYS_15(2, 15, "15 días"),
  DAYS_30(3, 30, "1 mes (30 días)"),
  DAYS_90(4, 90, "3 meses (90 días)"),
  DAYS_180(5, 180, "6 meses (180 días)"),
  DAYS_365(6, 365, "1 año (365 días)"),
  LIFETIME(255, null, "Permanente (Vitalicio)");

  companion object {
    fun fromCode(code: Int): LicenseDuration? = entries.firstOrNull { it.code == code }
  }
}

data class DecodedLicensePayload(
  val plan: LicensePlan,
  val duration: LicenseDuration,
  val anyDevice: Boolean,
  val salt: Int,
  val normalizedCode: String,
)

data class DecodedPackPayload(
  val pack: PackOption,
  val anyDevice: Boolean,
  val salt: Int,
  val normalizedCode: String,
)

object LicenseCrypto {
  // 32 characters without ambiguous 0, O, 1, I
  const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
  private const val VERSION_1 = 1
  private const val PLAN_CODE_PACK = 3
  // Independent secret key for Inti Chakras (matches IntiChakras_Generador_Codigos.html)
  private const val SECRET_KEY = "OmarIntiChakras#2026!SolSolfeggio\$EC593"

  fun normalizeDeviceCode(raw: String): String {
    val clean = raw.uppercase().filter { it in ALPHABET }
    return if (clean.length == 8) {
      "${clean.substring(0, 4)}-${clean.substring(4, 8)}"
    } else {
      clean
    }
  }

  fun deriveDeviceCode(rawSeed: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest("ICID:$rawSeed".toByteArray(Charsets.UTF_8))
    val chars = encodeBase32(digest.copyOfRange(0, 5))
    return "${chars.substring(0, 4)}-${chars.substring(4, 8)}"
  }

  fun generateActivationCode(
    deviceCode: String,
    plan: LicensePlan,
    duration: LicenseDuration,
    salt: Int,
    anyDevice: Boolean = false,
  ): String = buildSigned16Code(deviceCode, plan.code, duration.code, salt, anyDevice)

  fun generatePackCode(
    deviceCode: String,
    pack: PackOption,
    salt: Int,
    anyDevice: Boolean = false,
  ): String = buildSigned16Code(deviceCode, PLAN_CODE_PACK, pack.code, salt, anyDevice)

  private fun buildSigned16Code(
    deviceCode: String,
    planCode: Int,
    subCode: Int,
    salt: Int,
    anyDevice: Boolean,
  ): String {
    val cleanDevice = if (anyDevice) "ANY" else normalizeDeviceCode(deviceCode).replace("-", "")
    val byte0 = ((VERSION_1 shl 4) or (if (anyDevice) 0x08 else 0x00) or (planCode and 0x07)) and 0xFF
    val byte1 = subCode and 0xFF
    val safeSalt = salt and 0xFFFF
    val byte2 = (safeSalt ushr 8) and 0xFF
    val byte3 = safeSalt and 0xFF

    val macBytes = computeTagBytes(cleanDevice, byte0, byte1, safeSalt)
    val payload = ByteArray(10)
    payload[0] = byte0.toByte()
    payload[1] = byte1.toByte()
    payload[2] = byte2.toByte()
    payload[3] = byte3.toByte()
    for (i in 0 until 6) {
      payload[4 + i] = macBytes[i]
    }
    val raw = encodeBase32(payload)
    return "${raw.substring(0, 4)}-${raw.substring(4, 8)}-${raw.substring(8, 12)}-${raw.substring(12, 16)}"
  }

  sealed class VerifyOutcome {
    data class Valid(val payload: DecodedLicensePayload) : VerifyOutcome()
    data object IsPackCodeInstead : VerifyOutcome()
    data object InvalidFormat : VerifyOutcome()
    data object WrongDeviceOrTampered : VerifyOutcome()
  }

  sealed class VerifyPackOutcome {
    data class Valid(val payload: DecodedPackPayload) : VerifyPackOutcome()
    data object IsLicenseCodeInstead : VerifyPackOutcome()
    data object InvalidFormat : VerifyPackOutcome()
    data object WrongDeviceOrTampered : VerifyPackOutcome()
  }

  fun verifyActivationCode(rawInput: String, myDeviceCode: String): VerifyOutcome {
    var cleaned = rawInput.trim().uppercase().replace("-", "").replace(" ", "")
    if ((cleaned.startsWith("IC") || cleaned.startsWith("TK")) && cleaned.length == 18) {
      cleaned = cleaned.substring(2)
    }
    if (cleaned.length != 16 || cleaned.any { it !in ALPHABET }) {
      return VerifyOutcome.InvalidFormat
    }

    val bytes = decodeBase32(cleaned) ?: return VerifyOutcome.InvalidFormat
    if (bytes.size != 10) return VerifyOutcome.InvalidFormat

    val byte0 = bytes[0].toInt() and 0xFF
    val version = (byte0 ushr 4) and 0x0F
    if (version != VERSION_1) return VerifyOutcome.InvalidFormat

    val anyDevice = (byte0 and 0x08) != 0
    val planCode = byte0 and 0x07
    if (planCode == PLAN_CODE_PACK) return VerifyOutcome.IsPackCodeInstead
    val plan = LicensePlan.entries.firstOrNull { it.code == planCode } ?: return VerifyOutcome.InvalidFormat

    val byte1 = bytes[1].toInt() and 0xFF
    val duration = LicenseDuration.fromCode(byte1) ?: return VerifyOutcome.InvalidFormat

    val salt = ((bytes[2].toInt() and 0xFF) shl 8) or (bytes[3].toInt() and 0xFF)
    val cleanDevice = if (anyDevice) "ANY" else normalizeDeviceCode(myDeviceCode).replace("-", "")
    val expectedTag = computeTagBytes(cleanDevice, byte0, byte1, salt)

    var diff = 0
    for (i in 0 until 6) {
      diff = diff or ((bytes[4 + i].toInt() and 0xFF) xor (expectedTag[i].toInt() and 0xFF))
    }
    if (diff != 0) {
      return VerifyOutcome.WrongDeviceOrTampered
    }

    val formatted =
      "${cleaned.substring(0, 4)}-${cleaned.substring(4, 8)}-${cleaned.substring(8, 12)}-${cleaned.substring(12, 16)}"
    return VerifyOutcome.Valid(
      DecodedLicensePayload(
        plan = plan,
        duration = duration,
        anyDevice = anyDevice,
        salt = salt,
        normalizedCode = formatted,
      )
    )
  }

  fun verifyPackCode(rawInput: String, myDeviceCode: String): VerifyPackOutcome {
    var cleaned = rawInput.trim().uppercase().replace("-", "").replace(" ", "")
    if ((cleaned.startsWith("IC") || cleaned.startsWith("TK") || cleaned.startsWith("PK")) &&
      cleaned.length == 18
    ) {
      cleaned = cleaned.substring(2)
    }
    if (cleaned.length != 16 || cleaned.any { it !in ALPHABET }) {
      return VerifyPackOutcome.InvalidFormat
    }

    val bytes = decodeBase32(cleaned) ?: return VerifyPackOutcome.InvalidFormat
    if (bytes.size != 10) return VerifyPackOutcome.InvalidFormat

    val byte0 = bytes[0].toInt() and 0xFF
    val version = (byte0 ushr 4) and 0x0F
    if (version != VERSION_1) return VerifyPackOutcome.InvalidFormat

    val anyDevice = (byte0 and 0x08) != 0
    val planCode = byte0 and 0x07
    if (planCode == LicensePlan.BASIC.code || planCode == LicensePlan.PRO.code) {
      return VerifyPackOutcome.IsLicenseCodeInstead
    }
    if (planCode != PLAN_CODE_PACK) return VerifyPackOutcome.InvalidFormat

    val byte1 = bytes[1].toInt() and 0xFF
    val pack = PackOption.fromCode(byte1) ?: return VerifyPackOutcome.InvalidFormat

    val salt = ((bytes[2].toInt() and 0xFF) shl 8) or (bytes[3].toInt() and 0xFF)
    val cleanDevice = if (anyDevice) "ANY" else normalizeDeviceCode(myDeviceCode).replace("-", "")
    val expectedTag = computeTagBytes(cleanDevice, byte0, byte1, salt)

    var diff = 0
    for (i in 0 until 6) {
      diff = diff or ((bytes[4 + i].toInt() and 0xFF) xor (expectedTag[i].toInt() and 0xFF))
    }
    if (diff != 0) {
      return VerifyPackOutcome.WrongDeviceOrTampered
    }

    val formatted =
      "${cleaned.substring(0, 4)}-${cleaned.substring(4, 8)}-${cleaned.substring(8, 12)}-${cleaned.substring(12, 16)}"
    return VerifyPackOutcome.Valid(
      DecodedPackPayload(
        pack = pack,
        anyDevice = anyDevice,
        salt = salt,
        normalizedCode = formatted,
      )
    )
  }

  fun hmacHex(message: String): String {
    val mac = Mac.getInstance("HmacSHA256")
    mac.init(SecretKeySpec(SECRET_KEY.toByteArray(Charsets.UTF_8), "HmacSHA256"))
    val digest = mac.doFinal(message.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
  }

  private fun computeTagBytes(cleanDevice: String, byte0: Int, byte1: Int, salt: Int): ByteArray {
    val mac = Mac.getInstance("HmacSHA256")
    mac.init(SecretKeySpec(SECRET_KEY.toByteArray(Charsets.UTF_8), "HmacSHA256"))
    val input = "IC1|$cleanDevice|$byte0|$byte1|$salt"
    val full = mac.doFinal(input.toByteArray(Charsets.UTF_8))
    return full.copyOfRange(0, 6)
  }

  fun encodeBase32(data: ByteArray): String {
    val out = StringBuilder((data.size * 8 + 4) / 5)
    var buffer = 0
    var bitsLeft = 0
    for (b in data) {
      buffer = (buffer shl 8) or (b.toInt() and 0xFF)
      bitsLeft += 8
      while (bitsLeft >= 5) {
        val index = (buffer ushr (bitsLeft - 5)) and 0x1F
        bitsLeft -= 5
        out.append(ALPHABET[index])
      }
    }
    if (bitsLeft > 0) {
      val index = (buffer shl (5 - bitsLeft)) and 0x1F
      out.append(ALPHABET[index])
    }
    return out.toString()
  }

  fun decodeBase32(text: String): ByteArray? {
    val out = ArrayList<Byte>((text.length * 5) / 8)
    var buffer = 0
    var bitsLeft = 0
    for (ch in text) {
      val idx = ALPHABET.indexOf(ch)
      if (idx < 0) return null
      buffer = (buffer shl 5) or idx
      bitsLeft += 5
      if (bitsLeft >= 8) {
        out.add(((buffer ushr (bitsLeft - 8)) and 0xFF).toByte())
        bitsLeft -= 8
      }
    }
    return out.toByteArray()
  }
}
