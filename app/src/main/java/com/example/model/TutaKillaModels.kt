package com.example.model

import androidx.compose.ui.graphics.Color
import java.util.Calendar

enum class SessionType(
  val key: String,
  val labelShort: String,
  val title: String,
  val subtitle: String,
  val durationMinutes: Int,
  val emoji: String,
  val cardColor: Color,
  val portAccentColor: Color,
  val phraseTextColor: Color,
  val phraseTitleColor: Color,
) {
  SUENIO(
    key = "sueno",
    labelShort = "SUEÑO",
    title = "TUTA KILLA",
    subtitle = "Sueño Profundo",
    durationMinutes = 30,
    emoji = "🌙",
    cardColor = Color(0xFFFF9D2E),
    portAccentColor = Color(0xFF7FA8C2),
    phraseTextColor = Color(0xFF2B2110),
    phraseTitleColor = Color(0xFF4A3A20),
  ),
  ESTRES(
    key = "estres",
    labelShort = "ANTIESTRÉS",
    title = "SAMAY",
    subtitle = "Antiestrés",
    durationMinutes = 15,
    emoji = "💙",
    cardColor = Color(0xFF7EC8FF),
    portAccentColor = Color(0xFF6FB4B8),
    phraseTextColor = Color(0xFF0F2A3A),
    phraseTitleColor = Color(0xFF1A4A63),
  ),
  BIENESTAR(
    key = "bien",
    labelShort = "BIENESTAR",
    title = "ALLI KAWSAY",
    subtitle = "Bienestar",
    durationMinutes = 10,
    emoji = "🌿",
    cardColor = Color(0xFF8AFFC1),
    portAccentColor = Color(0xFF7BA886),
    phraseTextColor = Color(0xFF0F2E1E),
    phraseTitleColor = Color(0xFF1A5A35),
  ),
}

enum class PlaybackMode {
  VOICE,
  MUSIC,
  SCREEN_ONLY,
}

data class DailyAffirmation(
  val dayIndex: Int,
  val dayName: String,
  val theme: String,
  val text: String,
)

object TutaKillaAffirmations {
  val suenio: List<DailyAffirmation> =
    listOf(
      DailyAffirmation(0, "Lunes", "Soltar", "Suelto el día, suelto la tensión, mi cuerpo ya puede descansar"),
      DailyAffirmation(1, "Martes", "Descanso", "Me permito dormir, no tengo que resolver nada ahora"),
      DailyAffirmation(2, "Miércoles", "Cuerpo", "Mi cuerpo está cansado y merece descansar, respiro lento y me relajo"),
      DailyAffirmation(3, "Jueves", "Mente", "Mi mente se calma, mis pensamientos pasan como nubes"),
      DailyAffirmation(4, "Viernes", "Gratitud", "Hoy hice lo mejor que pude, ahora descanso en paz"),
      DailyAffirmation(5, "Sábado", "Profundo", "Me hundo suave en un sueño profundo y reparador"),
      DailyAffirmation(6, "Domingo", "Nuevo", "Mañana despierto con energía y en paz, ahora duermo tranquilo"),
    )

  val estres: List<DailyAffirmation> =
    listOf(
      DailyAffirmation(0, "Lunes", "Soltar", "Hoy suelto la tensión de la semana, respiro y me calmo"),
      DailyAffirmation(1, "Martes", "Pausa", "Me doy permiso de parar un momento, no tengo que correr"),
      DailyAffirmation(2, "Miércoles", "Cuerpo", "Suelto los hombros, suelto la mandíbula, mi cuerpo se relaja"),
      DailyAffirmation(3, "Jueves", "Mente", "Mis pensamientos se calman, solo existe este momento"),
      DailyAffirmation(4, "Viernes", "Alivio", "Ya pasó lo difícil, ahora me siento ligero y en paz"),
      DailyAffirmation(5, "Sábado", "Calma", "Hoy no hay prisa, respiro lento y disfruto la calma"),
      DailyAffirmation(6, "Domingo", "Nuevo", "Hoy suelto lo que me pesa, me quedo solo con la calma"),
    )

  val bien: List<DailyAffirmation> =
    listOf(
      DailyAffirmation(0, "Lunes", "Inicio", "Hoy empiezo con calma y claridad, todo fluye bien"),
      DailyAffirmation(1, "Martes", "Enfoque", "Mi mente está clara, me concentro con tranquilidad"),
      DailyAffirmation(2, "Miércoles", "Equilibrio", "Hoy estoy en equilibrio, mi cuerpo y mi mente en paz"),
      DailyAffirmation(3, "Jueves", "Luz", "Hoy me siento ligero, con energía suave y buena"),
      DailyAffirmation(4, "Viernes", "Gratitud", "Agradezco este día, estoy bien y me siento en paz"),
      DailyAffirmation(5, "Sábado", "Disfrute", "Hoy disfruto sin prisa, me siento bien tal como soy"),
      DailyAffirmation(6, "Domingo", "Paz", "Hoy me siento en paz, mi cuerpo y mi mente están en equilibrio"),
    )

  fun forSession(type: SessionType): List<DailyAffirmation> =
    when (type) {
      SessionType.SUENIO -> suenio
      SessionType.ESTRES -> estres
      SessionType.BIENESTAR -> bien
    }

  fun todayDayIndex(): Int {
    val calDay = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
    // Calendar.SUNDAY=1 .. SATURDAY=7 -> Monday=0 .. Sunday=6
    return (calDay + 5) % 7
  }

  fun forToday(type: SessionType): DailyAffirmation =
    forSession(type)[todayDayIndex()]
}
