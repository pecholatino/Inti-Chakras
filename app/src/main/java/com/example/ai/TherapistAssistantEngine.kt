package com.example.ai

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.model.BinauralWavePreset
import com.example.model.ChakraAudioStyle
import com.example.model.ChakraCatalog
import com.example.model.MantraItem
import com.example.model.PlaybackMode
import com.example.model.QuickTreatmentCatalog
import com.example.model.SessionType
import com.example.model.Spatial8DSpeed
import com.example.model.VitalJourneyMode
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "TherapistAssistant"
private const val GEMINI_V1BETA_BASE = "https://generativelanguage.googleapis.com/v1beta/models"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 30_000L

data class AssistantTurnResult(
  val replyText: String,
  val protocol: RecommendedProtocol?,
)

class MissingGeminiApiKeyException(message: String) : IllegalStateException(message)

class GeminiApiException(
  val httpCode: Int,
  message: String,
  val isTransient: Boolean,
) : IllegalStateException(message)

private data class GeminiModelSpec(
  val modelName: String,
  val thinkingLevel: String? = null,
  val thinkingBudget: Int? = null,
  val timeoutMs: Long,
)

private data class ConversationTurn(
  val role: String,
  val text: String,
)

/**
 * Connects directly to the Gemini Developer API (`generativelanguage.googleapis.com/v1beta`) using
 * `BuildConfig.GEMINI_API_KEY` injected from `.env` / AI Studio Secrets. Works on every Android
 * device with internet access — including phones without Google Play Services or Play Store —
 * with zero Firebase App Check or debug token prompts.
 */
