package com.example.licensing

import android.content.Context
import com.example.model.GeneratedPrescriptionRecord
import com.example.model.PatientActivePlan
import com.example.model.PatientPrescription
import com.example.model.PatientPrescriptionCodec
import com.example.model.TherapistPackSummary
import java.io.File
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

sealed class PackRechargeResult {
  data class Activated(val addedCount: Int, val newBalance: Int, val message: String) :
    PackRechargeResult()

  data class Rejected(val message: String) : PackRechargeResult()
}

sealed class IssuePrescriptionResult {
  data class Success(
    val prescription: PatientPrescription,
    val encodedCode: String,
    val creditsRemaining: Int,
  ) : IssuePrescriptionResult()

  data class InsufficientCredits(val message: String) : IssuePrescriptionResult()
}

sealed class ActivatePatientPlanResult {
  data class Success(val activePlan: PatientActivePlan, val message: String) :
    ActivatePatientPlanResult()

  data class Rejected(val message: String) : ActivatePatientPlanResult()
}

class PatientPrescriptionManager(private val context: Context) {

  private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  private val creditsBackupFile = File(context.filesDir, ".ic_sys_packs.dat")
  private val patientPlanBackupFile = File(context.filesDir, ".ic_sys_patient.dat")

  companion object {
    private const val PREFS_NAME = "inti_chakras_patient_rx_prefs"
    private const val INITIAL_COURTESY_SENDS = 5

    private const val KEY_THERAPIST_NAME = "therapist_name"
    private const val KEY_THERAPIST_WA = "therapist_whatsapp"
    private const val KEY_CREDITS_REMAINING = "credits_remaining"
    private const val KEY_TOTAL_ACQUIRED_TREATMENTS = "total_acquired_treatments"
    private const val KEY_TOTAL_SENT = "total_sent"
    private const val KEY_COURTESY_GRANTED = "courtesy_granted"
    private const val KEY_REDEEMED_PACK_CODES = "redeemed_pack_codes"
    private const val KEY_ISSUED_HISTORY_JSON = "issued_history_json"

    private const val KEY_PATIENT_ACTIVE_CODE = "patient_active_code"
    private const val KEY_PATIENT_DOSES_COMPLETED = "patient_doses_completed"
    private const val KEY_PATIENT_ACTIVATED_AT = "patient_activated_at"
    private const val KEY_PATIENT_LAST_SESSION_AT = "patient_last_session_at"
    private const val KEY_PATIENT_REMINDER_ON = "patient_reminder_on"
    private const val KEY_PATIENT_REMINDER_HOUR = "patient_reminder_hour"
    private const val KEY_PATIENT_REMINDER_MIN = "patient_reminder_min"
    private const val KEY_REDEEMED_RX_IDS = "patient_redeemed_rx_ids"
    private const val KEY_PATIENT_MODE_PREFERRED = "patient_mode_preferred"
  }

  // --- Therapist Side (Packs & Prescription Generation) ---

  fun ensureCourtesyGrantIfEligible(canUseProFeatures: Boolean) {
    restoreTherapistBackupIfMissing()
    if (canUseProFeatures && !prefs.getBoolean(KEY_COURTESY_GRANTED, false)) {
      val current = prefs.getInt(KEY_CREDITS_REMAINING, 0)
      val totalAcquired = prefs.getInt(KEY_TOTAL_ACQUIRED_TREATMENTS, current)
      prefs
        .edit()
        .putBoolean(KEY_COURTESY_GRANTED, true)
        .putInt(KEY_CREDITS_REMAINING, current + INITIAL_COURTESY_SENDS)
        .putInt(KEY_TOTAL_ACQUIRED_TREATMENTS, totalAcquired + INITIAL_COURTESY_SENDS)
        .apply()
      persistTherapistBackup()
    }
  }

