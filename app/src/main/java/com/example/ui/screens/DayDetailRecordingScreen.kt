package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.SessionType
import com.example.model.TutaKillaAffirmations
import com.example.ui.AudioKind
import com.example.ui.PreviewPlaybackState
import com.example.ui.RecordingStudioState
import com.example.ui.StudioPhase
import com.example.ui.components.TutaKillaCompactHeader
import com.example.ui.theme.AmberPhraseBg
import com.example.ui.theme.AmberPhraseBorder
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
import com.example.ui.theme.MoonGold
import com.example.ui.theme.MoonGoldWarm
import com.example.ui.theme.MutedLavender
import com.example.ui.theme.NightIndigoBg
import com.example.ui.theme.RecordCoral
import com.example.ui.theme.SuccessEmerald

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DayDetailRecordingScreen(
  sessionType: SessionType,
  studioState: RecordingStudioState,
  hasVoice: Boolean,
  hasMusic: Boolean,
  previewState: PreviewPlaybackState,
  onBackToDays: () -> Unit,
  onSwitchDay: (Int) -> Unit,
  onStartRecording: () -> Unit,
  onStopAndSaveRecording: () -> Unit,
  onCancelRecording: () -> Unit,
  onToggleVoicePreview: () -> Unit,
  onImportAudio: (AudioKind, Uri) -> Unit,
  onDeleteAudio: (AudioKind) -> Unit,
  onToggleMusicPreview: () -> Unit,
  onPermissionResult: (granted: Boolean, permanentlyDenied: Boolean) -> Unit,
  onPermissionGrantedOnResume: () -> Unit,
) {
  BackHandler {
    onBackToDays()
  }

  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val dayIndex = studioState.dayIndex.coerceIn(0, 6)
  val affirmation = TutaKillaAffirmations.forSession(sessionType)[dayIndex]
  val isToday = dayIndex == TutaKillaAffirmations.todayDayIndex()

  var hasRequestedOnce by remember { mutableStateOf(false) }
  var deleteConfirmKind by remember { mutableStateOf<AudioKind?>(null) }

  val permissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
      if (isGranted) {
        onStartRecording()
      } else {
        val activity = context.findActivity()
        val canAskAgain =
          activity != null &&
            ActivityCompat.shouldShowRequestPermissionRationale(
              activity,
              Manifest.permission.RECORD_AUDIO,
            )
        onPermissionResult(false, hasRequestedOnce && !canAskAgain)
      }
    }

  val voicePickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
      if (uri != null) onImportAudio(AudioKind.VOICE, uri)
    }

  val musicPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
      if (uri != null) onImportAudio(AudioKind.MUSIC, uri)
    }

  DisposableEffect(lifecycleOwner, studioState.phase) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME && studioState.phase == StudioPhase.PERMISSION_NEEDED) {
        val granted =
          ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
          onPermissionGrantedOnResume()
        }
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  fun requestMicOrStart() {
    val granted =
      ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED
    if (granted) {
      onStartRecording()
    } else {
      hasRequestedOnce = true
      permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }
  }

  val isPlayingMusic =
    previewState.playingDayIndex == dayIndex && previewState.playingKind == AudioKind.MUSIC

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
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      TutaKillaCompactHeader()

      // Top navigation: Back to days + Quick Previous/Next day switcher
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          modifier =
            Modifier
              .weight(1.2f)
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .clickable(onClick = onBackToDays)
              .testTag("btn_dia_volver_lista"),
          shape = CircleShape,
          color = MoonGoldWarm.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.55f)),
        ) {
          Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "← Elegir otro día",
              color = MoonGoldWarm,
              fontSize = 12.5.sp,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center,
            )
          }
        }

        Surface(
          modifier =
            Modifier
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .clickable { onSwitchDay((dayIndex + 6) % 7) }
              .testTag("btn_dia_anterior"),
          shape = CircleShape,
          color = Color.White.copy(alpha = 0.09f),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
        ) {
          Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "‹ Ant",
              color = Color.White,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
            )
          }
        }

        Surface(
          modifier =
            Modifier
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .clickable { onSwitchDay((dayIndex + 1) % 7) }
              .testTag("btn_dia_siguiente"),
          shape = CircleShape,
          color = Color.White.copy(alpha = 0.09f),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
        ) {
          Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Sig ›",
              color = Color.White,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      // Dedicated Voice Recorder Card for this single day
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = DeepNightCard,
        border = BorderStroke(1.5.dp, MoonGoldWarm.copy(alpha = 0.5f)),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            StudioStatusBadge(phase = studioState.phase, hasVoice = hasVoice)
            if (isToday) {
              Surface(shape = CircleShape, color = RecordCoral) {
                Text(
                  text = "HOY",
                  color = Color.White,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Black,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(8.dp))

          Text(
            text = "${sessionType.labelShort} • Día ${dayIndex + 1} - ${affirmation.dayName}",
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Bold,
            color = MoonGold,
            textAlign = TextAlign.Center,
          )
          Text(
            text = affirmation.theme,
            fontSize = 12.sp,
            color = MutedLavender,
            textAlign = TextAlign.Center,
          )

          Spacer(modifier = Modifier.height(10.dp))

          // High-contrast Teleprompter Phrase Box
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = AmberPhraseBg,
            border = BorderStroke(2.dp, AmberPhraseBorder),
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(
                text = "Lee esta frase lento y con voz suave:",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF7A5620),
                textAlign = TextAlign.Center,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "“${affirmation.text}”",
                fontSize = 18.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                fontStyle = FontStyle.Italic,
                color = Color(0xFF111111),
                textAlign = TextAlign.Center,
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          if (studioState.phase == StudioPhase.PERMISSION_NEEDED) {
            FriendlyMicPermissionCard(
              permanentlyDenied = studioState.isPermissionPermanentlyDenied,
              onRequestAgain = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
              onOpenAppSettings = {
                val intent =
                  Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null),
                  )
                context.startActivity(intent)
              },
              onPickExistingAudio = { voicePickerLauncher.launch(arrayOf("audio/*")) },
            )
          } else {
            // Live Audio Waveform + Timer
            InlineAudioWaveform(
              amplitudes = studioState.amplitudes,
              isRecording = studioState.phase == StudioPhase.RECORDING,
              isSaved = hasVoice,
            )

            if (studioState.phase == StudioPhase.RECORDING || studioState.elapsedMs > 0L) {
              val totalSecs = (studioState.elapsedMs / 1000L).toInt()
              val mins = totalSecs / 60
              val secs = totalSecs % 60
              val timerText =
                "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = timerText,
                style =
                  TextStyle(
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Black,
                    fontFeatureSettings = "tnum",
                    color =
                      if (studioState.phase == StudioPhase.RECORDING) Color.White
                      else MoonGoldWarm,
                  ),
              )
            }

            Spacer(modifier = Modifier.height(12.dp))

            studioState.errorMessage?.let { err ->
              Surface(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                shape = RoundedCornerShape(12.dp),
                color = RecordCoral.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, RecordCoral.copy(alpha = 0.5f)),
              ) {
                Text(
                  text = err,
                  color = Color(0xFFFFD5DC),
                  fontSize = 13.sp,
                  lineHeight = 18.sp,
                  textAlign = TextAlign.Center,
                  modifier = Modifier.padding(12.dp),
                )
              }
            }

            if (hasVoice && studioState.phase != StudioPhase.RECORDING) {
              Surface(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                shape = RoundedCornerShape(12.dp),
                color = SuccessEmerald.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, SuccessEmerald.copy(alpha = 0.65f)),
              ) {
                Text(
                  text =
                    studioState.statusMessage
                      ?: "✅ Tu voz del ${affirmation.dayName} está guardada en tu teléfono y lista para la sesión.",
                  color = Color(0xFFA7F3D0),
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Bold,
                  textAlign = TextAlign.Center,
                  modifier = Modifier.padding(10.dp),
                )
              }
            }

            if (studioState.phase == StudioPhase.RECORDING) {
              Button(
                onClick = onStopAndSaveRecording,
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("btn_estudio_detener"),
                shape = RoundedCornerShape(16.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = SuccessEmerald,
                    contentColor = Color.White,
                  ),
              ) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "💾 DETENER Y GUARDAR",
                  fontSize = 15.5.sp,
                  fontWeight = FontWeight.Black,
                )
              }

              Spacer(modifier = Modifier.height(4.dp))

              TextButton(
                onClick = onCancelRecording,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_estudio_cancelar"),
              ) {
                Text(text = "Cancelar grabación", color = MutedLavender, fontSize = 13.sp)
              }
            } else {
              // Main Record / Re-record button
              Button(
                onClick = { requestMicOrStart() },
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("btn_estudio_grabar"),
                shape = RoundedCornerShape(16.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = RecordCoral,
                    contentColor = Color.White,
                  ),
              ) {
                Icon(
                  imageVector = if (hasVoice) Icons.Rounded.Refresh else Icons.Rounded.Mic,
                  contentDescription = null,
                  modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = if (hasVoice) "GRABAR OTRA VEZ" else "TOCAR PARA GRABAR",
                  fontSize = 16.sp,
                  fontWeight = FontWeight.Black,
                )
              }

              if (hasVoice) {
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Button(
                    onClick = onToggleVoicePreview,
                    modifier =
                      Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("btn_estudio_escuchar"),
                    shape = RoundedCornerShape(14.dp),
                    colors =
                      ButtonDefaults.buttonColors(
                        containerColor =
                          if (studioState.isPlayingPreview) RecordCoral else SuccessEmerald,
                        contentColor = Color.White,
                      ),
                  ) {
                    Icon(
                      imageVector =
                        if (studioState.isPlayingPreview) Icons.Rounded.Stop
                        else Icons.Rounded.PlayArrow,
                      contentDescription = null,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = if (studioState.isPlayingPreview) "Detener" else "Escuchar mi voz",
                      fontSize = 14.sp,
                      fontWeight = FontWeight.Bold,
                    )
                  }

                  OutlinedButton(
                    onClick = { deleteConfirmKind = AudioKind.VOICE },
                    modifier = Modifier.height(50.dp).testTag("btn_estudio_borrar_voz"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFFFCA5A5).copy(alpha = 0.7f)),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.DeleteOutline,
                      contentDescription = "Borrar voz",
                      tint = Color(0xFFFCA5A5),
                    )
                  }
                }

                if (studioState.isPlayingPreview) {
                  Spacer(modifier = Modifier.height(8.dp))
                  LinearProgressIndicator(
                    progress = { studioState.previewProgress },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                    color = MoonGold,
                    trackColor = Color.White.copy(alpha = 0.15f),
                  )
                }
              }

              Spacer(modifier = Modifier.height(6.dp))

              TextButton(
                onClick = { voicePickerLauncher.launch(arrayOf("audio/*")) },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_estudio_subir_audio"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.FolderOpen,
                  contentDescription = null,
                  tint = MutedLavender,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "O subir un audio ya grabado",
                  color = MutedLavender,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }
      }

      // Dedicated Music Card for this single day
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
      ) {
        Column(
          modifier = Modifier.padding(13.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "🎵 MÚSICA DEL ${affirmation.dayName.uppercase()}",
              fontSize = 14.5.sp,
              fontWeight = FontWeight.Black,
              color = HealingGreenDarkStart,
            )
            Surface(
              shape = CircleShape,
              color = if (hasMusic) HealingGreenDarkEnd else Color(0xFFEEEEEE),
            ) {
              Text(
                text = if (hasMusic) "✅ SUBIDA" else "Opcional",
                color = if (hasMusic) Color.White else Color(0xFF666666),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Surface(
              modifier =
                Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable { musicPickerLauncher.launch(arrayOf("audio/*")) }
                  .testTag("btn_dia_subir_musica"),
              shape = RoundedCornerShape(12.dp),
              color = Color.Transparent,
            ) {
              Box(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(listOf(HealingGreenDarkStart, HealingGreenDarkEnd)))
                    .padding(horizontal = 10.dp, vertical = 13.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = if (hasMusic) "🎵 Cambiar música" else "🎵 Subir música",
                  color = HealingGreenText,
                  fontSize = 13.5.sp,
                  fontWeight = FontWeight.Black,
                )
              }
            }

            if (hasMusic) {
              Surface(
                modifier =
                  Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onToggleMusicPreview)
                    .testTag("btn_dia_escuchar_musica"),
                shape = RoundedCornerShape(12.dp),
                color = Color.Transparent,
              ) {
                Box(
                  modifier =
                    Modifier
                      .fillMaxWidth()
                      .background(Brush.linearGradient(listOf(HealingSageStart, HealingSageEnd)))
                      .padding(horizontal = 10.dp, vertical = 13.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = if (isPlayingMusic) "⏹️ Detener" else "🔊 Escuchar",
                    color = HealingSageText,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Black,
                  )
                }
              }

              Surface(
                modifier =
                  Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { deleteConfirmKind = AudioKind.MUSIC }
                    .testTag("btn_dia_borrar_musica"),
                shape = RoundedCornerShape(12.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, HealingSageEnd),
              ) {
                Box(
                  modifier =
                    Modifier
                      .background(Brush.linearGradient(listOf(HealingMintStart, HealingMintEnd)))
                      .padding(horizontal = 12.dp, vertical = 13.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = "🗑️",
                    color = HealingMintText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                  )
                }
              }
            }
          }

          if (isPlayingMusic) {
            LinearProgressIndicator(
              progress = { previewState.progress },
              modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
              color = HealingGreenDarkEnd,
              trackColor = Color(0xFFE5E7EB),
            )
          }
        }
      }
    }
  }

  // Delete confirmation dialog
  deleteConfirmKind?.let { kind ->
    val isVoice = kind == AudioKind.VOICE
    AlertDialog(
      onDismissRequest = { deleteConfirmKind = null },
      containerColor = DeepNightCard,
      titleContentColor = Color.White,
      textContentColor = Color(0xFFE8EAF6),
      title = {
        Text(
          text =
            if (isVoice) "¿Borrar tu voz del ${affirmation.dayName}?"
            else "¿Borrar la música del ${affirmation.dayName}?",
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Text(
          text =
            if (isVoice) "Podrás volver a grabarla cuando quieras."
            else "Podrás subir otra música después.",
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onDeleteAudio(kind)
            deleteConfirmKind = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = RecordCoral),
        ) {
          Text("Sí, borrar", color = Color.White, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { deleteConfirmKind = null }) {
          Text("Cancelar", color = MoonGoldWarm)
        }
      },
    )
  }
}

