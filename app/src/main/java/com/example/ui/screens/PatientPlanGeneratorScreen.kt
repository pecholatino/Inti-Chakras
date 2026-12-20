package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ai.RecommendedProgramType
import com.example.licensing.LicenseManager
import com.example.licensing.PackOption
import com.example.model.ClientRecord
import com.example.model.GeneratedPrescriptionRecord
import com.example.model.PatientPrescription
import com.example.model.PrescriptionSourceTab
import com.example.model.QuickTreatment
import com.example.model.QuickTreatmentCatalog
import com.example.model.TherapistPackSummary
import com.example.ui.components.FlashingActiveDot
import com.example.ui.components.IntiChakrasCompactHeader
import com.example.ui.components.generatePrescriptionQrBitmap
import com.example.ui.components.rememberActiveTabFlash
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PatientPlanGeneratorScreen(
  draftSeed: PatientPrescription,
  selectedSource: PrescriptionSourceTab?,
  deviceCode: String,
  packSummary: TherapistPackSummary,
  packFeedback: Pair<Boolean, String>?,
  latestIssuedCode: String?,
  latestIssuedRecord: GeneratedPrescriptionRecord?,
  latestIssuedClientPhone: String = "",
  latestIssuedClientSafetyNote: String = "",
  clients: List<ClientRecord> = emptyList(),
  selectedClient: ClientRecord? = null,
  onSelectClient: (ClientRecord?) -> Unit = {},
  onLoadQuickTreatmentIntoDraft: (QuickTreatment) -> Unit,
  onOpenVitalHarmonyTab: () -> Unit = {},
  onOpenChakrasTab: () -> Unit = {},
  onOpenTutaKillaTab: () -> Unit = {},
  onOpenTherapistAssistantTab: () -> Unit = {},
  onGeneratePlan: (PatientPrescription) -> Unit,
  onSaveTherapistProfile: (String, String) -> Unit,
  onRedeemPackCode: (String) -> Unit,
  onClearPackFeedback: () -> Unit,
  onSelectHistoryRecord: (GeneratedPrescriptionRecord) -> Unit,
  onClearIssuedModal: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler { onBack() }

  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current

  var patientName by remember(draftSeed.rxId, selectedClient?.id) {
    mutableStateOf(selectedClient?.fullName ?: draftSeed.patientName)
  }
  var title by remember(draftSeed.title, draftSeed.frequencyId, draftSeed.programType) {
    mutableStateOf(draftSeed.title)
  }
  var mantraTitle by remember(draftSeed.mantraTitle) { mutableStateOf(draftSeed.mantraTitle) }
  var mantraText by remember(draftSeed.mantraText) { mutableStateOf(draftSeed.mantraText) }
  var guidanceNote by remember(draftSeed.guidanceNote) { mutableStateOf(draftSeed.guidanceNote) }
  var totalDoses by remember { mutableIntStateOf(draftSeed.totalDoses.coerceIn(1, 60)) }
  var validDays by remember { mutableIntStateOf(draftSeed.validDays) }
  var therapistName by remember(packSummary.therapistName) { mutableStateOf(packSummary.therapistName) }
  var therapistWhatsapp by remember(packSummary.therapistWhatsapp) {
    mutableStateOf(packSummary.therapistWhatsapp)
  }

  var showQuickPicker by remember { mutableStateOf(false) }
  var showClientPicker by remember { mutableStateOf(false) }
  var showLightAlertConfirm by remember { mutableStateOf(false) }
  var showWhatsAppConfirm by remember { mutableStateOf(false) }
  var whatsAppPhoneDraft by remember(latestIssuedCode, latestIssuedClientPhone) {
    mutableStateOf(latestIssuedClientPhone)
  }
  var showRechargeDialog by remember { mutableStateOf(false) }
  var showFullscreenQr by remember { mutableStateOf(false) }

  val dosePresets = remember { listOf(3, 5, 7, 10, 14, 21, 30) }
  val validityOptions = remember {
    listOf(
      0 to "Solo por sesiones",
      7 to "7 días",
      10 to "10 días",
      15 to "15 días",
      30 to "30 días",
    )
  }

  val issuedBitmap by
    produceState<ImageBitmap?>(initialValue = null, key1 = latestIssuedCode) {
      value =
        if (!latestIssuedCode.isNullOrBlank()) {
          withContext(Dispatchers.Default) { generatePrescriptionQrBitmap(latestIssuedCode, 768) }
        } else {
          null
        }
    }

  Box(
    modifier = Modifier.fillMaxSize().background(NightIndigoBg),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier =
        Modifier
          .widthIn(max = 460.dp)
          .fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      item { IntiChakrasCompactHeader() }

      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            modifier =
              Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(onClick = onBack)
                .testTag("btn_rx_gen_volver"),
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.55f)),
          ) {
            Box(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "← VOLVER",
                color = MoonGoldWarm,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
              )
            }
          }

          Surface(
            modifier =
              Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable { showRechargeDialog = true }
                .testTag("btn_rx_saldo_pack"),
            shape = CircleShape,
            color =
              if (packSummary.creditsRemaining > 0) SuccessEmerald.copy(alpha = 0.16f)
              else RecordCoral.copy(alpha = 0.18f),
            border =
              BorderStroke(
                1.dp,
                if (packSummary.creditsRemaining > 0) SuccessEmerald.copy(alpha = 0.65f)
                else RecordCoral.copy(alpha = 0.7f),
              ),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              Text(
                text = "🌿 Saldo: ${packSummary.creditsRemaining} guías · + Recargar",
                color =
                  if (packSummary.creditsRemaining > 0) Color(0xFFA7F3D0)
                  else Color(0xFFFFD5DC),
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

      // 4 Source Tabs to jump directly to Protocolo Base, Armonización Vital, Chakras y Solfeggio, or Sueño y Calma
      item {
        val flashAlpha = rememberActiveTabFlash("rx_source_tab_flash")
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = DeepNightCard,
          border = BorderStroke(1.dp, MoonGold.copy(alpha = 0.35f)),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text =
                if (selectedSource == null) {
                  "ELIGE UNA OPCIÓN (sin protocolo activo aún)"
                } else {
                  "PROTOCOLO ACTIVO — toca otra pestaña para cambiar"
                },
              color = MoonGold,
              fontSize = 10.5.sp,
              fontWeight = FontWeight.Black,
              letterSpacing = 0.5.sp,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              PlanSourceTabCard(
                modifier = Modifier.weight(1f),
                emoji = "⚡",
                label = "Protocolo base",
                accent = Color(0xFF86EFAC),
                highlighted = selectedSource == PrescriptionSourceTab.QUICK_BASE,
                flashAlpha = flashAlpha,
                testTag = "tab_rx_protocolo_base",
                onClick = { showQuickPicker = true },
              )
              PlanSourceTabCard(
                modifier = Modifier.weight(1f),
                emoji = "✨",
                label = "Armonización vital",
                accent = MoonGold,
                highlighted = selectedSource == PrescriptionSourceTab.VITAL_HARMONY,
                flashAlpha = flashAlpha,
                testTag = "tab_rx_armonizacion_vital",
                onClick = onOpenVitalHarmonyTab,
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              PlanSourceTabCard(
                modifier = Modifier.weight(1f),
                emoji = "🌈",
                label = "Chakras y Solfeggio",
                accent = Color(0xFFFDD835),
                highlighted = selectedSource == PrescriptionSourceTab.CHAKRAS,
                flashAlpha = flashAlpha,
                testTag = "tab_rx_chakras",
                onClick = onOpenChakrasTab,
              )
              PlanSourceTabCard(
                modifier = Modifier.weight(1f),
                emoji = "🌙",
                label = "Sueño y calma",
                accent = Color(0xFF7FA8C2),
                highlighted = selectedSource == PrescriptionSourceTab.TUTA_KILLA,
                flashAlpha = flashAlpha,
                testTag = "tab_rx_sueno_calma",
                onClick = onOpenTutaKillaTab,
              )
            }
            PlanSourceTabCard(
              modifier = Modifier.fillMaxWidth(),
              emoji = "🤖",
              label = "Asistente Terapéutico IA",
              accent = Color(0xFF99F6E4),
              highlighted = false,
              flashAlpha = flashAlpha,
              testTag = "tab_rx_asistente_ia",
              onClick = onOpenTherapistAssistantTab,
            )
          }
        }
      }

      // Summary Header Card
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          color = Color.Transparent,
          shadowElevation = 4.dp,
          border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.28f)),
        ) {
          Column(
            modifier =
              Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(HealingGreenDarkStart, HealingGreenDarkEnd)))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "🌿 CREAR GUÍA DIARIA PARA CONSULTANTE",
              color = HealingGreenText,
              fontSize = 14.sp,
              fontWeight = FontWeight.Black,
            )
            Text(
              text =
                if (selectedSource == null) {
                  "Toca una de las 4 pestañas de arriba (Elegir protocolo base, armonización vital, chakras y Solfeggio o sueño y calma). Solo entonces aparecerá el formulario."
                } else {
                  "Configura la pauta holística y cuántas sesiones adquirió tu consultante. Al generar el QR se limpiará la selección automáticamente."
                },
              color = HealingGreenText.copy(alpha = 0.92f),
              fontSize = 11.5.sp,
              lineHeight = 16.5.sp,
            )
          }
        }
      }

      if (selectedSource != null) {
      // Active Treatment Configuration Card
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          color = SlateCardSurface,
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "1. PROTOCOLO SELECCIONADO",
                color = MoonGold,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Surface(
                modifier =
                  Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable { showQuickPicker = true }
                    .testTag("btn_rx_cambiar_protocolo"),
                shape = CircleShape,
                color = MoonGoldWarm.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.7f)),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.SwapHoriz,
                    contentDescription = "Cambiar protocolo",
                    tint = MoonGoldWarm,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = "Cambiar",
                    color = MoonGoldWarm,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                  )
                }
              }
            }

            if (clients.isNotEmpty() || selectedClient != null) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(
                  modifier =
                    Modifier
                      .weight(1f)
                      .minimumInteractiveComponentSize()
                      .clip(RoundedCornerShape(10.dp))
                      .clickable { showClientPicker = true }
                      .testTag("btn_rx_elegir_ficha"),
                  shape = RoundedCornerShape(10.dp),
                  color =
                    if (selectedClient != null) SuccessEmerald.copy(alpha = 0.20f)
                    else DeepNightCard,
                  border =
                    BorderStroke(
                      1.dp,
                      if (selectedClient != null) SuccessEmerald.copy(alpha = 0.7f)
                      else MoonGold.copy(alpha = 0.45f),
                    ),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Search,
                      contentDescription = null,
                      tint = if (selectedClient != null) Color(0xFFA7F3D0) else MoonGold,
                      modifier = Modifier.size(16.dp),
                    )
                    Text(
                      text =
                        if (selectedClient != null) {
                          val doc = selectedClient.cedula.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
                          "Ficha: ${selectedClient.fullName}$doc"
                        } else {
                          "Elegir de Ficha de Consultantes (${clients.size})"
                        },
                      color = if (selectedClient != null) Color(0xFFD1FAE5) else MoonGoldWarm,
                      fontSize = 11.5.sp,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
                if (selectedClient != null) {
                  IconButton(
                    onClick = { onSelectClient(null) },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_rx_quitar_ficha"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Close,
                      contentDescription = "Desvincular ficha",
                      tint = MutedLavender,
                    )
                  }
                }
              }
            }

            if (selectedClient != null && selectedClient.hasAnySafetyAlert) {
              Surface(
                modifier = Modifier.fillMaxWidth().testTag("banner_rx_alerta_seguridad"),
                shape = RoundedCornerShape(12.dp),
                color =
                  if (selectedClient.lightSensitivityEpilepsy) Color(0xFF4A121C)
                  else Color(0xFF3E2A0B),
                border =
                  BorderStroke(
                    1.3.dp,
                    if (selectedClient.lightSensitivityEpilepsy) RecordCoral
                    else MoonGold,
                  ),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = if (selectedClient.lightSensitivityEpilepsy) Color(0xFFFFD1DC) else MoonGold,
                    modifier = Modifier.size(20.dp),
                  )
                  Text(
                    text = buildString {
                      if (selectedClient.lightSensitivityEpilepsy) {
                        append("⚠️ ALERTA: Sensibilidad a luces / epilepsia. ")
                      }
                      if (selectedClient.audioSensitivityTinnitus) {
                        append("Sensibilidad auditiva/tinnitus. ")
                      }
                      if (selectedClient.pregnancyOrPacemaker) {
                        append("Embarazo o marcapasos/implante.")
                      }
                    }.trim(),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 15.sp,
                  )
                }
              }
            }

            DarkField(
              value = patientName,
              onValueChange = { patientName = it },
              label = "Nombre del consultante (opcional)",
              placeholder = "Ej. María Pérez",
              testTag = "input_rx_paciente",
            )

            DarkField(
              value = title,
              onValueChange = { title = it },
              label = "Nombre de la guía diaria para el consultante",
              placeholder = "Ej. Alivio de Estrés y Calma 528 Hz",
              testTag = "input_rx_titulo",
            )

            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(12.dp),
              color = NightIndigoBg,
              border = BorderStroke(1.dp, Color(0xFF40E0D0).copy(alpha = 0.45f)),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = "Frecuencias, modo y duración",
                  color = MutedLavender,
                  fontSize = 10.5.sp,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text = draftSeed.technicalSummary,
                  color = Color(0xFF99F6E4),
                  fontSize = 12.5.sp,
                  fontWeight = FontWeight.Bold,
                )
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = if (draftSeed.requiresHeadphones) "🎧" else "🔊",
                    fontSize = 12.sp,
                  )
                  Text(
                    text =
                      if (draftSeed.requiresHeadphones) "Indicado usar audífonos durante la sesión"
                      else "Funciona con altavoz o audífonos",
                    color = MutedLavender,
                    fontSize = 11.sp,
                    modifier = Modifier.weight(1f),
                  )
                }
              }
            }

            DarkField(
              value = mantraText,
              onValueChange = { mantraText = it },
              label = "Mantra / afirmación para leer o grabar en su celular",
              placeholder = "Ej. Respiro calma, mi cuerpo descansa en paz...",
              singleLine = false,
              maxLines = 3,
              testTag = "input_rx_mantra",
            )

            DarkField(
              value = guidanceNote,
              onValueChange = { guidanceNote = it },
              label = "Indicaciones diarias del naturópata",
              placeholder = "Ej. Aplicar 1 vez al día en silencio antes de dormir",
              singleLine = false,
              maxLines = 2,
              testTag = "input_rx_indicaciones",
            )
          }
        }
      }

      // Session Count & Validity Card
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          color = SlateCardSurface,
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = "2. CANTIDAD DE SESIONES DE LA GUÍA DIARIA",
              color = MoonGold,
              fontSize = 12.sp,
              fontWeight = FontWeight.Black,
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Surface(
                modifier = Modifier.weight(1f, fill = false),
                shape = RoundedCornerShape(12.dp),
                color = NightIndigoBg,
                border = BorderStroke(1.dp, MoonGold.copy(alpha = 0.4f)),
              ) {
                Text(
                  text = "🌿 $totalDoses ${if (totalDoses == 1) "sesión" else "sesiones"}",
                  color = MoonGold,
                  fontSize = 16.sp,
                  fontWeight = FontWeight.Black,
                  maxLines = 1,
                  softWrap = false,
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
              }

              Spacer(modifier = Modifier.width(8.dp))

              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                  modifier =
                    Modifier
                      .minimumInteractiveComponentSize()
                      .clip(CircleShape)
                      .clickable { if (totalDoses > 1) totalDoses-- },
                  shape = CircleShape,
                  color = DeepNightCard,
                  border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.5f)),
                ) {
                  Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Menos sesiones", tint = MoonGoldWarm)
                  }
                }
                Surface(
                  modifier =
                    Modifier
                      .minimumInteractiveComponentSize()
                      .clip(CircleShape)
                      .clickable { if (totalDoses < 60) totalDoses++ },
                  shape = CircleShape,
                  color = DeepNightCard,
                  border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.5f)),
                ) {
                  Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Add, contentDescription = "Más sesiones", tint = MoonGoldWarm)
                  }
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              dosePresets.forEach { d ->
                val active = totalDoses == d
                Surface(
                  modifier =
                    Modifier
                      .minimumInteractiveComponentSize()
                      .clip(CircleShape)
                      .clickable { totalDoses = d }
                      .testTag("chip_rx_dosis_$d"),
                  shape = CircleShape,
                  color = if (active) MoonGold else NightIndigoBg,
                  border = BorderStroke(1.dp, if (active) MoonGold else Color.White.copy(alpha = 0.2f)),
                ) {
                  Text(
                    text = "$d ses.",
                    color = if (active) DeepNightCard else Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                  )
                }
              }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

            Text(
              text = "Ventana de validez (opcional):",
              color = MutedLavender,
              fontSize = 11.5.sp,
              fontWeight = FontWeight.SemiBold,
            )

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              validityOptions.forEach { (days, label) ->
                val active = validDays == days
                Surface(
                  modifier =
                    Modifier
                      .minimumInteractiveComponentSize()
                      .clip(CircleShape)
                      .clickable { validDays = days },
                  shape = CircleShape,
                  color = if (active) SuccessEmerald else NightIndigoBg,
                  border =
                    BorderStroke(
                      1.dp,
                      if (active) SuccessEmerald else Color.White.copy(alpha = 0.2f),
                    ),
                ) {
                  Text(
                    text = label,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                  )
                }
              }
            }
          }
        }
      }

      // Therapist Branding Card
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          color = SlateCardSurface,
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "3. TU FIRMA Y WHATSAPP (PARA RENOVACIONES)",
              color = MoonGold,
              fontSize = 12.sp,
              fontWeight = FontWeight.Black,
            )
            DarkField(
              value = therapistName,
              onValueChange = { therapistName = it },
              label = "Nombre del Naturópata / Centro",
              placeholder = "Ej. Centro Armonía Natural",
              testTag = "input_rx_terapeuta_nombre",
            )
            DarkField(
              value = therapistWhatsapp,
              onValueChange = { therapistWhatsapp = it.filter { ch -> ch.isDigit() } },
              label = "Tu WhatsApp con código de país (sin +)",
              placeholder = "Ej. 593991234567",
              keyboardType = KeyboardType.Phone,
              testTag = "input_rx_terapeuta_wa",
            )
          }
        }
      }

      // Primary Generate CTA
      item {
        Button(
          onClick = {
            if (packSummary.creditsRemaining <= 0) {
              showRechargeDialog = true
            } else if (selectedClient?.lightSensitivityEpilepsy == true) {
              showLightAlertConfirm = true
            } else {
              onSaveTherapistProfile(therapistName, therapistWhatsapp)
              onGeneratePlan(
                draftSeed.copy(
                  patientName = patientName.trim(),
                  therapistName = therapistName.trim(),
                  therapistWhatsapp = therapistWhatsapp.trim(),
                  title = title.trim().ifEmpty { draftSeed.title },
                  mantraTitle = mantraTitle.trim(),
                  mantraText = mantraText.trim(),
                  guidanceNote = guidanceNote.trim(),
                  totalDoses = totalDoses,
                  validDays = validDays,
                )
              )
            }
          },
          modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).testTag("btn_generar_qr_paciente"),
          shape = RoundedCornerShape(16.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor =
                if (packSummary.creditsRemaining > 0) HealingGreenDarkStart else RecordCoral
            ),
        ) {
          Icon(
            imageVector = Icons.Rounded.QrCode2,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(22.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text =
              if (packSummary.creditsRemaining > 0) {
                "GENERAR GUÍA QR (-1 envío)"
              } else {
                "RECARGAR PACK PARA ENVIAR"
              },
            color = Color.White,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      }

      // Issued History (temporarily hidden at user request to avoid confusion)
      val showRecentDailyGuides = false
      if (showRecentDailyGuides && packSummary.history.isNotEmpty()) {
        item {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = DeepNightCard,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "📋 GUÍAS DIARIAS RECIENTES (Reabrir gratis)",
                color = MoonGoldWarm,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
              )
              packSummary.history.take(8).forEach { item ->
                Surface(
                  modifier =
                    Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(12.dp))
                      .clickable { onSelectHistoryRecord(item) },
                  shape = RoundedCornerShape(12.dp),
                  color = NightIndigoBg,
                  border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = "${item.patientName} • ${item.title}",
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text =
                          "${item.totalDoses} sesiones" +
                            (if (item.validDays > 0) " (${item.validDays} días)" else "") +
                            " • ID #${item.rxId}",
                        color = MutedLavender,
                        fontSize = 11.sp,
                      )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text = "Ver QR →",
                      color = MoonGold,
                      fontSize = 11.5.sp,
                      fontWeight = FontWeight.Black,
                      maxLines = 1,
                      softWrap = false,
                    )
                  }
                }
              }
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(24.dp)) }
    }
  }

  if (showClientPicker) {
    var clientSearch by remember { mutableStateOf("") }
    val filtered = remember(clients, clientSearch) { clients.filter { it.matchesQuery(clientSearch) } }
    AlertDialog(
      onDismissRequest = { showClientPicker = false },
      containerColor = DeepNightCard,
      titleContentColor = MoonGold,
      title = { Text("Elegir consultante", fontWeight = FontWeight.Black) },
      text = {
        Column(
          modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = clientSearch,
            onValueChange = { clientSearch = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            placeholder = { Text("Nombre, cédula o teléfono...", fontSize = 12.sp, color = MutedLavender) },
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = MoonGold,
                unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                focusedContainerColor = NightIndigoBg,
                unfocusedContainerColor = NightIndigoBg,
                cursorColor = MoonGold,
              ),
          )
          LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(filtered, key = { it.id }) { c ->
              Surface(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                      onSelectClient(c)
                      patientName = c.fullName
                      showClientPicker = false
                    },
                shape = RoundedCornerShape(10.dp),
                color = SlateCardSurface,
                border =
                  BorderStroke(
                    1.dp,
                    if (c.lightSensitivityEpilepsy) RecordCoral else Color.White.copy(alpha = 0.14f),
                  ),
              ) {
                Column(modifier = Modifier.padding(10.dp)) {
                  Text(c.fullName, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                  val meta =
                    listOfNotNull(
                      c.cedula.takeIf { it.isNotBlank() }?.let { "CI: $it" },
                      c.phone.takeIf { it.isNotBlank() }?.let { "Tel: $it" },
                    ).joinToString(" • ")
                  if (meta.isNotBlank()) {
                    Text(meta, color = MutedLavender, fontSize = 11.sp)
                  }
                  if (c.lightSensitivityEpilepsy) {
                    Text(
                      text = "⚠️ Alerta: luz / epilepsia",
                      color = Color(0xFFFFB4AB),
                      fontSize = 10.5.sp,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                }
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showClientPicker = false }) {
          Text("Cerrar", color = MoonGoldWarm)
        }
      },
    )
  }

  if (showLightAlertConfirm && selectedClient != null) {
    AlertDialog(
      onDismissRequest = { showLightAlertConfirm = false },
      containerColor = DeepNightCard,
      titleContentColor = RecordCoral,
      textContentColor = CreamText,
      title = { Text("⚠️ Alerta de luz / epilepsia", fontWeight = FontWeight.Black) },
      text = {
        Text(
          "La ficha de «${selectedClient.fullName}» indica sensibilidad a luces parpadeantes o epilepsia.\n\nAsegúrate de indicar que realice la sesión con los ojos cerrados o únicamente escuchando el audio suave. ¿Deseas generar la guía QR de todos modos?"
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showLightAlertConfirm = false
            onSaveTherapistProfile(therapistName, therapistWhatsapp)
            onGeneratePlan(
              draftSeed.copy(
                patientName = patientName.trim(),
                therapistName = therapistName.trim(),
                therapistWhatsapp = therapistWhatsapp.trim(),
                title = title.trim().ifEmpty { draftSeed.title },
                mantraTitle = mantraTitle.trim(),
                mantraText = mantraText.trim(),
                guidanceNote = guidanceNote.trim(),
                totalDoses = totalDoses,
                validDays = validDays,
              )
            )
          },
          colors = ButtonDefaults.buttonColors(containerColor = RecordCoral),
        ) {
          Text("Sí, generar QR", color = Color.White, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showLightAlertConfirm = false }) {
          Text("Revisar protocolo", color = MoonGoldWarm)
        }
      },
    )
  }

  // Modal: Show Generated QR + WhatsApp Share
  if (!latestIssuedCode.isNullOrBlank() && issuedBitmap != null) {
    val rec = latestIssuedRecord
    Dialog(onDismissRequest = onClearIssuedModal) {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color.White,
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "✅ GUÍA DIARIA LISTA PARA EL CONSULTANTE",
            color = Color(0xFF111111),
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
          )
          if (rec != null) {
            Text(
              text = "${rec.patientName} • ${rec.title} (${rec.totalDoses} sesiones)",
              color = Color(0xFF374151),
              fontSize = 12.5.sp,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center,
            )
          }

          Surface(
            modifier =
              Modifier
                .size(220.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable { showFullscreenQr = true },
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            border = BorderStroke(2.dp, Color(0xFF111111)),
          ) {
            Image(
              bitmap = issuedBitmap!!,
              contentDescription = "Código QR del plan terapéutico",
              filterQuality = FilterQuality.None,
              modifier = Modifier.fillMaxSize().padding(10.dp).testTag("img_rx_generated_qr"),
            )
          }

          Text(
            text = "1. Pide al consultante escanear este QR desde su app.\n2. También puedes enviarle el mensaje con el código directo a su WhatsApp.",
            color = Color(0xFF4B5563),
            fontSize = 11.5.sp,
            lineHeight = 16.sp,
            textAlign = TextAlign.Center,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = {
                clipboardManager.setText(AnnotatedString(latestIssuedCode))
              },
              modifier = Modifier.weight(1f).heightIn(min = 48.dp),
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, HealingGreenDarkStart),
            ) {
              Icon(
                Icons.Rounded.ContentCopy,
                contentDescription = null,
                tint = HealingGreenDarkStart,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "Copiar",
                color = HealingGreenDarkStart,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
              )
            }

            Button(
              onClick = {
                whatsAppPhoneDraft = latestIssuedClientPhone
                showWhatsAppConfirm = true
              },
              modifier = Modifier.weight(1.3f).heightIn(min = 48.dp).testTag("btn_rx_enviar_whatsapp"),
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
            ) {
              Icon(Icons.Rounded.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "WhatsApp",
                color = Color.White,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            TextButton(onClick = { showFullscreenQr = true }) {
              Text(
                text = "🔍 Ampliar QR",
                color = HealingGreenDarkStart,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
              )
            }
            TextButton(onClick = onClearIssuedModal) {
              Text(
                text = "Cerrar",
                color = Color(0xFF374151),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
              )
            }
          }
        }
      }
    }

    if (showWhatsAppConfirm) {
      val recipientName = rec?.patientName?.takeIf { it.isNotBlank() } ?: patientName.ifBlank { "Consultante" }
      val pTherapist = therapistName.ifBlank { "Tu Naturópata" }
      val pTitle = rec?.title ?: title
      val pDoses = rec?.totalDoses ?: totalDoses
      val pValidDays = rec?.validDays ?: validDays
      val pDateMs = rec?.createdAtMs ?: System.currentTimeMillis()
      val formattedDate =
        remember(pDateMs) {
          SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(pDateMs))
        }
      val validityLine =
        if (pValidDays > 0) "$pValidDays días" else "Sin vencimiento (por sesiones)"
      val pMantraLine =
        when {
          mantraText.isNotBlank() -> "“${mantraText.trim()}”"
          mantraTitle.isNotBlank() -> mantraTitle.trim()
          else -> ""
        }
      val shareMsg =
        buildString {
          appendLine("☀️ *INTI CHAKRAS — Tu Guía Diaria Personalizada*")
          appendLine()
          appendLine("• *Terapeuta:* $pTherapist")
          appendLine("• *Consultante:* $recipientName")
          appendLine("• *Tratamiento:* $pTitle")
          appendLine("• *Sesiones activadas:* $pDoses sesiones")
          appendLine("• *Vigencia:* $validityLine")
          appendLine("• *Fecha de envío:* $formattedDate")
          if (pMantraLine.isNotBlank()) {
            appendLine("• *Mantra sugerido:* $pMantraLine")
          }
          if (guidanceNote.isNotBlank()) {
            appendLine("• *Indicaciones:* ${guidanceNote.trim()}")
          }
          if (latestIssuedClientSafetyNote.isNotBlank()) {
            appendLine("• *⚠️ Cuidados:* $latestIssuedClientSafetyNote")
          }
          if (therapistWhatsapp.isNotBlank()) {
            appendLine("• *Contacto terapeuta:* ${therapistWhatsapp.trim()}")
          }
          appendLine()
          appendLine("📲 Guarda este mensaje o copia el código de abajo para activar tu guía diaria en *INTI CHAKRAS*:")
          appendLine()
          append(latestIssuedCode)
        }
      val normalizedWaPhone = normalizeWhatsAppPhone(whatsAppPhoneDraft)
      val hasValidPhone = normalizedWaPhone.length >= 8

      AlertDialog(
        onDismissRequest = { showWhatsAppConfirm = false },
        containerColor = DeepNightCard,
        titleContentColor = MoonGoldWarm,
        textContentColor = CreamText,
        title = { Text("Confirmar envío por WhatsApp", fontWeight = FontWeight.Black) },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text =
                if (hasValidPhone) {
                  "¿Abrir el chat de WhatsApp de «$recipientName» con la guía lista para enviar?"
                } else {
                  "Confirma el número de WhatsApp de «$recipientName» con código de país (ej. 593991234567) o usa «Otras apps»."
                },
              fontSize = 13.sp,
              lineHeight = 18.sp,
            )
            OutlinedTextField(
              value = whatsAppPhoneDraft,
              onValueChange = { whatsAppPhoneDraft = it },
              label = { Text("Teléfono / WhatsApp del consultante") },
              placeholder = { Text("Ej. 593991234567") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
              modifier = Modifier.fillMaxWidth().testTag("input_rx_whatsapp_phone"),
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = SuccessEmerald,
                  unfocusedBorderColor = MutedLavender.copy(alpha = 0.45f),
                  focusedTextColor = CreamText,
                  unfocusedTextColor = CreamText,
                  focusedLabelColor = SuccessEmerald,
                  unfocusedLabelColor = MutedLavender,
                  cursorColor = SuccessEmerald,
                ),
            )
            if (hasValidPhone) {
              Text(
                text = "Se abrirá +$normalizedWaPhone. Solo pulsa Enviar dentro de WhatsApp.",
                color = SuccessEmerald,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
              )
            }
            TextButton(
              onClick = {
                showWhatsAppConfirm = false
                val intent =
                  Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareMsg)
                  }
                context.startActivity(Intent.createChooser(intent, "Enviar Guía al Consultante"))
              },
              modifier = Modifier.align(Alignment.Start).heightIn(min = 48.dp).testTag("btn_rx_share_other_apps"),
            ) {
              Text("Compartir por otras apps o sin número", color = MoonGoldWarm, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
          }
        },
        confirmButton = {
          Button(
            onClick = {
              if (!hasValidPhone) {
                Toast.makeText(
                  context,
                  "Ingresa un número válido o usa «Compartir por otras apps».",
                  Toast.LENGTH_SHORT,
                ).show()
                return@Button
              }
              showWhatsAppConfirm = false
              val uri = Uri.parse("https://wa.me/$normalizedWaPhone?text=${Uri.encode(shareMsg)}")
              val waIntent = Intent(Intent.ACTION_VIEW, uri)
              runCatching { context.startActivity(waIntent) }
                .onFailure {
                  Toast.makeText(
                    context,
                    "No se pudo abrir WhatsApp directo. Abriendo opciones de compartir…",
                    Toast.LENGTH_SHORT,
                  ).show()
                  val fallbackIntent =
                    Intent(Intent.ACTION_SEND).apply {
                      type = "text/plain"
                      putExtra(Intent.EXTRA_TEXT, shareMsg)
                    }
                  context.startActivity(
                    Intent.createChooser(fallbackIntent, "Enviar Guía al Consultante")
                  )
                }
            },
            enabled = hasValidPhone,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
            modifier = Modifier.heightIn(min = 48.dp).testTag("btn_rx_confirm_whatsapp_direct"),
          ) {
            Text("Abrir WhatsApp", color = Color.White, fontWeight = FontWeight.Bold)
          }
        },
        dismissButton = {
          TextButton(
            onClick = { showWhatsAppConfirm = false },
            modifier = Modifier.heightIn(min = 48.dp),
          ) {
            Text("Cancelar", color = MutedLavender)
          }
        },
      )
    }
  }

  if (showFullscreenQr && issuedBitmap != null) {
    Dialog(
      onDismissRequest = { showFullscreenQr = false },
      properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
      Surface(
        modifier = Modifier.fillMaxSize().clickable { showFullscreenQr = false },
        color = Color.White,
      ) {
        Column(
          modifier = Modifier.fillMaxSize().padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Text(
            text = "Escanea este QR en el celular del consultante",
            color = Color.Black,
            fontSize = 17.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(16.dp))
          Image(
            bitmap = issuedBitmap!!,
            contentDescription = "QR ampliado del plan terapéutico",
            filterQuality = FilterQuality.None,
            modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
          )
          Spacer(modifier = Modifier.height(16.dp))
          Button(
            onClick = { showFullscreenQr = false },
            colors = ButtonDefaults.buttonColors(containerColor = DeepNightCard),
          ) {
            Text("Cerrar vista grande", color = Color.White, fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }

  // Quick Treatment Picker Dialog
  if (showQuickPicker) {
    AlertDialog(
      onDismissRequest = { showQuickPicker = false },
      containerColor = DeepNightCard,
      titleContentColor = MoonGold,
      title = { Text("⚡ Elegir protocolo base", fontWeight = FontWeight.Black) },
      text = {
        LazyColumn(
          modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(QuickTreatmentCatalog.all, key = { it.id }) { qt ->
            Surface(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable {
                    onLoadQuickTreatmentIntoDraft(qt)
                    showQuickPicker = false
                  },
              shape = RoundedCornerShape(12.dp),
              color = NightIndigoBg,
              border = BorderStroke(1.dp, qt.accentColor.copy(alpha = 0.55f)),
            ) {
              Column(modifier = Modifier.padding(10.dp)) {
                Text(
                  text = "${qt.emoji} #${qt.number} ${qt.title}",
                  color = Color.White,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "${qt.hzBadge} • ${qt.soundBadge} • ${qt.durationBadge}",
                  color = MoonGoldWarm,
                  fontSize = 11.sp,
                )
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showQuickPicker = false }) {
          Text("Cerrar", color = MoonGoldWarm, fontWeight = FontWeight.Bold)
        }
      },
    )
  }

  // Pack Recharge Dialog
  if (showRechargeDialog) {
    PackRechargeDialog(
      deviceCode = deviceCode,
      currentCredits = packSummary.creditsRemaining,
      feedback = packFeedback,
      onRedeemCode = onRedeemPackCode,
      onClearFeedback = onClearPackFeedback,
      onDismiss = {
        onClearPackFeedback()
        showRechargeDialog = false
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PackRechargeDialog(
  deviceCode: String,
  currentCredits: Int,
  feedback: Pair<Boolean, String>?,
  onRedeemCode: (String) -> Unit,
  onClearFeedback: () -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current
  var selectedPack by remember { mutableStateOf(PackOption.PACK_25) }
  var packCodeInput by remember { mutableStateOf("") }
  val packChoices = remember {
    listOf(PackOption.PACK_15, PackOption.PACK_25, PackOption.PACK_50, PackOption.PACK_150)
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Color.White,
    titleContentColor = Color(0xFF111111),
    title = {
      Column {
        Text("🌿 Recargar Pack de Guías", fontWeight = FontWeight.Black, fontSize = 17.sp)
        Text(
          text = "Saldo actual: $currentCredits guías • ID: $deviceCode",
          color = Color(0xFF4B5563),
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
        )
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "1. Elige un pack y solicítalo por WhatsApp:",
          fontSize = 12.5.sp,
          fontWeight = FontWeight.Bold,
          color = Color(0xFF111111),
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          packChoices.forEach { opt ->
            val selected = selectedPack == opt
            Surface(
              modifier =
                Modifier
                  .minimumInteractiveComponentSize()
                  .clip(CircleShape)
                  .clickable { selectedPack = opt },
              shape = CircleShape,
              color = if (selected) DeepNightCard else Color(0xFFF3F4F6),
              border =
                BorderStroke(
                  1.2.dp,
                  if (selected) MoonGold else Color(0xFFD1D5DB),
                ),
            ) {
              Text(
                text = "+${opt.treatmentsCount}",
                color = if (selected) MoonGold else Color(0xFF111111),
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
              )
            }
          }
        }
        Text(
          text = selectedPack.label,
          color = HealingGreenDarkStart,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
        )

        Button(
          onClick = {
            val msg =
              "Hola, quiero recargar un *Pack de Guías para Consultantes* en INTI CHAKRAS.\n" +
                "• Mi código de teléfono: $deviceCode\n" +
                "• Pack elegido: ${selectedPack.label}\n" +
                "Por favor envíame los datos para activar la recarga."
            val uri =
              Uri.parse(
                "https://wa.me/${LicenseManager.WHATSAPP_NUMBER_INTL}?text=${Uri.encode(msg)}"
              )
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
          },
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
          shape = RoundedCornerShape(10.dp),
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
        ) {
          Text(
            text = "📲 Pedir Pack por WhatsApp",
            color = Color.White,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            softWrap = false,
          )
        }

        HorizontalDivider(color = Color(0xFFE5E7EB))

        Text(
          text = "2. Pega tu código de recarga:",
          fontSize = 12.5.sp,
          fontWeight = FontWeight.Bold,
          color = Color(0xFF111111),
        )
        OutlinedTextField(
          value = packCodeInput,
          onValueChange = {
            packCodeInput = it.uppercase()
            onClearFeedback()
          },
          modifier = Modifier.fillMaxWidth().testTag("input_codigo_pack"),
          placeholder = { Text("XXXX-XXXX-XXXX-XXXX") },
          singleLine = true,
          trailingIcon = {
            IconButton(
              onClick = {
                val clip = clipboardManager.getText()?.text?.trim().orEmpty()
                if (clip.isNotEmpty()) {
                  packCodeInput = clip.uppercase()
                  onClearFeedback()
                }
              }
            ) {
              Icon(Icons.Rounded.ContentPaste, contentDescription = "Pegar código", tint = HealingGreenDarkStart)
            }
          },
        )

        feedback?.let { (ok, msg) ->
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (ok) Color(0xFFDCFCE7) else Color(0xFFFEE2E2),
          ) {
            Text(
              text = msg,
              color = if (ok) Color(0xFF14532D) else Color(0xFF7F1D1D),
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(9.dp),
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onRedeemCode(packCodeInput) },
        enabled = packCodeInput.trim().length >= 16,
        colors = ButtonDefaults.buttonColors(containerColor = DeepNightCard),
      ) {
        Text("ACTIVAR PACK", color = MoonGold, fontWeight = FontWeight.Black)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cerrar", color = Color(0xFF4B5563), fontWeight = FontWeight.Bold)
      }
    },
  )
}

@Composable
private fun DarkField(
  value: String,
  onValueChange: (String) -> Unit,
  label: String,
  placeholder: String,
  singleLine: Boolean = true,
  maxLines: Int = 1,
  keyboardType: KeyboardType = KeyboardType.Text,
  testTag: String,
) {
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    modifier = Modifier.fillMaxWidth().testTag(testTag),
    label = { Text(label, fontSize = 11.5.sp) },
    placeholder = { Text(placeholder, color = MutedLavender.copy(alpha = 0.65f)) },
    singleLine = singleLine,
    maxLines = maxLines,
    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
    colors =
      OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedBorderColor = MoonGold,
        unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
        focusedLabelColor = MoonGoldWarm,
        unfocusedLabelColor = MutedLavender,
        cursorColor = MoonGold,
      ),
  )
}

@Composable
private fun PlanSourceTabCard(
  modifier: Modifier = Modifier,
  emoji: String,
  label: String,
  accent: Color,
  highlighted: Boolean,
  flashAlpha: Float = 1f,
  testTag: String,
  onClick: () -> Unit,
) {
  val bgColor =
    if (highlighted) lerp(accent.copy(alpha = 0.16f), accent.copy(alpha = 0.72f), flashAlpha)
    else NightIndigoBg
  val borderColor =
    if (highlighted) lerp(accent.copy(alpha = 0.35f), Color.White, flashAlpha)
    else accent.copy(alpha = 0.45f)

  Surface(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onClick)
        .testTag(testTag),
    shape = RoundedCornerShape(12.dp),
    color = bgColor,
    border = BorderStroke(if (highlighted) 2.5.dp else 1.dp, borderColor),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 9.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        Text(text = emoji, fontSize = 13.sp)
        Text(
          text = if (highlighted) "ACTIVO" else "Elegir",
          color = if (highlighted) Color.White else MutedLavender,
          fontSize = 9.5.sp,
          fontWeight = FontWeight.Black,
          letterSpacing = 0.6.sp,
          maxLines = 1,
          softWrap = false,
        )
        if (highlighted) {
          FlashingActiveDot(color = Color.White, flash = flashAlpha, size = 7.dp)
        }
      }
      Text(
        text = label,
        color = if (highlighted) Color.White else accent,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Black,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
      )
    }
  }
}

private fun normalizeWhatsAppPhone(raw: String): String {
  var digits = raw.filter { it.isDigit() }
  if (digits.startsWith("00")) {
    digits = digits.drop(2)
  }
  return when {
    digits.length == 10 && digits.startsWith("09") -> "593${digits.drop(1)}"
    digits.length == 9 && digits.startsWith("9") -> "593$digits"
    else -> digits
  }
}

