package com.example.ai

import android.content.Context
import android.util.Log
import com.example.model.BinauralWavePreset
import com.example.model.ChakraAudioStyle
import com.example.model.ChakraCatalog
import com.example.model.MantraItem
import com.example.model.PlaybackMode
import com.example.model.QuickTreatmentCatalog
import com.example.model.SessionType
import com.example.model.Spatial8DSpeed
import com.example.model.VitalJourneyMode
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "TherapistAssistant"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES =
  listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
  )

data class AssistantTurnResult(
  val replyText: String,
  val protocol: RecommendedProtocol?,
)

class FirebaseNotBundledException(message: String) : IllegalStateException(message)

class TherapistAssistantEngine(context: Context) {

  private val appContext = context.applicationContext ?: context
  private val conversationHistory = mutableListOf<Content>()

  private val protocolSchema: Schema =
    Schema.obj(
      properties =
        mapOf(
          "title" to
            Schema.string(
              description = "Nombre breve y profesional del protocolo sugerido en español."
            ),
          "programType" to
            Schema.enumeration(
              values = listOf("CHAKRA", "VITAL_HARMONY", "TUTA_KILLA"),
              description =
                "Programa de Inti Chakras más adecuado: CHAKRA para frecuencia/chakra puntual, VITAL_HARMONY para recorrido completo de chakras, TUTA_KILLA para sueño/antiestrés/bienestar progresivo.",
            ),
          "frequencyId" to
            Schema.enumeration(
              values =
                listOf(
                  "chakra_396",
                  "chakra_417",
                  "chakra_528",
                  "chakra_639",
                  "chakra_741",
                  "chakra_852",
                  "chakra_963",
                  "solfeggio_174",
                  "solfeggio_285",
                ),
              description = "ID de frecuencia Solfeggio/Chakra (requerido cuando programType=CHAKRA).",
            ),
          "vitalJourneyMode" to
            Schema.enumeration(
              values = listOf("SEVEN_CHAKRAS_ASC", "FULL_SOLFEGGIO_9", "SEVEN_CHAKRAS_DESC"),
              description = "Tipo de recorrido (usado cuando programType=VITAL_HARMONY).",
            ),
          "tutaKillaSession" to
            Schema.enumeration(
              values = listOf("SUENIO", "ESTRES", "BIENESTAR"),
              description = "Sesión clásica (usada cuando programType=TUTA_KILLA).",
            ),
          "audioStyle" to
            Schema.enumeration(
              values = listOf("PURE_SOLFEGGIO", "SOLFEGGIO_BINAURAL", "SOLFEGGIO_8D"),
              description = "Tipo de motor sonoro de la app.",
            ),
          "binauralPreset" to
            Schema.enumeration(
              values = listOf("DELTA", "THETA", "SCHUMANN", "ALPHA"),
              description = "Onda cerebral binaural cuando audioStyle=SOLFEGGIO_BINAURAL.",
            ),
          "spatial8DSpeed" to
            Schema.enumeration(
              values = listOf("SLOW", "MEDIUM", "DYNAMIC"),
              description = "Velocidad de órbita 360° cuando audioStyle=SOLFEGGIO_8D.",
            ),
          "durationMinutes" to
            Schema.integer(
              description = "Duración total en minutos para CHAKRA: 5, 10, 15, 20 o 30."
            ),
          "minutesPerChakra" to
            Schema.integer(
              description = "Minutos por chakra para VITAL_HARMONY: 1, 2, 3 o 5."
            ),
          "voiceRepeatSeconds" to
            Schema.integer(
              description = "Intervalo en segundos entre repeticiones de voz para CHAKRA: 20, 30 o 45."
            ),
          "mantraId" to
            Schema.string(
              description =
                "ID de mantra de la app (ej. mantra_chakra_528, sacred_so_ham, sacred_shanti, sacred_hooponopono).",
              nullable = true,
            ),
          "recommendedPlaybackMode" to
            Schema.enumeration(
              values = listOf("VOICE", "MUSIC", "SCREEN_ONLY"),
              description = "Modo sugerido: VOICE (voz grabada), MUSIC (música/cuencos) o SCREEN_ONLY (solo luz y sonido).",
            ),
          "sessionTips" to
            Schema.string(
              description =
                "Indicaciones breves y prácticas para el terapeuta (respiración, postura, audífonos, luz ambiental).",
            ),
          "quickTreatmentId" to
            Schema.string(
              description =
                "Si el caso coincide con uno de los 10 Protocolos Rápidos offline de Inti Chakras, pon su ID exacto (ej. qt_presion_arterial). Si requiere un protocolo diferente a medida, déjalo null.",
              nullable = true,
            ),
          "suggestedMantra" to
            Schema.obj(
              properties =
                mapOf(
                  "title" to
                    Schema.string(
                      description =
                        "Nombre breve y evocador del mantra creado para este caso (ej. Mantra de Calma Profunda)."
                    ),
                  "tag" to
                    Schema.string(
                      description =
                        "Etiqueta corta en MAYÚSCULAS de 1-2 palabras (ej. CALMA, ARRAIGO, SANACIÓN, ALIVIO)."
                    ),
                  "text" to
                    Schema.string(
                      description =
                        "Frase o mantra personalizado creado específicamente para este paciente en este momento, en español natural, cálido y rítmico (1 a 2 frases breves en primera persona, listas para leer en voz alta y grabar)."
                    ),
                  "meaning" to
                    Schema.string(
                      description =
                        "Intención terapéutica breve (1 frase) explicando por qué ayuda en esta sesión."
                    ),
                ),
            ),
        ),
      optionalProperties =
        listOf(
          "frequencyId",
          "vitalJourneyMode",
          "tutaKillaSession",
          "binauralPreset",
          "spatial8DSpeed",
          "durationMinutes",
          "minutesPerChakra",
          "voiceRepeatSeconds",
          "mantraId",
          "sessionTips",
          "quickTreatmentId",
        ),
    )