@Composable
private fun StudioStatusBadge(phase: StudioPhase, hasVoice: Boolean) {
  val infinite = rememberInfiniteTransition(label = "rec_pulse_inline")
  val pulseAlpha by
    infinite.animateFloat(
      initialValue = 1f,
      targetValue = 0.3f,
      animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
      label = "dot_alpha_inline",
    )

  val dotColor =
    when {
      phase == StudioPhase.RECORDING -> RecordCoral
      phase == StudioPhase.PERMISSION_NEEDED -> AmberPhraseBorder
      hasVoice -> SuccessEmerald
      else -> MutedLavender
    }

  val bgColor by
    animateColorAsState(
      targetValue = dotColor.copy(alpha = 0.18f),
      label = "badge_bg_inline",
    )

  val text =
    when {
      phase == StudioPhase.RECORDING -> "GRABANDO AHORA"
      phase == StudioPhase.PERMISSION_NEEDED -> "Permiso necesario"
      hasVoice -> "✅ Voz guardada"
      else -> "Listo para grabar"
    }

  Surface(
    shape = CircleShape,
    color = bgColor,
    border = BorderStroke(1.dp, dotColor.copy(alpha = 0.5f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier
            .size(9.dp)
            .alpha(if (phase == StudioPhase.RECORDING) pulseAlpha else 1f)
            .clip(CircleShape)
            .background(dotColor)
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = Color.White,
      )
    }
  }
}

