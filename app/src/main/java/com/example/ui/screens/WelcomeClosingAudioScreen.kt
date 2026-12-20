package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.TreatmentAudioSlot
import com.example.model.TreatmentAudioStudioState
import com.example.ui.components.IntiChakrasCompactHeader
import androidx.compose.ui.graphics.lerp
import com.example.ui.components.FlashingActiveDot
import com.example.ui.components.TreatmentAudioStudioPanel
import com.example.ui.components.rememberActiveTabFlash
import com.example.ui.theme.CreamText
import com.example.ui.theme.DeepNightCard
import com.example.ui.theme.MoonGold
import com.example.ui.theme.MoonGoldWarm
import com.example.ui.theme.NightIndigoBg

@Composable
fun WelcomeClosingAudioScreen(
  treatmentAudioState: TreatmentAudioStudioState,
  onStartRecording: (TreatmentAudioSlot) -> Unit,
  onStopAndSaveRecording: () -> Unit,
  onCancelRecording: () -> Unit,
  onImportAudio: (TreatmentAudioSlot, Uri) -> Unit,
  onTogglePreview: (TreatmentAudioSlot) -> Unit,
  onDeleteAudio: (TreatmentAudioSlot) -> Unit,
  onPermissionResult: (TreatmentAudioSlot, Boolean, Boolean) -> Unit,
  onDismissPermissionHelp: () -> Unit,
  onStopStudioOnExit: () -> Unit,
  onBackToPortada: () -> Unit,
) {
  BackHandler { onBackToPortada() }

  var activeSlot by remember { mutableStateOf(TreatmentAudioSlot.WELCOME) }

  DisposableEffect(Unit) {
    onDispose { onStopStudioOnExit() }
  }

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(NightIndigoBg),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier =
        Modifier
          .widthIn(max = 420.dp)
          .fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      item { IntiChakrasCompactHeader() }

      item {
        Surface(
          modifier =
            Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .clickable(onClick = onBackToPortada)
              .testTag("btn_wc_volver"),
          shape = CircleShape,
          color = MoonGoldWarm.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.45f)),
        ) {
          Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "← VOLVER A PORTADA",
              color = MoonGoldWarm,
              fontSize = 12.5.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              softWrap = false,
            )
          }
        }
      }

      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          color = DeepNightCard,
          border = BorderStroke(1.2.dp, MoonGold.copy(alpha = 0.42f)),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = "🌅 BIENVENIDA Y FINALIZACIÓN",
              color = MoonGold,
              fontSize = 15.sp,
              fontWeight = FontWeight.Black,
              textAlign = TextAlign.Center,
            )
            Text(
              text =
                "Graba una sola vez tus dos audios generales. Se usarán automáticamente al iniciar y cerrar tus sesiones.",
              color = CreamText,
              fontSize = 12.sp,
              lineHeight = 17.sp,
              textAlign = TextAlign.Center,
            )
          }
        }
      }

      // Only the 2 requested options: Grabar Bienvenida & Grabar Finalización
      item {
        val flashAlpha = rememberActiveTabFlash("wc_tab_flash")
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val tabs =
            listOf(
              Triple(
                TreatmentAudioSlot.WELCOME,
                if (treatmentAudioState.hasWelcomeAudio) "🌅 Bienvenida ✅"
                else "🌅 Grabar bienvenida",
                Color(0xFFF5D36F),
              ),
              Triple(
                TreatmentAudioSlot.CLOSING,
                if (treatmentAudioState.hasClosingAudio) "🌙 Finalización ✅"
                else "🌙 Grabar finalización",
                Color(0xFFA78BFA),
              ),
            )

          tabs.forEach { (slot, label, accent) ->
            val selected = activeSlot == slot
            val bgColor =
              if (selected) lerp(accent.copy(alpha = 0.22f), accent, flashAlpha)
              else DeepNightCard
            val borderColor =
              if (selected) lerp(accent.copy(alpha = 0.4f), Color.White, flashAlpha)
              else accent.copy(alpha = 0.45f)
            Surface(
              modifier =
                Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .clip(RoundedCornerShape(14.dp))
                  .clickable { activeSlot = slot }
                  .testTag("tab_wc_${slot.name.lowercase()}"),
              shape = RoundedCornerShape(14.dp),
              color = bgColor,
              border = BorderStroke(if (selected) 2.5.dp else 1.dp, borderColor),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                if (selected) {
                  FlashingActiveDot(
                    color = if (flashAlpha > 0.5f) DeepNightCard else Color.White,
                    flash = flashAlpha,
                    size = 7.dp,
                  )
                }
                Text(
                  text = label,
                  color =
                    if (selected) (if (flashAlpha > 0.5f) DeepNightCard else Color.White)
                    else accent,
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.Black,
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }

      item(key = "wc_studio_${activeSlot.name}") {
        TreatmentAudioStudioPanel(
          slot = activeSlot,
          state = treatmentAudioState,
          onStartRecording = onStartRecording,
          onStopAndSaveRecording = onStopAndSaveRecording,
          onCancelRecording = onCancelRecording,
          onImportAudio = onImportAudio,
          onTogglePreview = onTogglePreview,
          onDeleteAudio = onDeleteAudio,
          onPermissionResult = onPermissionResult,
          onDismissPermissionHelp = onDismissPermissionHelp,
        )
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }
}