  fun currentTherapistSummary(canUseProFeatures: Boolean): TherapistPackSummary {
    ensureCourtesyGrantIfEligible(canUseProFeatures)
    val creditsRem = prefs.getInt(KEY_CREDITS_REMAINING, 0).coerceAtLeast(0)
    val totalAcq = prefs.getInt(KEY_TOTAL_ACQUIRED_TREATMENTS, creditsRem).coerceAtLeast(creditsRem)
    return TherapistPackSummary(
      therapistName =
        prefs.getString(KEY_THERAPIST_NAME, null)?.takeIf { it.isNotBlank() }
          ?: "Centro Naturopático",
      therapistWhatsapp =
        prefs.getString(KEY_THERAPIST_WA, null)?.takeIf { it.isNotBlank() } ?: "",
      creditsRemaining = creditsRem,
      totalAcquiredTreatments = totalAcq,
      totalSentCount = prefs.getInt(KEY_TOTAL_SENT, 0).coerceAtLeast(0),
      courtesyGranted = prefs.getBoolean(KEY_COURTESY_GRANTED, false),
      history = loadHistory(),
    )
  }

  fun updateTherapistProfile(name: String, whatsapp: String) {
    val cleanName = name.trim().take(36)
    val cleanWa = whatsapp.filter { it.isDigit() }.take(18)
    prefs
      .edit()
      .putString(KEY_THERAPIST_NAME, cleanName)
      .putString(KEY_THERAPIST_WA, cleanWa)
      .apply()
  }

  fun redeemPackCode(rawCode: String, myDeviceCode: String): PackRechargeResult {
    restoreTherapistBackupIfMissing()
    when (val outcome = LicenseCrypto.verifyPackCode(rawCode, myDeviceCode)) {
      LicenseCrypto.VerifyPackOutcome.InvalidFormat -> {
        return PackRechargeResult.Rejected(
          "Código de pack inválido. Debe tener 16 caracteres (ej. XXXX-XXXX-XXXX-XXXX)."
        )
      }
      LicenseCrypto.VerifyPackOutcome.IsLicenseCodeInstead -> {
        return PackRechargeResult.Rejected(
          "Este código corresponde a una Licencia Básica/PRO. Ingrésalo en la pantalla «Licencia»."
        )
      }
      LicenseCrypto.VerifyPackOutcome.WrongDeviceOrTampered -> {
        return PackRechargeResult.Rejected(
          "Este código de pack no corresponde a tu teléfono ($myDeviceCode) o tiene un error al copiarlo."
        )
      }
      is LicenseCrypto.VerifyPackOutcome.Valid -> {
        val payload = outcome.payload
        val redeemed =
          prefs.getStringSet(KEY_REDEEMED_PACK_CODES, emptySet())?.toMutableSet() ?: mutableSetOf()
        val token = LicenseCrypto.hmacHex("PACKREDEEM|${payload.normalizedCode}").take(24)
        if (redeemed.contains(token)) {
          return PackRechargeResult.Rejected(
            "Este código de pack ya fue canjeado anteriormente."
          )
        }
        val oldBal = prefs.getInt(KEY_CREDITS_REMAINING, 0).coerceAtLeast(0)
        val newBal = oldBal + payload.pack.treatmentsCount
        val oldTotal = prefs.getInt(KEY_TOTAL_ACQUIRED_TREATMENTS, oldBal).coerceAtLeast(oldBal)
        val newTotal = oldTotal + payload.pack.treatmentsCount
        redeemed.add(token)
        prefs
          .edit()
          .putInt(KEY_CREDITS_REMAINING, newBal)
          .putInt(KEY_TOTAL_ACQUIRED_TREATMENTS, newTotal)
          .putStringSet(KEY_REDEEMED_PACK_CODES, redeemed)
          .apply()
        persistTherapistBackup()
        return PackRechargeResult.Activated(
          addedCount = payload.pack.treatmentsCount,
          newBalance = newBal,
          message =
            "✅ ¡Pack activado! +${payload.pack.treatmentsCount} tratamientos añadidos (Disponible: $newBal).",
        )
      }
    }
  }

