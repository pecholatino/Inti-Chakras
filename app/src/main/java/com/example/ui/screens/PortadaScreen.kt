package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.licensing.EffectiveTier
import com.example.licensing.LicenseStatus
import com.example.model.ChakraCatalog
import com.example.ui.theme.CreamText
import com.example.ui.theme.MoonAmber
import com.example.ui.theme.MoonGold
import com.example.ui.theme.NightIndigoBg
import com.example.ui.theme.RecordCoral
import com.example.ui.theme.SlateCardSurface
import com.example.ui.theme.SuccessEmerald

@Composable
fun PortadaScreen(
  licenseStatus: LicenseStatus,
  onOpenVitalHarmony: () -> Unit,
  onOpenQuickTreatments: () -> Unit,
  onOpenTherapistAssistant: () -> Unit,
  onOpenChakras: () -> Unit,
  onOpenMantras: () -> Unit,
  onOpenTutaKillaHub: () -> Unit,
  onOpenInfo: () -> Unit,
  onOpenQrTest: () -> Unit,
  onOpenLicense: () -> Unit,
) {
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

        Spacer(modifier = Modifier.height(8.dp))

        // Clean Portada layout with flagship ARMONIZACIÓN VITAL card
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
          PortadaVitalHeroCard(
            onClick = onOpenVitalHarmony,
          )

          PortadaQuickTreatmentsCard(
            onClick = onOpenQuickTreatments,
          )

          PortadaAiAssistantCard(
            onClick = onOpenTherapistAssistant,
          )

          PortadaCategoryCard(
            emoji = "🌈",
            title = "7 CHAKRAS Y SOLFEGGIO",
            subtitle = "174 a 963 Hz • Puro, binaural o 8D 360° individual",
            accentColor = Color(0xFFFDD835),
            testTag = "card_chakras_solfeggio",
            onClick = onOpenChakras,
          )

          PortadaCategoryCard(
            emoji = "🕉️",
            title = "MANTRAS Y MI VOZ",
            subtitle = "Mantras guía • Graba tu voz o carga audios/música",
            accentColor = Color(0xFF40E0D0),
            testTag = "card_mantras_estudio",
            onClick = onOpenMantras,
          )

          PortadaCategoryCard(
            emoji = "🌙",
            title = "TUTA KILLA • SUEÑO Y CALMA",
            subtitle = "Acceso secundario: Sueño 30m • Antiestrés • Bienestar",
            accentColor = Color(0xFF7FA8C2),
            testTag = "card_tuta_killa_hub",
            onClick = onOpenTutaKillaHub,
          )

          PortadaInfoCard(
            onClick = onOpenInfo,
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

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
        Spacer(modifier = Modifier.height(4.dp))
        val licenseAccent =
          when (licenseStatus.tier) {
            EffectiveTier.EXPIRED -> RecordCoral
            EffectiveTier.PAID_PRO, EffectiveTier.PAID_BASIC -> SuccessEmerald
            EffectiveTier.TRIAL_PRO -> MoonGold
          }
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            modifier =
              Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(onClick = onOpenLicense)
                .testTag("btn_portada_licencia"),
            shape = CircleShape,
            color = licenseAccent.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, licenseAccent.copy(alpha = 0.5f)),
          ) {
            Text(
              text = licenseStatus.shortBadgeText,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              color =
                if (licenseStatus.tier == EffectiveTier.EXPIRED) Color(0xFFFFD5DC)
                else licenseAccent,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }

          Surface(
            modifier =
              Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(onClick = onOpenQrTest)
                .testTag("btn_portada_qr_test"),
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, MoonGold.copy(alpha = 0.35f)),
          ) {
            Text(
              text = "📲 Compartir QR",
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold,
              color = MoonGold,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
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
private fun PortadaVitalHeroCard(onClick: () -> Unit) {
  val rainbowBrush =
    Brush.verticalGradient(
      colors = ChakraCatalog.sevenChakras.map { it.color }
    )
  Surface(
    modifier =
      Modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .testTag("card_armonizacion_vital"),
    shape = RoundedCornerShape(14.dp),
    color = Color(0xFF232B52),
    shadowElevation = 6.dp,
    border = BorderStroke(1.2.dp, MoonGold.copy(alpha = 0.65f)),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier
            .width(5.dp)
            .height(58.dp)
            .background(rainbowBrush)
      )
      Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(text = "✨", fontSize = 23.sp)
        Spacer(modifier = Modifier.width(12.dp))
        Column {
          Text(
            text = "ARMONIZACIÓN VITAL",
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.8.sp,
            color = MoonGold,
          )
          Spacer(modifier = Modifier.height(1.dp))
          Text(
            text = "Todos los Chakras • Sanación y energización total",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = CreamText,
          )
        }
      }
    }
  }
}

