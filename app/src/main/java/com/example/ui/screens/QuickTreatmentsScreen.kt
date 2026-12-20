package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.QuickTreatment
import com.example.model.QuickTreatmentCatalog
import com.example.model.QuickTreatmentCategory
import com.example.ui.components.FlashingActiveDot
import com.example.ui.components.IntiChakrasCompactHeader
import com.example.ui.components.rememberActiveTabFlash
import com.example.ui.theme.CreamText
import com.example.ui.theme.DeepNightCard
import com.example.ui.theme.MoonGold
import com.example.ui.theme.MoonGoldWarm
import com.example.ui.theme.MutedLavender
import com.example.ui.theme.NightIndigoBg
import com.example.ui.theme.SlateCardSurface
import com.example.ui.theme.SuccessEmerald

@Composable
fun QuickTreatmentsScreen(
  onStartQuickTreatment: (QuickTreatment) -> Unit,
  onBackToPortada: () -> Unit,
) {
  BackHandler { onBackToPortada() }

  var selectedCategory by remember { mutableStateOf(QuickTreatmentCategory.ALL) }
  var detailTreatment by remember { mutableStateOf<QuickTreatment?>(null) }

  val filtered =
    remember(selectedCategory) {
      if (selectedCategory == QuickTreatmentCategory.ALL) {
        QuickTreatmentCatalog.all
      } else {
        QuickTreatmentCatalog.all.filter { it.category == selectedCategory }
      }
    }

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(NightIndigoBg),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier =
        Modifier
          .widthIn(max = 460.dp)
          .fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 84.dp),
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
                .clickable(onClick = onBackToPortada)
                .testTag("btn_qt_volver"),
            shape = CircleShape,
            color = MoonGoldWarm.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.45f)),
          ) {
            Box(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "← Portada",
                color = MoonGoldWarm,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
              )
            }
          }

          Surface(
            modifier = Modifier.weight(1f),
            shape = CircleShape,
            color = SuccessEmerald.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, SuccessEmerald.copy(alpha = 0.45f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.WifiOff,
                contentDescription = null,
                tint = Color(0xFF6EE7B7),
                modifier = Modifier.size(15.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "100% OFFLINE • FRECUENCIAS LISTAS",
                color = Color(0xFFA7F3D0),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
              )
            }
          }
        }
      }

      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = DeepNightCard,
          border = BorderStroke(1.dp, MoonGold.copy(alpha = 0.35f)),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Text(
              text = "⚡ 10 TRATAMIENTOS DE ACCESO RÁPIDO",
              fontSize = 14.5.sp,
              fontWeight = FontWeight.Black,
              letterSpacing = 0.6.sp,
              color = MoonGold,
            )
            Text(
              text =
                "Protocolos ya programados para salud, estrés, sueño (Tuta Killa), amor y prosperidad. Toca «Descripción» para ver frecuencias en Hz y uso, o «Ir al tratamiento» para cargarlo al instante.",
              fontSize = 11.5.sp,
              lineHeight = 16.sp,
              color = CreamText,
            )
          }
        }
      }

      // Category filter strip
      item {
        val tabFlash = rememberActiveTabFlash("qt_category_flash")
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
          QuickTreatmentCategory.entries.forEach { category ->
            val selected = selectedCategory == category
            val bgColor =
              if (selected) lerp(MoonGold.copy(alpha = 0.22f), MoonGold, tabFlash)
              else SlateCardSurface
            val borderColor =
              if (selected) lerp(MoonGold.copy(alpha = 0.35f), Color.White, tabFlash)
              else Color.White.copy(alpha = 0.16f)
            val textColor =
              if (selected) lerp(Color.White, DeepNightCard, tabFlash)
              else Color.White
            Surface(
              modifier =
                Modifier
                  .minimumInteractiveComponentSize()
                  .clip(CircleShape)
                  .clickable { selectedCategory = category }
                  .testTag("chip_qt_cat_${category.name.lowercase()}"),
              shape = CircleShape,
              color = bgColor,
              border = BorderStroke(if (selected) 2.5.dp else 1.dp, borderColor),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                if (selected) {
                  FlashingActiveDot(
                    color = Color.White,
                    flash = tabFlash,
                    size = 7.dp,
                  )
                }
                Text(text = category.emoji, fontSize = 13.sp)
                Text(
                  text = category.label,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Black,
                  color = textColor,
                )
              }
            }
          }
        }
      }

      items(items = filtered, key = { it.id }) { treatment ->
        QuickTreatmentCard(
          treatment = treatment,
          onShowInfo = { detailTreatment = treatment },
          onGoToTreatment = { onStartQuickTreatment(treatment) },
        )
      }
    }
  }

  detailTreatment?.let { item ->
    QuickTreatmentDetailDialog(
      treatment = item,
      onDismiss = { detailTreatment = null },
      onLoadTreatment = {
        detailTreatment = null
        onStartQuickTreatment(item)
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickTreatmentCard(
  treatment: QuickTreatment,
  onShowInfo: () -> Unit,
  onGoToTreatment: () -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth().testTag("card_${treatment.id}"),
    shape = RoundedCornerShape(18.dp),
    color = SlateCardSurface,
    shadowElevation = 5.dp,
    border = BorderStroke(1.1.dp, treatment.accentColor.copy(alpha = 0.45f)),
  ) {
    Column(
      modifier = Modifier.padding(13.dp),
      verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = treatment.accentColor.copy(alpha = 0.20f),
          border = BorderStroke(1.dp, treatment.accentColor.copy(alpha = 0.65f)),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(text = treatment.emoji, fontSize = 20.sp)
            Text(
              text = "#${treatment.number}",
              fontSize = 10.sp,
              fontWeight = FontWeight.Black,
              color = Color.White,
            )
          }
        }

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          Text(
            text = treatment.title,
            fontSize = 15.sp,
            fontWeight = FontWeight.Black,
            color = Color.White,
          )
          Text(
            text = treatment.shortFocus,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = CreamText.copy(alpha = 0.88f),
          )
        }
      }

      // Technical summary pills
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        TechBadge(text = "🎵 ${treatment.hzBadge}", accent = treatment.accentColor)
        TechBadge(text = treatment.soundBadge, accent = Color(0xFF40E0D0))
        TechBadge(text = "⏱️ ${treatment.durationBadge}", accent = MoonGold)
      }

      // Twin Action Tabs: [ Descripción / Info ] + [ ▶ Ir al tratamiento ]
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
              .clip(RoundedCornerShape(12.dp))
              .clickable(onClick = onShowInfo)
              .testTag("btn_qt_info_${treatment.id}"),
          shape = RoundedCornerShape(12.dp),
          color = DeepNightCard,
          border = BorderStroke(1.2.dp, Color(0xFF40E0D0).copy(alpha = 0.65f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Info,
              contentDescription = "Ver descripción e información de ${treatment.title}",
              tint = Color(0xFF99F6E4),
              modifier = Modifier.size(17.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
              text = "Descripción",
              color = Color(0xFF99F6E4),
              fontSize = 12.5.sp,
              fontWeight = FontWeight.Black,
              maxLines = 1,
            )
          }
        }

        Button(
          onClick = onGoToTreatment,
          modifier =
            Modifier
              .weight(1.15f)
              .height(48.dp)
              .testTag("btn_qt_go_${treatment.id}"),
          shape = RoundedCornerShape(12.dp),
          contentPadding = PaddingValues(horizontal = 10.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MoonGold,
              contentColor = DeepNightCard,
            ),
        ) {
          Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "Ir al tratamiento",
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
private fun TechBadge(text: String, accent: Color) {
  Surface(
    shape = RoundedCornerShape(8.dp),
    color = accent.copy(alpha = 0.14f),
    border = BorderStroke(0.8.dp, accent.copy(alpha = 0.45f)),
  ) {
    Text(
      text = text,
      fontSize = 10.5.sp,
      fontWeight = FontWeight.Bold,
      color = Color.White,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    )
  }
}

@Composable
private fun QuickTreatmentDetailDialog(
  treatment: QuickTreatment,
  onDismiss: () -> Unit,
  onLoadTreatment: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = DeepNightCard,
    titleContentColor = MoonGold,
    textContentColor = CreamText,
    title = {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(text = treatment.emoji, fontSize = 24.sp)
          Surface(
            shape = CircleShape,
            color = treatment.accentColor.copy(alpha = 0.25f),
            border = BorderStroke(1.dp, treatment.accentColor),
          ) {
            Text(
              text = "PROTOCOLO #${treatment.number} • ${treatment.category.label.uppercase()}",
              fontSize = 10.sp,
              fontWeight = FontWeight.Black,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
        }
        Text(
          text = treatment.title,
          fontSize = 16.5.sp,
          fontWeight = FontWeight.Black,
          color = MoonGold,
        )
      }
    },
    text = {
      Column(
        modifier =
          Modifier
            .heightIn(max = 380.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        DetailSection(
          title = "🌿 ¿PARA QUÉ SIRVE?",
          body = treatment.whatIsItFor,
          accent = Color(0xFF40E0D0),
        )
        HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
        DetailSection(
          title = "🎵 FRECUENCIAS (Hz), SONIDO Y LUZ",
          body = treatment.frequencyDetails,
          accent = MoonGold,
        )
        HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
        DetailSection(
          title = "🧘 GUÍA PARA LA SESIÓN",
          body = treatment.patientGuidance,
          accent = Color(0xFF6EE7B7),
        )
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = SuccessEmerald.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, SuccessEmerald.copy(alpha = 0.45f)),
        ) {
          Text(
            text = "✓ Funciona 100% sin internet • Duración sugerida: ${treatment.durationBadge} • Color: ${treatment.lightColorName}",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFA7F3D0),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(8.dp),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onLoadTreatment,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MoonGold,
            contentColor = DeepNightCard,
          ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.testTag("btn_qt_dialog_cargar"),
      ) {
        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Cargar protocolo", fontWeight = FontWeight.Black)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cerrar", color = MutedLavender, fontWeight = FontWeight.Bold)
      }
    },
  )
}

@Composable
private fun DetailSection(
  title: String,
  body: String,
  accent: Color,
) {
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Text(
      text = title,
      fontSize = 11.sp,
      fontWeight = FontWeight.Black,
      letterSpacing = 0.6.sp,
      color = accent,
    )
    Text(
      text = body,
      fontSize = 12.5.sp,
      lineHeight = 18.sp,
      color = CreamText,
    )
  }
}