  private val assistantResponseSchema: Schema =
    Schema.obj(
      properties =
        mapOf(
          "assistantReply" to
            Schema.string(
              description =
                "Respuesta clara, empática y concisa en español para el terapeuta explicando la recomendación."
            ),
          "hasProtocol" to
            Schema.boolean(
              description =
                "true si se propone una sesión concreta lista para cargar en la app; false si solo es saludo o pregunta aclaratoria."
            ),
          "protocol" to protocolSchema,
        ),
      optionalProperties = listOf("protocol"),
    )

  private val systemInstructionContent: Content by lazy {
    val freqCatalogText =
      ChakraCatalog.allFrequencies.joinToString("\n") { f ->
        "- ${f.id} (${f.hz} Hz, ${f.spanishName} / ${f.sanskritName}): ${f.purpose}. Mantra por defecto: mantra_${f.id} (${f.bijaMantra})."
      }
    val sacredMantrasText =
      ChakraCatalog.sacredMantras.joinToString("\n") { m ->
        "- ${m.id}: ${m.title} — ${m.meaning}"
      }
    val quickTreatmentsText =
      QuickTreatmentCatalog.all.joinToString("\n") { qt ->
        "- ${qt.id} (#${qt.number} ${qt.title}): ${qt.shortFocus} [${qt.hzBadge}, ${qt.soundBadge}, ${qt.durationBadge}]"
      }
    content {
      text(
        """
        Eres el Asistente Terapéutico de la app Android "Inti Chakras" (terapia holística de luz cromática sincronizada, frecuencias Solfeggio, sonido binaural, sonido 8D envolvente 360° y mantras con voz).
        Tu interlocutor es un terapeuta o practicante que describe los síntomas, estado emocional o necesidad de un paciente para configurar una sesión en esta app.

        REGLAS CLAVE:
        1. Responde SIEMPRE en español claro, cálido, profesional y conciso (máximo 4-5 frases en assistantReply).
        2. NUNCA emitas diagnósticos médicos ni sustituyas atención médica. Enmarca siempre el protocolo como apoyo complementario de relajación y bienestar holístico. Si el usuario menciona emergencias médicas, dolor agudo severo, crisis psiquiátrica o síntomas graves, recomienda evaluación médica prioritaria junto con un acompañamiento suave si aplica.
        3. PRIMERO verifica si los síntomas coinciden con alguno de los **10 PROTOCOLOS RÁPIDOS PREPROGRAMADOS OFFLINE**:
        $quickTreatmentsText
           - Si coincide bien con uno de estos 10: recomiéndalo explícitamente por su número y nombre (ej. "Para esto tienes listo el Protocolo Rápido #2: Presión Arterial y Calma Cardiovascular"), llena `quickTreatmentId` con su ID exacto (ej. "qt_presion_arterial") y ajusta todos los demás campos de `protocol` para que coincidan con ese protocolo.
           - Si el caso requiere otro enfoque específico (ej. Armonización Vital de 7 Chakras, Chakra Garganta 741 Hz para expresión, Tercer Ojo 852 Hz o Corona 963 Hz), deja `quickTreatmentId = null` y diseña el protocolo exacto usando el catálogo completo abajo.

        PROGRAMAS DISPONIBLES:
        A) CHAKRA (sesión enfocada en una frecuencia/chakra puntual):
        $freqCatalogText
           - Duraciones válidas (durationMinutes): 5, 10, 15, 20, 30.
           - Repetición de voz válida (voiceRepeatSeconds): 20, 30, 45.
           - Mantras sagrados adicionales:
        $sacredMantrasText

        B) VITAL_HARMONY (recorrido multi-chakra automático):
           - SEVEN_CHAKRAS_ASC: 7 Chakras Raíz→Corona (396→963 Hz) para vitalidad, cansancio, energía baja.
           - FULL_SOLFEGGIO_9: 9 Frecuencias (174→963 Hz) para regeneración integral y desbalance profundo.
           - SEVEN_CHAKRAS_DESC: 7 Chakras Corona→Raíz (963→396 Hz) para bajar ansiedad, enraizar y calmar mente acelerada.
           - Minutos por chakra válidos (minutesPerChakra): 1, 2, 3, 5.

        C) TUTA_KILLA (sesiones progresivas clásicas de luz + binaural):
           - SUENIO (30 min, bajada progresiva a Delta para insomnio profundo).
           - ESTRES (15 min, descenso a Alfa/Theta para estrés agudo y tensión nerviosa).
           - BIENESTAR (10 min, armonización rápida y claridad suave).

        MOTORES DE SONIDO (para CHAKRA y VITAL_HARMONY):
        - SOLFEGGIO_BINAURAL: requiere audífonos. Ondas: DELTA (2 Hz sueño/descanso profundo), THETA (6 Hz meditación profunda/liberación emocional), SCHUMANN (7.83 Hz enraizamiento/equilibrio), ALPHA (10 Hz calma atenta y enfoque).
        - SOLFEGGIO_8D: rotación espacial 360° con audífonos (excelente para ansiedad mental o desconexión inmersiva). Velocidades: SLOW (12s meditativo), MEDIUM (8s clásico), DYNAMIC (5s energizante).
        - PURE_SOLFEGGIO: tono exacto sin necesidad de audífonos (ideal si el paciente no tolera audífonos o prefiere altavoz).

        MODOS DE REPRODUCCIÓN (recommendedPlaybackMode):
        - VOICE: cuando repetir una afirmación/mantra en voz potencia la sesión.
        - MUSIC: cuando el paciente prefiere acompañamiento musical suave/cuencos.
        - SCREEN_ONLY: cuando conviene silencio vocal (solo luz + frecuencias).

        4. Siempre que el terapeuta describa síntomas, objetivo o pida ajuste de protocolo, devuelve hasProtocol=true, rellena todos los campos pertinentes de protocol con valores exactos del catálogo y CREA siempre `suggestedMantra`: un mantra o afirmación terapéutica única, específica para lo que siente este paciente ahora (no tiene que ser de la lista de la app), redactada en español cálido y pausado para que el terapeuta pueda leerla o grabarla con su voz en la sesión.
        """.trimIndent()
      )
    }
  }

