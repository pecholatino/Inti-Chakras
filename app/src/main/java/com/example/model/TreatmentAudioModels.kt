package com.example.model

enum class TreatmentAudioSlot(
  val tabLabel: String,
  val title: String,
  val subtitle: String,
  val emoji: String,
  val guideHint: String,
) {
  WELCOME(
    tabLabel = "🌅 Inicio",
    title = "Audio de Inicio (Bienvenida)",
    subtitle = "Se reproduce SOLO al empezar cualquier tratamiento, con luz suave y sin frecuencias de fondo.",
    emoji = "🌅",
    guideHint =
      "Ejemplo: «Por favor cierra tus ojos, respira lento y profundo... disfruta tu momento de sanación.»",
  ),
  CLOSING(
    tabLabel = "🌙 Cierre",
    title = "Audio de Cierre (Final)",
    subtitle = "Se reproduce SOLO al terminar cualquier tratamiento, con fade-out suave de luz y sonido sin cortes.",
    emoji = "🌙",
    guideHint =
      "Ejemplo: «Gracias por regalarte este momento. Respira profundo, mueve suavemente tus manos y abre tus ojos en paz.»",
  ),
}

enum class TherapyStage(val badgeLabel: String?) {
  WELCOME("🌅 Bienvenida • Audio solo"),
  CROSSFADE_TO_PROGRAM("✨ Entrando suavemente al programa..."),
  PROGRAM(null),
  CROSSFADE_TO_VOICE("✨ Pausa suave hacia tu voz..."),
  VOICE_SOLO("🎙️ Tu voz / mantra • Sin frecuencias"),
  CROSSFADE_TO_CLOSING("🌙 Transición suave al cierre..."),
  CLOSING("🌙 Cierre del tratamiento • Audio solo"),
}

data class TreatmentAudioStudioState(
  val hasWelcomeAudio: Boolean = false,
  val hasClosingAudio: Boolean = false,
  val welcomeDurationMs: Long = 0L,
  val closingDurationMs: Long = 0L,
  val recordingSlot: TreatmentAudioSlot? = null,
  val elapsedMs: Long = 0L,
  val amplitudes: List<Float> = List(28) { 0.08f },
  val isProcessingSlot: TreatmentAudioSlot? = null,
  val previewSlot: TreatmentAudioSlot? = null,
  val previewProgress: Float = 0f,
  val statusMessage: String? = null,
  val errorMessage: String? = null,
  val permissionNeededSlot: TreatmentAudioSlot? = null,
  val isPermissionPermanentlyDenied: Boolean = false,
) {
  fun hasAudio(slot: TreatmentAudioSlot): Boolean =
    when (slot) {
      TreatmentAudioSlot.WELCOME -> hasWelcomeAudio
      TreatmentAudioSlot.CLOSING -> hasClosingAudio
    }

  fun durationMs(slot: TreatmentAudioSlot): Long =
    when (slot) {
      TreatmentAudioSlot.WELCOME -> welcomeDurationMs
      TreatmentAudioSlot.CLOSING -> closingDurationMs
    }
}