  fun issuePrescription(draft: PatientPrescription): IssuePrescriptionResult {
    restoreTherapistBackupIfMissing()
    val balance = prefs.getInt(KEY_CREDITS_REMAINING, 0).coerceAtLeast(0)
    if (balance <= 0) {
      return IssuePrescriptionResult.InsufficientCredits(
        "No te quedan envíos disponibles en tu saldo. Adquiere un Pack para usuarios por WhatsApp para enviar este plan diario."
      )
    }

    val rxId = UUID.randomUUID().toString().replace("-", "").take(8).uppercase()
    val cleanRx =
      draft.copy(
        rxId = rxId,
        therapistName =
          draft.therapistName.trim().ifBlank { "Centro Naturopático" }.take(36),
        therapistWhatsapp = draft.therapistWhatsapp.filter { it.isDigit() }.take(18),
        patientName = draft.patientName.trim().take(28),
        title = draft.title.trim().take(48),
        mantraTitle = draft.mantraTitle.trim().take(42),
        mantraText = draft.mantraText.trim().take(200),
        guidanceNote = draft.guidanceNote.trim().take(140),
        totalDoses = draft.totalDoses.coerceIn(1, 90),
        validDays = draft.validDays.coerceIn(0, 365),
        issuedAtMs = System.currentTimeMillis(),
      )

    val encoded = PatientPrescriptionCodec.encode(cleanRx)
    val newBalance = (balance - 1).coerceAtLeast(0)
    val newTotalSent = prefs.getInt(KEY_TOTAL_SENT, 0).coerceAtLeast(0) + 1

    val record =
      GeneratedPrescriptionRecord(
        rxId = cleanRx.rxId,
        encodedCode = encoded,
        patientName = cleanRx.patientName.ifBlank { "Consultante" },
        title = cleanRx.title,
        totalDoses = cleanRx.totalDoses,
        validDays = cleanRx.validDays,
        createdAtMs = cleanRx.issuedAtMs,
      )
    val updatedHistory = (listOf(record) + loadHistory()).take(20)

    prefs
      .edit()
      .putInt(KEY_CREDITS_REMAINING, newBalance)
      .putInt(KEY_TOTAL_SENT, newTotalSent)
      .putString(KEY_ISSUED_HISTORY_JSON, encodeHistory(updatedHistory))
      .apply()
    persistTherapistBackup()

    return IssuePrescriptionResult.Success(
      prescription = cleanRx,
      encodedCode = encoded,
      creditsRemaining = newBalance,
    )
  }

  // --- Patient Side (QR Activation, Dose Counting & Renewal) ---

  fun isPatientModePreferred(): Boolean = prefs.getBoolean(KEY_PATIENT_MODE_PREFERRED, false)

  fun setPatientModePreferred(preferred: Boolean) {
    prefs.edit().putBoolean(KEY_PATIENT_MODE_PREFERRED, preferred).apply()
  }

  fun currentPatientPlan(): PatientActivePlan? {
    restorePatientPlanBackupIfMissing()
    val code = prefs.getString(KEY_PATIENT_ACTIVE_CODE, null) ?: return null
    val decoded = PatientPrescriptionCodec.decode(code)
    val rx = (decoded as? PatientPrescriptionCodec.DecodeOutcome.Valid)?.prescription ?: return null
    val completed = prefs.getInt(KEY_PATIENT_DOSES_COMPLETED, 0).coerceAtLeast(0)
    val activatedAt = prefs.getLong(KEY_PATIENT_ACTIVATED_AT, rx.issuedAtMs)
    val lastSession = prefs.getLong(KEY_PATIENT_LAST_SESSION_AT, 0L).takeIf { it > 0L }
    return PatientActivePlan(
      prescription = rx,
      dosesCompleted = completed,
      activatedAtMs = activatedAt,
      lastSessionAtMs = lastSession,
      reminderEnabled = prefs.getBoolean(KEY_PATIENT_REMINDER_ON, false),
      reminderHour = prefs.getInt(KEY_PATIENT_REMINDER_HOUR, 20),
      reminderMinute = prefs.getInt(KEY_PATIENT_REMINDER_MIN, 0),
    )
  }

