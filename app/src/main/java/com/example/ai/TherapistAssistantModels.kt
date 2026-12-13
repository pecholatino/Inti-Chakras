package com.example.ai

import com.example.model.BinauralWavePreset
import com.example.model.ChakraAudioStyle
import com.example.model.ChakraCatalog
import com.example.model.PlaybackMode
import com.example.model.SessionType
import com.example.model.Spatial8DSpeed
import com.example.model.VitalJourneyMode

enum class RecommendedProgramType(val label: String, val emoji: String) {
  CHAKRA("Chakra / Solfeggio Individual", "🌈"),
  VITAL_HARMONY("Armonización Vital Multi-Chakra", "✨"),
  TUTA_KILLA("Tuta Killa • Sueño y Calma", "🌙"),
}

data class SuggestedMantra(
  val title: String,
  val tag: String,
  val text: String,
  val meaning: String = "",
)

data class RecommendedProtocol(
  val title: String,
  val programType: RecommendedProgramType,
  val frequencyId: String = "chakra_528",
  val vitalJourneyMode: VitalJourneyMode = VitalJourneyMode.SEVEN_CHAKRAS_ASC,
  val tutaKillaSession: SessionType = SessionType.ESTRES,
  val audioStyle: ChakraAudioStyle = ChakraAudioStyle.SOLFEGGIO_BINAURAL,
  val binauralPreset: BinauralWavePreset = BinauralWavePreset.THETA,
  val spatial8DSpeed: Spatial8DSpeed = Spatial8DSpeed.SLOW,
  val durationMinutes: Int = 15,
  val minutesPerChakra: Int = 2,
  val voiceRepeatSeconds: Int = 30,
  val mantraId: String? = null,
  val recommendedPlaybackMode: PlaybackMode = PlaybackMode.VOICE,
  val sessionTips: String = "",
  val quickTreatmentId: String? = null,
  val suggestedMantra: SuggestedMantra? = null,
) {
  fun summaryChips(): List<String> {
    val chips = mutableListOf<String>()
    when (programType) {
      RecommendedProgramType.CHAKRA -> {
        val freq = ChakraCatalog.findById(frequencyId)
        chips += "${freq.emoji} ${freq.hz} Hz • ${freq.spanishName}"
        chips += soundChipLabel()
        chips += "⏱️ $durationMinutes min"
        chips += playbackChipLabel()
      }
      RecommendedProgramType.VITAL_HARMONY -> {
        val totalMins = vitalJourneyMode.sequence().size * minutesPerChakra
        chips += "${vitalJourneyMode.emoji} ${vitalJourneyMode.shortLabel}"
        chips += soundChipLabel()
        chips += "⏱️ $minutesPerChakra min/chakra (${totalMins}m)"
        chips += playbackChipLabel()
      }
      RecommendedProgramType.TUTA_KILLA -> {
        chips += "${tutaKillaSession.emoji} ${tutaKillaSession.title} (${tutaKillaSession.subtitle})"
        chips += "🎧 Binaural progresivo"
        chips += "⏱️ ${tutaKillaSession.durationMinutes} min"
        chips += playbackChipLabel()
      }
    }
    return chips
  }

  fun mantraDisplayLabel(): String? {
    if (suggestedMantra != null) {
      return "${suggestedMantra.tag} — ${suggestedMantra.title}"
    }
    if (programType != RecommendedProgramType.CHAKRA) return null
    val allBuiltin = ChakraCatalog.chakraMantras + ChakraCatalog.sacredMantras
    val found =
      mantraId?.let { id -> allBuiltin.firstOrNull { it.id == id } }
        ?: ChakraCatalog.defaultMantraFor(ChakraCatalog.findById(frequencyId))
    return "${found.bijaOrTag} — ${found.title}"
  }

  private fun soundChipLabel(): String =
    when (audioStyle) {
      ChakraAudioStyle.PURE_SOLFEGGIO -> "🎵 Tono Puro Solfeggio"
      ChakraAudioStyle.SOLFEGGIO_BINAURAL -> "🎧 Binaural ${binauralPreset.label}"
      ChakraAudioStyle.SOLFEGGIO_8D -> "🌀 8D 360° (${spatial8DSpeed.label})"
    }

  private fun playbackChipLabel(): String =
    when (recommendedPlaybackMode) {
      PlaybackMode.VOICE ->
        if (programType == RecommendedProgramType.CHAKRA) "🎙️ Voz cada ${voiceRepeatSeconds}s"
        else "🎙️ Con voz guía"
      PlaybackMode.MUSIC -> "🎵 Con música / cuencos"
      PlaybackMode.SCREEN_ONLY -> "✨ Solo luz y sonido"
    }
}

data class AssistantChatMessage(
  val id: String,
  val isUser: Boolean,
  val text: String,
  val protocol: RecommendedProtocol? = null,
  val isError: Boolean = false,
  val appCheckDebugToken: String? = null,
  val canSwitchToDebugToken: Boolean = false,
)

data class QuickSymptomPrompt(
  val emoji: String,
  val label: String,
  val promptText: String,
)

object TherapistQuickPrompts {
  val defaults: List<QuickSymptomPrompt> =
    listOf(
      QuickSymptomPrompt(
        emoji = "😰",
        label = "Estrés y ansiedad",
        promptText =
          "El paciente llega con mucho estrés, opresión en el pecho y mente acelerada. ¿Qué protocolo recomiendas?",
      ),
      QuickSymptomPrompt(
        emoji = "🌙",
        label = "Insomnio",
        promptText =
          "Paciente con dificultad para conciliar el sueño y despertares nocturnos. Sugiere el mejor tratamiento.",
      ),
      QuickSymptomPrompt(
        emoji = "⚡",
        label = "Agotamiento vital",
        promptText =
          "Paciente con cansancio profundo, baja energía y sensación de desbalance general.",
      ),
      QuickSymptomPrompt(
        emoji = "💚",
        label = "Bloqueo emocional",
        promptText =
          "Paciente atravesando tristeza, duelo o bloqueo afectivo que necesita abrir y calmar el corazón.",
      ),
      QuickSymptomPrompt(
        emoji = "💚",
        label = "Presión alta",
        promptText =
          "Paciente con presión arterial alta por estrés, palpitaciones y tensión en el pecho.",
      ),
      QuickSymptomPrompt(
        emoji = "🪨",
        label = "Dolor físico",
        promptText =
          "Paciente con dolor de cabeza o tensión muscular fuerte en espalda y cuello.",
      ),
      QuickSymptomPrompt(
        emoji = "💰",
        label = "Prosperidad",
        promptText =
          "Paciente con bloqueo financiero, miedo a la escasez e inseguridad para emprender.",
      ),
    )
}

data class TherapistAssistantUiState(
  val messages: List<AssistantChatMessage> = listOf(welcomeMessage()),
  val isLoading: Boolean = false,
  val lastFailedPrompt: String? = null,
) {
  companion object {
    fun welcomeMessage(): AssistantChatMessage =
      AssistantChatMessage(
        id = "welcome",
        isUser = false,
        text =
          "Hola, soy tu Asistente Terapéutico de Inti Chakras. Describe cómo llega tu paciente (síntomas, estado emocional o meta de la sesión) y te sugeriré el protocolo más adecuado con sus frecuencias, sonido y duración para cargarlo con 1 toque.\n\nNota: Estas sugerencias son de bienestar holístico y relajación; tú siempre revisas y decides antes de iniciar.",
      )
  }
}