@Composable
private fun PortadaQuickTreatmentsCard(onClick: () -> Unit) {
  val emeraldGoldBrush =
    Brush.verticalGradient(
      colors = listOf(SuccessEmerald, MoonGold)
    )
  Surface(
    modifier =
      Modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .testTag("card_tratamientos_rapidos"),
    shape = RoundedCornerShape(14.dp),
    color = Color(0xFF172D2B),
    shadowElevation = 5.dp,
    border = BorderStroke(1.2.dp, SuccessEmerald.copy(alpha = 0.65f)),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier
            .width(5.dp)
            .height(58.dp)
            .background(emeraldGoldBrush)
      )
      Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(text = "⚡", fontSize = 22.sp)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "10 TRATAMIENTOS RÁPIDOS",
              fontSize = 14.sp,
              fontWeight = FontWeight.Black,
              letterSpacing = 0.5.sp,
              color = SuccessEmerald,
            )
            Surface(
              shape = CircleShape,
              color = SuccessEmerald.copy(alpha = 0.18f),
              border = BorderStroke(0.8.dp, SuccessEmerald.copy(alpha = 0.65f)),
            ) {
              Text(
                text = "SIN INTERNET",
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFFB9F6CA),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
          Spacer(modifier = Modifier.height(1.dp))
          Text(
            text = "Dolor, presión, estrés, sueño, amor, dinero y vitalidad",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = CreamText,
          )
        }
      }
    }
  }
}

@Composable
private fun PortadaAiAssistantCard(onClick: () -> Unit) {
  val aiAccentBrush =
    Brush.verticalGradient(
      colors = listOf(Color(0xFF40E0D0), MoonGold)
    )
  Surface(
    modifier =
      Modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .testTag("card_asistente_ia"),
    shape = RoundedCornerShape(14.dp),
    color = Color(0xFF1A2A48),
    shadowElevation = 5.dp,
    border = BorderStroke(1.2.dp, Color(0xFF40E0D0).copy(alpha = 0.65f)),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier
            .width(5.dp)
            .height(56.dp)
            .background(aiAccentBrush)
      )
      Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(text = "🤖", fontSize = 22.sp)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "ASISTENTE TERAPÉUTICO IA",
              fontSize = 14.5.sp,
              fontWeight = FontWeight.Black,
              letterSpacing = 0.6.sp,
              color = Color(0xFF99F6E4),
            )
            Surface(
              shape = CircleShape,
              color = MoonGold.copy(alpha = 0.22f),
              border = BorderStroke(0.8.dp, MoonGold.copy(alpha = 0.65f)),
            ) {
              Text(
                text = "AUTO",
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                color = MoonGold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
          Spacer(modifier = Modifier.height(1.dp))
          Text(
            text = "Describe síntomas • Sugiere y configura tu sesión",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = CreamText,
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
    color = SlateCardSurface,
    shadowElevation = 4.dp,
    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.1f)),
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
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(text = emoji, fontSize = 22.sp)
        Spacer(modifier = Modifier.width(12.dp))
        Column {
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
      }
    }
  }
}

@Composable
private fun PortadaInfoCard(onClick: () -> Unit) {
  Surface(
    modifier =
      Modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .testTag("card_por_que_funciona"),
    shape = RoundedCornerShape(14.dp),
    color = SlateCardSurface,
    shadowElevation = 4.dp,
    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.1f)),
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
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(text = "💡", fontSize = 22.sp)
        Spacer(modifier = Modifier.width(12.dp))
        Column {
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
      }
    }
  }
}
