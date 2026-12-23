package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ChakraCatalog
import com.example.ui.components.IntiChakrasCompactHeader
import com.example.ui.theme.DeepNightCard
import com.example.ui.theme.MoonGold
import com.example.ui.theme.MoonGoldWarm
import com.example.ui.theme.NightIndigoBg
import com.example.ui.theme.WarningYellowBg
import com.example.ui.theme.WarningYellowBorder

@Composable
fun InfoScreen(onBackToPortada: () -> Unit) {
  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(NightIndigoBg),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier =
        Modifier
          .widthIn(max = 420.dp)
          .fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      IntiChakrasCompactHeader()

      Surface(
        modifier =
          Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onBackToPortada)
            .testTag("btn_info_volver"),
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.55f)),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = "← REGRESAR A LA PANTALLA PRINCIPAL",
            color = MoonGoldWarm,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
          )
          Text(
            text = "VOLVER A LA PORTADA • INTI CHAKRAS",
            color = MoonGoldWarm.copy(alpha = 0.7f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp,
            textAlign = TextAlign.Center,
          )
        }
      }

      InfoCard(title = "✅ Cómo utilizar Inti Chakras (Paso a paso)") {
        InfoParagraph(
          "1. Para una sanación completa de todos tus centros energéticos, entra a ✨ Armonización Vital (Todos los Chakras) y elige el recorrido (7 Chakras ascendente, 9 tonos Solfeggio o descendente) y el tiempo por chakra.\n" +
            "2. Si prefieres trabajar un centro específico, entra a 🌈 7 Chakras y Solfeggio (174 a 963 Hz).\n" +
            "3. Elige entre Tono Puro Solfeggio, Solfeggio + Pulso Binaural o 8D Envolvente 360° (usa audífonos para Binaural y 8D).\n" +
            "4. Al iniciar, una voz guía cálida y relajante te invitará a cerrar los ojos, respirar profundo y disfrutar tu momento de sanación mientras la luz y el sonido se sincronizan."
        )
        InfoMini(
          "Si prefieres las sesiones nocturnas progresivas de sueño o antiestrés, también las tienes en la tarjeta 🌙 Tuta Killa desde la portada."
        )
      }

      AiAssistantGuideCard()

      InfoCard(title = "🌈 Los 7 Chakras + Escala Solfeggio") {
        InfoParagraph(
          "Cada frecuencia Solfeggio se sincroniza en pantalla con su color correspondiente y un Bija mantra tradicional:"
        )
        ChakraCatalog.allFrequencies.forEachIndexed { idx, freq ->
          ColorDotRow(
            dotColor = freq.color,
            title = "${freq.hz} Hz • ${freq.orderLabel} (${freq.bijaMantra})",
            description = "${freq.sanskritName}: ${freq.purpose}.",
          )
          if (idx < ChakraCatalog.allFrequencies.lastIndex) {
            HorizontalDivider(color = Color(0xFFEEEEEE))
          }
        }
      }

      InfoCard(title = "🎧 Tono Puro, Binaural y 8D Envolvente") {
        StepBox(
          title = "1. Tono puro Solfeggio (Izq = Der)",
          body =
            "Genera una onda senoidal digital limpia sin distorsión a la frecuencia exacta elegida (ej. 528 Hz en ambos oídos), acompañada de una luz con respiración suave. Funciona con o sin audífonos.",
        )
        StepBox(
          title = "2. Solfeggio + Pulso Binaural (Usa audífonos)",
          body =
            "Centra la frecuencia Solfeggio entre ambos oídos separando el oído izquierdo y derecho según el ritmo elegido: Delta (2 Hz), Theta (6 Hz), Schumann (7.83 Hz) o Alfa (10 Hz). La luz del chakra pulsa en sincronía exacta con ese ritmo.",
        )
        StepBox(
          title = "3. Sonido 8D Envolvente 360° (Usa audífonos)",
          body =
            "Hace girar la frecuencia Solfeggio exacta elegida (174 a 963 Hz) en una órbita espacial continua de 360° alrededor de tu cabeza con paneo de potencia constante, desfase interaural suave y profundidad frente-atrás. Puedes elegir giro Suave (12s), Armónico (8s) o Activo (5s).",
        )
        StepBox(
          title = "4. Volumen cuidado en frecuencias agudas",
          body =
            "Nuestro motor ajusta automáticamente la amplitud en frecuencias altas (741, 852 y 963 Hz) para que el sonido sea siempre dulce, cálido y sin fatiga auditiva.",
        )
      }

      InfoCard(title = "🕉️ Mantras guía, tu propia voz y música") {
        InfoParagraph(
          "• En la sección 🕉️ Mantras y Mi Voz tienes los 9 mantras de chakras, 6 mantras sagrados universales (OM, So Ham, Om Mani Padme Hum, Shanti, Lokah Samastah, Ho'oponopono) y puedes crear tus propios mantras.\n" +
            "• En Plan PRO y durante los 7 días de prueba gratis puedes grabar tu propia voz recitando cada mantra (se repetirá automáticamente cada 20, 30 o 45 seg sobre la frecuencia).\n" +
            "• En todos los planes puedes cargar audios o música de mantras/cuencos desde tu celular."
        )
      }

      InfoCard(title = "🧠 Las 4 ondas cerebrales (y sesiones Tuta Killa)") {
        ColorDotRow(
          dotColor = Color(0xFFFFF8D6),
          title = "⚡ BETA 12 - 14 Hz - Alerta",
          description = "Atención activa. Es el punto de inicio de las sesiones Tuta Killa.",
        )
        HorizontalDivider(color = Color(0xFFEEEEEE))
        ColorDotRow(
          dotColor = Color(0xFF40E0D0),
          title = "☁️ ALFA 8 - 12 Hz - Relajación despierta",
          description = "Calma mental, enfoque sereno y reducción de estrés.",
        )
        HorizontalDivider(color = Color(0xFFEEEEEE))
        ColorDotRow(
          dotColor = Color(0xFF3F51B5),
          title = "💜 THETA 4 - 8 Hz - Meditación profunda",
          description = "Intuición, creatividad y meditación profunda (incluye Schumann 7.83 Hz).",
        )
        HorizontalDivider(color = Color(0xFFEEEEEE))
        ColorDotRow(
          dotColor = Color(0xFF050828),
          title = "🌙 DELTA 0.5 - 4 Hz - Sueño profundo",
          description = "Recuperación física y descanso reparador profundo.",
        )
      }

      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = WarningYellowBg,
        border = BorderStroke(1.dp, WarningYellowBorder),
      ) {
        Text(
          text =
            "⚠️ Importante: Es una herramienta de bienestar, meditación y relajación, no es tratamiento médico. Si tienes epilepsia fotosensible, migraña con aura o usas marcapasos, evita la luz parpadeante. Si sientes molestia o mareo, detén la sesión.",
          color = Color(0xFF333333),
          fontSize = 13.sp,
          lineHeight = 19.sp,
          modifier = Modifier.padding(14.dp),
        )
      }

      Text(
        text = "INTI CHAKRAS • Luz, Sonido Solfeggio y Mantras",
        fontSize = 12.5.sp,
        color = Color(0xFF888888),
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
      )
    }
  }
}

