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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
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
import com.example.model.MantraItem
import com.example.ui.AudioKind
import com.example.ui.MantraStudioState
import com.example.ui.PreviewPlaybackState
import com.example.ui.StudioPhase
import com.example.ui.components.IntiChakrasCompactHeader
import com.example.ui.theme.AmberPhraseBg
import com.example.ui.theme.AmberPhraseBorder
import com.example.ui.theme.DeepNightCard
import com.example.ui.theme.HealingGreenDarkEnd
import com.example.ui.theme.HealingGreenDarkStart
import com.example.ui.theme.HealingGreenText
import com.example.ui.theme.HealingMintEnd
import com.example.ui.theme.HealingMintStart
import com.example.ui.theme.HealingMintText
import kotlin.math.PI
import kotlin.math.sin
import com.example.ui.theme.HealingSageEnd
import com.example.ui.theme.HealingSageStart
import com.example.ui.theme.HealingSageText
import com.example.ui.theme.MoonGold
import com.example.ui.theme.MoonGoldWarm
import com.example.ui.theme.MutedLavender
import com.example.ui.theme.NightIndigoBg
import com.example.ui.theme.RecordCoral
import com.example.ui.theme.SuccessEmerald

@Composable
fun MantraDetailStudioScreen(
  mantra: MantraItem,
  studioState: MantraStudioState,
  previewState: PreviewPlaybackState,
  canUseVoice: Boolean,
  onStartRecording: () -> Unit,
  onStopAndSaveRecording: () -> Unit,
  onCancelRecording: () -> Unit,
  onToggleVoicePreview: () -> Unit,
  onToggleMusicPreview: () -> Unit,
  onImportAudio: (AudioKind, Uri) -> Unit,
  onDeleteAudio: (AudioKind) -> Unit,
  onPermissionResult: (granted: Boolean, permanentlyDenied: Boolean) -> Unit,
  onPermissionGrantedOnResume: () -> Unit,
  onUseMantraInSession: () -> Unit,
  onUpgradeToPro: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler { onBack() }

  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  var hasRequestedOnce by remember { mutableStateOf(false) }
  var deleteConfirmKind by remember { mutableStateOf<AudioKind?>(null) }

  val permissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
      if (isGranted) {
        onStartRecording()
      } else {
        val activity = context.findHostActivity()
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
    rememberLauncherForActivityResult(contract = ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) onImportAudio(AudioKind.VOICE, uri)
    }

  val musicPickerLauncher =
    rememberLauncherForActivityResult(contract = ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) onImportAudio(AudioKind.MUSIC, uri)
    }

  DisposableEffect(lifecycleOwner, studioState.phase) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME && studioState.phase == StudioPhase.PERMISSION_NEEDED) {
        val granted =
          ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) onPermissionGrantedOnResume()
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
    previewState.playingMantraId == mantra.id && previewState.playingKind == AudioKind.MUSIC
  val isRecordingNow = studioState.phase == StudioPhase.RECORDING
  val hasAnySavedAudio = studioState.hasExistingVoice || studioState.hasExistingMusic

  Scaffold(
    containerColor = NightIndigoBg,
    contentWindowInsets = WindowInsets.safeDrawing,
    bottomBar = {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        color = DeepNightCard,
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.28f)),
      ) {
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .navigationBarsPadding()
              .padding(horizontal = 14.dp, vertical = 10.dp),
          contentAlignment = Alignment.Center,
        ) {
          Column(
            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(7.dp),
          ) {
            if (isRecordingNow) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Button(
                  onClick = onStopAndSaveRecording,
                  modifier =
                    Modifier
                      .weight(1.4f)
                      .height(50.dp)
                      .testTag("btn_mantra_guardar_barra"),
                  shape = RoundedCornerShape(14.dp),
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = SuccessEmerald,
                      contentColor = Color.White,
                    ),
                ) {
                  Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("GUARDAR GRABACIÓN", fontSize = 13.5.sp, fontWeight = FontWeight.Black)
                }

                OutlinedButton(
                  onClick = onCancelRecording,
                  modifier = Modifier.height(50.dp),
                  shape = RoundedCornerShape(14.dp),
                  border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                ) {
                  Text("Cancelar", color = MutedLavender, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
              }
            } else {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                // Strategic Save status tab/pill so the user ALWAYS knows if their audio is saved
                Surface(
                  modifier =
                    Modifier
                      .weight(0.95f)
                      .height(48.dp)
                      .testTag("badge_mantra_estado_guardado"),
                  shape = RoundedCornerShape(14.dp),
                  color =
                    if (hasAnySavedAudio) SuccessEmerald.copy(alpha = 0.20f)
                    else Color.White.copy(alpha = 0.08f),
                  border =
                    BorderStroke(
                      1.2.dp,
                      if (hasAnySavedAudio) SuccessEmerald else Color.White.copy(alpha = 0.22f),
                    ),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    if (hasAnySavedAudio) {
                      Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = Color(0xFF6EE7B7),
                        modifier = Modifier.size(16.dp),
                      )
                      Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                      text =
                        when {
                          studioState.hasExistingVoice && studioState.hasExistingMusic -> "GUARDADO"
                          studioState.hasExistingVoice -> "VOZ GUARDADA"
                          studioState.hasExistingMusic -> "AUDIO GUARDADO"
                          else -> "SIN GUARDAR"
                        },
                      color = if (hasAnySavedAudio) Color(0xFFA7F3D0) else MutedLavender,
                      fontSize = 11.sp,
                      fontWeight = FontWeight.Black,
                      textAlign = TextAlign.Center,
                      maxLines = 1,
                    )
                  }
                }

                // Always-visible practical CTA to use this mantra in a Chakra session
                Button(
                  onClick = onUseMantraInSession,
                  modifier =
                    Modifier
                      .weight(1.45f)
                      .height(48.dp)
                      .testTag("btn_mantra_usar_sesion"),
                  shape = RoundedCornerShape(14.dp),
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = MoonGold,
                      contentColor = DeepNightCard,
                    ),
                ) {
                  Text(
                    text = "✨ Usar este mantra →",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                  )
                }
              }
            }
          }
        }
      }
    },
  ) { innerPadding ->
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier =
          Modifier
            .widthIn(max = 420.dp)
            .fillMaxSize()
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
              .clickable(onClick = onBack)
              .testTag("btn_mantra_studio_volver"),
          shape = CircleShape,
          color = MoonGoldWarm.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.50f)),
        ) {
          Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "← VOLVER",
              color = MoonGoldWarm,
              fontSize = 12.5.sp,
              fontWeight = FontWeight.Bold,
            )
          }
        }

        // Voice Recording Studio Card for this Mantra
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(22.dp),
          color = DeepNightCard,
          border = BorderStroke(1.5.dp, mantra.accentColor.copy(alpha = 0.65f)),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(shape = CircleShape, color = mantra.accentColor.copy(alpha = 0.25f)) {
                Text(
                  text = "🕉️ ${mantra.bijaOrTag}",
                  color = Color.White,
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.Black,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
              }

              Surface(
                modifier = Modifier.testTag("badge_mantra_voz_estado"),
                shape = CircleShape,
                color =
                  when {
                    isRecordingNow -> RecordCoral.copy(alpha = 0.28f)
                    studioState.hasExistingVoice -> SuccessEmerald.copy(alpha = 0.24f)
                    else -> Color.White.copy(alpha = 0.08f)
                  },
                border =
                  BorderStroke(
                    1.dp,
                    when {
                      isRecordingNow -> RecordCoral
                      studioState.hasExistingVoice -> SuccessEmerald
                      else -> Color.White.copy(alpha = 0.20f)
                    },
                  ),
              ) {
                Text(
                  text =
                    when {
                      isRecordingNow -> "● GRABANDO..."
                      studioState.hasExistingVoice -> "✅ GUARDADO"
                      else -> "Sin grabar"
                    },
                  color =
                    when {
                      isRecordingNow -> Color(0xFFFFD5DC)
                      studioState.hasExistingVoice -> Color(0xFFA7F3D0)
                      else -> MutedLavender
                    },
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Black,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }

          Spacer(modifier = Modifier.height(6.dp))

          Text(
            text = mantra.title,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Bold,
            color = MoonGold,
            textAlign = TextAlign.Center,
          )
          Text(
            text = mantra.meaning,
            fontSize = 11.5.sp,
            color = MutedLavender,
            textAlign = TextAlign.Center,
          )

          Spacer(modifier = Modifier.height(10.dp))

          // High-contrast Teleprompter Box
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
                text = "Recita este mantra lento, profundo y con calma:",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF7A5620),
                textAlign = TextAlign.Center,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "“${mantra.text}”",
                fontSize = 17.5.sp,
                lineHeight = 23.sp,
                fontWeight = FontWeight.ExtraBold,
                fontStyle = FontStyle.Italic,
                color = Color(0xFF111111),
                textAlign = TextAlign.Center,
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          if (!canUseVoice) {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(14.dp),
              color = NightIndigoBg,
              border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.45f)),
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = "👑 Grabar tu propia voz es parte del Plan PRO",
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Bold,
                  color = MoonGold,
                  textAlign = TextAlign.Center,
                )
                Text(
                  text = "En Plan Básico puedes usar el mantra guía en pantalla y cargar tus propios audios/música abajo.",
                  fontSize = 12.sp,
                  color = Color(0xFFE8EAF6),
                  textAlign = TextAlign.Center,
                )
                Button(
                  onClick = onUpgradeToPro,
                  colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                  shape = RoundedCornerShape(12.dp),
                ) {
                  Text("Ver Plan PRO", color = Color.White, fontWeight = FontWeight.Bold)
                }
              }
            }
          } else if (studioState.phase == StudioPhase.PERMISSION_NEEDED) {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(16.dp),
              color = NightIndigoBg,
              border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.45f)),
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text =
                    if (studioState.isPermissionPermanentlyDenied) "Micrófono bloqueado en ajustes"
                    else "Necesitamos permiso de micrófono",
                  fontSize = 15.sp,
                  fontWeight = FontWeight.Bold,
                  color = MoonGold,
                  textAlign = TextAlign.Center,
                )
                Text(
                  text = "Tu voz se guarda únicamente en tu teléfono para tus sesiones de mantras.",
                  fontSize = 12.5.sp,
                  color = Color(0xFFE8EAF6),
                  textAlign = TextAlign.Center,
                )
                if (studioState.isPermissionPermanentlyDenied) {
                  Button(
                    onClick = {
                      val intent =
                        Intent(
                          Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                          Uri.fromParts("package", context.packageName, null),
                        )
                      context.startActivity(intent)
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MoonGoldWarm),
                  ) {
                    Icon(Icons.Rounded.Settings, contentDescription = null, tint = DeepNightCard)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Abrir Ajustes", color = DeepNightCard, fontWeight = FontWeight.Black)
                  }
                } else {
                  Button(
                    onClick = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RecordCoral),
                  ) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Permitir micrófono", color = Color.White, fontWeight = FontWeight.Black)
                  }
                }
              }
            }
          } else {
            MantraWaveformView(
              amplitudes = studioState.amplitudes,
              isRecording = studioState.phase == StudioPhase.RECORDING,
              isSaved = studioState.hasExistingVoice,
              isPlayingPreview = studioState.isPlayingPreview,
              previewProgress = studioState.previewProgress,
            )

            if (studioState.phase == StudioPhase.RECORDING || studioState.elapsedMs > 0L) {
              val totalSecs = (studioState.elapsedMs / 1000L).toInt()
              val timerText =
                "${(totalSecs / 60).toString().padStart(2, '0')}:${(totalSecs % 60).toString().padStart(2, '0')}"
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = timerText,
                style =
                  TextStyle(
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                    fontFeatureSettings = "tnum",
                    color = if (studioState.phase == StudioPhase.RECORDING) Color.White else MoonGoldWarm,
                  ),
              )
            }

            Spacer(modifier = Modifier.height(10.dp))

            studioState.errorMessage?.let { err ->
              Surface(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                shape = RoundedCornerShape(12.dp),
                color = RecordCoral.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, RecordCoral.copy(alpha = 0.5f)),
              ) {
                Text(
                  text = err,
                  color = Color(0xFFFFD5DC),
                  fontSize = 12.5.sp,
                  textAlign = TextAlign.Center,
                  modifier = Modifier.padding(10.dp),
                )
              }
            }

            if (studioState.hasExistingVoice && studioState.phase != StudioPhase.RECORDING) {
              Surface(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                shape = RoundedCornerShape(12.dp),
                color = SuccessEmerald.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, SuccessEmerald.copy(alpha = 0.65f)),
              ) {
                Text(
                  text =
                    studioState.statusMessage
                      ?: "✅ Tu voz ya está guardada en tu teléfono y lista para tus sesiones.",
                  color = Color(0xFFA7F3D0),
                  fontSize = 12.5.sp,
                  fontWeight = FontWeight.Bold,
                  textAlign = TextAlign.Center,
                  modifier = Modifier.padding(9.dp),
                )
              }
            }

            if (studioState.phase == StudioPhase.RECORDING) {
              Button(
                onClick = onStopAndSaveRecording,
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("btn_mantra_detener"),
                shape = RoundedCornerShape(16.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = SuccessEmerald,
                    contentColor = Color.White,
                  ),
              ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text("💾 DETENER Y GUARDAR", fontSize = 15.5.sp, fontWeight = FontWeight.Black)
              }
              TextButton(onClick = onCancelRecording) {
                Text("Cancelar grabación", color = MutedLavender, fontSize = 13.sp)
              }
            } else {
              Button(
                onClick = { requestMicOrStart() },
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("btn_mantra_grabar"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RecordCoral, contentColor = Color.White),
              ) {
                Icon(
                  imageVector = if (studioState.hasExistingVoice) Icons.Rounded.Refresh else Icons.Rounded.Mic,
                  contentDescription = null,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = if (studioState.hasExistingVoice) "GRABAR MI VOZ OTRA VEZ" else "GRABAR MI VOZ RECITANDO",
                  fontSize = 14.5.sp,
                  fontWeight = FontWeight.Black,
                )
              }

              if (studioState.hasExistingVoice) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Button(
                    onClick = onToggleVoicePreview,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("btn_mantra_escuchar_voz"),
                    shape = RoundedCornerShape(14.dp),
                    colors =
                      ButtonDefaults.buttonColors(
                        containerColor = if (studioState.isPlayingPreview) RecordCoral else SuccessEmerald,
                        contentColor = Color.White,
                      ),
                  ) {
                    Icon(
                      imageVector = if (studioState.isPlayingPreview) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                      contentDescription = null,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = if (studioState.isPlayingPreview) "Detener" else "Escuchar mi voz",
                      fontSize = 13.5.sp,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                  OutlinedButton(
                    onClick = { deleteConfirmKind = AudioKind.VOICE },
                    modifier = Modifier.height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFFFCA5A5).copy(alpha = 0.7f)),
                  ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Borrar voz", tint = Color(0xFFFCA5A5))
                  }
                }

                if (studioState.isPlayingPreview) {
                  Spacer(modifier = Modifier.height(6.dp))
                  LinearProgressIndicator(
                    progress = { studioState.previewProgress },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                    color = MoonGold,
                    trackColor = Color.White.copy(alpha = 0.15f),
                  )
                }
              }

              TextButton(
                onClick = { voicePickerLauncher.launch(arrayOf("audio/*")) },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_mantra_subir_voz"),
              ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = MutedLavender, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("O subir grabación de voz existente", color = MutedLavender, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
              }
            }
          }
        }
      }

      // Dedicated Mantra Audio / Music Upload Card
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
              text = "🎵 AUDIO / MÚSICA DE MANTRA",
              fontSize = 14.sp,
              fontWeight = FontWeight.Black,
              color = HealingGreenDarkStart,
            )
            Surface(
              shape = CircleShape,
              color = if (studioState.hasExistingMusic) HealingGreenDarkEnd else Color(0xFFEEEEEE),
            ) {
              Text(
                text = if (studioState.hasExistingMusic) "✅ CARGADO" else "Opcional",
                color = if (studioState.hasExistingMusic) Color.White else Color(0xFF666666),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
              )
            }
          }

          Text(
            text = "Carga un MP3/M4A de mantras cantados, cuencos tibetanos o música suave para combinarlo con la frecuencia Solfeggio.",
            fontSize = 12.sp,
            color = Color(0xFF4B5563),
          )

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
                  .testTag("btn_mantra_subir_musica"),
              shape = RoundedCornerShape(12.dp),
              color = Color.Transparent,
            ) {
              Box(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(listOf(HealingGreenDarkStart, HealingGreenDarkEnd)))
                    .padding(horizontal = 10.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = if (studioState.hasExistingMusic) "🎵 Cambiar audio" else "🎵 Subir audio/música",
                  color = HealingGreenText,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Black,
                )
              }
            }

            if (studioState.hasExistingMusic) {
              Surface(
                modifier =
                  Modifier
                    .weight(0.9f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onToggleMusicPreview),
                shape = RoundedCornerShape(12.dp),
                color = Color.Transparent,
              ) {
                Box(
                  modifier =
                    Modifier
                      .fillMaxWidth()
                      .background(Brush.linearGradient(listOf(HealingSageStart, HealingSageEnd)))
                      .padding(horizontal = 10.dp, vertical = 12.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = if (isPlayingMusic) "⏹️ Parar" else "🔊 Oír",
                    color = HealingSageText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                  )
                }
              }

              Surface(
                modifier =
                  Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { deleteConfirmKind = AudioKind.MUSIC },
                shape = RoundedCornerShape(12.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, HealingSageEnd),
              ) {
                Box(
                  modifier =
                    Modifier
                      .background(Brush.linearGradient(listOf(HealingMintStart, HealingMintEnd)))
                      .padding(horizontal = 12.dp, vertical = 12.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text("🗑️", color = HealingMintText, fontSize = 14.sp)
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

      Spacer(modifier = Modifier.height(12.dp))
    }
    }
  }

  deleteConfirmKind?.let { kind ->
    AlertDialog(
      onDismissRequest = { deleteConfirmKind = null },
      containerColor = DeepNightCard,
      titleContentColor = Color.White,
      textContentColor = Color(0xFFE8EAF6),
      title = {
        Text(
          text = if (kind == AudioKind.VOICE) "¿Borrar tu voz de este mantra?" else "¿Borrar el audio/música de este mantra?",
          fontWeight = FontWeight.Bold,
        )
      },
      text = { Text("Podrás grabar o subir otro audio cuando quieras.") },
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
private fun MantraWaveformView(
  amplitudes: List<Float>,
  isRecording: Boolean,
  isSaved: Boolean,
  isPlayingPreview: Boolean = false,
  previewProgress: Float = 0f,
) {
  val currentLevel =
    if (isRecording) (amplitudes.lastOrNull() ?: 0f).coerceIn(0f, 1f) else 0f
  val borderColor =
    when {
      isRecording -> lerp(RecordCoral.copy(alpha = 0.25f), MoonGoldWarm.copy(alpha = 0.9f), currentLevel)
      isPlayingPreview -> SuccessEmerald.copy(alpha = 0.72f)
      else -> Color.White.copy(alpha = 0.12f)
    }
  val borderWidth = if (isRecording) (1f + 1.2f * currentLevel).dp else 1.dp

  Surface(
    modifier = Modifier.fillMaxWidth().height(54.dp),
    shape = RoundedCornerShape(14.dp),
    color = NightIndigoBg,
    border = BorderStroke(borderWidth, borderColor),
  ) {
    Canvas(
      modifier = Modifier.fillMaxWidth().height(54.dp).padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
      val count = amplitudes.size.coerceAtLeast(1)
      val slotWidth = size.width / count
      val barWidth = (slotWidth * 0.56f).coerceAtLeast(3.dp.toPx())
      val minHeightPx = 4.5.dp.toPx()
      val centerY = size.height / 2f
      val clampedProgress = previewProgress.coerceIn(0f, 1f)

      amplitudes.forEachIndexed { index, rawAmp ->
        val barFraction = if (count > 1) index.toFloat() / (count - 1).toFloat() else 0f
        val amp =
          when {
            isRecording -> rawAmp.coerceIn(0f, 1f)
            isPlayingPreview -> {
              val wave = 0.45f + 0.48f * kotlin.math.abs(sin((barFraction * 3.5 + clampedProgress * 6.0) * PI)).toFloat()
              if (barFraction <= clampedProgress) wave.coerceIn(0.28f, 0.95f) else (0.18f + 0.12f * wave)
            }
            isSaved -> 0.24f
            else -> 0.12f
          }
        val barHeight = (minHeightPx + (size.height - minHeightPx) * amp).coerceIn(minHeightPx, size.height)
        val x = index * slotWidth + (slotWidth - barWidth) / 2f
        val y = centerY - barHeight / 2f

        val barColor =
          when {
            isRecording -> {
              if (amp > 0.35f) {
                val t = ((amp - 0.35f) / 0.65f).coerceIn(0f, 1f)
                lerp(RecordCoral, MoonGoldWarm, t)
              } else {
                RecordCoral
              }
            }
            isPlayingPreview -> {
              if (barFraction <= clampedProgress) SuccessEmerald
              else SuccessEmerald.copy(alpha = 0.32f)
            }
            isSaved -> SuccessEmerald
            else -> MoonGold.copy(alpha = 0.45f)
          }

        if (isRecording && amp > 0.32f) {
          val haloPadX = 2.dp.toPx()
          val haloPadY = 2.5.dp.toPx()
          val haloWidth = barWidth + haloPadX * 2f
          val haloHeight = (barHeight + haloPadY * 2f).coerceAtMost(size.height)
          drawRoundRect(
            color = barColor.copy(alpha = 0.24f),
            topLeft = Offset(x - haloPadX, centerY - haloHeight / 2f),
            size = Size(haloWidth, haloHeight),
            cornerRadius = CornerRadius(haloWidth / 2f, haloWidth / 2f),
          )
        }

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

private tailrec fun Context.findHostActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
  }
