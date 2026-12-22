package com.example.licensing

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import java.io.File
import java.util.UUID
import kotlin.math.ceil

enum class EffectiveTier {
  TRIAL_PRO,
  PAID_BASIC,
  PAID_PRO,
  EXPIRED,
}

data class LicenseStatus(
  val deviceCode: String,
  val tier: EffectiveTier,
  val isLifetime: Boolean,
  val daysRemaining: Int,
  val expiresAtMs: Long,
  val clockTamperDetected: Boolean,
) {
  val canUseSessions: Boolean
    get() = tier != EffectiveTier.EXPIRED

  val canUseVoice: Boolean
    get() = tier == EffectiveTier.TRIAL_PRO || tier == EffectiveTier.PAID_PRO

  val canUseAiAssistant: Boolean
    get() = tier == EffectiveTier.TRIAL_PRO || tier == EffectiveTier.PAID_PRO

  val shortBadgeText: String
    get() =
      when (tier) {
        EffectiveTier.TRIAL_PRO ->
          if (daysRemaining <= 1) "⏳ Queda 1 día de prueba gratis"
          else "⏳ Quedan $daysRemaining días de prueba gratis"
        EffectiveTier.PAID_BASIC ->
          if (isLifetime) "✅ Plan Básico • Activo permanente"
          else if (daysRemaining <= 1) "✅ Plan Básico • Queda 1 día"
          else "✅ Plan Básico • Quedan $daysRemaining días"
        EffectiveTier.PAID_PRO ->
          if (isLifetime) "👑 Plan PRO • Activo permanente"
          else if (daysRemaining <= 1) "👑 Plan PRO • Queda 1 día"
          else "👑 Plan PRO • Quedan $daysRemaining días"
        EffectiveTier.EXPIRED -> "🔒 Prueba vencida · Activar plan"
      }
}

sealed class ActivationResult {
  data class Activated(val status: LicenseStatus, val message: String) : ActivationResult()
  data class Rejected(val message: String) : ActivationResult()
}

class LicenseManager(private val context: Context) {

  private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  private val stateBackupFile = File(context.filesDir, ".ic_sys_license.dat")

  companion object {
    const val WHATSAPP_NUMBER_INTL = "593992928543"
    private const val PREFS_NAME = "inti_chakras_license_prefs"
    private const val TRIAL_DAYS = 7L
    private const val DAY_MS = 24L * 60L * 60L * 1000L

    private const val KEY_DEVICE_CODE = "device_code"
    private const val KEY_TRIAL_START = "trial_start_ms"
    private const val KEY_MAX_SEEN_TIME = "max_seen_time_ms"
    private const val KEY_PAID_PLAN = "paid_plan"
    private const val KEY_PAID_EXPIRES = "paid_expires_ms"
    private const val KEY_PAID_LIFETIME = "paid_lifetime"
    private const val KEY_REDEEMED_CODES = "redeemed_codes"
  }

  @SuppressLint("HardwareIds")
  fun getOrCreateDeviceCode(): String {
    val existing = prefs.getString(KEY_DEVICE_CODE, null)
    if (!existing.isNullOrBlank()) return existing

    val androidId =
      runCatching {
        Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
      }.getOrNull()

    val seed =
      if (!androidId.isNullOrBlank() && androidId != "9774d56d682e549c") {
        androidId
      } else {
        val savedSeedKey = "persistent_fallback_seed"
        val savedSeed = prefs.getString(savedSeedKey, null)
        if (!savedSeed.isNullOrBlank()) {
          savedSeed
        } else {
          val newSeed = UUID.randomUUID().toString()
          prefs.edit().putString(savedSeedKey, newSeed).apply()
          newSeed
        }
      }

    val derived = LicenseCrypto.deriveDeviceCode(seed)
    prefs.edit().putString(KEY_DEVICE_CODE, derived).apply()
    return derived
  }