@Composable
private fun AiAssistantGuideCard() {
  val accentTeal = Color(0xFF5EEAD4)
  val cardBrush =
    Brush.verticalGradient(
      colors = listOf(Color(0xFF0E3F46), Color(0xFF134E4A)),
    )
  Surface(
    modifier = Modifier.fillMaxWidth().testTag("card_info_asistente_ia"),
    shape = RoundedCornerShape(20.dp),
    color = Color.Transparent,
    border = BorderStroke(1.6.dp, accentTeal.copy(alpha = 0.78f)),
    shadowElevation = 6.dp,
  ) {
    Column(
      modifier = Modifier.background(cardBrush).padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Surface(
          shape = CircleShape,
          color = MoonGold.copy(alpha = 0.18f),
          border = BorderStroke(1.dp, MoonGold.copy(alpha = 0.75f)),
        ) {
          Text(
            text = "✨ PLAN PRO • GUÍA PRÁCTICA",
            color = MoonGold,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.4.sp,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
          )
        }
      }

      Text(
        text = "🤖 Asistente Terapéutico IA",
        fontSize = 18.sp,
        fontWeight = FontWeight.Black,
        color = Color.White,
      )

      Text(
        text =
          "Genera una propuesta personalizada eligiendo lo mejor de los procedimientos de la app (Chakras / Solfeggio, Armonización Vital y Tuta Killa) según cómo llega tu consultante.",
        fontSize = 13.5.sp,
        lineHeight = 19.5.sp,
        color = Color(0xFFE6FFFA),
      )

      AiStepRow(
        number = "1",
        accent = accentTeal,
        title = "Describe el caso o toca una consulta rápida",
        body = "Escribe molestias, emoción o meta (ej. estrés, descanso, tensión física) o usa los botones rápidos.",
      )
      AiStepRow(
        number = "2",
        accent = accentTeal,
        title = "Recibe la mejor combinación sugerida",
        body = "La IA propone programa, frecuencia, audio (Puro, Binaural o 8D), duración y mantra o voz guía.",
      )
      AiStepRow(
        number = "3",
        accent = accentTeal,
        title = "Carga con 1 toque, ajusta y decide",
        body = "Toca «Cargar parámetros para revisar →» para modificar cualquier ajuste, iniciar la sesión o enviarla como plan diario al usuario.",
      )

      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = DeepNightCard.copy(alpha = 0.48f),
        border = BorderStroke(1.dp, accentTeal.copy(alpha = 0.35f)),
      ) {
        Text(
          text =
            "💡 Tip: indica el estado emocional, la molestia principal y el tiempo disponible para obtener una pauta más precisa. Tú siempre revisas y decides antes de iniciar; es apoyo holístico, no diagnóstico médico.",
          fontSize = 12.sp,
          lineHeight = 17.5.sp,
          color = Color(0xFFCCFBF1),
          modifier = Modifier.padding(10.dp),
        )
      }
    }
  }
}

