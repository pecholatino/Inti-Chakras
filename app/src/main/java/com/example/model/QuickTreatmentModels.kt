package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ai.RecommendedProgramType
import com.example.ai.RecommendedProtocol

enum class QuickTreatmentCategory(val label: String, val emoji: String) {
  ALL("Todos (10)", "🌈"),
  HEALTH("Salud", "🌿"),
  MIND("Mente", "🧠"),
  LOVE("Amor", "❤️"),
  PROSPERITY("Dinero", "💰"),
}

enum class QuickProgramKind(val badgeLabel: String) {
  CHAKRA_SOLFEGGIO("Frecuencia Solfeggio"),
  TUTA_KILLA("Tuta Killa Clásica"),
  VITAL_HARMONY("Armonización Vital"),
}

data class QuickTreatment(
  val id: String,
  val number: Int,
  val emoji: String,
  val title: String,
  val shortFocus: String,
  val category: QuickTreatmentCategory,
  val accentColor: Color,
  val programKind: QuickProgramKind,
  val frequencyId: String = "chakra_528",
  val vitalJourneyMode: VitalJourneyMode = VitalJourneyMode.SEVEN_CHAKRAS_ASC,
  val tutaKillaSession: SessionType = SessionType.SUENIO,
  val audioStyle: ChakraAudioStyle = ChakraAudioStyle.SOLFEGGIO_BINAURAL,
  val binauralPreset: BinauralWavePreset = BinauralWavePreset.THETA,
  val spatial8DSpeed: Spatial8DSpeed = Spatial8DSpeed.SLOW,
  val durationMinutes: Int = 15,
  val minutesPerChakra: Int = 2,
  val voiceRepeatSeconds: Int = 30,
  val mantraId: String? = null,
  val recommendedPlaybackMode: PlaybackMode = PlaybackMode.SCREEN_ONLY,
  val hzBadge: String,
  val soundBadge: String,
  val lightColorName: String,
  val whatIsItFor: String,
  val frequencyDetails: String,
  val patientGuidance: String,
) {
  val durationBadge: String
    get() =
      when (programKind) {
        QuickProgramKind.TUTA_KILLA -> "${tutaKillaSession.durationMinutes} min"
        QuickProgramKind.VITAL_HARMONY -> "${vitalJourneyMode.sequence().size * minutesPerChakra} min"
        QuickProgramKind.CHAKRA_SOLFEGGIO -> "$durationMinutes min"
      }

  fun toRecommendedProtocol(): RecommendedProtocol =
    RecommendedProtocol(
      title = "#$number $title",
      programType =
        when (programKind) {
          QuickProgramKind.CHAKRA_SOLFEGGIO -> RecommendedProgramType.CHAKRA
          QuickProgramKind.VITAL_HARMONY -> RecommendedProgramType.VITAL_HARMONY
          QuickProgramKind.TUTA_KILLA -> RecommendedProgramType.TUTA_KILLA
        },
      frequencyId = frequencyId,
      vitalJourneyMode = vitalJourneyMode,
      tutaKillaSession = tutaKillaSession,
      audioStyle = audioStyle,
      binauralPreset = binauralPreset,
      spatial8DSpeed = spatial8DSpeed,
      durationMinutes = durationMinutes,
      minutesPerChakra = minutesPerChakra,
      voiceRepeatSeconds = voiceRepeatSeconds,
      mantraId = mantraId,
      recommendedPlaybackMode = recommendedPlaybackMode,
      sessionTips = patientGuidance,
      quickTreatmentId = id,
    )
}