class TherapistAssistantEngine(
  context: Context,
  private val apiKeyProvider: () -> String = { BuildConfig.GEMINI_API_KEY },
) {

  @Suppress("unused")
  private val appContext = context.applicationContext ?: context
  private val conversationHistory = mutableListOf<ConversationTurn>()

  private val httpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(35, TimeUnit.SECONDS)
      .writeTimeout(15, TimeUnit.SECONDS)
      .build()
  }

  private val modelChain =
    listOf(
      GeminiModelSpec(
        modelName = "gemini-3.8-flash",
        thinkingLevel = "LOW",
        timeoutMs = PRIMARY_TIMEOUT_MS,
      ),
      GeminiModelSpec(
        modelName = "gemini-3.5-flash-lite",
        thinkingLevel = "MINIMAL",
        timeoutMs = PRIMARY_TIMEOUT_MS,
      ),
      GeminiModelSpec(
        modelName = "gemini-2.5-flash",
        thinkingBudget = 1024,
        timeoutMs = FALLBACK_TIMEOUT_MS,
      ),
    )

  private val systemInstructionText: String by lazy {
    val freqCatalogText =
      ChakraCatalog.allFrequencies.joinToString("\n") { f ->
        "- ${f.id} (${f.hz} Hz, ${f.spanishName} / ${f.sanskritName}): ${f.purpose}. Mantra por defecto: mantra_${f.id} (${f.bijaMantra}: \"${f.defaultMantraText}\")."
      }
    val sacredMantrasText =
      ChakraCatalog.sacredMantras.joinToString("\n") { m ->
        "- ${m.id}: ${m.title} — ${m.meaning}"
      }
    val quickTreatmentsText =
      QuickTreatmentCatalog.all.joinToString("\n") { qt ->
        "- ${qt.id} (#${qt.number} ${qt.title}): ${qt.shortFocus} [${qt.hzBadge}, ${qt.soundBadge}, ${qt.durationBadge}]"
      }
    """
    Eres el Asistente Holístico de la app Android "Inti Chakras" (acompañamiento naturopático con luz cromática sincronizada, frecuencias Solfeggio, sonido binaural, sonido 8D envolvente 360° y mantras con voz).
    Tu interlocutor es un naturópata o terapeuta holístico que describe las molestias, estado emocional, desequilibrio energético o necesidad de un consultante para configurar una sesión en esta app.

    REGLAS CLAVE:
    1. Responde SIEMPRE en español claro, cálido, profesional y conciso (máximo 4-5 frases en assistantReply). Utiliza siempre lenguaje naturopático y holístico ("consultante", "guía diaria", "desequilibrio", "bienestar"), evitando jerga médica o clínica.
    2. NUNCA emitas diagnósticos médicos ni sustituyas atención profesional de salud. Enmarca siempre la pauta como apoyo complementario de relajación, armonización y bienestar holístico. Si el usuario menciona emergencias o cuadros agudos graves, recomienda valoración profesional prioritaria junto con un acompañamiento suave si aplica.
    3. PRIMERO verifica si las molestias o metas coinciden con alguno de los **10 PROTOCOLOS RÁPIDOS PREPROGRAMADOS OFFLINE**:
    $quickTreatmentsText
       - Si coincide bien con uno de estos 10: recomiéndalo explícitamente por su número y nombre (ej. "Para esto tienes listo el Protocolo Rápido #2: Equilibrio Vascular y Calma Cardíaca"), llena `quickTreatmentId` con su ID exacto (ej. "qt_presion_arterial") y ajusta todos los demás campos de `protocol` para que coincidan con ese protocolo.
       - Si el caso requiere otro enfoque específico (ej. Armonización Vital de 7 Chakras, Chakra Garganta 741 Hz para expresión, Tercer Ojo 852 Hz o Corona 963 Hz), deja `quickTreatmentId = null` y diseña la pauta exacta usando el catálogo completo abajo.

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
       - SEVEN_CHAKRAS_DESC: 7 Chakras Corona→Raíz (963→396 Hz) para bajar agobio, enraizar y calmar mente acelerada.
       - Minutos por chakra válidos (minutesPerChakra): 1, 2, 3, 5.

    C) TUTA_KILLA (sesiones progresivas clásicas de luz + binaural):
       - SUENIO (30 min, bajada progresiva a Delta para descanso profundo).
       - ESTRES (15 min, descenso a Alfa/Theta para estrés agudo y tensión nerviosa).
       - BIENESTAR (10 min, armonización rápida y claridad suave).

    MOTORES DE SONIDO (para CHAKRA y VITAL_HARMONY):
    - SOLFEGGIO_BINAURAL: requiere audífonos. Ondas: DELTA (2 Hz sueño/descanso profundo), THETA (6 Hz meditación profunda/liberación emocional), SCHUMANN (7.83 Hz enraizamiento/equilibrio), ALPHA (10 Hz calma atenta y enfoque).
    - SOLFEGGIO_8D: rotación espacial 360° con audífonos (excelente para mente agitada o desconexión inmersiva). Velocidades: SLOW (12s meditativo), MEDIUM (8s clásico), DYNAMIC (5s energizante).
    - PURE_SOLFEGGIO: tono exacto sin necesidad de audífonos (ideal si el consultante no tolera audífonos o prefiere altavoz).

    MODOS DE REPRODUCCIÓN (recommendedPlaybackMode):
    - VOICE: cuando repetir una afirmación/mantra en voz potencia la sesión.
    - MUSIC: cuando el consultante prefiere acompañamiento musical suave/cuencos.
    - SCREEN_ONLY: cuando conviene silencio vocal (solo luz + frecuencias).

    4. Siempre que el naturópata describa molestias, objetivo o pida ajuste de pauta, devuelve hasProtocol=true, rellena todos los campos pertinentes de protocol con valores exactos del catálogo y CREA siempre `suggestedMantra`: un mantra o afirmación armonizadora única, específica para lo que siente este consultante ahora (no tiene que ser de la lista de la app), redactada en español cálido y pausado para que pueda leerla o grabarla con su voz en la sesión.
    """.trimIndent()
  }

  private val assistantResponseSchemaJson: JSONObject by lazy {
    val suggestedMantraSchema =
      JSONObject()
        .put("type", "OBJECT")
        .put(
          "properties",
          JSONObject()
            .put(
              "title",
              schemaString("Nombre breve y evocador del mantra creado para este caso (ej. Mantra de Calma Profunda)."),
            )
            .put(
              "tag",
              schemaString("Etiqueta corta en MAYÚSCULAS de 1-2 palabras (ej. CALMA, ARRAIGO, ARMONÍA, ALIVIO)."),
            )
            .put(
              "text",
              schemaString(
                "Frase o mantra personalizado creado específicamente para este consultante en este momento, en español natural, cálido y rítmico (1 a 2 frases breves en primera persona, listas para leer en voz alta y grabar)."
              ),
            )
            .put(
              "meaning",
              schemaString("Intención terapéutica breve (1 frase) explicando por qué ayuda en esta sesión."),
            ),
        )
        .put("required", JSONArray(listOf("title", "tag", "text", "meaning")))

    val protocolSchema =
      JSONObject()
        .put("type", "OBJECT")
        .put(
          "properties",
          JSONObject()
            .put("title", schemaString("Nombre breve y profesional del protocolo sugerido en español."))
            .put(
              "programType",
              schemaEnum(
                listOf("CHAKRA", "VITAL_HARMONY", "TUTA_KILLA"),
                "Programa de Inti Chakras más adecuado: CHAKRA para frecuencia/chakra puntual, VITAL_HARMONY para recorrido completo de chakras, TUTA_KILLA para sueño/antiestrés/bienestar progresivo.",
              ),
            )
            .put(
              "frequencyId",
              schemaEnum(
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
                "ID de frecuencia Solfeggio/Chakra (requerido cuando programType=CHAKRA).",
              ),
            )
            .put(
              "vitalJourneyMode",
              schemaEnum(
                listOf("SEVEN_CHAKRAS_ASC", "FULL_SOLFEGGIO_9", "SEVEN_CHAKRAS_DESC"),
                "Tipo de recorrido (usado cuando programType=VITAL_HARMONY).",
              ),
            )
            .put(
              "tutaKillaSession",
              schemaEnum(
                listOf("SUENIO", "ESTRES", "BIENESTAR"),
                "Sesión clásica (usada cuando programType=TUTA_KILLA).",
              ),
            )
            .put(
              "audioStyle",
              schemaEnum(
                listOf("PURE_SOLFEGGIO", "SOLFEGGIO_BINAURAL", "SOLFEGGIO_8D"),
                "Tipo de motor sonoro de la app.",
              ),
            )
            .put(
              "binauralPreset",
              schemaEnum(
                listOf("DELTA", "THETA", "SCHUMANN", "ALPHA"),
                "Onda cerebral binaural cuando audioStyle=SOLFEGGIO_BINAURAL.",
              ),
            )
            .put(
              "spatial8DSpeed",
              schemaEnum(
                listOf("SLOW", "MEDIUM", "DYNAMIC"),
                "Velocidad de órbita 360° cuando audioStyle=SOLFEGGIO_8D.",
              ),
            )
            .put(
              "durationMinutes",
              schemaInteger("Duración total en minutos para CHAKRA: 5, 10, 15, 20 o 30."),
            )
            .put(
              "minutesPerChakra",
              schemaInteger("Minutos por chakra para VITAL_HARMONY: 1, 2, 3 o 5."),
            )
            .put(
              "voiceRepeatSeconds",
              schemaInteger("Intervalo en segundos entre repeticiones de voz para CHAKRA: 20, 30 o 45."),
            )
            .put(
              "mantraId",
              schemaString(
                "ID de mantra de la app (ej. mantra_chakra_528, sacred_so_ham, sacred_shanti, sacred_hooponopono).",
                nullable = true,
              ),
            )
            .put(
              "recommendedPlaybackMode",
              schemaEnum(
                listOf("VOICE", "MUSIC", "SCREEN_ONLY"),
                "Modo sugerido: VOICE (voz grabada), MUSIC (música/cuencos) o SCREEN_ONLY (solo luz y sonido).",
              ),
            )
            .put(
              "sessionTips",
              schemaString(
                "Indicaciones breves y prácticas para el terapeuta (respiración, postura, audífonos, luz ambiental)."
              ),
            )
            .put(
              "quickTreatmentId",
              schemaString(
                "Si el caso coincide con uno de los 10 Protocolos Rápidos offline de Inti Chakras, pon su ID exacto (ej. qt_presion_arterial). Si requiere un protocolo diferente a medida, déjalo null.",
                nullable = true,
              ),
            )
            .put("suggestedMantra", suggestedMantraSchema),
        )
        .put(
          "required",
          JSONArray(listOf("title", "programType", "audioStyle", "recommendedPlaybackMode", "suggestedMantra")),
        )

    JSONObject()
      .put("type", "OBJECT")
      .put(
        "properties",
        JSONObject()
          .put(
            "assistantReply",
            schemaString("Respuesta clara, empática y concisa en español para el terapeuta explicando la recomendación."),
          )
          .put(
            "hasProtocol",
            JSONObject()
              .put("type", "BOOLEAN")
              .put("description", "true si se propone una sesión concreta lista para cargar en la app; false si solo es saludo o pregunta aclaratoria."),
          )
          .put("protocol", protocolSchema),
      )
      .put("required", JSONArray(listOf("assistantReply", "hasProtocol")))
  }

  private fun schemaString(description: String, nullable: Boolean = false): JSONObject =
    JSONObject()
      .put("type", "STRING")
      .put("description", description)
      .apply { if (nullable) put("nullable", true) }

  private fun schemaInteger(description: String): JSONObject =
    JSONObject().put("type", "INTEGER").put("description", description)

  private fun schemaEnum(values: List<String>, description: String): JSONObject =
    JSONObject()
      .put("type", "STRING")
      .put("enum", JSONArray(values))
      .put("description", description)

  fun resetConversation() {
    conversationHistory.clear()
  }

  suspend fun sendMessage(
    userPrompt: String,
    customMantras: List<MantraItem>,
    hasRecordedVoicesCount: Int,
  ): AssistantTurnResult =
    withContext(Dispatchers.IO) {
      val apiKey = apiKeyProvider().trim()
      if (apiKey.isEmpty() || apiKey == "GEMINI_API_KEY_DEFAULT_VALUE") {
        throw MissingGeminiApiKeyException(
          "Falta configurar la clave GEMINI_API_KEY para el Asistente IA.\n\n" +
            "1. Crea una clave en Google AI Studio (aistudio.google.com/apikey).\n" +
            "2. Agrégala en el panel Secrets de AI Studio (o en GitHub Secrets como GEMINI_API_KEY).\n" +
            "3. Vuelve a generar el APK: funcionará en cualquier teléfono sin depender de Google Play ni App Check."
        )
      }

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

      val rawJson = requestWithFailover(apiKey = apiKey, fullUserMessage = fullUserMessage)
      if (rawJson.isBlank()) {
        throw IllegalStateException("El asistente no devolvió respuesta. Intenta nuevamente.")
      }

      val parsed = parseResponseJson(rawJson, customMantras)

      conversationHistory.add(ConversationTurn(role = "user", text = userPrompt.trim()))
      conversationHistory.add(ConversationTurn(role = "model", text = rawJson))
      while (conversationHistory.size > 16) {
        conversationHistory.removeAt(0)
        conversationHistory.removeAt(0)
      }

      parsed
    }

  private suspend fun requestWithFailover(
    apiKey: String,
    fullUserMessage: String,
  ): String {
    var lastError: Exception? = null
    for ((index, spec) in modelChain.withIndex()) {
      currentCoroutineContext().ensureActive()
      try {
        return withTimeout(spec.timeoutMs) {
          executeGeminiRequest(
            apiKey = apiKey,
            spec = spec,
            fullUserMessage = fullUserMessage,
          )
        }
      } catch (e: TimeoutCancellationException) {
        currentCoroutineContext().ensureActive()
        Log.w(TAG, "Model ${spec.modelName} timed out (${spec.timeoutMs}ms)", e)
        lastError = e
      } catch (e: CancellationException) {
        throw e
      } catch (e: GeminiApiException) {
        if (!e.isTransient || index == modelChain.lastIndex) {
          throw e
        }
        Log.w(TAG, "Model ${spec.modelName} returned transient error (${e.httpCode}); failing over", e)
        lastError = e
      } catch (e: IOException) {
        if (index == modelChain.lastIndex) throw e
        Log.w(TAG, "Network IO error on ${spec.modelName}; failing over", e)
        lastError = e
      }
    }
    throw lastError ?: IllegalStateException("No se pudo conectar con Gemini.")
  }

  private suspend fun executeGeminiRequest(
    apiKey: String,
    spec: GeminiModelSpec,
    fullUserMessage: String,
  ): String {
    val contentsArray = JSONArray()
    conversationHistory.forEach { turn ->
      contentsArray.put(
        JSONObject()
          .put("role", turn.role)
          .put("parts", JSONArray().put(JSONObject().put("text", turn.text)))
      )
    }
    contentsArray.put(
      JSONObject()
        .put("role", "user")
        .put("parts", JSONArray().put(JSONObject().put("text", fullUserMessage)))
    )

    val genConfig =
      JSONObject()
        .put("responseMimeType", "application/json")
        .put("responseSchema", assistantResponseSchemaJson)
        .put("maxOutputTokens", 4096)

    val thinkingObj =
      when {
        spec.thinkingLevel != null -> JSONObject().put("thinkingLevel", spec.thinkingLevel)
        spec.thinkingBudget != null -> JSONObject().put("thinkingBudget", spec.thinkingBudget)
        else -> null
      }
    if (thinkingObj != null) {
      genConfig.put("thinkingConfig", thinkingObj)
    }

    val payload =
      JSONObject()
        .put(
          "systemInstruction",
          JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemInstructionText))),
        )
        .put("contents", contentsArray)
        .put("generationConfig", genConfig)

    val url = "$GEMINI_V1BETA_BASE/${spec.modelName}:generateContent"
    val request =
      Request.Builder()
        .url(url)
        .addHeader("x-goog-api-key", apiKey)
        .addHeader("Content-Type", "application/json")
        .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
        .build()

    val (code, bodyStr) = executeCancellableCall(request)
    if (code !in 200..299) {
      val serverErrMsg = extractApiErrorMessage(bodyStr, code)
      val lower = serverErrMsg.lowercase()
      val transient =
        code in setOf(404, 429, 500, 502, 503, 504) ||
          "overloaded" in lower ||
          "quota" in lower ||
          "rate limit" in lower ||
          "unavailable" in lower ||
          "thinking" in lower
      throw GeminiApiException(httpCode = code, message = serverErrMsg, isTransient = transient)
    }

    return extractCandidateText(bodyStr)
  }

  private suspend fun executeCancellableCall(request: Request): Pair<Int, String> =
    suspendCancellableCoroutine { cont ->
      val call = httpClient.newCall(request)
      cont.invokeOnCancellation { call.cancel() }
      call.enqueue(
        object : Callback {
          override fun onFailure(call: Call, e: IOException) {
            if (cont.isActive) cont.resumeWithException(e)
          }

          override fun onResponse(call: Call, response: Response) {
            response.use { res ->
              val body = runCatching { res.body?.string().orEmpty() }.getOrDefault("")
              if (cont.isActive) {
                cont.resume(res.code to body)
              }
            }
          }
        }
      )
    }

  private fun extractApiErrorMessage(bodyStr: String, httpCode: Int): String {
    val parsedMsg =
      runCatching {
        JSONObject(bodyStr).optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
      }.getOrNull()
    return when {
      httpCode == 400 && parsedMsg?.contains("API key not valid", ignoreCase = true) == true ->
        "La clave GEMINI_API_KEY no es válida. Revísala en Secrets."
      httpCode == 401 || httpCode == 403 ->
        "La clave GEMINI_API_KEY fue rechazada ($httpCode): ${parsedMsg ?: "verifica permisos de Gemini Developer API en Google AI Studio"}"
      parsedMsg != null -> "Error Gemini ($httpCode): $parsedMsg"
      else -> "Error del servidor Gemini (HTTP $httpCode)"
    }
  }

  private fun extractCandidateText(bodyStr: String): String {
    val root = JSONObject(bodyStr)
    val parts =
      root.optJSONArray("candidates")
        ?.optJSONObject(0)
        ?.optJSONObject("content")
        ?.optJSONArray("parts")
        ?: return ""

    val builder = StringBuilder()
    for (i in 0 until parts.length()) {
      val part = parts.optJSONObject(i) ?: continue
      if (part.optBoolean("thought", false)) continue
      val text = part.optString("text")
      if (text.isNotEmpty()) {
        builder.append(text)
      }
    }
    return builder.toString().trim()
  }

  internal fun parseResponseJson(
    rawJson: String,
    customMantras: List<MantraItem>,
  ): AssistantTurnResult {
    val normalizedJson = extractJsonObjectSlice(rawJson)
    val json = JSONObject(normalizedJson)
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

  private fun extractJsonObjectSlice(raw: String): String {
    val trimmed = raw.trim()
    val start = trimmed.indexOf('{')
    val end = trimmed.lastIndexOf('}')
    return if (start >= 0 && end > start) trimmed.substring(start, end + 1) else trimmed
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
}
