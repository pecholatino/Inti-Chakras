package com.example.data

import android.content.Context
import com.example.model.ClientHistoryEntry
import com.example.model.ClientRecord
import org.json.JSONArray
import org.json.JSONObject

/**
 * 100% offline local storage for therapist client records ("Ficha de Consultantes").
 * Persists safely inside app-private SharedPreferences as JSON.
 */
class ClientRecordStore(context: Context) {

  private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  companion object {
    private const val PREFS_NAME = "inti_chakras_clients_prefs"
    private const val KEY_CLIENTS_JSON = "clients_json"
    private const val MAX_HISTORY_PER_CLIENT = 80
  }

  fun loadAll(): List<ClientRecord> {
    val raw = prefs.getString(KEY_CLIENTS_JSON, null) ?: return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          add(fromJson(obj))
        }
      }.sortedByDescending { it.updatedAtMs }
    }.getOrDefault(emptyList())
  }

  fun save(record: ClientRecord): List<ClientRecord> {
    val current = loadAll().toMutableList()
    val now = System.currentTimeMillis()
    val cleanRecord =
      record.copy(
        fullName = record.fullName.trim().take(60),
        cedula = record.cedula.trim().take(24),
        phone = record.phone.trim().take(22),
        age = record.age.filter { it.isDigit() }.take(3),
        mainGoal = record.mainGoal.trim().take(80),
        notes = record.notes.trim().take(400),
        consentDateMs =
          if (record.consentAccepted) (record.consentDateMs ?: now) else null,
        updatedAtMs = now,
      )
    val existingIndex = current.indexOfFirst { it.id == cleanRecord.id }
    if (existingIndex >= 0) {
      val existing = current[existingIndex]
      current[existingIndex] =
        cleanRecord.copy(
          createdAtMs = existing.createdAtMs,
          history = cleanRecord.history.ifEmpty { existing.history },
        )
    } else {
      current.add(0, cleanRecord)
    }
    val sorted = current.sortedByDescending { it.updatedAtMs }
    persist(sorted)
    return sorted
  }

  fun delete(clientId: String): List<ClientRecord> {
    val updated = loadAll().filterNot { it.id == clientId }
    persist(updated)
    return updated
  }

  fun appendHistoryEntry(clientId: String, entry: ClientHistoryEntry): List<ClientRecord> {
    val current = loadAll().toMutableList()
    val idx = current.indexOfFirst { it.id == clientId }
    if (idx < 0) return current
    val existing = current[idx]
    val newHistory = (listOf(entry) + existing.history).take(MAX_HISTORY_PER_CLIENT)
    current[idx] =
      existing.copy(
        history = newHistory,
        updatedAtMs = System.currentTimeMillis(),
      )
    val sorted = current.sortedByDescending { it.updatedAtMs }
    persist(sorted)
    return sorted
  }

  private fun persist(list: List<ClientRecord>) {
    val arr = JSONArray()
    list.forEach { arr.put(toJson(it)) }
    prefs.edit().putString(KEY_CLIENTS_JSON, arr.toString()).apply()
  }

  private fun toJson(r: ClientRecord): JSONObject =
    JSONObject().apply {
      put("id", r.id)
      put("fullName", r.fullName)
      put("cedula", r.cedula)
      put("phone", r.phone)
      put("age", r.age)
      put("mainGoal", r.mainGoal)
      put("lightEpilepsy", r.lightSensitivityEpilepsy)
      put("audioTinnitus", r.audioSensitivityTinnitus)
      put("pregPace", r.pregnancyOrPacemaker)
      put("notes", r.notes)
      put("consentAccepted", r.consentAccepted)
      if (r.consentDateMs != null) put("consentDateMs", r.consentDateMs)
      put("createdAtMs", r.createdAtMs)
      put("updatedAtMs", r.updatedAtMs)
      val histArr = JSONArray()
      r.history.forEach { h ->
        histArr.put(
          JSONObject().apply {
            put("id", h.id)
            put("rxId", h.rxId)
            put("title", h.title)
            put("summary", h.summary)
            put("totalDoses", h.totalDoses)
            put("validDays", h.validDays)
            put("note", h.note)
            put("createdAtMs", h.createdAtMs)
            put("isQr", h.isQrPrescription)
          }
        )
      }
      put("history", histArr)
    }

  private fun fromJson(obj: JSONObject): ClientRecord {
    val histList = buildList {
      val arr = obj.optJSONArray("history") ?: JSONArray()
      for (i in 0 until arr.length()) {
        val h = arr.optJSONObject(i) ?: continue
        add(
          ClientHistoryEntry(
            id = h.optString("id"),
            rxId = h.optString("rxId"),
            title = h.optString("title"),
            summary = h.optString("summary"),
            totalDoses = h.optInt("totalDoses", 0),
            validDays = h.optInt("validDays", 0),
            note = h.optString("note"),
            createdAtMs = h.optLong("createdAtMs", 0L),
            isQrPrescription = h.optBoolean("isQr", false),
          )
        )
      }
    }
    return ClientRecord(
      id = obj.optString("id"),
      fullName = obj.optString("fullName"),
      cedula = obj.optString("cedula"),
      phone = obj.optString("phone"),
      age = obj.optString("age"),
      mainGoal = obj.optString("mainGoal"),
      lightSensitivityEpilepsy = obj.optBoolean("lightEpilepsy", false),
      audioSensitivityTinnitus = obj.optBoolean("audioTinnitus", false),
      pregnancyOrPacemaker = obj.optBoolean("pregPace", false),
      notes = obj.optString("notes"),
      consentAccepted = obj.optBoolean("consentAccepted", false),
      consentDateMs = if (obj.has("consentDateMs")) obj.optLong("consentDateMs") else null,
      createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis()),
      updatedAtMs = obj.optLong("updatedAtMs", System.currentTimeMillis()),
      history = histList.sortedByDescending { it.createdAtMs },
    )
  }
}