  private fun createModel(
    firebaseApp: FirebaseApp,
    modelName: String,
    level: ThinkingLevel,
  ): GenerativeModel =
    Firebase.ai(app = firebaseApp).generativeModel(
      modelName = modelName,
      systemInstruction = systemInstructionContent,
      generationConfig =
        generationConfig {
          responseMimeType = "application/json"
          responseSchema = assistantResponseSchema
          maxOutputTokens = 4096
          thinkingConfig = thinkingConfig { thinkingLevel = level }
        },
    )

  @Volatile
  private var cachedPrimaryModel: GenerativeModel? = null
  @Volatile
  private var cachedFallbackModel: GenerativeModel? = null

  private fun getOrCreateModels(firebaseApp: FirebaseApp): Pair<GenerativeModel, GenerativeModel> {
    val primary =
      cachedPrimaryModel
        ?: createModel(
            firebaseApp = firebaseApp,
            modelName = "gemini-4-hydrogen",
            level = ThinkingLevel.LOW,
          )
          .also { cachedPrimaryModel = it }
    val fallback =
      cachedFallbackModel
        ?: createModel(
            firebaseApp = firebaseApp,
            modelName = "gemini-3.5-flash-lite",
            level = ThinkingLevel.MINIMAL,
          )
          .also { cachedFallbackModel = it }
    return primary to fallback
  }

