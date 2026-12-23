package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.licensing.EffectiveTier
import com.example.licensing.LicenseStatus
import com.example.model.ChakraCatalog
import com.example.ui.components.FlashingActiveDot
import com.example.ui.components.rememberActiveTabFlash
import com.example.ui.theme.CreamText
import com.example.ui.theme.MoonAmber
import com.example.ui.theme.MoonGold
import com.example.ui.theme.MoonGoldWarm
import com.example.ui.theme.NightIndigoBg
import com.example.ui.theme.RecordCoral
import com.example.ui.theme.SlateCardSurface
import com.example.ui.theme.SuccessEmerald

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PortadaScreen(
  licenseStatus: LicenseStatus,
  therapistCreditsRemaining: Int,
  totalAcquiredTreatments: Int = 0,
  savedClientsCount: Int = 0,
  hasWelcomeAudio: Boolean = false,
  hasClosingAudio: Boolean = false,
  lastVisitedTag: String? = null,
  onOpenVitalHarmony: () -> Unit,
  onOpenQuickTreatments: () -> Unit,
  onOpenTherapistAssistant: () -> Unit,
  onOpenPatientPlanGenerator: () -> Unit,
  onOpenClientRecords: () -> Unit,
  onOpenChakras: () -> Unit,
  onOpenMantras: () -> Unit,
  onOpenWelcomeClosingAudio: () -> Unit,
  onOpenTutaKillaHub: () -> Unit,
  onOpenInfo: () -> Unit,
  onOpenQuickTests: () -> Unit,
  onOpenQrTest: () -> Unit,
  onOpenLicense: () -> Unit,
) {
  val flashAlpha = rememberActiveTabFlash("portada_active_flash")
  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(NightIndigoBg)
  ) {
    // Subtle celestial solar-and-starlight dots
    Canvas(modifier = Modifier.fillMaxSize()) {
      drawCircle(
        color = MoonGold.copy(alpha = 0.08f),
        radius = 7.dp.toPx(),
        center = Offset(size.width * 0.14f, size.height * 0.16f),
      )
      drawCircle(
        color = MoonGold.copy(alpha = 0.08f),
        radius = 5.dp.toPx(),
        center = Offset(size.width * 0.86f, size.height * 0.20f),
      )
      drawCircle(
        color = MoonGold.copy(alpha = 0.06f),
        radius = 3.5.dp.toPx(),
        center = Offset(size.width * 0.50f, size.height * 0.07f),
      )
    }

    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 18.dp, vertical = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(
        modifier = Modifier.widthIn(max = 420.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        // Radiant Andean Inti Sun emblem
        Box(
          modifier =
            Modifier
              .size(56.dp)
              .background(
                brush =
                  Brush.radialGradient(
                    colors = listOf(MoonGold.copy(alpha = 0.42f), Color.Transparent)
                  )
              ),
          contentAlignment = Alignment.Center,
        ) {
          Text(text = "☀️", fontSize = 36.sp)
        }

        Text(
          text = "KICHWA • SOL DE LUZ Y SONIDO",
          fontSize = 10.5.sp,
          letterSpacing = 1.2.sp,
          color = MoonAmber,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(3.dp))

        Text(
          text = "INTI CHAKRAS",
          fontSize = 26.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 3.sp,
          color = MoonGold,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Subtle 7-Chakra spectrum indicator dots
        Row(
          horizontalArrangement = Arrangement.spacedBy(7.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          ChakraCatalog.sevenChakras.forEach { chakra ->
            Box(
              modifier =
                Modifier
                  .size(8.dp)
                  .clip(CircleShape)
                  .background(chakra.color)
            )
          }
        }

        Spacer(modifier = Modifier.height(7.dp))

        Text(
          text = "✨ Armoniza tus chakras con luz, Solfeggio y mantras ✨",
          fontSize = 13.sp,
          fontWeight = FontWeight.SemiBold,
          color = MoonGold,
          letterSpacing = 0.3.sp,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
          text =
            "7 Chakras + escala Solfeggio (174 a 963 Hz), pulso binaural y tu propia voz en armonía.",
          fontSize = 12.sp,
          lineHeight = 16.5.sp,
          color = CreamText,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(10.dp))

        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          // 1st Hero Card: 10 Tratamientos Rápidos (equal size with 2nd card)
          PortadaHeroFeatureCard(
            emoji = "⚡",
            eyebrow = "ACCESO INMEDIATO",
            badgeText = "SIN INTERNET",
            badgeColor = Color(0xFF86EFAC),
            title = "10 TRATAMIENTOS RÁPIDOS",
            titleColor = Color(0xFFA7F3D0),
            subtitle = "Dolor, presión, estrés, sueño, amor y vitalidad",
            containerColor = Color(0xFF15292B),
            accentStart = SuccessEmerald,
            accentEnd = MoonGold,
            testTag = "card_tratamientos_rapidos",
            isLastVisited = lastVisitedTag == "card_tratamientos_rapidos",
            flashAlpha = flashAlpha,
            onClick = onOpenQuickTreatments,
          )

          // 2nd Hero Card: Asistente Terapéutico IA (exact same size & structure; locked for Plan Básico / Expired)
          val canUseAi = licenseStatus.canUseAiAssistant
          PortadaHeroFeatureCard(
            emoji = if (canUseAi) "🤖" else "🔒",
            eyebrow = if (canUseAi) "GUÍA TERAPÉUTICA" else "EXCLUSIVO PLAN PRO",
            badgeText = if (canUseAi) "AUTO" else "🔒 SOLO PRO",
            badgeColor = if (canUseAi) MoonGold else RecordCoral,
            title = "ASISTENTE TERAPÉUTICO IA",
            titleColor = if (canUseAi) Color(0xFF99F6E4) else MoonGoldWarm,
            subtitle =
              if (canUseAi) "Describe desequilibrio • Sugiere y configura tu sesión"
              else "Toca para activar Plan PRO y desbloquear la Guía IA",
            containerColor = if (canUseAi) Color(0xFF17263F) else Color(0xFF1B1F35),
            accentStart = if (canUseAi) Color(0xFF40E0D0) else MoonGoldWarm,
            accentEnd = MoonGold,
            testTag = "card_asistente_ia",
            isLastVisited = lastVisitedTag == "card_asistente_ia",
            flashAlpha = flashAlpha,
            onClick = onOpenTherapistAssistant,
          )

          // Symmetrical 2-column B2B2C Consultante Daily Guide & Mode cards
          Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            PortadaCompactDualCard(
              modifier = Modifier.weight(1f).fillMaxHeight(),
              emoji = if (canUseAi) "📲" else "🔒",
              badgeText =
                if (canUseAi) "$therapistCreditsRemaining envíos"
                else "SOLO PRO",
              badgeColor = if (canUseAi) MoonGold else RecordCoral,
              title = "ENVIAR A CONSULTANTE",
              subtitle = "Crear plan diario usuario QR",
              accentColor = Color(0xFF38BDF8),
              testTag = "card_enviar_paciente",
              isLastVisited = lastVisitedTag == "card_enviar_paciente",
              flashAlpha = flashAlpha,
              onClick = onOpenPatientPlanGenerator,
            )

            PortadaCompactDualCard(
              modifier = Modifier.weight(1f).fillMaxHeight(),
              emoji = "📋",
              badgeText =
                if (savedClientsCount > 0) "$savedClientsCount fichas"
                else "NUEVA FICHA",
              badgeColor = if (savedClientsCount > 0) SuccessEmerald else Color(0xFF86EFAC),
              title = "FICHA CONSULTANTES",
              subtitle = "Datos, alertas e historial",
              accentColor = SuccessEmerald,
              testTag = "card_ficha_consultantes",
              isLastVisited = lastVisitedTag == "card_ficha_consultantes",
              flashAlpha = flashAlpha,
              onClick = onOpenClientRecords,
            )
          }

          // 3rd Card: Armonización Vital (same size & visual style as the lower cards)
          PortadaCategoryCard(
            emoji = "✨",
            title = "ARMONIZACIÓN VITAL",
            subtitle = "Todos los Chakras • Sanación y energización total",
            accentColor = MoonGold,
            testTag = "card_armonizacion_vital",
            isLastVisited = lastVisitedTag == "card_armonizacion_vital",
            flashAlpha = flashAlpha,
            onClick = onOpenVitalHarmony,
          )

          // 4th Card: 7 Chakras y Solfeggio
          PortadaCategoryCard(
            emoji = "🌈",
            title = "7 CHAKRAS Y SOLFEGGIO",
            subtitle = "174 a 963 Hz • Puro, binaural o 8D 360° individual",
            accentColor = Color(0xFFFDD835),
            testTag = "card_chakras_solfeggio",
            isLastVisited = lastVisitedTag == "card_chakras_solfeggio",
            flashAlpha = flashAlpha,
            onClick = onOpenChakras,
          )

          // 5th Card: Mantras y Mi Voz
          PortadaCategoryCard(
            emoji = "🕉️",
            title = "MANTRAS Y MI VOZ",
            subtitle = "Mantras guía • Graba tu voz o carga audios/música",
            accentColor = Color(0xFF40E0D0),
            testTag = "card_mantras_estudio",
            isLastVisited = lastVisitedTag == "card_mantras_estudio",
            flashAlpha = flashAlpha,
            onClick = onOpenMantras,
          )

          // 6th Card: Tuta Killa • Sueño y Calma
          PortadaCategoryCard(
            emoji = "🌙",
            title = "TUTA KILLA • SUEÑO Y CALMA",
            subtitle = "Acceso secundario: Sueño 30m • Antiestrés • Bienestar",
            accentColor = Color(0xFF7FA8C2),
            testTag = "card_tuta_killa_hub",
            isLastVisited = lastVisitedTag == "card_tuta_killa_hub",
            flashAlpha = flashAlpha,
            onClick = onOpenTutaKillaHub,
          )

          // 7th Card: Guía de uso
          PortadaInfoCard(
            isLastVisited = lastVisitedTag == "card_por_que_funciona",
            flashAlpha = flashAlpha,
            onClick = onOpenInfo,
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(bottom = 2.dp),
      ) {
        Text(
          text = "🎧 Audífonos para binaural · 🌑 Luz baja · 🌬️ Respira lento",
          fontSize = 11.sp,
          lineHeight = 15.sp,
          color = CreamText.copy(alpha = 0.85f),
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        val licenseAccent =
          when (licenseStatus.tier) {
            EffectiveTier.EXPIRED -> RecordCoral
            EffectiveTier.PAID_PRO, EffectiveTier.PAID_BASIC -> SuccessEmerald
            EffectiveTier.TRIAL_PRO -> MoonGold
          }
        Surface(
          modifier =
            Modifier
              .fillMaxWidth()
              .widthIn(max = 360.dp)
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(16.dp))
              .clickable(onClick = onOpenLicense)
              .testTag("btn_portada_licencia"),
          shape = RoundedCornerShape(16.dp),
          color = licenseAccent.copy(alpha = 0.14f),
          border = BorderStroke(1.2.dp, licenseAccent.copy(alpha = 0.55f)),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Text(
              text = licenseStatus.shortBadgeText,
              fontSize = 12.5.sp,
              fontWeight = FontWeight.Black,
              color =
                if (licenseStatus.tier == EffectiveTier.EXPIRED) Color(0xFFFFD5DC)
                else licenseAccent,
              textAlign = TextAlign.Center,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "Quedan $therapistCreditsRemaining tratamientos de $totalAcquiredTreatments adquiridos",
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              color = CreamText.copy(alpha = 0.95f),
              textAlign = TextAlign.Center,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "✨ Adquirir planes y recargar tratamientos",
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold,
              color = CreamText.copy(alpha = 0.9f),
              textAlign = TextAlign.Center,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          val wcReady = hasWelcomeAudio && hasClosingAudio
          val wcActive = lastVisitedTag == "btn_portada_bienvenida_cierre"
          Surface(
            modifier =
              Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(onClick = onOpenWelcomeClosingAudio)
                .testTag("btn_portada_bienvenida_cierre"),
            shape = CircleShape,
            color =
              if (wcActive) lerp(Color(0xFFF5D36F).copy(alpha = 0.14f), Color(0xFFF5D36F).copy(alpha = 0.55f), flashAlpha)
              else Color(0xFFF5D36F).copy(alpha = 0.12f),
            border =
              BorderStroke(
                if (wcActive) 2.2.dp else 1.dp,
                if (wcActive) lerp(Color(0xFFF5D36F).copy(alpha = 0.4f), Color.White, flashAlpha)
                else Color(0xFFF5D36F).copy(alpha = 0.48f),
              ),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              if (wcActive) FlashingActiveDot(color = Color.White, flash = flashAlpha, size = 6.dp)
              Text(
                text = if (wcReady) "🌅 Inicio/Fin ✓" else "🌅 Inicio/Fin",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (wcActive) Color.White else Color(0xFFF5D36F),
                maxLines = 1,
                softWrap = false,
              )
            }
          }

          val testsActive = lastVisitedTag == "btn_portada_pruebas"
          Surface(
            modifier =
              Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(onClick = onOpenQuickTests)
                .testTag("btn_portada_pruebas"),
            shape = CircleShape,
            color =
              if (testsActive) lerp(Color(0xFF38BDF8).copy(alpha = 0.16f), Color(0xFF38BDF8).copy(alpha = 0.55f), flashAlpha)
              else Color(0xFF38BDF8).copy(alpha = 0.14f),
            border =
              BorderStroke(
                if (testsActive) 2.2.dp else 1.dp,
                if (testsActive) lerp(Color(0xFF38BDF8).copy(alpha = 0.4f), Color.White, flashAlpha)
                else Color(0xFF38BDF8).copy(alpha = 0.52f),
              ),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              if (testsActive) FlashingActiveDot(color = Color.White, flash = flashAlpha, size = 6.dp)
              Text(
                text = "🧪 Pruebas",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (testsActive) Color.White else Color(0xFFBAE6FD),
                maxLines = 1,
                softWrap = false,
              )
            }
          }

          val qrActive = lastVisitedTag == "btn_portada_qr_test"
          Surface(
            modifier =
              Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(onClick = onOpenQrTest)
                .testTag("btn_portada_qr_test"),
            shape = CircleShape,
            color =
              if (qrActive) lerp(MoonGold.copy(alpha = 0.16f), MoonGold.copy(alpha = 0.55f), flashAlpha)
              else Color.White.copy(alpha = 0.08f),
            border =
              BorderStroke(
                if (qrActive) 2.2.dp else 1.dp,
                if (qrActive) lerp(MoonGold.copy(alpha = 0.4f), Color.White, flashAlpha)
                else MoonGold.copy(alpha = 0.35f),
              ),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              if (qrActive) FlashingActiveDot(color = Color.White, flash = flashAlpha, size = 6.dp)
              Text(
                text = "📲 Compartir QR",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (qrActive) Color.White else MoonGold,
                maxLines = 1,
                softWrap = false,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Strategic OMAR Ingeniería Electrónica signature badge preserved intact
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = Color(0xFFF6F4EE).copy(alpha = 0.94f),
          border = BorderStroke(1.dp, MoonGold.copy(alpha = 0.35f)),
          shadowElevation = 2.dp,
        ) {
          Image(
            painter = painterResource(id = R.drawable.omar_logo_electronica),
            contentDescription = "Logo OMAR Ingeniería Electrónica",
            contentScale = ContentScale.Fit,
            modifier =
              Modifier
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .height(30.dp)
                .testTag("img_logo_omar"),
          )
        }
      }
    }
  }
}

@Composable
private fun PortadaHeroFeatureCard(
  emoji: String,
  eyebrow: String,
  badgeText: String,
  badgeColor: Color,
  title: String,
  titleColor: Color,
  subtitle: String,
  containerColor: Color,
  accentStart: Color,
  accentEnd: Color,
  testTag: String,
  isLastVisited: Boolean = false,
  flashAlpha: Float = 1f,
  onClick: () -> Unit,
) {
  val accentBrush = Brush.verticalGradient(colors = listOf(accentStart, accentEnd))
  Surface(
    modifier =
      Modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = 76.dp)
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(15.dp))
        .clickable(onClick = onClick)
        .testTag(testTag),
    shape = RoundedCornerShape(15.dp),
    color =
      if (isLastVisited) lerp(containerColor, accentStart.copy(alpha = 0.32f), flashAlpha)
      else containerColor,
    shadowElevation = 6.dp,
    border =
      BorderStroke(
        if (isLastVisited) 2.5.dp else 1.2.dp,
        if (isLastVisited) lerp(accentStart.copy(alpha = 0.4f), Color.White, flashAlpha)
        else accentStart.copy(alpha = 0.58f),
      ),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier
            .width(5.dp)
            .fillMaxHeight()
            .background(accentBrush)
      )
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          modifier = Modifier.size(40.dp),
          shape = RoundedCornerShape(11.dp),
          color = accentStart.copy(alpha = 0.16f),
          border = BorderStroke(1.dp, accentStart.copy(alpha = 0.38f)),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(text = emoji, fontSize = 20.sp)
          }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = eyebrow,
              fontSize = 9.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = 1.1.sp,
              color = CreamText.copy(alpha = 0.72f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Surface(
              shape = CircleShape,
              color = badgeColor.copy(alpha = 0.16f),
              border = BorderStroke(0.8.dp, badgeColor.copy(alpha = 0.55f)),
            ) {
              Text(
                text = badgeText,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.5.sp,
                color = badgeColor,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
              )
            }
          }
          Text(
            text = title,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.4.sp,
            color = titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = subtitle,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = CreamText.copy(alpha = 0.92f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
internal fun PortadaCategoryCard(
  emoji: String,
  title: String,
  subtitle: String,
  accentColor: Color,
  testTag: String,
  isLastVisited: Boolean = false,
  flashAlpha: Float = 1f,
  onClick: () -> Unit,
) {
  Surface(
    modifier =
      Modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .testTag(testTag),
    shape = RoundedCornerShape(14.dp),
    color =
      if (isLastVisited) lerp(SlateCardSurface, accentColor.copy(alpha = 0.30f), flashAlpha)
      else SlateCardSurface,
    shadowElevation = 4.dp,
    border =
      BorderStroke(
        if (isLastVisited) 2.4.dp else 0.5.dp,
        if (isLastVisited) lerp(accentColor.copy(alpha = 0.35f), Color.White, flashAlpha)
        else Color.White.copy(alpha = 0.1f),
      ),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier
            .width(4.dp)
            .height(54.dp)
            .background(accentColor)
      )
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(text = emoji, fontSize = 22.sp)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
          )
          Spacer(modifier = Modifier.height(1.dp))
          Text(
            text = subtitle,
            fontSize = 11.5.sp,
            color = Color(0xFFE0D8C8),
          )
        }
        if (isLastVisited) {
          FlashingActiveDot(color = Color.White, flash = flashAlpha, size = 8.dp)
        }
      }
    }
  }
}

