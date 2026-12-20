package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PlaybackMode
import com.example.model.SessionType
import com.example.model.TutaKillaAffirmations
import com.example.ui.components.TutaKillaCompactHeader
import com.example.ui.theme.DeepNightCard
import com.example.ui.theme.HealingGreenDarkEnd
import com.example.ui.theme.HealingGreenDarkStart
import com.example.ui.theme.HealingGreenText
import com.example.ui.theme.HealingMintEnd
import com.example.ui.theme.HealingMintStart
import com.example.ui.theme.HealingMintText
import com.example.ui.theme.HealingSageEnd
import com.example.ui.theme.HealingSageStart
import com.example.ui.theme.HealingSageText
import com.example.ui.theme.MoonGoldWarm
import com.example.ui.theme.NightIndigoBg
import com.example.ui.theme.RecordCoral
import com.example.ui.theme.RecordCoralSoft

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SessionSelectScreen(
  sessionType: SessionType,
  canUseVoice: Boolean,
  canSendToPatient: Boolean = true,
  hasTodayVoice: Boolean,
  hasAvailableMusic: Boolean,
  isPlayingVoicePreview: Boolean,
  isPlayingMusicPreview: Boolean,
  previewProgress: Float,
  onBackToPortada: () -> Unit,
  onOpenRecording: () -> Unit,
  onOpenQrTest: () -> Unit,
  onUpgradeToPro: () -> Unit,
  onSendToPatient: () -> Unit = {},
  onToggleVoicePreview: () -> Unit,
  onToggleMusicPreview: () -> Unit,
  onStartSession: (PlaybackMode) -> Unit,
) {
  val todayAffirmation = TutaKillaAffirmations.forToday(sessionType)
  var showProUpgradeDialog by remember { mutableStateOf(false) }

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
          .widthIn(max = 400.dp)
          .fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      TutaKillaCompactHeader()

      Spacer(modifier = Modifier.height(10.dp))

      // Top pill bar matching .barraSticky
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          modifier =
            Modifier
              .weight(1.3f)
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .clickable(onClick = onBackToPortada)
              .testTag("btn_back_portada"),
          shape = CircleShape,
          color = MoonGoldWarm.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.45f)),
        ) {
          Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "← retorno pantalla principal",
              color = MoonGoldWarm,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center,
            )
          }
        }

        Surface(
          modifier =
            Modifier
              .weight(0.75f)
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .clickable {
                if (canUseVoice) onOpenRecording() else showProUpgradeDialog = true
              }
              .testTag("btn_open_grabar"),
          shape = CircleShape,
          color = RecordCoral.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, RecordCoral.copy(alpha = 0.40f)),
        ) {
          Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = if (canUseVoice) "🎙️ Grabar" else "🔒 Grabar",
              color = RecordCoralSoft,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center,
            )
          }
        }

        Surface(
          modifier =
            Modifier
              .weight(0.55f)
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .clickable(onClick = onOpenQrTest)
              .testTag("btn_open_qr"),
          shape = CircleShape,
          color = Color.White.copy(alpha = 0.10f),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)),
        ) {
          Box(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "📲 QR",
              color = Color.White,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Colored session card matching .btnPrincipal
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = sessionType.cardColor,
        shadowElevation = 6.dp,
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
          ) {
            Text(
              text = "${sessionType.emoji} ${sessionType.title} • ${sessionType.subtitle}",
              fontSize = 19.sp,
              fontWeight = FontWeight.Black,
              color = Color.Black,
              textAlign = TextAlign.Center,
            )
            Surface(
              shape = CircleShape,
              color = Color.Black.copy(alpha = 0.18f),
            ) {
              Text(
                text = "${sessionType.durationMinutes} MIN",
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp,
                color = Color.Black,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
              )
            }
          }

          Spacer(modifier = Modifier.height(10.dp))
          HorizontalDivider(color = Color.Black.copy(alpha = 0.18f), thickness = 1.dp)
          Spacer(modifier = Modifier.height(10.dp))

          Text(
            text =
              "HOY ${todayAffirmation.dayName.uppercase()} • ${sessionType.labelShort} • ${todayAffirmation.theme.uppercase()}",
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.sp,
            color = sessionType.phraseTitleColor,
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "\"${todayAffirmation.text}\"",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            fontStyle = FontStyle.Italic,
            lineHeight = 19.sp,
            color = sessionType.phraseTextColor,
            textAlign = TextAlign.Center,
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Healing green launch buttons: Voice (+ Escuchar), Music (+ Escuchar), Screen only
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Row 1: con voz + Escuchar
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            SessionActionButton(
              modifier = Modifier.weight(1f).fillMaxHeight(),
              title = if (canUseVoice) "🔊 Ejecutar con mi voz" else "🔒 Ejecutar con mi voz (PRO)",
              subtitle =
                when {
                  !canUseVoice -> "Exclusivo Plan PRO • Toca"
                  hasTodayVoice -> "Hoy: ${todayAffirmation.dayName}"
                  else -> "Falta grabar hoy • Toca"
                },
              gradient = Brush.linearGradient(listOf(HealingGreenDarkStart, HealingGreenDarkEnd)),
              textColor = HealingGreenText,
              enabledStyle = canUseVoice && hasTodayVoice,
              clickableEnabled = true,
              border = null,
              testTag = "btn_iniciar_con_voz",
              onClick = {
                when {
                  !canUseVoice -> showProUpgradeDialog = true
                  hasTodayVoice -> onStartSession(PlaybackMode.VOICE)
                  else -> onOpenRecording()
                }
              },
            )

            SessionActionButton(
              modifier = Modifier.weight(0.56f).fillMaxHeight(),
              title = if (isPlayingVoicePreview) "⏹️ Detener" else "🎧 Escuchar",
              subtitle = if (canUseVoice && hasTodayVoice) "Tu voz" else if (!canUseVoice) "Solo PRO" else "Sin voz",
              gradient = Brush.linearGradient(listOf(HealingGreenDarkStart, HealingGreenDarkEnd)),
              textColor = HealingGreenText,
              enabledStyle = canUseVoice && hasTodayVoice,
              clickableEnabled = canUseVoice && hasTodayVoice,
              border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
              testTag = "btn_escuchar_voz_hoy",
              onClick = onToggleVoicePreview,
            )
          }

          if (isPlayingVoicePreview) {
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
              progress = { previewProgress },
              modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
              color = MoonGoldWarm,
              trackColor = Color.White.copy(alpha = 0.16f),
            )
          }
        }

        // Row 2: con música + Escuchar
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            SessionActionButton(
              modifier = Modifier.weight(1f).fillMaxHeight(),
              title = "🎵 Ejecutar con audio/música",
              subtitle =
                if (hasAvailableMusic) "con tu música subida"
                else "Falta subir • Toca",
              gradient = Brush.linearGradient(listOf(HealingSageStart, HealingSageEnd)),
              textColor = HealingSageText,
              enabledStyle = hasAvailableMusic,
              clickableEnabled = true,
              border = null,
              testTag = "btn_iniciar_con_musica",
              onClick = {
                if (hasAvailableMusic) {
                  onStartSession(PlaybackMode.MUSIC)
                } else {
                  onOpenRecording()
                }
              },
            )

            SessionActionButton(
              modifier = Modifier.weight(0.56f).fillMaxHeight(),
              title = if (isPlayingMusicPreview) "⏹️ Detener" else "🎧 Escuchar",
              subtitle = if (hasAvailableMusic) "Tu música" else "Sin música",
              gradient = Brush.linearGradient(listOf(HealingSageStart, HealingSageEnd)),
              textColor = HealingSageText,
              enabledStyle = hasAvailableMusic,
              clickableEnabled = hasAvailableMusic,
              border = BorderStroke(1.dp, HealingGreenDarkStart.copy(alpha = 0.35f)),
              testTag = "btn_escuchar_musica_hoy",
              onClick = onToggleMusicPreview,
            )
          }

          if (isPlayingMusicPreview) {
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
              progress = { previewProgress },
              modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
              color = MoonGoldWarm,
              trackColor = Color.White.copy(alpha = 0.16f),
            )
          }
        }

        // Row 3: solo pantalla
        SessionActionButton(
          modifier = Modifier.fillMaxWidth(),
          title = "✨ Ejecutar solo pantalla",
          subtitle = null,
          gradient = Brush.linearGradient(listOf(HealingMintStart, HealingMintEnd)),
          textColor = HealingMintText,
          enabledStyle = true,
          clickableEnabled = true,
          border = BorderStroke(1.dp, HealingSageEnd),
          testTag = "btn_iniciar_solo_pantalla",
          onClick = { onStartSession(PlaybackMode.SCREEN_ONLY) },
        )

        // Row 4: Enviar a paciente
        Surface(
          modifier =
            Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(14.dp))
              .clickable(onClick = onSendToPatient)
              .testTag("btn_tuta_enviar_paciente"),
          shape = RoundedCornerShape(14.dp),
          color = Color.Transparent,
          shadowElevation = 4.dp,
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
        ) {
          Column(
            modifier =
              Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(HealingGreenDarkStart, HealingGreenDarkEnd)))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text =
                if (canSendToPatient) "📲 Enviar Guía Diaria a Consultante (QR)"
                else "🔒 Enviar a Consultante por QR (Plan PRO)",
              color = HealingGreenText,
              fontSize = 13.5.sp,
              fontWeight = FontWeight.Black,
              textAlign = TextAlign.Center,
            )
            Text(
              text = "Configura cuántas noches/sesiones tendrá el consultante",
              color = HealingGreenText.copy(alpha = 0.90f),
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold,
              textAlign = TextAlign.Center,
            )
          }
        }
      }
    }
  }

  if (showProUpgradeDialog) {
    AlertDialog(
      onDismissRequest = { showProUpgradeDialog = false },
      containerColor = DeepNightCard,
      titleContentColor = MoonGoldWarm,
      textContentColor = Color(0xFFE8EAF6),
      title = {
        Text(
          text = "👑 Función del Plan PRO",
          fontWeight = FontWeight.Black,
        )
      },
      text = {
        Text(
          text =
            "Tu Plan Básico incluye luz sincronizada, tono binaural y música en las 3 sesiones.\n\nPara grabar y escuchar tus 7 frases con tu propia voz, actualiza al Plan PRO."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showProUpgradeDialog = false
            onUpgradeToPro()
          },
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
        ) {
          Text("Subir a Plan PRO", color = Color.White, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showProUpgradeDialog = false }) {
          Text("Ahora no", color = MoonGoldWarm)
        }
      },
    )
  }
}

@Composable
private fun SessionActionButton(
  modifier: Modifier = Modifier,
  title: String,
  subtitle: String?,
  gradient: Brush,
  textColor: Color,
  enabledStyle: Boolean,
  clickableEnabled: Boolean,
  border: BorderStroke?,
  testTag: String,
  onClick: () -> Unit,
) {
  Surface(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .alpha(if (enabledStyle) 1f else 0.48f)
        .clip(RoundedCornerShape(14.dp))
        .clickable(enabled = clickableEnabled, onClick = onClick)
        .testTag(testTag),
    shape = RoundedCornerShape(14.dp),
    color = Color.Transparent,
    shadowElevation = if (enabledStyle) 4.dp else 0.dp,
    border = border,
  ) {
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(gradient)
          .padding(horizontal = 10.dp, vertical = 14.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = title,
          fontSize = 14.5.sp,
          fontWeight = FontWeight.Black,
          letterSpacing = 0.2.sp,
          color = textColor,
          textAlign = TextAlign.Center,
        )
        if (subtitle != null) {
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = subtitle,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = textColor.copy(alpha = 0.85f),
            textAlign = TextAlign.Center,
          )
        }
      }
    }
  }
}