@Composable
private fun InlineAudioWaveform(
  amplitudes: List<Float>,
  isRecording: Boolean,
  isSaved: Boolean,
) {
  val barColor =
    when {
      isRecording -> RecordCoral
      isSaved -> SuccessEmerald
      else -> MoonGold.copy(alpha = 0.45f)
    }

  Surface(
    modifier = Modifier.fillMaxWidth().height(50.dp),
    shape = RoundedCornerShape(14.dp),
    color = NightIndigoBg,
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
  ) {
    Canvas(
      modifier =
        Modifier.fillMaxWidth().height(50.dp).padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
      val count = amplitudes.size.coerceAtLeast(1)
      val slotWidth = size.width / count
      val barWidth = (slotWidth * 0.55f).coerceAtLeast(3.dp.toPx())
      val centerY = size.height / 2f

      amplitudes.forEachIndexed { index, rawAmp ->
        val amp = if (isRecording) rawAmp else if (isSaved) 0.25f else 0.12f
        val barHeight = (size.height * amp).coerceAtLeast(6.dp.toPx())
        val x = index * slotWidth + (slotWidth - barWidth) / 2f
        val y = centerY - barHeight / 2f
        drawRoundRect(
          color = barColor,
          topLeft = Offset(x, y),
          size = Size(barWidth, barHeight),
          cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
        )
      }
    }
  }
}