  fun currentStatus(nowMs: Long = System.currentTimeMillis()): LicenseStatus {
    restoreBackupIfPrefsMissing()
    val deviceCode = getOrCreateDeviceCode()

    var trialStart = prefs.getLong(KEY_TRIAL_START, 0L)
    if (trialStart <= 0L) {
      trialStart = nowMs
      prefs.edit().putLong(KEY_TRIAL_START, trialStart).putLong(KEY_MAX_SEEN_TIME, nowMs).apply()
      persistSignedBackup()
    }

    val maxSeen = prefs.getLong(KEY_MAX_SEEN_TIME, trialStart)
    val clockTamper = nowMs + (60L * 60L * 1000L) < maxSeen
    val effectiveNow = if (nowMs >= maxSeen) nowMs else maxSeen
    if (nowMs > maxSeen) {
      prefs.edit().putLong(KEY_MAX_SEEN_TIME, nowMs).apply()
      persistSignedBackup()
    }

    val paidPlanCode = prefs.getInt(KEY_PAID_PLAN, 0)
    val paidLifetime = prefs.getBoolean(KEY_PAID_LIFETIME, false)
    val paidExpires = prefs.getLong(KEY_PAID_EXPIRES, 0L)

    if (paidPlanCode != 0) {
      val plan = LicensePlan.entries.firstOrNull { it.code == paidPlanCode }
      if (plan != null && (paidLifetime || paidExpires > effectiveNow)) {
        val remDays =
          if (paidLifetime) Int.MAX_VALUE
          else ceil((paidExpires - effectiveNow).toDouble() / DAY_MS.toDouble()).toInt().coerceAtLeast(1)
        val tier = if (plan == LicensePlan.PRO) EffectiveTier.PAID_PRO else EffectiveTier.PAID_BASIC
        return LicenseStatus(
          deviceCode = deviceCode,
          tier = tier,
          isLifetime = paidLifetime,
          daysRemaining = remDays,
          expiresAtMs = paidExpires,
          clockTamperDetected = clockTamper,
        )
      }
    }

    val trialEnd = trialStart + (TRIAL_DAYS * DAY_MS)
    if (trialEnd > effectiveNow) {
      val remDays =
        ceil((trialEnd - effectiveNow).toDouble() / DAY_MS.toDouble()).toInt().coerceIn(1, 7)
      return LicenseStatus(
        deviceCode = deviceCode,
        tier = EffectiveTier.TRIAL_PRO,
        isLifetime = false,
        daysRemaining = remDays,
        expiresAtMs = trialEnd,
        clockTamperDetected = clockTamper,
      )
    }

    return LicenseStatus(
      deviceCode = deviceCode,
      tier = EffectiveTier.EXPIRED,
      isLifetime = false,
      daysRemaining = 0,
      expiresAtMs = trialEnd,
      clockTamperDetected = clockTamper,
    )
  }