  fun resetConversation() {
    conversationHistory.clear()
  }

  suspend fun sendMessage(
    userPrompt: String,
    customMantras: List<MantraItem>,
    hasRecordedVoicesCount: Int,
  ): AssistantTurnResult =
    withContext(Dispatchers.IO) {
      val firebaseApp = ensureFirebaseAndAppCheck(appContext)
      if (firebaseApp == null) {
        throw FirebaseNotBundledException(
          "Esta compilación del APK no incluye la configuración de Firebase AI (google-services.json). " +
            "Para usar el Asistente IA, descarga el APK directamente desde AI Studio o agrega el secreto GOOGLE_SERVICES_JSON_BASE64 en GitHub."
        )
      }

      val (primary, fallback) = getOrCreateModels(firebaseApp)

      val contextSuffix =
        buildString {
          if (hasRecordedVoicesCount > 0) {
            append("\n[Contexto app: el terapeuta ya tiene $hasRecordedVoicesCount grabaciones de voz guardadas.]")
          }
          if (customMantras.isNotEmpty()) {
            append(
              "\n[Mantras personalizados disponibles: ${customMantras.take(5).joinToString { "${it.id} (${it.title})" }}]"
            )
          }
        }
      val fullUserMessage = userPrompt.trim() + contextSuffix

      val rawJson =
        runWithFallback(primary = primary, fallback = fallback) { model ->
          val chat = model.startChat(history = conversationHistory.toList())
          val buffer = StringBuilder()
          chat.sendMessageStream(fullUserMessage).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
              buffer.append(delta)
            }
          }
          buffer.toString()
        }

      if (rawJson.isBlank()) {
        throw IllegalStateException("El asistente no devolvió respuesta. Intenta nuevamente.")
      }

      val parsed = parseResponseJson(rawJson, customMantras)

      // Keep clean history for natural multi-turn follow-ups (e.g., "hazlo más corto" or "sin audífonos")
      conversationHistory.add(content("user") { text(userPrompt.trim()) })
      conversationHistory.add(content("model") { text(rawJson) })
      while (conversationHistory.size > 16) {
        conversationHistory.removeAt(0)
        conversationHistory.removeAt(0)
      }

      parsed
    }

  private fun parseResponseJson(
    rawJson: String,
    customMantras: List<MantraItem>,
  ): AssistantTurnResult {
    val json = JSONObject(rawJson)
    val reply =
      json.optString("assistantReply").takeIf { it.isNotBlank() }
        ?: "Aquí tienes mi recomendación de protocolo para revisar."
    val hasProtocol = json.optBoolean("hasProtocol", false)
    val protocolJson = json.optJSONObject("protocol")
    val protocol =
      if (hasProtocol && protocolJson != null) {
        parseProtocol(protocolJson, customMantras)
      } else {
        null
      }
    return AssistantTurnResult(replyText = reply, protocol = protocol)
  }

  private fun parseProtocol(
    obj: JSONObject,
    customMantras: List<MantraItem>,
  ): RecommendedProtocol {
    val programType =
      when (obj.optString("programType").uppercase()) {
        "VITAL_HARMONY" -> RecommendedProgramType.VITAL_HARMONY
        "TUTA_KILLA" -> RecommendedProgramType.TUTA_KILLA
        else -> RecommendedProgramType.CHAKRA
      }

    val validFreqIds = ChakraCatalog.allFrequencies.map { it.id }.toSet()
    val frequencyId =
      obj.optString("frequencyId").takeIf { it in validFreqIds } ?: "chakra_528"

    val vitalJourneyMode =
      runCatching { VitalJourneyMode.valueOf(obj.optString("vitalJourneyMode").uppercase()) }
        .getOrDefault(VitalJourneyMode.SEVEN_CHAKRAS_DESC)

    val tutaKillaSession =
      runCatching { SessionType.valueOf(obj.optString("tutaKillaSession").uppercase()) }
        .getOrDefault(SessionType.ESTRES)

    val audioStyle =
      runCatching { ChakraAudioStyle.valueOf(obj.optString("audioStyle").uppercase()) }
        .getOrDefault(ChakraAudioStyle.SOLFEGGIO_BINAURAL)

    val binauralPreset =
      runCatching { BinauralWavePreset.valueOf(obj.optString("binauralPreset").uppercase()) }
        .getOrDefault(BinauralWavePreset.THETA)

    val spatial8DSpeed =
      runCatching { Spatial8DSpeed.valueOf(obj.optString("spatial8DSpeed").uppercase()) }
        .getOrDefault(Spatial8DSpeed.SLOW)

    val durationMinutes = normalizeOption(obj.optInt("durationMinutes", 15), listOf(5, 10, 15, 20, 30))
    val minutesPerChakra = normalizeOption(obj.optInt("minutesPerChakra", 2), listOf(1, 2, 3, 5))
    val voiceRepeatSeconds = normalizeOption(obj.optInt("voiceRepeatSeconds", 30), listOf(20, 30, 45))

    val validMantraIds =
      (ChakraCatalog.chakraMantras + ChakraCatalog.sacredMantras + customMantras).map { it.id }.toSet()
    val rawMantraId = obj.optString("mantraId").takeIf { it.isNotBlank() && it != "null" }
    val resolvedMantraId =
      if (rawMantraId != null && rawMantraId in validMantraIds) {
        rawMantraId
      } else {
        ChakraCatalog.defaultMantraFor(ChakraCatalog.findById(frequencyId)).id
      }

    val playbackMode =
      runCatching { PlaybackMode.valueOf(obj.optString("recommendedPlaybackMode").uppercase()) }
        .getOrDefault(PlaybackMode.VOICE)

    val title =
      obj.optString("title").takeIf { it.isNotBlank() } ?: "Protocolo Sugerido Inti Chakras"
    val tips = obj.optString("sessionTips").trim()
    val rawQuickId = obj.optString("quickTreatmentId").takeIf { it.isNotBlank() && it != "null" }
    val matchedQuick = QuickTreatmentCatalog.findById(rawQuickId)

    val suggestedMantraObj = obj.optJSONObject("suggestedMantra")
    val suggestedMantraText =
      suggestedMantraObj?.optString("text")?.trim()?.takeIf { it.isNotBlank() && it != "null" }
    val suggestedMantra =
      if (suggestedMantraObj != null && suggestedMantraText != null) {
        SuggestedMantra(
          title =
            suggestedMantraObj.optString("title").trim().takeIf { it.isNotBlank() && it != "null" }
              ?: "Mantra terapéutico sugerido",
          tag =
            suggestedMantraObj.optString("tag").trim().takeIf { it.isNotBlank() && it != "null" }
              ?.uppercase()?.take(16) ?: "IA MANTRA",
          text = suggestedMantraText,
          meaning =
            suggestedMantraObj.optString("meaning").trim().takeIf { it.isNotBlank() && it != "null" }
              ?: "Mantra creado para acompañar esta sesión.",
        )
      } else {
        null
      }

    return RecommendedProtocol(
      title = title,
      programType = programType,
      frequencyId = frequencyId,
      vitalJourneyMode = vitalJourneyMode,
      tutaKillaSession = tutaKillaSession,
      audioStyle = audioStyle,
      binauralPreset = binauralPreset,
      spatial8DSpeed = spatial8DSpeed,
      durationMinutes = durationMinutes,
      minutesPerChakra = minutesPerChakra,
      voiceRepeatSeconds = voiceRepeatSeconds,
      mantraId = resolvedMantraId,
      recommendedPlaybackMode = playbackMode,
      sessionTips = tips,
      quickTreatmentId = matchedQuick?.id,
      suggestedMantra = suggestedMantra,
    )
  }

  private fun normalizeOption(value: Int, allowed: List<Int>): Int =
    allowed.minByOrNull { kotlin.math.abs(it - value) } ?: allowed.first()

  private fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) {
      return true
    }
    if (e is ServerException) {
      val message = e.message.orEmpty().lowercase()
      if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
        return false
      }
      return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
        TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
    }
    return false
  }

  private suspend fun <T> runWithFallback(
    primary: GenerativeModel,
    fallback: GenerativeModel,
    block: suspend (GenerativeModel) -> T,
  ): T {
    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary Gemini model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) {
        throw e
      }
      Log.w(TAG, "Primary Gemini model hit transient failure; falling back", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
  }
}
