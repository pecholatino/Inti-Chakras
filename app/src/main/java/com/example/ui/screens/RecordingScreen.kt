package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DailyAffirmation
import com.example.model.SessionType
import com.example.model.TutaKillaAffirmations
import com.example.ui.components.TutaKillaCompactHeader
import com.example.ui.theme.HealingGreenDarkEnd
import com.example.ui.theme.MoonGoldWarm
import com.example.ui.theme.MutedLavender
import com.example.ui.theme.NightIndigoBg
import com.example.ui.theme.RecordCoral
import com.example.ui.theme.SuccessEmerald

@Composable
fun RecordingScreen(
  sessionType: SessionType,
  voiceDays: List<Boolean>,
  musicDays: List<Boolean>,
  onBack: () -> Unit,
  onSelectDay: (Int) -> Unit,
) {
  val affirmations = remember(sessionType) { TutaKillaAffirmations.forSession(sessionType) }
  val todayIndex = remember { TutaKillaAffirmations.todayDayIndex() }
  val todayName = affirmations[todayIndex].dayName
  val totalRecorded = voiceDays.count { it }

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
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      TutaKillaCompactHeader()

      Surface(
        modifier =
          Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onBack)
            .testTag("btn_grabar_retornar"),
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.55f)),
      ) {
        Box(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "← RETORNAR",
            color = MoonGoldWarm,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
          )
        }
      }

      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = "🎙️ GRABAR MENSAJES • ${sessionType.labelShort.uppercase()}",
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Black,
            color = Color(0xFF111111),
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text =
              if (totalRecorded == 0) "Hoy es $todayName • Elige un día ($totalRecorded/7 grabados)"
              else "Hoy es $todayName • Llevas $totalRecorded de 7 días grabados",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = SuccessEmerald,
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(5.dp))
          LinearProgressIndicator(
            progress = { totalRecorded / 7f },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
            color = SuccessEmerald,
            trackColor = Color(0xFFE5E7EB),
          )
        }
      }

      affirmations.forEach { affirmation ->
        val dayIdx = affirmation.dayIndex
        val hasVoice = voiceDays.getOrNull(dayIdx) == true
        val hasMusic = musicDays.getOrNull(dayIdx) == true
        val isToday = dayIdx == todayIndex

        CompactDaySelectorCard(
          affirmation = affirmation,
          isToday = isToday,
          hasVoice = hasVoice,
          hasMusic = hasMusic,
          onClick = { onSelectDay(dayIdx) },
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompactDaySelectorCard(
  affirmation: DailyAffirmation,
  isToday: Boolean,
  hasVoice: Boolean,
  hasMusic: Boolean,
  onClick: () -> Unit,
) {
  val borderStroke =
    when {
      isToday -> BorderStroke(2.5.dp, RecordCoral)
      hasVoice -> BorderStroke(1.5.dp, SuccessEmerald)
      else -> null
    }

  Surface(
    modifier =
      Modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(18.dp))
        .clickable(onClick = onClick)
        .testTag("card_selector_dia_${affirmation.dayIndex}"),
    shape = RoundedCornerShape(18.dp),
    color = Color.White,
    border = borderStroke,
    shadowElevation = 2.dp,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = "Día ${affirmation.dayIndex + 1} - ${affirmation.dayName} • ${affirmation.theme}",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF111111),
          )
          if (isToday) {
            DayStatusChip(text = "HOY", bg = RecordCoral, fg = Color.White)
          }
        }

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          if (hasVoice) {
            DayStatusChip(text = "✅ Voz grabada", bg = SuccessEmerald, fg = Color.White)
          } else {
            DayStatusChip(text = "⚠️ Falta voz", bg = Color(0xFFEEEEEE), fg = Color(0xFF555555))
          }

          if (hasMusic) {
            DayStatusChip(text = "🎵 Con música", bg = HealingGreenDarkEnd, fg = Color.White)
          } else {
            DayStatusChip(text = "🎵 Sin música", bg = Color(0xFFF3F4F6), fg = Color(0xFF6B7280))
          }
        }
      }

      Spacer(modifier = Modifier.width(6.dp))

      Surface(
        shape = CircleShape,
        color = Color(0xFFF3F4F6),
        modifier = Modifier.size(30.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = "Abrir ${affirmation.dayName}",
            tint = Color(0xFF111111),
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun DayStatusChip(text: String, bg: Color, fg: Color) {
  Surface(
    shape = CircleShape,
    color = bg,
  ) {
    Text(
      text = text,
      color = fg,
      fontSize = 10.sp,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
    )
  }
}