@Composable
private fun FriendlyMicPermissionCard(
  permanentlyDenied: Boolean,
  onRequestAgain: () -> Unit,
  onOpenAppSettings: () -> Unit,
  onPickExistingAudio: () -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = NightIndigoBg,
    border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.45f)),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text =
          if (permanentlyDenied) "El micrófono está bloqueado en tu teléfono"
          else "Necesitamos permiso para escucharte",
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        color = MoonGold,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text =
          if (permanentlyDenied) {
            "Toca el botón de abajo, entra a \"Permisos\" → \"Micrófono\" y elige \"Permitir\". Al regresar ya podrás grabar."
          } else {
            "Tu voz se guarda solo en tu teléfono y nadie más la escucha. Toca abajo para activar el micrófono."
          },
        fontSize = 13.5.sp,
        lineHeight = 20.sp,
        color = Color(0xFFE8EAF6),
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(14.dp))

      if (permanentlyDenied) {
        Button(
          onClick = onOpenAppSettings,
          modifier = Modifier.fillMaxWidth().height(54.dp).testTag("btn_permiso_ajustes"),
          shape = RoundedCornerShape(14.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MoonGoldWarm,
              contentColor = DeepNightCard,
            ),
        ) {
          Icon(imageVector = Icons.Rounded.Settings, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "ABRIR AJUSTES PARA ACTIVAR",
            fontSize = 14.sp,
            fontWeight = FontWeight.Black,
          )
        }
      } else {
        Button(
          onClick = onRequestAgain,
          modifier = Modifier.fillMaxWidth().height(54.dp).testTag("btn_permiso_permitir"),
          shape = RoundedCornerShape(14.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = RecordCoral,
              contentColor = Color.White,
            ),
        ) {
          Icon(imageVector = Icons.Rounded.Mic, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "PERMITIR MICRÓFONO",
            fontSize = 15.sp,
            fontWeight = FontWeight.Black,
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      OutlinedButton(
        onClick = onPickExistingAudio,
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_permiso_subir_audio"),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
      ) {
        Icon(
          imageVector = Icons.Rounded.FolderOpen,
          contentDescription = null,
          tint = Color.White,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Subir audio ya grabado (sin permiso)",
          color = Color.White,
          fontSize = 13.sp,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

private tailrec fun Context.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }
