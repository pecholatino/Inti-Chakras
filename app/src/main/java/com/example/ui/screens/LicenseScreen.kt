package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.licensing.EffectiveTier
import com.example.licensing.LicenseDuration
import com.example.licensing.LicenseManager
import com.example.licensing.LicensePlan
import com.example.licensing.LicenseStatus
import com.example.licensing.PackOption
import com.example.licensing.UpdateCheckResult
import com.example.ui.components.IntiChakrasCompactHeader
import com.example.ui.theme.DeepNightCard
import com.example.ui.theme.HealingGreenDarkEnd
import com.example.ui.theme.HealingGreenDarkStart
import com.example.ui.theme.HealingMintEnd
import com.example.ui.theme.HealingMintStart
import com.example.ui.theme.HealingSageStart
import com.example.ui.theme.HealingSageText
import com.example.ui.theme.MoonGold
import com.example.ui.theme.MoonGoldWarm
import com.example.ui.theme.MutedLavender
import com.example.ui.theme.NightIndigoBg
import com.example.ui.theme.RecordCoral
import com.example.ui.theme.SuccessEmerald

private enum class LicenseSubScreen {
  MENU,
  PACKS,
  LICENSE,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LicenseScreen(
  licenseStatus: LicenseStatus,
  therapistCreditsRemaining: Int = 0,
  deviceCode: String = "",
  packFeedback: Pair<Boolean, String>? = null,
  activationFeedback: Pair<Boolean, String>?,
  updateResult: UpdateCheckResult,
  initialSelectedPlan: LicensePlan = LicensePlan.PRO,
  onActivateCode: (String) -> Unit,
  onCheckUpdates: () -> Unit,
  onClearFeedback: () -> Unit,
  onRedeemCode: (String) -> Unit = {},
  onClearPackFeedback: () -> Unit = {},
  onOpenPackRecharge: (() -> Unit)? = null,
  onBack: () -> Unit,
) {
  var subScreen by remember { mutableStateOf(LicenseSubScreen.MENU) }

  val handleBack: () -> Unit = {
    when (subScreen) {
      LicenseSubScreen.MENU -> onBack()
      LicenseSubScreen.PACKS -> {
        onClearPackFeedback()
        subScreen = LicenseSubScreen.MENU
      }
      LicenseSubScreen.LICENSE -> {
        onClearFeedback()
        subScreen = LicenseSubScreen.MENU
      }
    }
  }

  BackHandler(onBack = handleBack)

  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current
  val effectiveDeviceCode = licenseStatus.deviceCode.ifBlank { deviceCode }

  var selectedPlan by remember(initialSelectedPlan) { mutableStateOf(initialSelectedPlan) }
  var selectedDuration by remember { mutableStateOf(LicenseDuration.DAYS_90) }
  var codeInput by remember { mutableStateOf("") }
  var packCodeInput by remember { mutableStateOf("") }
  var selectedPack by remember { mutableStateOf(PackOption.PACK_25) }
  var copiedDeviceId by remember { mutableStateOf(false) }
  var showSurveyDialog by remember { mutableStateOf(false) }
  var surveyStars by remember { mutableStateOf(5) }
  var surveySession by remember { mutableStateOf("🌈 7 Chakras / Solfeggio") }
  var surveyComment by remember { mutableStateOf("") }

  val packChoices = remember {
    listOf(PackOption.PACK_15, PackOption.PACK_25, PackOption.PACK_50, PackOption.PACK_150)
  }

  val durationOptions = remember {
    listOf(
      LicenseDuration.DAYS_30,
      LicenseDuration.DAYS_90,
      LicenseDuration.DAYS_365,
      LicenseDuration.LIFETIME,
    )
  }

  val statusColor =
    when (licenseStatus.tier) {
      EffectiveTier.EXPIRED -> RecordCoral
      EffectiveTier.TRIAL_PRO -> MoonGoldWarm
      EffectiveTier.PAID_BASIC -> HealingGreenDarkEnd
      EffectiveTier.PAID_PRO -> SuccessEmerald
    }

  val statusHeadline =
    when (licenseStatus.tier) {
      EffectiveTier.EXPIRED -> "Tu prueba gratuita de 7 días terminó"
      EffectiveTier.TRIAL_PRO ->
        if (licenseStatus.daysRemaining <= 1) "Último día de tu prueba gratis"
        else "Prueba gratis activa • ${licenseStatus.daysRemaining} días restantes"
      EffectiveTier.PAID_BASIC ->
        if (licenseStatus.isLifetime) "Plan Básico activo • Permanente"
        else "Plan Básico activo • ${licenseStatus.daysRemaining} días restantes"
      EffectiveTier.PAID_PRO ->
        if (licenseStatus.isLifetime) "Plan PRO activo • Permanente"
        else "Plan PRO activo • ${licenseStatus.daysRemaining} días restantes"
    }

  val statusSubtext =
    when (licenseStatus.tier) {
      EffectiveTier.EXPIRED ->
        "Tus mantras y audios grabados siguen guardados en tu teléfono. Elige un plan y pide tu código por WhatsApp para seguir usando INTI CHAKRAS."
      EffectiveTier.TRIAL_PRO ->
        "Tienes todas las funciones desbloqueadas durante 7 días. Cuando quieras, activa tu Plan Básico o PRO sin perder tus grabaciones."
      EffectiveTier.PAID_BASIC ->
        "Tienes los 7 Chakras, 10 tratamientos rápidos, 174/285 Hz, luz sincronizada, binaural/8D, música y Tuta Killa. Si quieres el Asistente Terapéutico IA y grabar tu propia voz en mantras, sube a Plan PRO."
      EffectiveTier.PAID_PRO ->
        "Tienes acceso completo: Asistente Terapéutico IA, grabar tu voz en mantras, 10 tratamientos rápidos, 7 Chakras, Solfeggio, Tuta Killa y actualizaciones."
    }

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
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      IntiChakrasCompactHeader()

      Surface(
        modifier =
          Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = handleBack)
            .testTag("btn_licencia_retornar"),
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.55f)),
      ) {
        Box(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text =
              if (subScreen == LicenseSubScreen.MENU) "← VOLVER A PORTADA"
              else "← VOLVER A PLANES",
            color = MoonGoldWarm,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      when (subScreen) {
        LicenseSubScreen.MENU -> {
          // Big status card (WITHOUT inner device code box)
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = DeepNightCard,
            border = BorderStroke(1.5.dp, statusColor.copy(alpha = 0.7f)),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Surface(shape = CircleShape, color = statusColor.copy(alpha = 0.18f)) {
                Text(
                  text = statusHeadline,
                  color = statusColor,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Black,
                  textAlign = TextAlign.Center,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
              }
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = statusSubtext,
                color = Color(0xFFE8EAF6),
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center,
              )

              if (
                licenseStatus.tier == EffectiveTier.TRIAL_PRO ||
                licenseStatus.tier == EffectiveTier.EXPIRED
              ) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                  onClick = { showSurveyDialog = true },
                  modifier =
                    Modifier
                      .fillMaxWidth()
                      .minimumInteractiveComponentSize()
                      .testTag("btn_encuesta_3_dias"),
                  shape = RoundedCornerShape(12.dp),
                  border = BorderStroke(1.dp, MoonGold.copy(alpha = 0.65f)),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.CardGiftcard,
                    contentDescription = null,
                    tint = MoonGold,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "🎁 Califica en 10 seg y gana +3 días gratis",
                    color = MoonGold,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                  )
                }
              }
            }
          }

          // Two stacked tabs with identical luminous light-green styling so they stand out as choices
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = "ELIGE UNA OPCIÓN PARA CONTINUAR",
              color = MoonGoldWarm.copy(alpha = 0.85f),
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.8.sp,
              textAlign = TextAlign.Center,
              modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
            )

            PlanNavTabButton(
              text = "Adquirir packs para usuarios",
              testTag = "tab_recargar_packs",
              onClick = {
                onClearPackFeedback()
                onOpenPackRecharge?.invoke()
                subScreen = LicenseSubScreen.PACKS
              },
            )

            PlanNavTabButton(
              text = "Adquirir activación PRO",
              testTag = "tab_activar_licencia",
              onClick = {
                onClearFeedback()
                subScreen = LicenseSubScreen.LICENSE
              },
            )
          }

          // App Update Checker Card
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = DeepNightCard,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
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
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Versión instalada: v${BuildConfig.VERSION_NAME}",
                    color = Color.White,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "Al actualizar conservas tu licencia y grabaciones.",
                    color = MutedLavender,
                    fontSize = 11.sp,
                  )
                }

                OutlinedButton(
                  onClick = onCheckUpdates,
                  enabled = updateResult !is UpdateCheckResult.Checking,
                  shape = RoundedCornerShape(10.dp),
                  border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.6f)),
                  modifier =
                    Modifier
                      .minimumInteractiveComponentSize()
                      .testTag("btn_buscar_actualizacion"),
                ) {
                  if (updateResult is UpdateCheckResult.Checking) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(16.dp),
                      strokeWidth = 2.dp,
                      color = MoonGoldWarm,
                    )
                  } else {
                    Icon(
                      imageVector = Icons.Rounded.SystemUpdate,
                      contentDescription = null,
                      tint = MoonGoldWarm,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "Actualizar",
                    color = MoonGoldWarm,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }

              when (updateResult) {
                is UpdateCheckResult.UpToDate -> {
                  Text(
                    text = "✅ Ya tienes la última versión (v${updateResult.currentVersionName}).",
                    color = Color(0xFF86EFAC),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
                is UpdateCheckResult.UpdateAvailable -> {
                  Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = SuccessEmerald.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, SuccessEmerald.copy(alpha = 0.6f)),
                  ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                      Text(
                        text = "🎉 ¡Nueva versión v${updateResult.versionName} disponible!",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                      )
                      Spacer(modifier = Modifier.height(3.dp))
                      Text(
                        text = updateResult.notes,
                        color = Color(0xFFD1FAE5),
                        fontSize = 11.5.sp,
                      )
                      Spacer(modifier = Modifier.height(8.dp))
                      Button(
                        onClick = {
                          context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(updateResult.apkUrl))
                          )
                        },
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessEmerald),
                      ) {
                        Text(
                          text = "⬇️ Descargar nueva APK",
                          color = Color.White,
                          fontWeight = FontWeight.Black,
                        )
                      }
                    }
                  }
                }
                is UpdateCheckResult.Error -> {
                  Text(
                    text = updateResult.message,
                    color = Color(0xFFFCA5A5),
                    fontSize = 12.sp,
                  )
                }
                else -> Unit
              }
            }
          }
        }

        LicenseSubScreen.PACKS -> {
          // Only Device Code card at the top (no big status card)
          DeviceCodeCard(
            deviceCode = effectiveDeviceCode,
            copied = copiedDeviceId,
            onCopy = {
              clipboardManager.setText(AnnotatedString(effectiveDeviceCode))
              copiedDeviceId = true
            },
          )

          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = Color.White,
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = "Adquirir packs para usuarios",
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFF111111),
              )
              Text(
                text = "Saldo actual: $therapistCreditsRemaining usuarios",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF4B5563),
              )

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
                    "Hola, quiero adquirir un *Pack para usuarios* en INTI CHAKRAS.\n" +
                      "• Mi código de teléfono: $effectiveDeviceCode\n" +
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
                  onClearPackFeedback()
                },
                modifier = Modifier.fillMaxWidth().testTag("input_codigo_pack"),
                placeholder = { Text("XXXX-XXXX-XXXX-XXXX") },
                singleLine = true,
                colors =
                  OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color(0xFF111111),
                    unfocusedTextColor = Color(0xFF111111),
                    focusedBorderColor = HealingGreenDarkStart,
                    unfocusedBorderColor = Color(0xFFCCCCCC),
                  ),
              )

              packFeedback?.let { (ok, msg) ->
                Surface(
                  modifier = Modifier.fillMaxWidth(),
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

              Spacer(modifier = Modifier.height(2.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                OutlinedButton(
                  onClick = {
                    val clip = clipboardManager.getText()?.text?.trim().orEmpty()
                    if (clip.isNotEmpty()) {
                      packCodeInput = clip.uppercase()
                      onClearPackFeedback()
                    }
                  },
                  modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_pegar_codigo_pack"),
                  shape = RoundedCornerShape(10.dp),
                  border = BorderStroke(1.2.dp, HealingGreenDarkStart),
                  contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.ContentPaste,
                    contentDescription = null,
                    tint = HealingGreenDarkStart,
                    modifier = Modifier.size(14.dp),
                  )
                  Spacer(modifier = Modifier.width(3.dp))
                  Text(
                    text = "Pegar",
                    color = HealingGreenDarkStart,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    softWrap = false,
                  )
                }

                Button(
                  onClick = { onRedeemCode(packCodeInput) },
                  enabled = packCodeInput.trim().length >= 16,
                  modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_activar_codigo_pack"),
                  shape = RoundedCornerShape(10.dp),
                  contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = HealingGreenDarkStart,
                      contentColor = Color.White,
                      disabledContainerColor = Color(0xFFE5E7EB),
                      disabledContentColor = Color(0xFF4B5563),
                    ),
                ) {
                  Text(
                    text = "Activar",
                    fontWeight = FontWeight.Black,
                    fontSize = 12.sp,
                    maxLines = 1,
                    softWrap = false,
                  )
                }

                OutlinedButton(
                  onClick = handleBack,
                  modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_cerrar_codigo_pack"),
                  shape = RoundedCornerShape(10.dp),
                  border = BorderStroke(1.2.dp, Color(0xFF9CA3AF)),
                  contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                ) {
                  Text(
                    text = "Cerrar",
                    color = Color(0xFF374151),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    softWrap = false,
                  )
                }
              }
            }
          }
        }

        LicenseSubScreen.LICENSE -> {
          // Only Device Code card at the top (no big status card)
          DeviceCodeCard(
            deviceCode = effectiveDeviceCode,
            copied = copiedDeviceId,
            onCopy = {
              clipboardManager.setText(AnnotatedString(effectiveDeviceCode))
              copiedDeviceId = true
            },
          )

          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = Color.White,
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = "1. Elige tu plan y pide tu código",
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFF111111),
              )

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                PlanOptionBox(
                  modifier = Modifier.weight(1f),
                  title = "Plan Básico",
                  desc = "10 tratamientos rápidos + Chakras + luz + binaural/8D + música + Tuta Killa (sin IA ni grabar voz)",
                  selected = selectedPlan == LicensePlan.BASIC,
                  accentColor = HealingGreenDarkEnd,
                  testTag = "plan_opt_basico",
                  onClick = { selectedPlan = LicensePlan.BASIC },
                )
                PlanOptionBox(
                  modifier = Modifier.weight(1f),
                  title = "👑 Plan PRO",
                  desc = "Todo incluido + Asistente Terapéutico IA + grabar tu propia voz en mantras y mejoras",
                  selected = selectedPlan == LicensePlan.PRO,
                  accentColor = SuccessEmerald,
                  testTag = "plan_opt_pro",
                  onClick = { selectedPlan = LicensePlan.PRO },
                )
              }

              FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                durationOptions.forEach { dur ->
                  val isSelected = selectedDuration == dur
                  Surface(
                    modifier =
                      Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable { selectedDuration = dur },
                    shape = CircleShape,
                    color = if (isSelected) DeepNightCard else Color(0xFFF3F4F6),
                    border =
                      if (isSelected) BorderStroke(1.5.dp, MoonGoldWarm)
                      else BorderStroke(1.dp, Color(0xFFD1D5DB)),
                  ) {
                    Text(
                      text = dur.label,
                      fontSize = 11.5.sp,
                      fontWeight = FontWeight.Bold,
                      color = if (isSelected) MoonGold else Color(0xFF374151),
                      modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                    )
                  }
                }
              }

              Button(
                onClick = {
                  val msg =
                    "Hola, quiero activar INTI CHAKRAS.\n" +
                      "• Código de teléfono: $effectiveDeviceCode\n" +
                      "• Plan elegido: ${selectedPlan.displayName}\n" +
                      "• Tiempo: ${selectedDuration.label}\n" +
                      "Por favor envíame los datos para transferencia."
                  val waUri =
                    Uri.parse(
                      "https://wa.me/${LicenseManager.WHATSAPP_NUMBER_INTL}?text=${Uri.encode(msg)}"
                    )
                  context.startActivity(Intent(Intent.ACTION_VIEW, waUri))
                },
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("btn_pedir_whatsapp"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
              ) {
                Text(
                  text = "📲 Pedir código por WhatsApp",
                  color = Color.White,
                  fontSize = 14.5.sp,
                  fontWeight = FontWeight.Black,
                )
              }
            }
          }

          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = Color.White,
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "2. Ingresa tu código de activación",
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFF111111),
              )

              OutlinedTextField(
                value = codeInput,
                onValueChange = {
                  codeInput = it.uppercase()
                  onClearFeedback()
                },
                modifier = Modifier.fillMaxWidth().testTag("input_codigo_activacion"),
                placeholder = { Text("XXXX-XXXX-XXXX-XXXX") },
                singleLine = true,
                colors =
                  OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color(0xFF111111),
                    unfocusedTextColor = Color(0xFF111111),
                    focusedBorderColor = HealingGreenDarkStart,
                    unfocusedBorderColor = Color(0xFFCCCCCC),
                  ),
              )

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                OutlinedButton(
                  onClick = {
                    val clip = clipboardManager.getText()?.text?.trim().orEmpty()
                    if (clip.isNotEmpty()) {
                      codeInput = clip.uppercase()
                      onClearFeedback()
                    }
                  },
                  modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_pegar_codigo"),
                  shape = RoundedCornerShape(10.dp),
                  border = BorderStroke(1.2.dp, HealingGreenDarkStart),
                  contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.ContentPaste,
                    contentDescription = null,
                    tint = HealingGreenDarkStart,
                    modifier = Modifier.size(14.dp),
                  )
                  Spacer(modifier = Modifier.width(3.dp))
                  Text(
                    text = "Pegar",
                    color = HealingGreenDarkStart,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                  )
                }

                Button(
                  onClick = { onActivateCode(codeInput) },
                  enabled = codeInput.trim().length >= 16,
                  modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_activar_codigo"),
                  shape = RoundedCornerShape(10.dp),
                  contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = HealingGreenDarkStart,
                      contentColor = Color.White,
                      disabledContainerColor = Color(0xFFE5E7EB),
                      disabledContentColor = Color(0xFF4B5563),
                    ),
                ) {
                  Text(
                    text = "Activar",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                  )
                }

                OutlinedButton(
                  onClick = handleBack,
                  modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_cerrar_codigo_licencia"),
                  shape = RoundedCornerShape(10.dp),
                  border = BorderStroke(1.2.dp, Color(0xFF9CA3AF)),
                  contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                ) {
                  Text(
                    text = "Cerrar",
                    color = Color(0xFF374151),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                  )
                }
              }

              activationFeedback?.let { (success, msg) ->
                Surface(
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(10.dp),
                  color = if (success) Color(0xFFDCFCE7) else Color(0xFFFEE2E2),
                  border =
                    BorderStroke(
                      1.dp,
                      if (success) SuccessEmerald else RecordCoral,
                    ),
                ) {
                  Text(
                    text = msg,
                    color = if (success) Color(0xFF14532D) else Color(0xFF7F1D1D),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(10.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showSurveyDialog) {
    val sessions = remember {
      listOf("🌈 7 Chakras / Solfeggio", "🕉️ Mantras", "🌙 Tuta Killa (Sueño)")
    }
    AlertDialog(
      onDismissRequest = { showSurveyDialog = false },
      containerColor = DeepNightCard,
      titleContentColor = MoonGold,
      textContentColor = Color(0xFFE8EAF6),
      title = {
        Text(
          text = "🎁 Gana +3 días gratis",
          fontWeight = FontWeight.Black,
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "1. ¿Qué calificación le das a INTI CHAKRAS?",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            (1..5).forEach { star ->
              val active = star <= surveyStars
              Surface(
                modifier =
                  Modifier
                    .minimumInteractiveComponentSize()
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable { surveyStars = star },
                shape = CircleShape,
                color = if (active) MoonGold.copy(alpha = 0.22f) else NightIndigoBg,
                border =
                  BorderStroke(1.dp, if (active) MoonGold else Color.White.copy(alpha = 0.2f)),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = "$star estrellas",
                    tint = if (active) MoonGold else Color.White.copy(alpha = 0.35f),
                    modifier = Modifier.size(24.dp),
                  )
                }
              }
            }
          }

          Text(
            text = "2. ¿Qué sesión usaste más?",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            sessions.forEach { label ->
              val chosen = surveySession == label
              Surface(
                modifier =
                  Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable { surveySession = label },
                shape = CircleShape,
                color = if (chosen) MoonGold else NightIndigoBg,
                border =
                  BorderStroke(1.dp, if (chosen) MoonGold else Color.White.copy(alpha = 0.25f)),
              ) {
                Text(
                  text = label,
                  color = if (chosen) DeepNightCard else Color.White,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
              }
            }
          }

          Text(
            text = "3. ¿Cómo te sentiste? (opcional)",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
          )
          OutlinedTextField(
            value = surveyComment,
            onValueChange = { surveyComment = it },
            placeholder = { Text("Ej. Dormí más rápido", color = MutedLavender) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = MoonGold,
                unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
              ),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            showSurveyDialog = false
            val commentText =
              if (surveyComment.isBlank()) "Sin comentario adicional" else surveyComment.trim()
            val msg =
              "🎁 ENCUESTA INTI CHAKRAS (+3 días gratis)\n" +
                "• Calificación: $surveyStars/5 ⭐\n" +
                "• Módulo más usado: $surveySession\n" +
                "• Experiencia: $commentText\n" +
                "• Código de teléfono: $effectiveDeviceCode\n" +
                "Por favor envíame mi código de regalo de 3 días."
            val waUri =
              Uri.parse(
                "https://wa.me/${LicenseManager.WHATSAPP_NUMBER_INTL}?text=${Uri.encode(msg)}"
              )
            context.startActivity(Intent(Intent.ACTION_VIEW, waUri))
          },
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
        ) {
          Text("Enviar por WhatsApp", color = Color.White, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showSurveyDialog = false }) {
          Text("Cancelar", color = MoonGoldWarm)
        }
      },
    )
  }
}