@Composable
private fun PortadaInfoCard(
  isLastVisited: Boolean = false,
  flashAlpha: Float = 1f,
  onClick: () -> Unit,
) {
  Surface(
    modifier =
      Modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .testTag("card_por_que_funciona"),
    shape = RoundedCornerShape(14.dp),
    color =
      if (isLastVisited) lerp(SlateCardSurface, MoonGold.copy(alpha = 0.30f), flashAlpha)
      else SlateCardSurface,
    shadowElevation = 4.dp,
    border =
      BorderStroke(
        if (isLastVisited) 2.4.dp else 0.5.dp,
        if (isLastVisited) lerp(MoonGold.copy(alpha = 0.35f), Color.White, flashAlpha)
        else Color.White.copy(alpha = 0.1f),
      ),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier
            .width(4.dp)
            .height(54.dp)
            .background(MoonGold)
      )
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(text = "💡", fontSize = 22.sp)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "GUÍA DE USO • ¿POR QUÉ FUNCIONA?",
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = MoonGold,
          )
          Spacer(modifier = Modifier.height(1.dp))
          Text(
            text = "Chakras, Solfeggio, mantras y ondas • Toca aquí",
            fontSize = 11.5.sp,
            color = CreamText,
          )
        }
        if (isLastVisited) {
          FlashingActiveDot(color = Color.White, flash = flashAlpha, size = 8.dp)
        }
      }
    }
  }
}

