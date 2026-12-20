package com.example.model

import java.util.UUID

data class ClientHistoryEntry(
  val id: String = UUID.randomUUID().toString(),
  val rxId: String = "",
  val title: String,
  val summary: String = "",
  val totalDoses: Int = 0,
  val validDays: Int = 0,
  val note: String = "",
  val createdAtMs: Long = System.currentTimeMillis(),
  val isQrPrescription: Boolean = false,
)

data class PendingClinicSession(
  val title: String,
  val summary: String,
  val durationMinutes: Int,
  val createdAtMs: Long = System.currentTimeMillis(),
)

data class ClientRecord(
  val id: String = UUID.randomUUID().toString(),
  val fullName: String,
  val cedula: String = "",
  val phone: String = "",
  val age: String = "",
  val mainGoal: String = "",
  val lightSensitivityEpilepsy: Boolean = false,
  val audioSensitivityTinnitus: Boolean = false,
  val pregnancyOrPacemaker: Boolean = false,
  val notes: String = "",
  val consentAccepted: Boolean = false,
  val consentDateMs: Long? = null,
  val createdAtMs: Long = System.currentTimeMillis(),
  val updatedAtMs: Long = System.currentTimeMillis(),
  val history: List<ClientHistoryEntry> = emptyList(),
) {
  val hasAnySafetyAlert: Boolean
    get() = lightSensitivityEpilepsy || audioSensitivityTinnitus || pregnancyOrPacemaker

  val lastHistoryAtMs: Long?
    get() = history.maxOfOrNull { it.createdAtMs }

  val totalQrDosesSent: Int
    get() = history.filter { it.isQrPrescription }.sumOf { it.totalDoses }

  fun matchesQuery(rawQuery: String): Boolean {
    val q = rawQuery.trim().lowercase()
    if (q.isEmpty()) return true
    val digitsOnlyQ = q.filter { it.isDigit() }
    val nameMatch = fullName.lowercase().contains(q)
    val cedulaMatch =
      cedula.lowercase().contains(q) ||
        (digitsOnlyQ.isNotEmpty() && cedula.filter { it.isDigit() }.contains(digitsOnlyQ))
    val phoneMatch =
      phone.lowercase().contains(q) ||
        (digitsOnlyQ.isNotEmpty() && phone.filter { it.isDigit() }.contains(digitsOnlyQ))
    val goalMatch = mainGoal.lowercase().contains(q)
    return nameMatch || cedulaMatch || phoneMatch || goalMatch
  }
}
