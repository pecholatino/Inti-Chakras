package com.example.model

import androidx.compose.ui.graphics.Color

enum class SolfeggioCategory {
  CHAKRA,
  SOLFEGGIO_BASE,
}

enum class ChakraAudioStyle(
  val title: String,
  val subtitle: String,
) {
  PURE_SOLFEGGIO(
    title = "Tono puro Solfeggio",
    subtitle = "Frecuencia exacta en ambos oídos (con o sin audífonos)",
  ),
  SOLFEGGIO_BINAURAL(
    title = "Solfeggio + Pulso Binaural",
    subtitle = "Frecuencia centrada + onda cerebral (usa audífonos)",
  ),
  SOLFEGGIO_8D(
    title = "8D Envolvente",
    subtitle = "Rotación espacial 360° con la frecuencia Solfeggio (usa audífonos)",
  ),
}

enum class Spatial8DSpeed(
  val cycleSeconds: Double,
  val label: String,
  val shortDesc: String,
) {
  SLOW(12.0, "Suave 12s", "Giro meditativo lento"),
  MEDIUM(8.0, "Armónico 8s", "Órbita 8D clásica"),
  DYNAMIC(5.0, "Activo 5s", "Envolvente dinámico"),
}

enum class BinauralWavePreset(
  val beatHz: Double,
  val label: String,
  val shortDesc: String,
) {
  DELTA(2.0, "Delta 2 Hz", "Sueño y sanación"),
  THETA(6.0, "Theta 6 Hz", "Meditación profunda"),
  SCHUMANN(7.83, "Schumann 7.83 Hz", "Armonía terrestre"),
  ALPHA(10.0, "Alfa 10 Hz", "Calma y enfoque"),
}

data class ChakraFrequency(
  val id: String,
  val hz: Int,
  val category: SolfeggioCategory,
  val orderLabel: String,
  val sanskritName: String,
  val spanishName: String,
  val emoji: String,
  val bijaMantra: String,
  val purpose: String,
  val defaultMantraText: String,
  val color: Color,
  val rgb: IntArray,
  val isLightColor: Boolean,
) {
  val displayTitle: String
    get() = "$hz Hz • $spanishName"
}

enum class MantraCategory(val label: String) {
  CHAKRA("Mantras de Chakras"),
  SACRED("Mantras Sagrados"),
  CUSTOM("Mis Mantras"),
}

data class MantraItem(
  val id: String,
  val title: String,
  val bijaOrTag: String,
  val text: String,
  val meaning: String,
  val category: MantraCategory,
  val linkedFrequencyId: String? = null,
  val accentColor: Color = Color(0xFFF5D36F),
)