@Composable
private fun AiStepRow(
  number: String,
  accent: Color,
  title: String,
  body: String,
) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = Color.White.copy(alpha = 0.10f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
      verticalAlignment = Alignment.Top,
    ) {
      Surface(
        modifier = Modifier.size(26.dp),
        shape = CircleShape,
        color = accent,
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(
            text = number,
            color = DeepNightCard,
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
          )
        }
      }
      Spacer(modifier = Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          fontSize = 13.5.sp,
          fontWeight = FontWeight.Bold,
          color = Color.White,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = body,
          fontSize = 12.5.sp,
          lineHeight = 17.5.sp,
          color = Color(0xFFE6FFFA).copy(alpha = 0.9f),
        )
      }
    }
  }
}

@Composable
private fun InfoCard(title: String, content: @Composable () -> Unit) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    color = Color.White,
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = title,
        fontSize = 17.5.sp,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF111111),
      )
      content()
    }
  }
}

@Composable
private fun InfoParagraph(text: String) {
  Text(
    text = text,
    fontSize = 14.sp,
    lineHeight = 21.sp,
    color = Color(0xFF333333),
  )
}

@Composable
private fun InfoMini(text: String) {
  Text(
    text = text,
    fontSize = 12.5.sp,
    lineHeight = 18.5.sp,
    color = Color(0xFF666666),
  )
}

@Composable
private fun ColorDotRow(dotColor: Color, title: String, description: String) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
    verticalAlignment = Alignment.Top,
  ) {
    Surface(
      modifier = Modifier.size(34.dp),
      shape = CircleShape,
      color = dotColor,
      border = BorderStroke(1.dp, Color(0xFFDDDDDD)),
    ) {}
    Spacer(modifier = Modifier.width(10.dp))
    Column {
      Text(
        text = title,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF111111),
      )
      Text(
        text = description,
        fontSize = 12.5.sp,
        lineHeight = 17.5.sp,
        color = Color(0xFF555555),
      )
    }
  }
}

@Composable
private fun StepBox(title: String, body: String) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = Color(0xFFF2F2F7),
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Text(
        text = title,
        fontSize = 14.5.sp,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF111111),
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = body,
        fontSize = 13.sp,
        lineHeight = 18.5.sp,
        color = Color(0xFF444444),
      )
    }
  }
}