  fun activateCode(rawCode: String, nowMs: Long = System.currentTimeMillis()): ActivationResult {
    val statusBefore = currentStatus(nowMs)
    when (val verification = LicenseCrypto.verifyActivationCode(rawCode, statusBefore.deviceCode)) {
      LicenseCrypto.VerifyOutcome.InvalidFormat -> {
        return ActivationResult.Rejected(
          "El código no tiene el formato correcto. Debe tener 16 caracteres (ej. XXXX-XXXX-XXXX-XXXX)."
        )
      }
      LicenseCrypto.VerifyOutcome.IsPackCodeInstead -> {
        return ActivationResult.Rejected(
          "Este código corresponde a un Pack de Guías para Consultantes. Ingrésalo en «Enviar a Consultante → Recargar Pack»."
        )
      }
      LicenseCrypto.VerifyOutcome.WrongDeviceOrTampered -> {
        return ActivationResult.Rejected(
          "Este código no corresponde a tu teléfono (${statusBefore.deviceCode}) o tiene un error al copiarlo."
        )
      }
      is LicenseCrypto.VerifyOutcome.Valid -> {
        val payload = verification.payload
        val redeemed = prefs.getStringSet(KEY_REDEEMED_CODES, emptySet())?.toMutableSet() ?: mutableSetOf()
        val codeToken = LicenseCrypto.hmacHex("REDEEM|${payload.normalizedCode}").take(24)
        if (redeemed.contains(codeToken)) {
          return ActivationResult.Rejected(
            "Este código ya fue utilizado anteriormente. Pide un código nuevo por WhatsApp."
          )
        }

        if (statusBefore.tier == EffectiveTier.PAID_PRO && payload.plan == LicensePlan.BASIC) {
          return ActivationResult.Rejected(
            "Ya tienes un Plan PRO activo. No puedes bajar a Plan Básico mientras tu PRO siga vigente."
          )
        }

        val effectiveNow = maxOf(nowMs, prefs.getLong(KEY_MAX_SEEN_TIME, nowMs))
        val trialStart = prefs.getLong(KEY_TRIAL_START, effectiveNow)
        val trialEnd = trialStart + (TRIAL_DAYS * DAY_MS)
        val newLifetime: Boolean
        val newExpiresMs: Long

        if (payload.duration == LicenseDuration.LIFETIME) {
          newLifetime = true
          newExpiresMs = Long.MAX_VALUE
        } else {
          val addMs = (payload.duration.days ?: 30).toLong() * DAY_MS
          val currentPaidPlan = prefs.getInt(KEY_PAID_PLAN, 0)
          val currentPaidExpires = prefs.getLong(KEY_PAID_EXPIRES, 0L)
          val baseMs =
            when {
              currentPaidPlan == payload.plan.code && currentPaidExpires > effectiveNow ->
                currentPaidExpires
              currentPaidPlan == 0 && trialEnd > effectiveNow ->
                trialEnd
              else ->
                effectiveNow
            }
          newLifetime = statusBefore.isLifetime && currentPaidPlan == payload.plan.code
          newExpiresMs = baseMs + addMs
        }

        redeemed.add(codeToken)
        prefs
          .edit()
          .putInt(KEY_PAID_PLAN, payload.plan.code)
          .putBoolean(KEY_PAID_LIFETIME, newLifetime)
          .putLong(KEY_PAID_EXPIRES, newExpiresMs)
          .putLong(KEY_MAX_SEEN_TIME, effectiveNow)
          .putStringSet(KEY_REDEEMED_CODES, redeemed)
          .apply()

        persistSignedBackup()
        val updated = currentStatus(nowMs)
        val durationText =
          if (newLifetime) "Permanente" else "${payload.duration.label}"
        return ActivationResult.Activated(
          status = updated,
          message = "✅ ¡Activado! ${payload.plan.displayName} ($durationText).",
        )
      }
    }
  }

  private fun persistSignedBackup() {
    runCatching {
      val dev = prefs.getString(KEY_DEVICE_CODE, "") ?: ""
      val tStart = prefs.getLong(KEY_TRIAL_START, 0L)
      val maxSeen = prefs.getLong(KEY_MAX_SEEN_TIME, 0L)
      val plan = prefs.getInt(KEY_PAID_PLAN, 0)
      val exp = prefs.getLong(KEY_PAID_EXPIRES, 0L)
      val life = if (prefs.getBoolean(KEY_PAID_LIFETIME, false)) 1 else 0
      val redeemed = (prefs.getStringSet(KEY_REDEEMED_CODES, emptySet()) ?: emptySet()).joinToString(",")
      val body = "$dev|$tStart|$maxSeen|$plan|$exp|$life|$redeemed"
      val sig = LicenseCrypto.hmacHex("STATE|$body").take(32)
      stateBackupFile.writeText("$sig\n$body")
    }
  }

  private fun restoreBackupIfPrefsMissing() {
    if (prefs.contains(KEY_TRIAL_START)) return
    runCatching {
      if (!stateBackupFile.exists()) return
      val lines = stateBackupFile.readLines()
      if (lines.size < 2) return
      val sig = lines[0].trim()
      val body = lines[1]
      val expected = LicenseCrypto.hmacHex("STATE|$body").take(32)
      if (sig != expected) return

      val parts = body.split("|")
      if (parts.size < 7) return
      val dev = parts[0]
      val tStart = parts[1].toLongOrNull() ?: return
      val maxSeen = parts[2].toLongOrNull() ?: tStart
      val plan = parts[3].toIntOrNull() ?: 0
      val exp = parts[4].toLongOrNull() ?: 0L
      val life = parts[5] == "1"
      val redeemed = parts[6].split(",").filter { it.isNotBlank() }.toSet()

      prefs
        .edit()
        .putString(KEY_DEVICE_CODE, dev)
        .putLong(KEY_TRIAL_START, tStart)
        .putLong(KEY_MAX_SEEN_TIME, maxSeen)
        .putInt(KEY_PAID_PLAN, plan)
        .putLong(KEY_PAID_EXPIRES, exp)
        .putBoolean(KEY_PAID_LIFETIME, life)
        .putStringSet(KEY_REDEEMED_CODES, redeemed)
        .apply()
    }
  }
}