object ChakraCatalog {
  val allFrequencies: List<ChakraFrequency> =
    listOf(
      // 7 Chakras (396 Hz .. 963 Hz)
      ChakraFrequency(
        id = "chakra_396",
        hz = 396,
        category = SolfeggioCategory.CHAKRA,
        orderLabel = "Chakra 1 • Raíz",
        sanskritName = "Muladhara",
        spanishName = "Raíz",
        emoji = "🔴",
        bijaMantra = "LAM",
        purpose = "Libera miedos, culpa y fortalece tu seguridad interior",
        defaultMantraText = "LAM — Estoy seguro, enraizado y sostenido por la Tierra",
        color = Color(0xFFE53935),
        rgb = intArrayOf(229, 57, 53),
        isLightColor = false,
      ),
      ChakraFrequency(
        id = "chakra_417",
        hz = 417,
        category = SolfeggioCategory.CHAKRA,
        orderLabel = "Chakra 2 • Sacro",
        sanskritName = "Svadhisthana",
        spanishName = "Sacro",
        emoji = "🟠",
        bijaMantra = "VAM",
        purpose = "Desbloquea emociones, facilita el cambio y despierta creatividad",
        defaultMantraText = "VAM — Suelto lo antiguo y fluyo con creatividad y calma",
        color = Color(0xFFFB8C00),
        rgb = intArrayOf(251, 140, 0),
        isLightColor = true,
      ),
      ChakraFrequency(
        id = "chakra_528",
        hz = 528,
        category = SolfeggioCategory.CHAKRA,
        orderLabel = "Chakra 3 • Plexo Solar",
        sanskritName = "Manipura",
        spanishName = "Plexo Solar",
        emoji = "🟡",
        bijaMantra = "RAM",
        purpose = "Transformación, armonía vital, voluntad y claridad interior",
        defaultMantraText = "RAM — Mi luz interior brilla con fuerza, confianza y paz",
        color = Color(0xFFFDD835),
        rgb = intArrayOf(253, 216, 53),
        isLightColor = true,
      ),
      ChakraFrequency(
        id = "chakra_639",
        hz = 639,
        category = SolfeggioCategory.CHAKRA,
        orderLabel = "Chakra 4 • Corazón",
        sanskritName = "Anahata",
        spanishName = "Corazón",
        emoji = "💚",
        bijaMantra = "YAM",
        purpose = "Amor compasivo, perdón, empatía y conexión armoniosa",
        defaultMantraText = "YAM — Mi corazón se abre al amor, la gratitud y la armonía",
        color = Color(0xFF43A047),
        rgb = intArrayOf(67, 160, 71),
        isLightColor = false,
      ),
      ChakraFrequency(
        id = "chakra_741",
        hz = 741,
        category = SolfeggioCategory.CHAKRA,
        orderLabel = "Chakra 5 • Garganta",
        sanskritName = "Vishuddha",
        spanishName = "Garganta",
        emoji = "🔵",
        bijaMantra = "HAM",
        purpose = "Expresión auténtica, verdad serena y limpieza mental",
        defaultMantraText = "HAM — Expreso mi verdad con serenidad, claridad y respeto",
        color = Color(0xFF1E88E5),
        rgb = intArrayOf(30, 136, 229),
        isLightColor = false,
      ),
      ChakraFrequency(
        id = "chakra_852",
        hz = 852,
        category = SolfeggioCategory.CHAKRA,
        orderLabel = "Chakra 6 • Tercer Ojo",
        sanskritName = "Ajna",
        spanishName = "Tercer Ojo",
        emoji = "🟣",
        bijaMantra = "OM",
        purpose = "Intuición profunda, discernimiento y orden espiritual",
        defaultMantraText = "OM — Mi mente está clara, confío en mi intuición y sabiduría",
        color = Color(0xFF3949AB),
        rgb = intArrayOf(57, 73, 171),
        isLightColor = false,
      ),
      ChakraFrequency(
        id = "chakra_963",
        hz = 963,
        category = SolfeggioCategory.CHAKRA,
        orderLabel = "Chakra 7 • Corona",
        sanskritName = "Sahasrara",
        spanishName = "Corona",
        emoji = "👑",
        bijaMantra = "AUM",
        purpose = "Unidad, conciencia plena y conexión con la luz superior",
        defaultMantraText = "AUM — Soy uno con la luz, la paz y la conciencia universal",
        color = Color(0xFF8E24AA),
        rgb = intArrayOf(142, 36, 170),
        isLightColor = false,
      ),
      // 2 Complementary Base Solfeggio Frequencies (174 Hz & 285 Hz)
      ChakraFrequency(
        id = "solfeggio_174",
        hz = 174,
        category = SolfeggioCategory.SOLFEGGIO_BASE,
        orderLabel = "Solfeggio Base • 174 Hz",
        sanskritName = "Fundamento",
        spanishName = "Alivio y Calma Física",
        emoji = "🪨",
        bijaMantra = "HUM",
        purpose = "Sensación de seguridad, alivio físico y descanso muscular profundo",
        defaultMantraText = "HUM — Mi cuerpo se afloja, respira lento y descansa en paz",
        color = Color(0xFFB7410E),
        rgb = intArrayOf(183, 65, 14),
        isLightColor = false,
      ),
      ChakraFrequency(
        id = "solfeggio_285",
        hz = 285,
        category = SolfeggioCategory.SOLFEGGIO_BASE,
        orderLabel = "Solfeggio Base • 285 Hz",
        sanskritName = "Renovación",
        spanishName = "Campo Vital y Regeneración",
        emoji = "🔥",
        bijaMantra = "SAH",
        purpose = "Equilibrio del campo energético y sensación de renovación vital",
        defaultMantraText = "SAH — Mi energía vital se renueva en perfecto equilibrio y salud",
        color = Color(0xFFD96B27),
        rgb = intArrayOf(217, 107, 39),
        isLightColor = false,
      ),
    )

