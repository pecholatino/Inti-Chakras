package com.example.ui.components

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.model.TreatmentAudioSlot
import com.example.model.TreatmentAudioStudioState
import com.example.ui.theme.CreamText
import com.example.ui.theme.DeepNightCard
import com.example.ui.theme.MoonGold
import com.example.ui.theme.MoonGoldWarm
import com.example.ui.theme.MutedLavender
import com.example.ui.theme.NightIndigoBg
import com.example.ui.theme.RecordCoral
import com.example.ui.theme.RecordCoralSoft
import com.example.ui.theme.SlateCardSurface
import com.example.ui.theme.SuccessEmerald

@Composable
fun TreatmentAudioStudioPanel(
  slot: TreatmentAudioSlot,
  state: TreatmentAudioStudioState,
  onStartRecording: (TreatmentAudioSlot) -> Unit,
  onStopAndSaveRecording: () -> Unit,
  onCancelRecording: () -> Unit,
  onImportAudio: (TreatmentAudioSlot, Uri) -> Unit,
  onTogglePreview: (TreatmentAudioSlot) -> Unit,
  onDeleteAudio: (TreatmentAudioSlot) -> Unit,
  onPermissionResult: (TreatmentAudioSlot, Boolean, Boolean) -> Unit,
  onDismissPermissionHelp: () -> Unit,
) {
  val context = LocalContext.current
  val hasAudio = state.hasAudio(slot)
  val durationMs = state.durationMs(slot)
  val isRecordingThis = state.recordingSlot == slot
  val isRecordingOther = state.recordingSlot != null && state.recordingSlot != slot
  val isProcessingThis = state.isProcessingSlot == slot
  val isPreviewingThis = state.previewSlot == slot
  val accentColor =
    if (slot == TreatmentAudioSlot.WELCOME) Color(0xFFF5D36F) else Color(0xFFA78BFA)

  var showDeleteConfirm by remember { mutableStateOf(false) }

  val audioPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        onImportAudio(slot, uri)
      }
    }

  val micPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      val activity = context as? Activity
      val permanentlyDenied =
        !granted &&
          activity != null &&
          !ActivityCompat.shouldShowRequestPermissionRationale(
            activity,
            Manifest.permission.RECORD_AUDIO,
          )
      onPermissionResult(slot, granted, permanentlyDenied)
      if (granted) {
        onStartRecording(slot)
      }
    }

  fun requestMicAndRecord() {
    val alreadyGranted =
      ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED
    if (alreadyGranted) {
      onStartRecording(slot)
    } else {
      micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }
  }

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Header info card
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(18.dp),
      color = SlateCardSurface,
      border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.55f)),
      shadowElevation = 4.dp,
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
          ) {
            Text(text = slot.emoji, fontSize = 26.sp)
            Column {
              Text(
                text = slot.title,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Black,
                color = accentColor,
              )
              Text(
                text =
                  if (hasAudio) {
                    val secs = durationMs / 1000.0
                    "✅ Activo para todos los tratamientos • ${"%.1f".format(secs)} s"
                  } else {
                    "Sin audio cargado todavía"
                  },
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (hasAudio) Color(0xFFA7F3D0) else MutedLavender,
              )
            }
          }

          Surface(
            shape = CircleShape,
            color = if (hasAudio) SuccessEmerald else Color.White.copy(alpha = 0.10f),
            border =
              if (hasAudio) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
          ) {
            Text(
              text = if (hasAudio) "✅ GUARDADO" else "Sin grabar",
              fontSize = 10.sp,
              fontWeight = FontWeight.Black,
              color = if (hasAudio) Color.White else MutedLavender,
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            )
          }
        }

        Text(
          text = slot.subtitle,
          fontSize = 12.sp,
          lineHeight = 17.sp,
          color = CreamText,
        )

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = NightIndigoBg,
          border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
        ) {
          Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = "✨ AUDIO SOLO (SIN FRECUENCIAS DE FONDO) • RECORTE > -40 dB",
              fontSize = 10.sp,
              fontWeight = FontWeight.Black,
              letterSpacing = 0.5.sp,
              color = accentColor,
            )
            Text(
              text = slot.guideHint,
              fontSize = 11.5.sp,
              fontStyle = FontStyle.Italic,
              lineHeight = 16.sp,
              color = CreamText.copy(alpha = 0.9f),
            )
          }
        }
      }
    }

    // Recording & Waveform Card
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(18.dp),
      color = DeepNightCard,
      border =
        BorderStroke(
          1.2.dp,
          if (isRecordingThis) RecordCoral else Color.White.copy(alpha = 0.14f),
        ),
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (isRecordingThis) {
          val sec = state.elapsedMs / 1000
          val tenths = (state.elapsedMs % 1000) / 100
          Text(
            text = "● GRABANDO ${slot.tabLabel.uppercase()}  ${sec}.${tenths}s",
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            color = RecordCoralSoft,
          )

          // Live waveform bars
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(NightIndigoBg)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            state.amplitudes.forEach { amp ->
              val barHeight = (amp.coerceIn(0.08f, 1f) * 34f).dp
              Box(
                modifier =
                  Modifier
                    .width(5.dp)
                    .height(barHeight)
                    .clip(CircleShape)
                    .background(RecordCoral)
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = onStopAndSaveRecording,
              modifier =
                Modifier
                  .weight(1.4f)
                  .minimumInteractiveComponentSize()
                  .testTag("btn_treatment_stop_save_${slot.name.lowercase()}"),
              colors = ButtonDefaults.buttonColors(containerColor = SuccessEmerald),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Stop,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "💾 DETENER Y GUARDAR",
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = 12.sp,
              )
            }

            Surface(
              modifier =
                Modifier
                  .weight(0.7f)
                  .minimumInteractiveComponentSize()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable(onClick = onCancelRecording)
                  .testTag("btn_treatment_cancel_${slot.name.lowercase()}"),
              shape = RoundedCornerShape(12.dp),
              color = Color.White.copy(alpha = 0.08f),
              border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
            ) {
              Box(
                modifier = Modifier.padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "Cancelar",
                  color = CreamText,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        } else if (isProcessingThis) {
          Row(
            modifier = Modifier.padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            CircularProgressIndicator(
              modifier = Modifier.size(22.dp),
              color = accentColor,
              strokeWidth = 2.5.dp,
            )
            Text(
              text = "Recortando silencios (> -40 dB) y aplicando fade-in / fade-out...",
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              color = accentColor,
            )
          }
        } else {
          // Record + Upload buttons
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = { requestMicAndRecord() },
              enabled = !isRecordingOther && state.isProcessingSlot == null,
              modifier =
                Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("btn_treatment_record_${slot.name.lowercase()}"),
              colors = ButtonDefaults.buttonColors(containerColor = RecordCoral),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Mic,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(5.dp))
              Text(
                text = if (hasAudio) "Regrabar" else "Grabar voz",
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = 12.5.sp,
              )
            }

            Surface(
              modifier =
                Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable(enabled = !isRecordingOther && state.isProcessingSlot == null) {
                    audioPicker.launch(arrayOf("audio/*"))
                  }
                  .testTag("btn_treatment_upload_${slot.name.lowercase()}"),
              shape = RoundedCornerShape(12.dp),
              color = accentColor.copy(alpha = 0.16f),
              border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.65f)),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Rounded.FolderOpen,
                  contentDescription = null,
                  tint = accentColor,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                  text = "Subir audio",
                  color = accentColor,
                  fontWeight = FontWeight.Black,
                  fontSize = 12.5.sp,
                )
              }
            }
          }

          Text(
            text = "Acepta grabación en vivo o archivo MP3 / WAV / M4A. Se recortan silencios de inicio/final automáticamente.",
            fontSize = 11.sp,
            color = MutedLavender,
            textAlign = TextAlign.Center,
          )
        }

        // Permission help banner if denied
        if (state.permissionNeededSlot == slot) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF3A1D24),
            border = BorderStroke(1.dp, RecordCoral.copy(alpha = 0.55f)),
          ) {
            Column(
              modifier = Modifier.padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = "Se necesita permiso de micrófono para grabar directamente.",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFFD4D0),
              )
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state.isPermissionPermanentlyDenied) {
                  TextButton(
                    onClick = {
                      val intent =
                        Intent(
                          Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                          Uri.fromParts("package", context.packageName, null),
                        )
                      context.startActivity(intent)
                    }
                  ) {
                    Text("Abrir ajustes", color = MoonGold, fontWeight = FontWeight.Bold)
                  }
                } else {
                  TextButton(onClick = { requestMicAndRecord() }) {
                    Text("Dar permiso", color = MoonGold, fontWeight = FontWeight.Bold)
                  }
                }
                TextButton(onClick = onDismissPermissionHelp) {
                  Text("Cerrar", color = CreamText)
                }
              }
            }
          }
        }

        // Saved audio confirmation + playback & delete controls
        if (hasAudio && !isRecordingThis && !isProcessingThis) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = SuccessEmerald.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, SuccessEmerald.copy(alpha = 0.55f)),
          ) {
            Text(
              text =
                state.statusMessage
                  ?: "✅ Audio guardado (${"%.1f".format(durationMs / 1000.0)} s) • Se usará automáticamente en tus tratamientos.",
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold,
              color = Color(0xFFA7F3D0),
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              modifier =
                Modifier
                  .weight(1.3f)
                  .minimumInteractiveComponentSize()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable { onTogglePreview(slot) }
                  .testTag("btn_treatment_preview_${slot.name.lowercase()}"),
              shape = RoundedCornerShape(12.dp),
              color = SuccessEmerald.copy(alpha = 0.22f),
              border = BorderStroke(1.dp, SuccessEmerald.copy(alpha = 0.7f)),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = if (isPreviewingThis) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                  contentDescription = null,
                  tint = Color(0xFFA7F3D0),
                  modifier = Modifier.size(19.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = if (isPreviewingThis) "Detener escucha" else "Escuchar audio recortado",
                  color = Color(0xFFA7F3D0),
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                )
              }
            }

            Surface(
              modifier =
                Modifier
                  .minimumInteractiveComponentSize()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable { showDeleteConfirm = true }
                  .testTag("btn_treatment_delete_${slot.name.lowercase()}"),
              shape = RoundedCornerShape(12.dp),
              color = Color(0xFF4C1D24),
              border = BorderStroke(1.dp, Color(0xFFFFB4AB).copy(alpha = 0.45f)),
            ) {
              Box(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.DeleteOutline,
                  contentDescription = "Eliminar audio",
                  tint = Color(0xFFFFB4AB),
                  modifier = Modifier.size(19.dp),
                )
              }
            }
          }

          if (isPreviewingThis) {
            LinearProgressIndicator(
              progress = { state.previewProgress },
              modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
              color = accentColor,
              trackColor = Color.White.copy(alpha = 0.16f),
            )
          }
        }

        if (!hasAudio || isRecordingThis || isProcessingThis) {
          state.statusMessage?.let { msg ->
            Text(
              text = msg,
              fontSize = 11.5.sp,
              fontWeight = FontWeight.SemiBold,
              color = Color(0xFFA7F3D0),
              textAlign = TextAlign.Center,
            )
          }
        }
        state.errorMessage?.let { err ->
          Text(
            text = "⚠️ $err",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFFFFB4AB),
            textAlign = TextAlign.Center,
          )
        }
      }
    }
  }

  if (showDeleteConfirm) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      containerColor = DeepNightCard,
      titleContentColor = Color.White,
      textContentColor = Color(0xFFE8EAF6),
      title = { Text("¿Eliminar ${slot.title}?", fontWeight = FontWeight.Bold) },
      text = {
        Text(
          if (slot == TreatmentAudioSlot.WELCOME) {
            "Si lo borras, se usará la voz guía automática (si está activada) al iniciar los tratamientos."
          } else {
            "Al finalizar los tratamientos se aplicará solo el fade-out suave de luz y sonido."
          }
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onDeleteAudio(slot)
            showDeleteConfirm = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = RecordCoral),
        ) {
          Text("Eliminar", color = Color.White, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) {
          Text("Cancelar", color = MoonGoldWarm)
        }
      },
    )
  }
}
