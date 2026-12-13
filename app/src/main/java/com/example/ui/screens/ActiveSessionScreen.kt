package com.example.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.IntroVoiceUiState
import com.example.model.ChakraAudioStyle
import com.example.model.PlaybackMode
import com.example.ui.TherapySessionState
import com.example.ui.theme.AmberPhraseBorder
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ActiveSessionScreen(
  state: TherapySessionState,
  introVoiceState: IntroVoiceUiState,
  onNextVitalChakra: () -> Unit,
  onPause: () -> Unit,
  onResume: () -> Unit,
  onExit: () -> Unit,
) {
  val context = LocalContext.current

  // Keep screen awake during synchronized light + audio therapy
  DisposableEffect(Unit) {
    val window = (context as? Activity)?.window
    window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    onDispose {
      window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
  }

  BackHandler {
    onExit()
  }

  val textColor = if (state.isDarkText) Color.Black else Color.White
  val minutes = state.remainingSeconds / 60
  val secs = state.remainingSeconds % 60
  val formattedTime = "$minutes:${secs.toString().padStart(2, '0')}"

  val chakra = state.chakraFrequency
  val headerTitle =
    if (state.isChakraSession && chakra != null) "${chakra.hz} Hz • ${chakra.spanishName.uppercase()}"
    else state.sessionType.title
  val headerSubtitle =
    if (state.isChakraSession && chakra != null) "${chakra.orderLabel} (${chakra.sanskritName})"
    else state.sessionType.subtitle
  val displayEmoji =
    if (state.isChakraSession && chakra != null) chakra.emoji else state.sessionType.emoji

  val soundModeTitle =
    if (state.isChakraSession && chakra != null) {
      when (state.chakraAudioStyle) {
        ChakraAudioStyle.SOLFEGGIO_8D -> "🌀 SONIDO 8D ENVOLVENTE 360°"
        ChakraAudioStyle.SOLFEGGIO_BINAURAL ->
          "🎧 SONIDO BINAURAL • ${state.binauralPreset.label.uppercase()}"
        ChakraAudioStyle.PURE_SOLFEGGIO -> "🎵 SONIDO PURO SOLFEGGIO"
      }
    } else {
      "🎧 SONIDO BINAURAL • ${state.sessionType.labelShort.uppercase()}"
    }

  val soundModeDetail =
    if (state.isChakraSession && chakra != null) {
      when (state.chakraAudioStyle) {
        ChakraAudioStyle.SOLFEGGIO_8D ->
          "${chakra.hz} Hz • Giro espacial ${state.spatial8DSpeed.cycleSeconds.toInt()}s (Audífonos)"
        ChakraAudioStyle.SOLFEGGIO_BINAURAL ->
          "${chakra.hz} Hz • Pulso ${"%.2f".format(state.binauralPreset.beatHz).trimEnd('0').trimEnd('.')} Hz (Audífonos)"
        ChakraAudioStyle.PURE_SOLFEGGIO ->
          "Frecuencia pura ${chakra.hz} Hz • Luz respiración"
      }
    } else {
      "Pulso binaural ${"%.1f".format(state.hzActual)} Hz • Luz sincronizada"
    }

  val freqDetailLine =
    if (state.isChakraSession && chakra != null) {
      when (state.chakraAudioStyle) {
        ChakraAudioStyle.SOLFEGGIO_BINAURAL ->
          "Izq: ${"%.2f".format(state.leftFreqHz)} Hz | Der: ${"%.2f".format(state.rightFreqHz)} Hz"
        ChakraAudioStyle.SOLFEGGIO_8D ->
          "8D Envolvente 360° · ${chakra.hz} Hz · Giro ${state.spatial8DSpeed.cycleSeconds.toInt()}s (Audífonos)"
        ChakraAudioStyle.PURE_SOLFEGGIO ->
          "Tono Puro Solfeggio: ${chakra.hz}.0 Hz (Izq = Der)"
      }
    } else {
      "Izq: 200.0 Hz | Der: ${"%.1f".format(200.0 + state.hzActual)} Hz"
    }

  val mainHzDisplay =
    if (state.isChakraSession && chakra != null) {
      when (state.chakraAudioStyle) {
        ChakraAudioStyle.SOLFEGGIO_BINAURAL ->
          "${chakra.hz} Hz · Pulso ${"%.2f".format(state.binauralPreset.beatHz).trimEnd('0').trimEnd('.')} Hz"
        ChakraAudioStyle.SOLFEGGIO_8D ->
          "🌀 ${chakra.hz} Hz • 8D Envolvente"
        ChakraAudioStyle.PURE_SOLFEGGIO ->
          "${chakra.hz} Hz • Luz Respiración"
      }
    } else {
      "${"%.1f".format(state.hzActual)} Hz"
    }

  val guidingPhrase =
    state.activeMantra?.text?.takeIf { it.isNotBlank() }
      ?: if (state.isChakraSession) {
        chakra?.defaultMantraText.orEmpty()
      } else {
        state.todayAffirmation.text
      }

  val modeLabel =
    if (state.isChakraSession && chakra != null) {
      when (state.mode) {
        PlaybackMode.VOICE ->
          "🔊 Mi voz recitando mantra cada ${state.voiceRepeatSeconds} seg"
        PlaybackMode.MUSIC -> "🎵 Audio/música de mantra + ${chakra.hz} Hz"
        PlaybackMode.SCREEN_ONLY -> "✨ Luz sincronizada + ${chakra.hz} Hz"
      }
    } else {
      when (state.mode) {
        PlaybackMode.VOICE ->
          "🔊 con voz - Sonará tu voz de ${state.todayAffirmation.dayName} cada 45 seg"
        PlaybackMode.MUSIC -> "🎵 con música - Tu música suave + tono binaural"
        PlaybackMode.SCREEN_ONLY -> "✨ solo pantalla - Solo luz + sonido"
      }
    }

  BoxWithConstraints(
    modifier =
      Modifier
        .fillMaxSize()
        .background(state.backgroundColor)
        .windowInsetsPadding(WindowInsets.safeDrawing),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier =
        Modifier
          .widthIn(max = 420.dp)
          .fillMaxWidth()
          .heightIn(min = maxHeight)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Prominent top title showing exact active Sound Type (Binaural, 8D 360°, Solfeggio Puro) + Chakra
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        state.patientPlanDoseLabel?.let { doseLabel ->
          Surface(
            modifier = Modifier.testTag("badge_patient_dose_session"),
            shape = CircleShape,
            color = textColor.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, textColor.copy(alpha = 0.34f)),
          ) {
            Text(
              text = "💊 $doseLabel",
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Black,
              color = textColor,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(horizontal = 13.dp, vertical = 5.dp),
            )
          }
        }
        Surface(
          modifier = Modifier.fillMaxWidth().testTag("header_sound_mode_title"),
          shape = RoundedCornerShape(16.dp),
          color = textColor.copy(alpha = 0.18f),
          border = BorderStroke(1.5.dp, textColor.copy(alpha = 0.38f)),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = soundModeTitle,
              fontSize = 15.sp,
              fontWeight = FontWeight.Black,
              letterSpacing = 1.2.sp,
              color = textColor,
              textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = soundModeDetail,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              color = textColor.copy(alpha = 0.88f),
              textAlign = TextAlign.Center,
            )
          }
        }

        // Chakra or Tuta Killa session subtitle card
        Surface(
          modifier = Modifier.fillMaxWidth().testTag("session_active_header"),
          shape = RoundedCornerShape(14.dp),
          color = textColor.copy(alpha = 0.09f),
          border = BorderStroke(1.dp, textColor.copy(alpha = 0.20f)),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = headerTitle,
              fontSize = 15.5.sp,
              fontWeight = FontWeight.ExtraBold,
              letterSpacing = 1.1.sp,
              color = textColor,
              textAlign = TextAlign.Center,
            )
            Text(
              text = headerSubtitle,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              color = textColor.copy(alpha = 0.82f),
              textAlign = TextAlign.Center,
            )
          }
        }
      }

      if (state.isVitalHarmonySession && state.vitalSequence.isNotEmpty()) {
        Spacer(modifier = Modifier.height(8.dp))
        val stageMin = state.vitalStageRemainingSeconds / 60
        val stageSec = state.vitalStageRemainingSeconds % 60
        val stageTimer = "$stageMin:${stageSec.toString().padStart(2, '0')}"
        Surface(
          modifier = Modifier.fillMaxWidth().testTag("vital_journey_progress"),
          shape = RoundedCornerShape(14.dp),
          color = textColor.copy(alpha = 0.10f),
          border = BorderStroke(1.dp, textColor.copy(alpha = 0.22f)),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "✨ ARMONIZACIÓN VITAL • ${state.vitalCurrentIndex + 1}/${state.vitalSequence.size}",
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                color = textColor,
              )
              Text(
                text = "Chakra: $stageTimer",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = textColor.copy(alpha = 0.85f),
              )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
              horizontalArrangement = Arrangement.spacedBy(7.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              state.vitalSequence.forEachIndexed { idx, freq ->
                val isCurrent = idx == state.vitalCurrentIndex
                val isDone = idx < state.vitalCurrentIndex
                Surface(
                  modifier = Modifier.size(if (isCurrent) 16.dp else 11.dp),
                  shape = CircleShape,
                  color =
                    when {
                      isCurrent -> freq.color
                      isDone -> freq.color.copy(alpha = 0.85f)
                      else -> textColor.copy(alpha = 0.22f)
                    },
                  border =
                    BorderStroke(
                      if (isCurrent) 2.dp else 1.dp,
                      if (isCurrent) textColor else textColor.copy(alpha = 0.35f),
                    ),
                ) {}
              }
            }
            if (state.vitalCurrentIndex + 1 < state.vitalSequence.size) {
              Spacer(modifier = Modifier.height(6.dp))
              Surface(
                modifier =
                  Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onNextVitalChakra)
                    .testTag("btn_vital_next_chakra"),
                shape = CircleShape,
                color = textColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, textColor.copy(alpha = 0.3f)),
              ) {
                Text(
                  text = "⏭️ Pasar al siguiente chakra",
                  fontSize = 10.5.sp,
                  fontWeight = FontWeight.Bold,
                  color = textColor,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }
          }
        }
      }

      val stageBadge = state.stage.badgeLabel
      if (stageBadge != null) {
        Spacer(modifier = Modifier.height(6.dp))
        Surface(
          modifier = Modifier.testTag("badge_therapy_stage"),
          shape = CircleShape,
          color = textColor.copy(alpha = 0.16f),
          border = BorderStroke(1.dp, textColor.copy(alpha = 0.34f)),
        ) {
          Text(
            text = stageBadge,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Black,
            color = textColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 5.dp),
          )
        }
      } else if (introVoiceState !is IntroVoiceUiState.Idle) {
        Spacer(modifier = Modifier.height(6.dp))
        val voiceBadgeText =
          when (introVoiceState) {
            is IntroVoiceUiState.Preparing -> "✨ Preparando voz guía de sanación..."
            is IntroVoiceUiState.Speaking -> "🎙️ Escucha con los ojos cerrados • Voz guía activa"
            is IntroVoiceUiState.Error -> "⚠️ ${introVoiceState.message}"
            IntroVoiceUiState.Idle -> ""
          }
        Surface(
          modifier = Modifier.testTag("badge_intro_voice_status"),
          shape = CircleShape,
          color = textColor.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, textColor.copy(alpha = 0.28f)),
        ) {
          Text(
            text = voiceBadgeText,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(text = displayEmoji, fontSize = 50.sp)

        Spacer(modifier = Modifier.height(6.dp))

        Text(
          text = state.phaseName,
          fontSize = 15.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 2.2.sp,
          color = textColor.copy(alpha = 0.92f),
          textAlign = TextAlign.Center,
        )

        Text(
          text = formattedTime,
          fontSize = 82.sp,
          fontWeight = FontWeight.Black,
          color = textColor,
          lineHeight = 88.sp,
        )

        Text(
          text = mainHzDisplay,
          fontSize = 17.sp,
          fontWeight = FontWeight.SemiBold,
          color = textColor.copy(alpha = 0.92f),
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(5.dp))

        Text(
          text = freqDetailLine,
          fontSize = 12.sp,
          color = textColor.copy(alpha = 0.72f),
          textAlign = TextAlign.Center,
        )

        if (state.isChakraSession && state.chakraAudioStyle == ChakraAudioStyle.SOLFEGGIO_8D) {
          Spacer(modifier = Modifier.height(10.dp))
          Spatial8DOrbitVisualizer(
            angleRad = state.spatial8DAngleRad,
            accentColor = textColor,
          )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
          text = state.colorLabel,
          fontSize = 13.sp,
          color = textColor.copy(alpha = 0.85f),
        )
        Text(
          text = state.rgbLabel,
          fontSize = 11.5.sp,
          color = textColor.copy(alpha = 0.62f),
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Guiding Mantra / Affirmation Box
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = textColor.copy(alpha = 0.10f),
          border = BorderStroke(1.dp, textColor.copy(alpha = 0.22f)),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            if (state.isChakraSession) {
              Text(
                text = "🕉️ MANTRA GUÍA • ${state.activeMantra?.bijaOrTag ?: chakra?.bijaMantra.orEmpty()}",
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp,
                color = textColor.copy(alpha = 0.8f),
              )
              Spacer(modifier = Modifier.height(4.dp))
            }
            Text(
              text = "“$guidingPhrase”",
              fontSize = 15.5.sp,
              fontWeight = FontWeight.Bold,
              fontStyle = FontStyle.Italic,
              lineHeight = 22.sp,
              color = textColor.copy(alpha = 0.95f),
              textAlign = TextAlign.Center,
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
          shape = CircleShape,
          color = textColor.copy(alpha = 0.14f),
        ) {
          Text(
            text = modeLabel,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
          )
        }

        if (state.isPaused) {
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = "⏸ PAUSADO",
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 2.sp,
            color = textColor,
          )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (!state.isPaused) {
            Surface(
              modifier =
                Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .clip(CircleShape)
                  .clickable(onClick = onPause)
                  .testTag("btn_sesion_pausar"),
              shape = CircleShape,
              color = Color.White,
            ) {
              Box(
                modifier = Modifier.padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "⏸ Pausar",
                  color = Color.Black,
                  fontSize = 15.sp,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          } else {
            Surface(
              modifier =
                Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .clip(CircleShape)
                  .clickable(onClick = onResume)
                  .testTag("btn_sesion_continuar"),
              shape = CircleShape,
              color = AmberPhraseBorder,
            ) {
              Box(
                modifier = Modifier.padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "▶ Continuar",
                  color = Color.Black,
                  fontSize = 15.sp,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }

          Surface(
            modifier =
              Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(onClick = onExit)
                .testTag("btn_sesion_salir"),
            shape = CircleShape,
            color = textColor.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, textColor.copy(alpha = 0.35f)),
          ) {
            Box(
              modifier = Modifier.padding(vertical = 14.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "✕ Salir",
                color = textColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(4.dp))
    }
  }
}

@Composable
private fun Spatial8DOrbitVisualizer(
  angleRad: Float,
  accentColor: Color,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    modifier = Modifier.testTag("visualizer_8d_orbit"),
  ) {
    Text(
      text = "IZQ",
      fontSize = 10.sp,
      fontWeight = FontWeight.Black,
      letterSpacing = 1.sp,
      color = accentColor.copy(alpha = 0.7f),
    )
    Canvas(modifier = Modifier.size(68.dp)) {
      val center = Offset(size.width / 2f, size.height / 2f)
      val radius = size.minDimension * 0.38f

      // Outer 360° orbit path
      drawCircle(
        color = accentColor.copy(alpha = 0.28f),
        radius = radius,
        center = center,
        style = Stroke(width = 2.dp.toPx()),
      )
      // Subtle center head / listener marker
      drawCircle(
        color = accentColor.copy(alpha = 0.22f),
        radius = 6.dp.toPx(),
        center = center,
      )

      // Orbiting 8D sound source (sin = Left/Right, cos = Front/Back)
      val x = center.x + radius * sin(angleRad.toDouble()).toFloat()
      val y = center.y - radius * cos(angleRad.toDouble()).toFloat()
      val dotCenter = Offset(x, y)

      // Soft halo around the active sound point
      drawCircle(
        color = accentColor.copy(alpha = 0.25f),
        radius = 10.dp.toPx(),
        center = dotCenter,
      )
      drawCircle(
        color = accentColor,
        radius = 5.dp.toPx(),
        center = dotCenter,
      )
    }
    Text(
      text = "DER",
      fontSize = 10.sp,
      fontWeight = FontWeight.Black,
      letterSpacing = 1.sp,
      color = accentColor.copy(alpha = 0.7f),
    )
  }
}