@Composable
private fun PortadaCompactDualCard(
  modifier: Modifier = Modifier,
  emoji: String,
  badgeText: String,
  badgeColor: Color,
  title: String,
  subtitle: String,
  accentColor: Color,
  testTag: String,
  isLastVisited: Boolean = false,
  flashAlpha: Float = 1f,
  onClick: () -> Unit,
) {
  Surface(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .testTag(testTag),
    shape = RoundedCornerShape(14.dp),
    color =
      if (isLastVisited) lerp(SlateCardSurface, accentColor.copy(alpha = 0.30f), flashAlpha)
      else SlateCardSurface,
    shadowElevation = 4.dp,
    border =
      BorderStroke(
        if (isLastVisited) 2.5.dp else 1.dp,
        if (isLastVisited) lerp(accentColor.copy(alpha = 0.35f), Color.White, flashAlpha)
        else accentColor.copy(alpha = 0.42f),
      ),
  ) {
    Column(
      modifier = Modifier.fillMaxSize().padding(horizontal = 11.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Text(text = emoji, fontSize = 18.sp)
          if (isLastVisited) {
            FlashingActiveDot(color = Color.White, flash = flashAlpha, size = 7.dp)
          }
        }
        Surface(
          shape = CircleShape,
          color = badgeColor.copy(alpha = 0.16f),
          border = BorderStroke(0.8.dp, badgeColor.copy(alpha = 0.55f)),
        ) {
          Text(
            text = badgeText,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Black,
            color = badgeColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
          )
        }
      }
      Spacer(modifier = Modifier.height(6.dp))
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = title,
          fontSize = 12.5.sp,
          fontWeight = FontWeight.Black,
          color = Color.White,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          fontSize = 10.5.sp,
          color = CreamText.copy(alpha = 0.86f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

