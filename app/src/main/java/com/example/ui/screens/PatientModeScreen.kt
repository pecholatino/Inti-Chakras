package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.licensing.LicenseManager
import com.example.model.PatientActivePlan
import com.example.ui.MantraStudioState
import com.example.ui.StudioPhase
import com.example.ui.components.IntiChakrasCompactHeader
import com.example.ui.components.QrCameraScannerDialog
import com.example.ui.components.decodeQrFromImageUri
import com.example.ui.theme.CreamText
import com.example.ui.theme.DeepNightCard
import com.example.ui.theme.HealingGreenDarkEnd
import com.example.ui.theme.HealingGreenDarkStart
import com.example.ui.theme.HealingGreenText
import com.example.ui.theme.MoonGold
import com.example.ui.theme.MoonGoldWarm
import com.example.ui.theme.MutedLavender
import com.example.ui.theme.NightIndigoBg
import com.example.ui.theme.RecordCoral
import com.example.ui.theme.SlateCardSurface
import com.example.ui.theme.SuccessEmerald

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PatientModeScreen(
  activePlan: PatientActivePlan?,
  hasPatientVoice: Boolean,
  voiceStudioState: MantraStudioState,
  activationFeedback: Pair<Boolean, String>?,
  onActivatePrescriptionInput: (String) -> Unit,
  onClearActivationFeedback: () -> Unit,
  onStartPatientVoiceRecording: () -> Unit,
  onStopAndSavePatientVoice: () -> Unit,
  onCancelPatientVoiceRecording: () -> Unit,
  onTogglePatientVoicePreview: () -> Unit,
  onMicPermissionResult: (Boolean, Boolean) -> Unit,
  onDismissMicPermissionHelp: () -> Unit,
  onStartPatientSession: () -> Unit,
  onExitToTherapistMode: () -> Unit,
) {
  BackHandler { onExitToTherapistMode() }

  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current

  var showQrScanner by remember { mutableStateOf(false) }
  var showImportNewPlanDialog by remember { mutableStateOf(false) }
  var codeInput by remember { mutableStateOf("") }
  var qrImageError by remember { mutableStateOf<String?>(null) }
  var showExitConfirm by remember { mutableStateOf(false) }

  val micPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) {
        onStartPatientVoiceRecording()
      } else {
        val activity = context as? android.app.Activity
        val shouldShowRationale =
          activity?.shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO) ?: true
        onMicPermissionResult(false, !shouldShowRationale)
      }
    }

  val qrPhotoPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
      if (uri != null) {
        val decoded = decodeQrFromImageUri(context, uri)
        if (!decoded.isNullOrBlank()) {
          qrImageError = null
          showImportNewPlanDialog = false
          onActivatePrescriptionInput(decoded)
        } else {
          qrImageError = "No se detectó ningún QR válido en esa imagen. Prueba acercando la captura o pegando el código de texto."
        }
      }
    }

  Box(
    modifier = Modifier.fillMaxSize().background(NightIndigoBg),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier =
        Modifier
          .widthIn(max = 440.dp)
          .fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      item { IntiChakrasCompactHeader() }

      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            modifier =
              Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable {
                  if (activePlan != null) showExitConfirm = true else onExitToTherapistMode()
                }
                .testTag("btn_paciente_salir"),
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.5f)),
          ) {
            Text(
              text = "← Modo Terapeuta",
              color = MoonGoldWarm,
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
          }

          Surface(
            shape = CircleShape,
            color = Color(0xFF40E0D0).copy(alpha = 0.14f),
            border = BorderStroke(1.dp, Color(0xFF40E0D0).copy(alpha = 0.45f)),
          ) {
            Text(
              text = "🌿 MODO CONSULTANTE",
              color = Color(0xFF99F6E4),
              fontSize = 11.sp,
              fontWeight = FontWeight.Black,
              modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            )
          }
        }
      }

      if (activePlan == null) {
        // Empty State: Clean QR / Photo / WhatsApp code onboarding
        item {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = DeepNightCard,
            border = BorderStroke(1.4.dp, MoonGold.copy(alpha = 0.5f)),
          ) {
            Column(
              modifier = Modifier.padding(18.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Text(text = "🌿", fontSize = 38.sp)
              Text(
                text = "TU GUÍA DIARIA",
                color = MoonGold,
                fontSize = 17.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
              )
              Text(
                text =
                  "Escanea el código QR generado por tu naturópata o pega el código que recibiste por WhatsApp para cargar tu guía diaria personalizada.",
                color = CreamText,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                textAlign = TextAlign.Center,
              )

              Button(
                onClick = { showQrScanner = true },
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("btn_paciente_escanear_qr"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = HealingGreenDarkStart),
              ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Escanear QR con cámara",
                  color = Color.White,
                  fontSize = 15.sp,
                  fontWeight = FontWeight.Black,
                )
              }

              OutlinedButton(
                onClick = {
                  qrPhotoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                  )
                },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_paciente_qr_galeria"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.65f)),
              ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = MoonGoldWarm)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Cargar imagen QR de galería",
                  color = MoonGoldWarm,
                  fontSize = 13.5.sp,
                  fontWeight = FontWeight.Bold,
                )
              }

              HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

              Text(
                text = "¿Te lo enviaron por texto en WhatsApp?",
                color = MutedLavender,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
              )

              OutlinedTextField(
                value = codeInput,
                onValueChange = {
                  codeInput = it
                  qrImageError = null
                  onClearActivationFeedback()
                },
                modifier = Modifier.fillMaxWidth().testTag("input_paciente_codigo"),
                label = { Text("Código ICRX1:...") },
                placeholder = { Text("Pega aquí el mensaje o código", color = MutedLavender.copy(alpha = 0.6f)) },
                maxLines = 3,
                trailingIcon = {
                  IconButton(
                    onClick = {
                      val clip = clipboardManager.getText()?.text?.trim().orEmpty()
                      if (clip.isNotEmpty()) {
                        codeInput = clip
                        qrImageError = null
                        onClearActivationFeedback()
                      }
                    }
                  ) {
                    Icon(Icons.Rounded.ContentPaste, contentDescription = "Pegar código", tint = MoonGold)
                  }
                },
                colors =
                  OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = MoonGold,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                    focusedLabelColor = MoonGoldWarm,
                    unfocusedLabelColor = MutedLavender,
                  ),
              )

              Button(
                onClick = { onActivatePrescriptionInput(codeInput) },
                enabled = codeInput.trim().isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_paciente_cargar_codigo"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SlateCardSurface),
              ) {
                Text(
                  text = "Cargar mi Guía Diaria",
                  color = MoonGold,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Black,
                )
              }

              val errorMsg = qrImageError ?: activationFeedback?.takeIf { !it.first }?.second
              if (errorMsg != null) {
                Surface(
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(12.dp),
                  color = RecordCoral.copy(alpha = 0.16f),
                  border = BorderStroke(1.dp, RecordCoral.copy(alpha = 0.65f)),
                ) {
                  Text(
                    text = errorMsg,
                    color = Color(0xFFFFD5DC),
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    modifier = Modifier.padding(10.dp),
                  )
                }
              }
            }
          }
        }
      } else {
        val rx = activePlan.prescription
        val isDateExpired = activePlan.isDateExpired()
        val isLocked = activePlan.isLocked()

        // Prescriber & Treatment Card
        item {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = DeepNightCard,
            border = BorderStroke(1.4.dp, MoonGold.copy(alpha = 0.5f)),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "Acompañamiento de: ${rx.therapistName}",
                  color = Color(0xFF99F6E4),
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                )
                if (rx.patientName.isNotBlank()) {
                  Text(
                    text = "👤 ${rx.patientName}",
                    color = MoonGoldWarm,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }

              Text(
                text = rx.title,
                color = MoonGold,
                fontSize = 19.sp,
                fontWeight = FontWeight.Black,
                lineHeight = 24.sp,
              )

              Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = NightIndigoBg,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
              ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Text(
                    text = rx.technicalSummary,
                    color = Color.White,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text =
                      if (rx.requiresHeadphones) "🎧 Usa audífonos cómodos durante la sesión"
                      else "🔊 Puedes escucharlo con altavoz o audífonos",
                    color = MutedLavender,
                    fontSize = 11.5.sp,
                  )
                }
              }

              if (rx.guidanceNote.isNotBlank()) {
                Surface(
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(12.dp),
                  color = SuccessEmerald.copy(alpha = 0.12f),
                  border = BorderStroke(1.dp, SuccessEmerald.copy(alpha = 0.4f)),
                ) {
                  Text(
                    text = "📌 Indicaciones: ${rx.guidanceNote}",
                    color = Color(0xFFD1FAE5),
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(10.dp),
                  )
                }
              }
            }
          }
        }

        // Dose Counter ("Digital Pill Bottle") Card
        item {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = SlateCardSurface,
            border =
              BorderStroke(
                1.4.dp,
                if (isLocked) RecordCoral.copy(alpha = 0.7f) else SuccessEmerald.copy(alpha = 0.65f),
              ),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text =
                  when {
                    activePlan.dosesRemaining <= 0 -> "🎉 GUÍA DIARIA COMPLETADA"
                    isDateExpired -> "⏳ PERÍODO DE LA GUÍA FINALIZADO"
                    else -> "✨ SESIONES RESTANTES: ${activePlan.dosesRemaining} DE ${rx.totalDoses}"
                  },
                color = if (isLocked) Color(0xFFFFD5DC) else MoonGold,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
              )

              // Visual Pill Counter
              val displayCap = rx.totalDoses.coerceAtMost(15)
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                for (idx in 0 until displayCap) {
                  val isDone = idx < activePlan.dosesCompleted
                  val isNext = !isLocked && idx == activePlan.dosesCompleted
                  Surface(
                    modifier = Modifier.size(28.dp),
                    shape = CircleShape,
                    color =
                      when {
                        isDone -> SuccessEmerald
                        isNext -> MoonGold.copy(alpha = 0.25f)
                        else -> NightIndigoBg
                      },
                    border =
                      BorderStroke(
                        1.5.dp,
                        when {
                          isDone -> SuccessEmerald
                          isNext -> MoonGold
                          else -> Color.White.copy(alpha = 0.25f)
                        },
                      ),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Text(
                        text = if (isDone) "✓" else "${idx + 1}",
                        color =
                          when {
                            isDone -> Color.White
                            isNext -> MoonGold
                            else -> MutedLavender
                          },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                      )
                    }
                  }
                }
              }

              if (rx.totalDoses > 15) {
                Text(
                  text = "Completadas: ${activePlan.dosesCompleted} de ${rx.totalDoses} sesiones",
                  color = MutedLavender,
                  fontSize = 11.5.sp,
                )
              }

              if (rx.validDays > 0) {
                val remDays = activePlan.daysWindowRemaining()
                Text(
                  text =
                    if (isDateExpired) "Ventana de ${rx.validDays} días finalizada"
                    else "Vigencia de este ciclo: $remDays días restantes",
                  color = if (isDateExpired) Color(0xFFFFB4AB) else Color(0xFFA7F3D0),
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }

        // On-Phone Patient Voice Recording Card (if plan includes mantra text)
        val mantraText = rx.mantraText.trim()
        if (mantraText.isNotEmpty() && !isLocked) {
          item {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(18.dp),
              color = DeepNightCard,
              border = BorderStroke(1.2.dp, Color(0xFF40E0D0).copy(alpha = 0.48f)),
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Text(
                  text = "🕉️ TU MANTRA PERSONALIZADO",
                  color = Color(0xFF99F6E4),
                  fontSize = 12.5.sp,
                  fontWeight = FontWeight.Black,
                )

                Surface(
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(12.dp),
                  color = NightIndigoBg,
                  border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.35f)),
                ) {
                  Text(
                    text = "“$mantraText”",
                    color = CreamText,
                    fontSize = 15.sp,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(12.dp),
                  )
                }

                when (voiceStudioState.phase) {
                  StudioPhase.RECORDING -> {
                    val secs = (voiceStudioState.elapsedMs / 1000L).toInt()
                    val mins = secs / 60
                    val remS = secs % 60
                    Text(
                      text = "🎙️ Grabando... $mins:${remS.toString().padStart(2, '0')} — Lee el mantra en voz tranquila",
                      color = Color(0xFFFFD5DC),
                      fontSize = 12.5.sp,
                      fontWeight = FontWeight.Bold,
                      textAlign = TextAlign.Center,
                      modifier = Modifier.fillMaxWidth(),
                    )
                    Canvas(modifier = Modifier.fillMaxWidth().height(34.dp)) {
                      val bars = voiceStudioState.amplitudes
                      val count = bars.size.coerceAtLeast(1)
                      val spacing = size.width / count
                      val barW = (spacing * 0.56f).coerceAtLeast(3f)
                      bars.forEachIndexed { idx, amp ->
                        val h = (amp.coerceIn(0.08f, 1f) * size.height).coerceAtLeast(4f)
                        drawRoundRect(
                          color = MoonGold,
                          topLeft = Offset(idx * spacing + (spacing - barW) / 2f, (size.height - h) / 2f),
                          size = Size(barW, h),
                          cornerRadius = CornerRadius(4f, 4f),
                        )
                      }
                    }
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      OutlinedButton(
                        onClick = onCancelPatientVoiceRecording,
                        modifier = Modifier.weight(0.8f).height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                      ) {
                        Text("Cancelar", color = Color.White, fontWeight = FontWeight.Bold)
                      }
                      Button(
                        onClick = onStopAndSavePatientVoice,
                        modifier = Modifier.weight(1.2f).height(46.dp).testTag("btn_paciente_guardar_voz"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RecordCoral),
                      ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Guardar voz", color = Color.White, fontWeight = FontWeight.Black)
                      }
                    }
                  }
                  StudioPhase.PERMISSION_NEEDED -> {
                    Text(
                      text = "Activa el permiso de micrófono para grabar tu voz en este teléfono.",
                      color = Color(0xFFFFD5DC),
                      fontSize = 12.sp,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      if (voiceStudioState.isPermissionPermanentlyDenied) {
                        Button(
                          onClick = {
                            val intent =
                              Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                              }
                            context.startActivity(intent)
                          },
                          colors = ButtonDefaults.buttonColors(containerColor = MoonGold),
                        ) {
                          Text("Abrir Ajustes", color = DeepNightCard, fontWeight = FontWeight.Black)
                        }
                      } else {
                        Button(
                          onClick = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                          colors = ButtonDefaults.buttonColors(containerColor = SuccessEmerald),
                        ) {
                          Text("Permitir Micrófono", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                      }
                      TextButton(onClick = onDismissMicPermissionHelp) {
                        Text("Luego", color = MoonGoldWarm)
                      }
                    }
                  }
                  else -> {
                    if (hasPatientVoice) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        Icon(
                          imageVector = Icons.Rounded.CheckCircle,
                          contentDescription = null,
                          tint = SuccessEmerald,
                          modifier = Modifier.size(18.dp),
                        )
                        Text(
                          text = "Tu voz está grabada y lista para tus sesiones",
                          color = Color(0xFFA7F3D0),
                          fontSize = 12.sp,
                          fontWeight = FontWeight.Bold,
                          modifier = Modifier.weight(1f),
                        )
                      }
                      if (voiceStudioState.isPlayingPreview) {
                        LinearProgressIndicator(
                          progress = { voiceStudioState.previewProgress },
                          modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                          color = MoonGold,
                          trackColor = Color.White.copy(alpha = 0.16f),
                        )
                      }
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                      ) {
                        OutlinedButton(
                          onClick = onTogglePatientVoicePreview,
                          modifier = Modifier.weight(1.2f).height(44.dp).testTag("btn_paciente_oir_voz"),
                          shape = RoundedCornerShape(12.dp),
                          border = BorderStroke(1.dp, SuccessEmerald.copy(alpha = 0.65f)),
                        ) {
                          Icon(
                            imageVector =
                              if (voiceStudioState.isPlayingPreview) Icons.Rounded.Stop
                              else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color(0xFFA7F3D0),
                          )
                          Spacer(modifier = Modifier.width(5.dp))
                          Text(
                            text = if (voiceStudioState.isPlayingPreview) "Detener" else "Escuchar",
                            color = Color(0xFFA7F3D0),
                            fontWeight = FontWeight.Bold,
                          )
                        }
                        OutlinedButton(
                          onClick = {
                            val granted =
                              ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO,
                              ) == PackageManager.PERMISSION_GRANTED
                            if (granted) onStartPatientVoiceRecording()
                            else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                          },
                          modifier = Modifier.weight(1f).height(44.dp).testTag("btn_paciente_regrabar"),
                          shape = RoundedCornerShape(12.dp),
                          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                        ) {
                          Text("Regrabar", color = MutedLavender, fontWeight = FontWeight.Bold)
                        }
                      }
                    } else {
                      Text(
                        text =
                          "Opcional: graba este mantra con tu propia voz (o la de tu terapeuta) para escucharlo durante la sesión. Si prefieres no grabar, solo léelo en pantalla.",
                        color = MutedLavender,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                      )
                      Button(
                        onClick = {
                          val granted =
                            ContextCompat.checkSelfPermission(
                              context,
                              Manifest.permission.RECORD_AUDIO,
                            ) == PackageManager.PERMISSION_GRANTED
                          if (granted) onStartPatientVoiceRecording()
                          else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        },
                        modifier = Modifier.fillMaxWidth().height(46.dp).testTag("btn_paciente_grabar_voz"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1F3A5F)),
                      ) {
                        Icon(Icons.Rounded.Mic, contentDescription = null, tint = MoonGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                          text = "Grabar mi mantra (opcional)",
                          color = MoonGold,
                          fontSize = 13.5.sp,
                          fontWeight = FontWeight.Black,
                        )
                      }
                    }
                  }
                }

                voiceStudioState.errorMessage?.let { err ->
                  Text(text = err, color = Color(0xFFFFB4AB), fontSize = 11.5.sp)
                }
              }
            }
          }
        }

        // Start OR Locked Renewal CTA
        item {
          if (!isLocked) {
            Surface(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .clip(RoundedCornerShape(18.dp))
                  .clickable(onClick = onStartPatientSession)
                  .testTag("btn_paciente_iniciar_sesion"),
              shape = RoundedCornerShape(18.dp),
              color = Color.Transparent,
              shadowElevation = 6.dp,
            ) {
              Box(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(listOf(HealingGreenDarkStart, HealingGreenDarkEnd)))
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center,
              ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text(
                    text = "▶ INICIAR SESIÓN DE HOY",
                    color = HealingGreenText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text =
                      "Sesión #${activePlan.nextDoseNumber} de ${rx.totalDoses}" +
                        (if (hasPatientVoice) " • Con tu mantra grabado" else " • Luz + frecuencia"),
                    color = HealingGreenText.copy(alpha = 0.88f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text =
                "💡 Si interrumpes la sesión por una llamada antes de completarla, tu sesión no se descuenta.",
              color = MutedLavender,
              fontSize = 11.sp,
              textAlign = TextAlign.Center,
              modifier = Modifier.fillMaxWidth(),
            )
          } else {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(18.dp),
              color = DeepNightCard,
              border = BorderStroke(1.5.dp, MoonGold.copy(alpha = 0.65f)),
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Lock,
                  contentDescription = null,
                  tint = MoonGold,
                  modifier = Modifier.size(32.dp),
                )
                Text(
                  text =
                    "Tu ciclo de ${rx.totalDoses} sesiones con ${rx.therapistName} ha concluido.",
                  color = Color.White,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Bold,
                  textAlign = TextAlign.Center,
                )
                Text(
                  text =
                    "Si grabaste tu mantra, sigue guardado en tu celular para cuando renueves tu guía diaria.",
                  color = MutedLavender,
                  fontSize = 11.5.sp,
                  textAlign = TextAlign.Center,
                )
                Button(
                  onClick = {
                    val waNumber = rx.therapistWhatsapp.ifBlank { LicenseManager.WHATSAPP_NUMBER_INTL }
                    val msg =
                      "Hola ${rx.therapistName}, ya completé mis ${rx.totalDoses} sesiones de «${rx.title}» en INTI CHAKRAS. ¿Cómo seguimos o cómo renuevo mi siguiente ciclo?"
                    val uri = Uri.parse("https://wa.me/$waNumber?text=${Uri.encode(msg)}")
                    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                  },
                  modifier = Modifier.fillMaxWidth().height(50.dp).testTag("btn_paciente_renovar_wa"),
                  shape = RoundedCornerShape(14.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                ) {
                  Text(
                    text = "📲 Avisar a mi terapeuta y renovar",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                  )
                }
                OutlinedButton(
                  onClick = { showImportNewPlanDialog = true },
                  modifier = Modifier.fillMaxWidth().height(46.dp).testTag("btn_paciente_recargar_qr"),
                  shape = RoundedCornerShape(12.dp),
                  border = BorderStroke(1.dp, MoonGoldWarm),
                ) {
                  Text(
                    text = "📷 Escanear / Cargar nuevo QR de renovación",
                    color = MoonGoldWarm,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
          }
        }

        // Discreet option to scan/load another QR plan anytime
        if (!isLocked) {
          item {
            OutlinedButton(
              onClick = { showImportNewPlanDialog = true },
              modifier = Modifier.fillMaxWidth().height(42.dp).testTag("btn_paciente_nuevo_qr"),
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
            ) {
              Text(
                text = "📷 Escanear o cargar una nueva Guía Diaria QR",
                color = MutedLavender,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(20.dp)) }
    }
  }

  if (showQrScanner) {
    QrCameraScannerDialog(
      onQrScanned = { scannedText ->
        showQrScanner = false
        showImportNewPlanDialog = false
        onActivatePrescriptionInput(scannedText)
      },
      onDismiss = { showQrScanner = false },
    )
  }

  if (showImportNewPlanDialog) {
    AlertDialog(
      onDismissRequest = { showImportNewPlanDialog = false },
      containerColor = DeepNightCard,
      titleContentColor = MoonGold,
      title = { Text("📲 Cargar Guía Diaria / Renovación", fontWeight = FontWeight.Black) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Button(
            onClick = {
              showImportNewPlanDialog = false
              showQrScanner = true
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = HealingGreenDarkStart),
          ) {
            Text("📷 Escanear QR con cámara", color = Color.White, fontWeight = FontWeight.Bold)
          }
          OutlinedButton(
            onClick = {
              qrPhotoPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            },
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, MoonGoldWarm),
          ) {
            Text("🖼️ Imagen QR de galería", color = MoonGoldWarm, fontWeight = FontWeight.Bold)
          }
          OutlinedTextField(
            value = codeInput,
            onValueChange = {
              codeInput = it
              onClearActivationFeedback()
            },
            label = { Text("O pega código ICRX1:...") },
            maxLines = 2,
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = MoonGold,
                unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
              ),
          )
          activationFeedback?.takeIf { !it.first }?.second?.let { err ->
            Text(text = err, color = Color(0xFFFFB4AB), fontSize = 12.sp)
          }
          qrImageError?.let { err ->
            Text(text = err, color = Color(0xFFFFB4AB), fontSize = 12.sp)
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onActivatePrescriptionInput(codeInput)
            showImportNewPlanDialog = false
          },
          enabled = codeInput.trim().isNotEmpty(),
          colors = ButtonDefaults.buttonColors(containerColor = MoonGold),
        ) {
          Text("Cargar", color = DeepNightCard, fontWeight = FontWeight.Black)
        }
      },
      dismissButton = {
        TextButton(onClick = { showImportNewPlanDialog = false }) {
          Text("Cancelar", color = MoonGoldWarm)
        }
      },
    )
  }

  if (showExitConfirm) {
    AlertDialog(
      onDismissRequest = { showExitConfirm = false },
      containerColor = DeepNightCard,
      titleContentColor = MoonGold,
      textContentColor = CreamText,
      title = { Text("¿Volver a Modo Terapeuta?", fontWeight = FontWeight.Black) },
      text = {
        Text(
          "Tu guía diaria de consultante y las sesiones restantes seguirán guardadas por si vuelves a entrar a «Modo Consultante»."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showExitConfirm = false
            onExitToTherapistMode()
          },
          colors = ButtonDefaults.buttonColors(containerColor = MoonGold),
        ) {
          Text("Ir a Modo Terapeuta", color = DeepNightCard, fontWeight = FontWeight.Black)
        }
      },
      dismissButton = {
        TextButton(onClick = { showExitConfirm = false }) {
          Text("Quedarme aquí", color = MoonGoldWarm)
        }
      },
    )
  }
}