  fun activatePatientPrescription(
    rawInput: String,
    nowMs: Long = System.currentTimeMillis(),
  ): ActivatePatientPlanResult {
    restorePatientPlanBackupIfMissing()
    return when (val decoded = PatientPrescriptionCodec.decode(rawInput)) {
      PatientPrescriptionCodec.DecodeOutcome.InvalidFormat ->
        ActivatePatientPlanResult.Rejected(
          "No se reconoció un Plan Diario de usuario válido. Asegúrate de escanear el QR o pegar el código completo (ICRX1:...)."
        )
      PatientPrescriptionCodec.DecodeOutcome.TamperedOrWrongKey ->
        ActivatePatientPlanResult.Rejected(
          "Este código de plan diario está alterado o incompleto. Pide a tu naturópata que lo envíe de nuevo."
        )
      is PatientPrescriptionCodec.DecodeOutcome.Valid -> {
        val rx = decoded.prescription
        val current = currentPatientPlan()
        if (current != null && current.prescription.rxId == rx.rxId) {
          return ActivatePatientPlanResult.Rejected(
            "Este mismo plan (#${rx.rxId}) ya está cargado en tu teléfono (${current.dosesRemaining} de ${rx.totalDoses} sesiones restantes)."
          )
        }
        val usedRxIds =
          prefs.getStringSet(KEY_REDEEMED_RX_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
        if (usedRxIds.contains(rx.rxId)) {
          return ActivatePatientPlanResult.Rejected(
            "Este plan diario (#${rx.rxId}) ya fue utilizado en este dispositivo. Pide a tu naturópata un nuevo QR de renovación."
          )
        }
        usedRxIds.add(rx.rxId)
        val normalized = PatientPrescriptionCodec.encode(rx)
        prefs
          .edit()
          .putString(KEY_PATIENT_ACTIVE_CODE, normalized)
          .putInt(KEY_PATIENT_DOSES_COMPLETED, 0)
          .putLong(KEY_PATIENT_ACTIVATED_AT, nowMs)
          .remove(KEY_PATIENT_LAST_SESSION_AT)
          .putStringSet(KEY_REDEEMED_RX_IDS, usedRxIds)
          .putBoolean(KEY_PATIENT_MODE_PREFERRED, true)
          .apply()
        persistPatientPlanBackup()

        val activated = currentPatientPlan()!!
        ActivatePatientPlanResult.Success(
          activePlan = activated,
          message =
            "✅ ¡Plan diario cargado! ${rx.title} (${rx.totalDoses} sesiones). Puedes grabar tu mantra abajo o iniciar hoy.",
        )
      }
    }
  }

  fun consumeOnePatientDose(nowMs: Long = System.currentTimeMillis()): PatientActivePlan? {
    val current = currentPatientPlan() ?: return null
    val nextCompleted = (current.dosesCompleted + 1).coerceAtMost(current.prescription.totalDoses)
    prefs
      .edit()
      .putInt(KEY_PATIENT_DOSES_COMPLETED, nextCompleted)
      .putLong(KEY_PATIENT_LAST_SESSION_AT, nowMs)
      .apply()
    persistPatientPlanBackup()
    return currentPatientPlan()
  }

  fun updatePatientReminder(enabled: Boolean, hour: Int, minute: Int): PatientActivePlan? {
    prefs
      .edit()
      .putBoolean(KEY_PATIENT_REMINDER_ON, enabled)
      .putInt(KEY_PATIENT_REMINDER_HOUR, hour.coerceIn(0, 23))
      .putInt(KEY_PATIENT_REMINDER_MIN, minute.coerceIn(0, 59))
      .apply()
    return currentPatientPlan()
  }

  fun clearPatientPlan() {
    prefs
      .edit()
      .remove(KEY_PATIENT_ACTIVE_CODE)
      .remove(KEY_PATIENT_DOSES_COMPLETED)
      .remove(KEY_PATIENT_ACTIVATED_AT)
      .remove(KEY_PATIENT_LAST_SESSION_AT)
      .putBoolean(KEY_PATIENT_MODE_PREFERRED, false)
      .apply()
    runCatching { patientPlanBackupFile.delete() }
  }

  private fun loadHistory(): List<GeneratedPrescriptionRecord> {
    val raw = prefs.getString(KEY_ISSUED_HISTORY_JSON, null) ?: return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.getJSONObject(i)
          add(
            GeneratedPrescriptionRecord(
              rxId = obj.optString("rxId"),
              encodedCode = obj.optString("code"),
              patientName = obj.optString("patient"),
              title = obj.optString("title"),
              totalDoses = obj.optInt("doses", 5),
              validDays = obj.optInt("validDays", 0),
              createdAtMs = obj.optLong("ts", 0L),
            )
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  private fun encodeHistory(list: List<GeneratedPrescriptionRecord>): String {
    val arr = JSONArray()
    list.forEach { item ->
      arr.put(
        JSONObject().apply {
          put("rxId", item.rxId)
          put("code", item.encodedCode)
          put("patient", item.patientName)
          put("title", item.title)
          put("doses", item.totalDoses)
          put("validDays", item.validDays)
          put("ts", item.createdAtMs)
        }
      )
    }
    return arr.toString()
  }

  private fun persistTherapistBackup() {
    runCatching {
      val credits = prefs.getInt(KEY_CREDITS_REMAINING, 0)
      val sent = prefs.getInt(KEY_TOTAL_SENT, 0)
      val courtesy = if (prefs.getBoolean(KEY_COURTESY_GRANTED, false)) 1 else 0
      val redeemed =
        (prefs.getStringSet(KEY_REDEEMED_PACK_CODES, emptySet()) ?: emptySet()).joinToString(",")
      val body = "$credits|$sent|$courtesy|$redeemed"
      val sig = LicenseCrypto.hmacHex("PACKSTATE|$body").take(32)
      creditsBackupFile.writeText("$sig\n$body")
    }
  }

  private fun restoreTherapistBackupIfMissing() {
    if (prefs.contains(KEY_COURTESY_GRANTED)) return
    runCatching {
      if (!creditsBackupFile.exists()) return
      val lines = creditsBackupFile.readLines()
      if (lines.size < 2) return
      val sig = lines[0].trim()
      val body = lines[1]
      if (sig != LicenseCrypto.hmacHex("PACKSTATE|$body").take(32)) return
      val parts = body.split("|")
      if (parts.size < 4) return
      prefs
        .edit()
        .putInt(KEY_CREDITS_REMAINING, parts[0].toIntOrNull() ?: 0)
        .putInt(KEY_TOTAL_SENT, parts[1].toIntOrNull() ?: 0)
        .putBoolean(KEY_COURTESY_GRANTED, parts[2] == "1")
        .putStringSet(KEY_REDEEMED_PACK_CODES, parts[3].split(",").filter { it.isNotBlank() }.toSet())
        .apply()
    }
  }

  private fun persistPatientPlanBackup() {
    runCatching {
      val code = prefs.getString(KEY_PATIENT_ACTIVE_CODE, "") ?: ""
      val done = prefs.getInt(KEY_PATIENT_DOSES_COMPLETED, 0)
      val act = prefs.getLong(KEY_PATIENT_ACTIVATED_AT, 0L)
      val last = prefs.getLong(KEY_PATIENT_LAST_SESSION_AT, 0L)
      val redeemed =
        (prefs.getStringSet(KEY_REDEEMED_RX_IDS, emptySet()) ?: emptySet()).joinToString(",")
      val body = "$done|$act|$last|$redeemed|$code"
      val sig = LicenseCrypto.hmacHex("PATSTATE|$body").take(32)
      patientPlanBackupFile.writeText("$sig\n$body")
    }
  }

  private fun restorePatientPlanBackupIfMissing() {
    if (prefs.contains(KEY_REDEEMED_RX_IDS)) return
    runCatching {
      if (!patientPlanBackupFile.exists()) return
      val lines = patientPlanBackupFile.readLines()
      if (lines.size < 2) return
      val sig = lines[0].trim()
      val body = lines[1]
      if (sig != LicenseCrypto.hmacHex("PATSTATE|$body").take(32)) return
      val parts = body.split("|", limit = 5)
      if (parts.size < 5) return
      val edit = prefs.edit()
      val code = parts[4]
      if (code.isNotBlank()) edit.putString(KEY_PATIENT_ACTIVE_CODE, code)
      edit
        .putInt(KEY_PATIENT_DOSES_COMPLETED, parts[0].toIntOrNull() ?: 0)
        .putLong(KEY_PATIENT_ACTIVATED_AT, parts[1].toLongOrNull() ?: 0L)
        .putLong(KEY_PATIENT_LAST_SESSION_AT, parts[2].toLongOrNull() ?: 0L)
        .putStringSet(KEY_REDEEMED_RX_IDS, parts[3].split(",").filter { it.isNotBlank() }.toSet())
        .apply()
    }
  }
}