@Composable
private fun DeviceCodeCard(
  deviceCode: String,
  copied: Boolean,
  onCopy: () -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = DeepNightCard,
    border = BorderStroke(1.2.dp, MoonGoldWarm.copy(alpha = 0.5f)),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column {
        Text(
          text = "Tu código de teléfono:",
          color = MutedLavender,
          fontSize = 11.5.sp,
        )
        Text(
          text = deviceCode,
          color = MoonGold,
          fontSize = 18.sp,
          fontWeight = FontWeight.Black,
          letterSpacing = 1.5.sp,
          modifier = Modifier.testTag("txt_device_code"),
        )
      }
      OutlinedButton(
        onClick = onCopy,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.6f)),
        modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_copiar_device_code"),
      ) {
        Icon(
          imageVector = Icons.Rounded.ContentCopy,
          contentDescription = "Copiar código de teléfono",
          tint = MoonGoldWarm,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
          text = if (copied) "Copiado" else "Copiar",
          color = MoonGoldWarm,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

@Composable
private fun PlanNavTabButton(
  text: String,
  testTag: String,
  onClick: () -> Unit,
) {
  val mintBrush =
    Brush.horizontalGradient(
      colors = listOf(HealingMintStart, HealingMintEnd),
    )
  Surface(
    modifier =
      Modifier
        .fillMaxWidth()
        .heightIn(min = 56.dp)
        .clip(RoundedCornerShape(15.dp))
        .clickable(onClick = onClick)
        .testTag(testTag),
    shape = RoundedCornerShape(15.dp),
    color = Color.Transparent,
    shadowElevation = 5.dp,
    border = BorderStroke(1.8.dp, HealingSageStart),
  ) {
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .background(mintBrush)
          .padding(horizontal = 14.dp, vertical = 15.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Spacer(modifier = Modifier.size(18.dp))
      Text(
        text = text,
        color = HealingSageText,
        fontSize = 14.sp,
        fontWeight = FontWeight.Black,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
      )
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
        contentDescription = null,
        tint = HealingGreenDarkStart,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@Composable
private fun PlanOptionBox(
  modifier: Modifier = Modifier,
  title: String,
  desc: String,
  selected: Boolean,
  accentColor: Color,
  testTag: String,
  onClick: () -> Unit,
) {
  Surface(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onClick)
        .testTag(testTag),
    shape = RoundedCornerShape(12.dp),
    color = if (selected) accentColor.copy(alpha = 0.12f) else Color(0xFFF9FAFB),
    border =
      if (selected) BorderStroke(2.dp, accentColor)
      else BorderStroke(1.dp, Color(0xFFE5E7EB)),
  ) {
    Column(modifier = Modifier.padding(10.dp)) {
      Text(
        text = title,
        fontSize = 13.5.sp,
        fontWeight = FontWeight.Black,
        color = if (selected) accentColor else Color(0xFF111111),
      )
      Spacer(modifier = Modifier.height(3.dp))
      Text(
        text = desc,
        fontSize = 11.sp,
        lineHeight = 14.5.sp,
        color = Color(0xFF4B5563),
      )
    }
  }
}
