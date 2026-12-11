package com.example.data

import android.content.Context
import android.net.Uri
import androidx.compose.ui.graphics.Color
import com.example.model.MantraCategory
import com.example.model.MantraItem
import com.example.model.SessionType
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class AudioRepository(private val context: Context) {

  private val baseDir: File by lazy {
    File(context.filesDir, "tuta_killa_audio").apply { mkdirs() }
  }

  private val mantraDir: File by lazy {
    File(context.filesDir, "inti_chakras_mantras").apply { mkdirs() }
  }

  private val customMantrasFile: File by lazy {
    File(mantraDir, "custom_mantras.json")
  }

  // --- Classic Tuta Killa 7-day audio files (100% preserved) ---

  fun voiceFile(session: SessionType, dayIndex: Int): File =
    File(baseDir, "voz_${session.key}_$dayIndex.m4a")

  fun tempVoiceFile(): File = File(baseDir, "temp_recording.m4a")

  fun musicFile(session: SessionType, dayIndex: Int): File =
    File(baseDir, "musica_${session.key}_$dayIndex.audio")

  fun hasVoice(session: SessionType, dayIndex: Int): Boolean {
    val file = voiceFile(session, dayIndex)
    return file.exists() && file.length() > 0L
  }

  fun hasMusic(session: SessionType, dayIndex: Int): Boolean {
    val file = musicFile(session, dayIndex)
    return file.exists() && file.length() > 0L
  }

  fun getVoiceStatusForWeek(session: SessionType): List<Boolean> =
    (0..6).map { hasVoice(session, it) }

  fun getMusicStatusForWeek(session: SessionType): List<Boolean> =
    (0..6).map { hasMusic(session, it) }

  fun availableMusicFile(session: SessionType, preferredDay: Int): File? {
    val todayFile = musicFile(session, preferredDay)
    if (todayFile.exists() && todayFile.length() > 0L) return todayFile
    for (i in 0..6) {
      val candidate = musicFile(session, i)
      if (candidate.exists() && candidate.length() > 0L) return candidate
    }
    return null
  }

  fun commitTempRecording(session: SessionType, dayIndex: Int): Result<File> =
    commitTempTo(voiceFile(session, dayIndex))

  fun discardTempRecording() {
    runCatching {
      val temp = tempVoiceFile()
      if (temp.exists()) temp.delete()
    }
  }

  suspend fun importAudioFromUri(
    session: SessionType,
    dayIndex: Int,
    isVoice: Boolean,
    uri: Uri,
  ): Result<File> {
    val dest = if (isVoice) voiceFile(session, dayIndex) else musicFile(session, dayIndex)
    return if (isVoice) importVoiceUriWithDsp(dest, uri) else importUriToFile(dest, uri)
  }

  fun deleteVoice(session: SessionType, dayIndex: Int) {
    runCatching {
      val file = voiceFile(session, dayIndex)
      if (file.exists()) file.delete()
    }
  }

  fun deleteMusic(session: SessionType, dayIndex: Int) {
    runCatching {
      val file = musicFile(session, dayIndex)
      if (file.exists()) file.delete()
    }
  }

  // --- Inti Chakras Mantra Voice, Music & Custom Mantras ---

  private fun safeKey(id: String): String =
    id.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(48)

  fun mantraVoiceFile(mantraId: String): File =
    File(mantraDir, "mvoz_${safeKey(mantraId)}.m4a")

  fun mantraMusicFile(mantraId: String): File =
    File(mantraDir, "mmusica_${safeKey(mantraId)}.audio")

  fun hasMantraVoice(mantraId: String): Boolean {
    val file = mantraVoiceFile(mantraId)
    return file.exists() && file.length() > 0L
  }

  fun hasMantraMusic(mantraId: String): Boolean {
    val file = mantraMusicFile(mantraId)
    return file.exists() && file.length() > 0L
  }

  fun availableMantraMusicFile(preferredMantraId: String, allMantraIds: List<String>): File? {
    val exact = mantraMusicFile(preferredMantraId)
    if (exact.exists() && exact.length() > 0L) return exact
    for (id in allMantraIds) {
      val candidate = mantraMusicFile(id)
      if (candidate.exists() && candidate.length() > 0L) return candidate
    }
    return null
  }

  fun commitTempMantraRecording(mantraId: String): Result<File> =
    commitTempTo(mantraVoiceFile(mantraId))

  suspend fun importMantraAudioFromUri(
    mantraId: String,
    isVoice: Boolean,
    uri: Uri,
  ): Result<File> {
    val dest = if (isVoice) mantraVoiceFile(mantraId) else mantraMusicFile(mantraId)
    return if (isVoice) importVoiceUriWithDsp(dest, uri) else importUriToFile(dest, uri)
  }

  fun deleteMantraVoice(mantraId: String) {
    runCatching {
      val file = mantraVoiceFile(mantraId)
      if (file.exists()) file.delete()
    }
  }

  fun deleteMantraMusic(mantraId: String) {
    runCatching {
      val file = mantraMusicFile(mantraId)
      if (file.exists()) file.delete()
    }
  }

  fun loadCustomMantras(): List<MantraItem> =
    runCatching {
      if (!customMantrasFile.exists()) return emptyList()
      val arr = JSONArray(customMantrasFile.readText())
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.getJSONObject(i)
          add(
            MantraItem(
              id = obj.getString("id"),
              title = obj.getString("title"),
              bijaOrTag = obj.optString("tag", "PROPIO"),
              text = obj.getString("text"),
              meaning = obj.optString("meaning", "Mantra personal creado por ti"),
              category = MantraCategory.CUSTOM,
              linkedFrequencyId = obj.optString("linkedFrequencyId", "").ifBlank { null },
              accentColor = Color(0xFFF5D36F),
            )
          )
        }
      }
    }.getOrDefault(emptyList())

  fun saveCustomMantras(mantras: List<MantraItem>) {
    runCatching {
      val arr = JSONArray()
      mantras.forEach { m ->
        arr.put(
          JSONObject().apply {
            put("id", m.id)
            put("title", m.title)
            put("tag", m.bijaOrTag)
            put("text", m.text)
            put("meaning", m.meaning)
            put("linkedFrequencyId", m.linkedFrequencyId ?: "")
          }
        )
      }
      customMantrasFile.writeText(arr.toString())
    }
  }

  // --- Treatment Welcome (Inicio) & Closing (Cierre) Solo Audio Slots ---

  private val treatmentAudioDir: File by lazy {
    File(context.filesDir, "inti_chakras_treatment_audio").apply { mkdirs() }
  }

  fun welcomeAudioFile(): File = File(treatmentAudioDir, "tratamiento_bienvenida.wav")

  fun closingAudioFile(): File = File(treatmentAudioDir, "tratamiento_cierre.wav")

  fun treatmentAudioFile(isWelcome: Boolean): File =
    if (isWelcome) welcomeAudioFile() else closingAudioFile()

  fun hasWelcomeAudio(): Boolean {
    val file = welcomeAudioFile()
    return file.exists() && file.length() > 44L
  }

  fun hasClosingAudio(): Boolean {
    val file = closingAudioFile()
    return file.exists() && file.length() > 44L
  }

  fun commitTempTreatmentAudio(isWelcome: Boolean): Result<File> =
    commitTempTo(treatmentAudioFile(isWelcome))

  suspend fun importTreatmentAudioFromUri(isWelcome: Boolean, uri: Uri): Result<File> =
    importVoiceUriWithDsp(treatmentAudioFile(isWelcome), uri)

  fun deleteTreatmentAudio(isWelcome: Boolean) {
    runCatching {
      val file = treatmentAudioFile(isWelcome)
      if (file.exists()) file.delete()
    }
  }

  // --- Shared Safe File Helpers ---

  private fun commitTempTo(dest: File): Result<File> = runCatching {
    val temp = tempVoiceFile()
    require(temp.exists() && temp.length() > 44L) {
      "No se capturó audio suficiente. Intenta hablar un poco más cerca del micrófono."
    }
    if (dest.exists()) dest.delete()
    if (!temp.renameTo(dest)) {
      temp.copyTo(dest, overwrite = true)
      temp.delete()
    }
    dest
  }

  suspend fun importVoiceUriWithDsp(dest: File, uri: Uri): Result<File> =
    withContext(Dispatchers.IO) {
      runCatching {
        val rawTemp = File(dest.parentFile ?: baseDir, "import_raw_${System.currentTimeMillis()}")
        context.contentResolver.openInputStream(uri)?.use { input ->
          FileOutputStream(rawTemp).use { output ->
            input.copyTo(output)
          }
        } ?: throw IllegalStateException("No se pudo abrir el archivo seleccionado.")
        if (rawTemp.length() <= 0L) {
          rawTemp.delete()
          throw IllegalStateException("El archivo de audio está vacío.")
        }

        val processed =
          com.example.audio.AudioDspProcessor.processAudioFileToCleanWav(
            sourceFile = rawTemp,
            destFile = dest,
          )
        if (processed != null) {
          rawTemp.delete()
        } else {
          // Fallback: keep raw uploaded file if device codec couldn't decode an exotic format
          if (dest.exists()) dest.delete()
          if (!rawTemp.renameTo(dest)) {
            rawTemp.copyTo(dest, overwrite = true)
            rawTemp.delete()
          }
        }
        dest
      }
    }

  private suspend fun importUriToFile(dest: File, uri: Uri): Result<File> =
    withContext(Dispatchers.IO) {
      runCatching {
        val temp = File(dest.parentFile ?: baseDir, "import_temp_${System.currentTimeMillis()}")
        context.contentResolver.openInputStream(uri)?.use { input ->
          FileOutputStream(temp).use { output ->
            input.copyTo(output)
          }
        } ?: throw IllegalStateException("No se pudo abrir el archivo seleccionado.")
        if (temp.length() <= 0L) {
          temp.delete()
          throw IllegalStateException("El archivo de audio está vacío.")
        }
        if (dest.exists()) dest.delete()
        if (!temp.renameTo(dest)) {
          temp.copyTo(dest, overwrite = true)
          temp.delete()
        }
        dest
      }
    }
}
