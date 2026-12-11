package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.SessionType
import com.example.ui.components.TutaKillaCompactHeader
import com.example.ui.theme.CreamText
import com.example.ui.theme.DeepNightCard
import com.example.ui.theme.MoonGold
import com.example.ui.theme.MoonGoldWarm
import com.example.ui.theme.NightIndigoBg

@Composable
fun TutaKillaHubScreen(
  onSelectSession: (SessionType) -> Unit,
  onBackToPortada: () -> Unit,
) {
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
          .padding(horizontal = 16.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      TutaKillaCompactHeader()

      Surface(
        modifier =
          Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onBackToPortada)
            .testTag("btn_tk_hub_volver"),
        shape = CircleShape,
        color = MoonGoldWarm.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.50f)),
      ) {
        Box(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "← VOLVER A INTI CHAKRAS",
            color = MoonGoldWarm,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = DeepNightCard,
        border = BorderStroke(1.dp, MoonGold.copy(alpha = 0.25f)),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = "🌙 SESIONES CLÁSICAS TUTA KILLA",
            fontSize = 14.sp,
            fontWeight = FontWeight.Black,
            color = MoonGold,
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text =
              "Curvas progresivas de ondas cerebrales (Beta → Alfa → Theta → Delta) con tus 7 frases semanales y música.",
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = CreamText,
            textAlign = TextAlign.Center,
          )
        }
      }

      PortadaCategoryCard(
        emoji = SessionType.SUENIO.emoji,
        title = SessionType.SUENIO.title,
        subtitle = "${SessionType.SUENIO.subtitle} — ${SessionType.SUENIO.durationMinutes} min",
        accentColor = SessionType.SUENIO.portAccentColor,
        testTag = "card_suenio",
        onClick = { onSelectSession(SessionType.SUENIO) },
      )

      PortadaCategoryCard(
        emoji = SessionType.ESTRES.emoji,
        title = SessionType.ESTRES.title,
        subtitle = "${SessionType.ESTRES.subtitle} — ${SessionType.ESTRES.durationMinutes} min",
        accentColor = SessionType.ESTRES.portAccentColor,
        testTag = "card_estres",
        onClick = { onSelectSession(SessionType.ESTRES) },
      )

      PortadaCategoryCard(
        emoji = SessionType.BIENESTAR.emoji,
        title = SessionType.BIENESTAR.title,
        subtitle = "${SessionType.BIENESTAR.subtitle} — ${SessionType.BIENESTAR.durationMinutes} min",
        accentColor = SessionType.BIENESTAR.portAccentColor,
        testTag = "card_bienestar",
        onClick = { onSelectSession(SessionType.BIENESTAR) },
      )
    }
  }
}