  val sevenChakras: List<ChakraFrequency> =
    allFrequencies.filter { it.category == SolfeggioCategory.CHAKRA }

  val baseSolfeggio: List<ChakraFrequency> =
    allFrequencies.filter { it.category == SolfeggioCategory.SOLFEGGIO_BASE }

  fun findById(id: String): ChakraFrequency =
    allFrequencies.firstOrNull { it.id == id } ?: allFrequencies.first()

  val chakraMantras: List<MantraItem> =
    allFrequencies.map { freq ->
      MantraItem(
        id = "mantra_${freq.id}",
        title = "${freq.hz} Hz • ${freq.spanishName} (${freq.bijaMantra})",
        bijaOrTag = "${freq.bijaMantra} · ${freq.hz} Hz",
        text = freq.defaultMantraText,
        meaning = "${freq.sanskritName}: ${freq.purpose}",
        category = MantraCategory.CHAKRA,
        linkedFrequencyId = freq.id,
        accentColor = freq.color,
      )
    }

  val sacredMantras: List<MantraItem> =
    listOf(
      MantraItem(
        id = "sacred_om",
        title = "OM (AUM) — Vibración Universal",
        bijaOrTag = "OM",
        text = "OOOMMM... Respiro paz, exhalo calma, soy vibración serena",
        meaning = "Sonido primordial de unidad y quietud mental profunda.",
        category = MantraCategory.SACRED,
        accentColor = Color(0xFFF5D36F),
      ),
      MantraItem(
        id = "sacred_so_ham",
        title = "SO HAM — Respiración Consciente",
        bijaOrTag = "SO HAM",
        text = "Al inhalar: SO... Al exhalar: HAM... Yo soy paz y presencia",
        meaning = "Mantra natural de la respiración que aquieta los pensamientos.",
        category = MantraCategory.SACRED,
        accentColor = Color(0xFF40E0D0),
      ),
      MantraItem(
        id = "sacred_mani",
        title = "OM MANI PADME HUM — Compasión",
        bijaOrTag = "COMPASIÓN",
        text = "Om Mani Padme Hum — Que la joya del corazón florezca en paz",
        meaning = "Mantra clásico de compasión, perdón y serenidad interior.",
        category = MantraCategory.SACRED,
        accentColor = Color(0xFF43A047),
      ),
      MantraItem(
        id = "sacred_shanti",
        title = "OM SHANTI — Paz Triple",
        bijaOrTag = "SHANTI",
        text = "Om Shanti, Shanti, Shanti — Paz en mi cuerpo, mi mente y mi entorno",
        meaning = "Invocación de paz física, mental y espiritual.",
        category = MantraCategory.SACRED,
        accentColor = Color(0xFF60A5FA),
      ),
      MantraItem(
        id = "sacred_lokah",
        title = "LOKAH SAMASTAH — Armonía Global",
        bijaOrTag = "ARMONÍA",
        text = "Lokah Samastah Sukhino Bhavantu — Que todos los seres sean felices y libres",
        meaning = "Abre el corazón hacia el bienestar propio y colectivo.",
        category = MantraCategory.SACRED,
        accentColor = Color(0xFFFB8C00),
      ),
      MantraItem(
        id = "sacred_hooponopono",
        title = "Ho'oponopono — Sanación Emocional",
        bijaOrTag = "PERDÓN",
        text = "Lo siento, perdóname, gracias, te amo",
        meaning = "Práctica de limpieza emocional, aceptación y gratitud.",
        category = MantraCategory.SACRED,
        accentColor = Color(0xFFA78BFA),
      ),
    )

  fun defaultMantraFor(freq: ChakraFrequency): MantraItem =
    chakraMantras.firstOrNull { it.linkedFrequencyId == freq.id } ?: chakraMantras.first()
}
