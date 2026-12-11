package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.MoonAmber
import com.example.ui.theme.MoonGold

@Composable
fun IntiChakrasCompactHeader(modifier: Modifier = Modifier) {
  Box(
    modifier = modifier.fillMaxWidth(),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Box(
        modifier =
          Modifier
            .size(40.dp)
            .background(
              brush =
                Brush.radialGradient(
                  colors = listOf(MoonGold.copy(alpha = 0.38f), Color.Transparent)
                )
            ),
        contentAlignment = Alignment.Center,
      ) {
        Text(text = "☀️", fontSize = 24.sp)
      }

      Spacer(modifier = Modifier.width(6.dp))

      Column(horizontalAlignment = Alignment.Start) {
        Text(
          text = "INTI CHAKRAS",
          fontSize = 18.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 2.2.sp,
          color = MoonGold,
        )
        Text(
          text = "Luz, Sonido y Mantras",
          fontSize = 11.sp,
          color = MoonAmber,
        )
      }
    }
  }
}

@Composable
fun TutaKillaCompactHeader(modifier: Modifier = Modifier) {
  Box(
    modifier = modifier.fillMaxWidth(),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Box(
        modifier =
          Modifier
            .size(40.dp)
            .background(
              brush =
                Brush.radialGradient(
                  colors = listOf(MoonGold.copy(alpha = 0.34f), Color.Transparent)
                )
            ),
        contentAlignment = Alignment.Center,
      ) {
        Text(text = "🌙", fontSize = 24.sp)
      }

      Spacer(modifier = Modifier.width(6.dp))

      Column(horizontalAlignment = Alignment.Start) {
        Text(
          text = "TUTA KILLA",
          fontSize = 18.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 2.4.sp,
          color = MoonGold,
        )
        Text(
          text = "Noche de Luna • Acceso Integrado",
          fontSize = 11.sp,
          color = MoonAmber,
        )
      }
    }
  }
}