object QuickTreatmentCatalog {
  val all: List<QuickTreatment> =
    listOf(
      QuickTreatment(
        id = "qt_dolor_inflamacion",
        number = 1,
        emoji = "🪨",
        title = "Alivio de Dolor Físico e Inflamación",
        shortFocus = "Cabeza cargada, espalda, contracturas y tensión muscular",
        category = QuickTreatmentCategory.HEALTH,
        accentColor = Color(0xFFD96B27),
        programKind = QuickProgramKind.CHAKRA_SOLFEGGIO,
        frequencyId = "solfeggio_174",
        audioStyle = ChakraAudioStyle.SOLFEGGIO_BINAURAL,
        binauralPreset = BinauralWavePreset.DELTA,
        durationMinutes = 15,
        voiceRepeatSeconds = 30,
        mantraId = "mantra_solfeggio_174",
        recommendedPlaybackMode = PlaybackMode.SCREEN_ONLY,
        hzBadge = "174 Hz",
        soundBadge = "Binaural Delta 2.0 Hz",
        lightColorName = "Terracota cálido sedante",
        whatIsItFor =
          "Indicado para tensión muscular, sobrecarga cervical o lumbar, pesadez tensional en la cabeza, rigidez articular y fatiga física acumulada.",
        frequencyDetails =
          "• Frecuencia base: 174 Hz (frecuencia Solfeggio somática de distensión profunda para relajar fibras musculares).\n" +
            "• Pulso cerebral: Onda Delta 2.0 Hz (induce descanso profundo y calma del sistema nervioso).\n" +
            "• Luz cromática: Terracota cálido en pulso lento de descanso.",
        patientGuidance =
          "Consultante recostado cómodamente con audífonos. Pedir que inhale llevando la atención a la zona de tensión y exhale soltando el peso corporal. Apoyo complementario de bienestar holístico.",
      ),
      QuickTreatment(
        id = "qt_presion_arterial",
        number = 2,
        emoji = "💚",
        title = "Equilibrio Vascular y Calma Cardíaca",
        shortFocus = "Tensión nerviosa, pulso acelerado y nervio vago",
        category = QuickTreatmentCategory.HEALTH,
        accentColor = Color(0xFF43A047),
        programKind = QuickProgramKind.CHAKRA_SOLFEGGIO,
        frequencyId = "chakra_639",
        audioStyle = ChakraAudioStyle.SOLFEGGIO_BINAURAL,
        binauralPreset = BinauralWavePreset.SCHUMANN,
        durationMinutes = 15,
        voiceRepeatSeconds = 30,
        mantraId = "sacred_so_ham",
        recommendedPlaybackMode = PlaybackMode.VOICE,
        hzBadge = "639 Hz",
        soundBadge = "Schumann 7.83 Hz",
        lightColorName = "Verde esmeralda calmante",
        whatIsItFor =
          "Apoyo natural en casos de tensión arterial elevada por estrés, pulso acelerado nervioso, respiración agitada y sobrecarga emocional en el pecho.",
        frequencyDetails =
          "• Frecuencia base: 639 Hz (resonancia cardíaca que favorece la coherencia entre respiración y ritmo del corazón).\n" +
            "• Pulso cerebral: Resonancia Schumann 7.83 Hz (equilibra el sistema nervioso autónomo y activa respuesta vagal de calma).\n" +
            "• Luz cromática: Verde esmeralda suave, longitud de onda asociada a serenidad y reposo.",
        patientGuidance =
          "Usar audífonos con volumen suave. Guiar respiración lenta (4 s inhalar, 6 s exhalar) con ojos cerrados. Apoyo relajante complementario que acompaña el cuidado habitual del consultante.",
      ),
      QuickTreatment(
        id = "qt_detox_digestivo",
        number = 3,
        emoji = "💛",
        title = "Armonía Digestiva y Alivio Estomacal",
        shortFocus = "Tensión estomacal, pesadez y digestión lenta",
        category = QuickTreatmentCategory.HEALTH,
        accentColor = Color(0xFFFDD835),
        programKind = QuickProgramKind.CHAKRA_SOLFEGGIO,
        frequencyId = "chakra_528",
        audioStyle = ChakraAudioStyle.PURE_SOLFEGGIO,
        durationMinutes = 15,
        voiceRepeatSeconds = 30,
        mantraId = "mantra_chakra_528",
        recommendedPlaybackMode = PlaybackMode.SCREEN_ONLY,
        hzBadge = "528 Hz",
        soundBadge = "Tono Puro Solfeggio",
        lightColorName = "Amarillo dorado solar",
        whatIsItFor =
          "Ideal para nudo en el estómago por estrés, acidez emocional, hinchazón abdominal, sensibilidad intestinal y sensación de pesadez digestiva.",
        frequencyDetails =
          "• Frecuencia base: 528 Hz (frecuencia Solfeggio de regeneración y armonización directa del Plexo Solar / centro digestivo).\n" +
            "• Motor sonoro: Tono Puro Solfeggio (onda limpia sin latido; funciona perfecto con altavoz o audífonos).\n" +
            "• Luz cromática: Amarillo dorado solar en ciclo respiratorio suave.",
        patientGuidance =
          "Puede realizarse sin audífonos o con volumen moderado, preferiblemente al menos 40 min después de comer. Respiración abdominal profunda expandiendo el vientre.",
      ),
      QuickTreatment(
        id = "qt_sueno_profundo",
        number = 4,
        emoji = "🌙",
        title = "Sueño Profundo e Insomnio (Tuta Killa)",
        shortFocus = "Apagar pensamientos nocturnos y lograr descanso reparador",
        category = QuickTreatmentCategory.MIND,
        accentColor = Color(0xFF5C7CFA),
        programKind = QuickProgramKind.TUTA_KILLA,
        tutaKillaSession = SessionType.SUENIO,
        recommendedPlaybackMode = PlaybackMode.VOICE,
        hzBadge = "14→2 Hz",
        soundBadge = "Tuta Killa • Delta Progresivo",
        lightColorName = "Azul noche a oscuridad total",
        whatIsItFor =
          "Dificultad para conciliar el descanso, mente hiperactiva al acostarse, despertares frecuentes en la madrugada y sueño poco reparador.",
        frequencyDetails =
          "• Curva progresiva Tuta Killa (30 min): Desciende gradualmente desde Beta/Alfa (14–10 Hz) → Theta (6 Hz) → Delta profundo (2.0 Hz).\n" +
            "• Motor sonoro: Pulso binaural progresivo adaptado al ciclo natural del dormir.\n" +
            "• Luz cromática: Transición del ámbar suave al azul índigo profundo y apagado paulatino.",
        patientGuidance =
          "Habitáculo en penumbra total y audífonos cómodos. Si el consultante se queda dormido antes de terminar los 30 min, la sesión concluye suavemente sin sobresaltos.",
      ),
      QuickTreatment(
        id = "qt_antiestres_ansiedad",
        number = 5,
        emoji = "🌀",
        title = "Antiestrés y Serenidad Emocional (Samay)",
        shortFocus = "Opresión en el pecho, agobio mental y calma rápida",
        category = QuickTreatmentCategory.MIND,
        accentColor = Color(0xFF40E0D0),
        programKind = QuickProgramKind.CHAKRA_SOLFEGGIO,
        frequencyId = "chakra_528",
        audioStyle = ChakraAudioStyle.SOLFEGGIO_8D,
        spatial8DSpeed = Spatial8DSpeed.SLOW,
        durationMinutes = 15,
        voiceRepeatSeconds = 30,
        mantraId = "sacred_shanti",
        recommendedPlaybackMode = PlaybackMode.VOICE,
        hzBadge = "528 Hz",
        soundBadge = "8D Envolvente 360° (12s)",
        lightColorName = "Ámbar / Dorado respiración",
        whatIsItFor =
          "Agobio intenso, pensamientos repetitivos en bucle, sensación de ahogo o saturación nerviosa laboral.",
        frequencyDetails =
          "• Frecuencia base: 528 Hz (armonía integral del sistema nervioso).\n" +
            "• Motor sonoro: Audio espacial 8D 360° en giro lento de 12 segundos; al mover el foco sonoro suavemente alrededor de la cabeza, interrumpe el bucle de saturación mental.\n" +
            "• Luz cromática: Pulso respiratorio cálido para sincronizar inhalación y exhalación.",
        patientGuidance =
          "Audífonos obligatorios para percibir la rotación 360°. Indicar al consultante seguir mentalmente el movimiento circular del sonido con los ojos cerrados.",
      ),
      QuickTreatment(
        id = "qt_claridad_enfoque",
        number = 6,
        emoji = "🎯",
        title = "Claridad Mental y Concentración",
        shortFocus = "Niebla mental, fatiga de estudio y toma de decisiones",
        category = QuickTreatmentCategory.MIND,
        accentColor = Color(0xFF1E88E5),
        programKind = QuickProgramKind.CHAKRA_SOLFEGGIO,
        frequencyId = "chakra_741",
        audioStyle = ChakraAudioStyle.SOLFEGGIO_BINAURAL,
        binauralPreset = BinauralWavePreset.ALPHA,
        durationMinutes = 10,
        voiceRepeatSeconds = 30,
        mantraId = "mantra_chakra_741",
        recommendedPlaybackMode = PlaybackMode.SCREEN_ONLY,
        hzBadge = "741 Hz",
        soundBadge = "Binaural Alfa 10.0 Hz",
        lightColorName = "Azul cielo despejado",
        whatIsItFor =
          "Desconcentración, mente saturada o dispersa, bloqueo intelectual antes de exámenes, trabajo creativo o decisiones importantes.",
        frequencyDetails =
          "• Frecuencia base: 741 Hz (Solfeggio asociada a despeje cognitivo, expresión y resolución de problemas).\n" +
            "• Pulso cerebral: Onda Alfa 10.0 Hz (estado de alerta tranquila, foco sostenido sin nerviosismo).\n" +
            "• Luz cromática: Azul cielo luminoso en cadencia rítmica suave.",
        patientGuidance =
          "Sesión breve de 10 minutos con el consultante sentado cómodo y espalda recta, usando audífonos. Ideal por la mañana o antes de jornadas de estudio.",
      ),
      QuickTreatment(
        id = "qt_prosperidad_dinero",
        number = 7,
        emoji = "💰",
        title = "Prosperidad y Seguridad Material",
        shortFocus = "Miedo a la escasez, bloqueos económicos y determinación",
        category = QuickTreatmentCategory.PROSPERITY,
        accentColor = Color(0xFFE53935),
        programKind = QuickProgramKind.CHAKRA_SOLFEGGIO,
        frequencyId = "chakra_396",
        audioStyle = ChakraAudioStyle.SOLFEGGIO_BINAURAL,
        binauralPreset = BinauralWavePreset.ALPHA,
        durationMinutes = 15,
        voiceRepeatSeconds = 30,
        mantraId = "sacred_abundancia",
        recommendedPlaybackMode = PlaybackMode.VOICE,
        hzBadge = "396 Hz",
        soundBadge = "Binaural Alfa 10.0 Hz",
        lightColorName = "Rojo rubí profundo",
        whatIsItFor =
          "Miedo inconsciente a la carencia económica, parálisis frente a deudas, inseguridad laboral y falta de arraigo o impulso para concretar proyectos.",
        frequencyDetails =
          "• Frecuencia base: 396 Hz (Chakra Raíz Muladhara: libera patrones de miedo, culpa y escasez, fortaleciendo la sensación de merecimiento y sostén).\n" +
            "• Pulso cerebral: Onda Alfa 10.0 Hz (reprogramación receptiva con enfoque activo).\n" +
            "• Mantra sugerido: «Estoy seguro, merezco prosperidad y la abundancia fluye hacia mí».",
        patientGuidance =
          "Recomendar usar la voz grabada cada 30 s mientras el consultante visualiza estabilidad y acción serena con los pies firmes en el suelo.",
      ),
      QuickTreatment(
        id = "qt_amor_propio",
        number = 8,
        emoji = "❤️",
        title = "Amor Propio, Pareja y Perdón",
        shortFocus = "Duelos afectivos, rupturas, rencor y apertura del corazón",
        category = QuickTreatmentCategory.LOVE,
        accentColor = Color(0xFFEC4899),
        programKind = QuickProgramKind.CHAKRA_SOLFEGGIO,
        frequencyId = "chakra_639",
        audioStyle = ChakraAudioStyle.SOLFEGGIO_BINAURAL,
        binauralPreset = BinauralWavePreset.THETA,
        durationMinutes = 15,
        voiceRepeatSeconds = 30,
        mantraId = "chakra_639".let { "mantra_$it" },
        recommendedPlaybackMode = PlaybackMode.VOICE,
        hzBadge = "639 Hz",
        soundBadge = "Binaural Theta 6.0 Hz",
        lightColorName = "Verde esmeralda y calidez",
        whatIsItFor =
          "Heridas de rechazo o ruptura amorosa, dificultad para perdonar, autoexigencia severa, conflictos familiares o necesidad de sanar vínculos afectivos.",
        frequencyDetails =
          "• Frecuencia base: 639 Hz (Chakra Corazón Anahata: frecuencia clásica de reconciliación, empatía y armonía interpersonal).\n" +
            "• Pulso cerebral: Onda Theta 6.0 Hz (acceso suave a memorias emocionales profundas para liberar rencor con paz).\n" +
            "• Luz cromática: Verde corazón luminoso.",
        patientGuidance =
          "Indicar colocar una mano sobre el centro del pecho durante la sesión. Puede combinarse también con el mantra Ho'oponopono («Lo siento, perdóname, gracias, te amo»).",
      ),
      QuickTreatment(
        id = "qt_tristeza_animo",
        number = 9,
        emoji = "🧡",
        title = "Liberación de Tristeza y Desánimo",
        shortFocus = "Apatía, desgano emocional y elevación suave del ánimo",
        category = QuickTreatmentCategory.LOVE,
        accentColor = Color(0xFFFB8C00),
        programKind = QuickProgramKind.CHAKRA_SOLFEGGIO,
        frequencyId = "chakra_417",
        audioStyle = ChakraAudioStyle.SOLFEGGIO_8D,
        spatial8DSpeed = Spatial8DSpeed.DYNAMIC,
        durationMinutes = 15,
        voiceRepeatSeconds = 30,
        mantraId = "mantra_chakra_417",
        recommendedPlaybackMode = PlaybackMode.MUSIC,
        hzBadge = "417 Hz",
        soundBadge = "8D Envolvente Dinámico (5s)",
        lightColorName = "Naranja vital radiante",
        whatIsItFor =
          "Tristeza persistente, apatía, estancamiento tras pérdidas o cambios difíciles, y falta de motivación o alegría cotidiana.",
        frequencyDetails =
          "• Frecuencia base: 417 Hz (Chakra Sacro Svadhisthana: disuelve bloqueos pasados y despierta fluidez emocional y vitalidad).\n" +
            "• Motor sonoro: 8D Envolvente dinámico (ciclo activo de 5 segundos con audífonos para estimular suavemente el tono anímico).\n" +
            "• Luz cromática: Naranja radiante de impulso vital.",
        patientGuidance =
          "Audífonos recomendados para la inmersión 8D. Si hay tristeza profunda persistente o sobrecarga severa, acompañar siempre con apoyo emocional especializado.",
      ),
      QuickTreatment(
        id = "qt_vitalidad_total",
        number = 10,
        emoji = "🌟",
        title = "Vitalidad Total y Renovación Energética",
        shortFocus = "Convalecencia, agotamiento extremo y recarga vital",
        category = QuickTreatmentCategory.HEALTH,
        accentColor = Color(0xFFF5D36F),
        programKind = QuickProgramKind.CHAKRA_SOLFEGGIO,
        frequencyId = "solfeggio_285",
        audioStyle = ChakraAudioStyle.SOLFEGGIO_BINAURAL,
        binauralPreset = BinauralWavePreset.SCHUMANN,
        durationMinutes = 10,
        voiceRepeatSeconds = 30,
        mantraId = "mantra_solfeggio_285",
        recommendedPlaybackMode = PlaybackMode.VOICE,
        hzBadge = "285 Hz",
        soundBadge = "Schumann 7.83 Hz",
        lightColorName = "Oro solar regenerador",
        whatIsItFor =
          "Recuperación tras periodos de desgaste físico, agotamiento general, vitalidad baja y necesidad de recarga integral.",
        frequencyDetails =
          "• Frecuencia base: 285 Hz (Solfeggio de restauración del campo vital y equilibrio energético).\n" +
            "• Pulso cerebral: Resonancia Schumann 7.83 Hz (sincronía terrestre fundamental de recuperación y equilibrio natural).\n" +
            "• Luz cromática: Dorado ámbar cálido.",
        patientGuidance =
          "Sesión revitalizante de 10 min con respiración profunda y pausas suaves. Puede complementarse después con Armonización Vital de 7 Chakras si se dispone de más tiempo.",
      ),
    )

  fun findById(id: String?): QuickTreatment? =
    if (id.isNullOrBlank()) null else all.firstOrNull { it.id == id }
}
