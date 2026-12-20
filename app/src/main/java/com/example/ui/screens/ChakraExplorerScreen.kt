package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.model.ChakraCatalog
import com.example.model.ChakraFrequency
import com.example.ui.components.FlashingActiveDot
import com.example.ui.components.IntiChakrasCompactHeader
import com.example.ui.components.rememberActiveTabFlash
import com.example.ui.theme.CreamText
import com.example.ui.theme.DeepNightCard
import com.example.ui.theme.HealingGreenDarkEnd
import com.example.ui.theme.MoonGold
import com.example.ui.theme.MoonGoldWarm
import com.example.ui.theme.MutedLavender
import com.example.ui.theme.NightIndigoBg
import com.example.ui.theme.SlateCardSurface
import com.example.ui.theme.SuccessEmerald

private enum class ChakraFilter(val label: String) {
  ALL("🌈 Todos (9)"),
  CHAKRAS("✨ 7 Chakras"),
  BASE("🪨 Base 174·285"),
}

@Composable
fun ChakraExplorerScreen(
  mantraVoiceSet: Set<String>,
  mantraMusicSet: Set<String>,
  onSelectFrequency: (ChakraFrequency) -> Unit,
  onOpenVitalHarmony: () -> Unit,
  onOpenMantras: () -> Unit,
  onBackToPortada: () -> Unit,
) {
  var selectedFilter by remember { mutableStateOf(ChakraFilter.ALL) }

  val displayed =
    remember(selectedFilter) {
      when (selectedFilter) {
        ChakraFilter.ALL -> ChakraCatalog.allFrequencies
        ChakraFilter.CHAKRAS -> ChakraCatalog.sevenChakras
        ChakraFilter.BASE -> ChakraCatalog.baseSolfeggio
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
          .widthIn(max = 420.dp)
          .fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      item { IntiChakrasCompactHeader() }

      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            modifier =
              Modifier
                .weight(1.3f)
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(onClick = onBackToPortada)
                .testTag("btn_chakras_volver"),
            shape = CircleShape,
            color = MoonGoldWarm.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.45f)),
          ) {
            Box(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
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
            modifier =
              Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(onClick = onOpenMantras)
                .testTag("btn_chakras_ir_mantras"),
            shape = CircleShape,
            color = Color(0xFF40E0D0).copy(alpha = 0.14f),
            border = BorderStroke(1.dp, Color(0xFF40E0D0).copy(alpha = 0.45f)),
          ) {
            Box(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "🕉️ Mantras",
                color = Color(0xFF99F6E4),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }

      // Shortcut card for full-chakra Armonización Vital journey
      item {
        Surface(
          modifier =
            Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(14.dp))
              .clickable(onClick = onOpenVitalHarmony)
              .testTag("card_explorer_vital_harmony"),
          shape = RoundedCornerShape(14.dp),
          color = Color(0xFF232B52),
          border = BorderStroke(1.2.dp, MoonGold.copy(alpha = 0.6f)),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(text = "✨", fontSize = 22.sp)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "ARMONIZACIÓN VITAL",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Black,
                color = MoonGold,
              )
              Text(
                text = "Todos los Chakras en una sesión continua →",
                fontSize = 11.sp,
                color = CreamText,
              )
            }
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
              contentDescription = "Abrir Armonización Vital",
              tint = MoonGold,
              modifier = Modifier.size(22.dp),
            )
          }
        }
      }

      // Clean Category Filter Bar
      item {
        val filterFlash = rememberActiveTabFlash("chakra_filter_flash")
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          ChakraFilter.entries.forEach { filter ->
            val active = selectedFilter == filter
            val bgColor =
              if (active) lerp(MoonGold.copy(alpha = 0.22f), MoonGold, filterFlash)
              else DeepNightCard
            val borderColor =
              if (active) lerp(MoonGold.copy(alpha = 0.35f), Color.White, filterFlash)
              else Color.White.copy(alpha = 0.18f)
            val textColor =
              if (active) lerp(Color.White, DeepNightCard, filterFlash)
              else CreamText
            Surface(
              modifier =
                Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .clip(CircleShape)
                  .clickable { selectedFilter = filter }
                  .testTag("filter_chakra_${filter.name.lowercase()}"),
              shape = CircleShape,
              color = bgColor,
              border = BorderStroke(if (active) 2.5.dp else 1.dp, borderColor),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
              ) {
                if (active) {
                  FlashingActiveDot(
                    color = Color.White,
                    flash = filterFlash,
                    size = 6.dp,
                  )
                }
                Text(
                  text = filter.label,
                  color = textColor,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  textAlign = TextAlign.Center,
                  maxLines = 1,
                )
              }
            }
          }
        }
      }

      items(displayed, key = { it.id }) { freq ->
        val defaultMantraId = ChakraCatalog.defaultMantraFor(freq).id
        ChakraFrequencyCard(
          freq = freq,
          hasVoice = mantraVoiceSet.contains(defaultMantraId),
          hasMusic = mantraMusicSet.contains(defaultMantraId),
          onClick = { onSelectFrequency(freq) },
        )
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChakraFrequencyCard(
  freq: ChakraFrequency,
  hasVoice: Boolean,
  hasMusic: Boolean,
  onClick: () -> Unit,
) {
  Surface(
    modifier =
      Modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(16.dp))
        .clickable(onClick = onClick)
        .testTag("card_freq_${freq.hz}"),
    shape = RoundedCornerShape(16.dp),
    color = SlateCardSurface,
    border = BorderStroke(1.dp, freq.color.copy(alpha = 0.55f)),
    shadowElevation = 4.dp,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // Glowing Chakra Frequency Medallion
      Surface(
        modifier = Modifier.size(54.dp),
        shape = CircleShape,
        color = freq.color,
        border = BorderStroke(2.dp, Color.White.copy(alpha = 0.35f)),
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Text(
            text = "${freq.hz}",
            fontSize = 16.sp,
            fontWeight = FontWeight.Black,
            color = if (freq.isLightColor) Color(0xFF1A1405) else Color.White,
          )
          Text(
            text = "Hz",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = if (freq.isLightColor) Color(0xFF2B2110) else Color.White.copy(alpha = 0.9f),
          )
        }
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Text(
          text = "${freq.orderLabel} • ${freq.sanskritName}",
          fontSize = 14.sp,
          fontWeight = FontWeight.Bold,
          color = Color.White,
        )
        Text(
          text = freq.purpose,
          fontSize = 11.5.sp,
          lineHeight = 15.5.sp,
          color = CreamText.copy(alpha = 0.92f),
        )
        Spacer(modifier = Modifier.height(2.dp))
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(5.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          MiniTagChip(
            text = "Mantra ${freq.bijaMantra}",
            bg = freq.color.copy(alpha = 0.28f),
            fg = Color.White,
          )
          if (hasVoice) {
            MiniTagChip(text = "✅ Voz lista", bg = SuccessEmerald, fg = Color.White)
          }
          if (hasMusic) {
            MiniTagChip(text = "🎵 Audio", bg = HealingGreenDarkEnd, fg = Color.White)
          }
        }
      }

      Spacer(modifier = Modifier.width(4.dp))

      Icon(
        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
        contentDescription = "Configurar ${freq.hz} Hz",
        tint = MutedLavender,
        modifier = Modifier.size(22.dp),
      )
    }
  }
}

@Composable
private fun MiniTagChip(text: String, bg: Color, fg: Color) {
  Surface(shape = CircleShape, color = bg) {
    Text(
      text = text,
      color = fg,
      fontSize = 10.sp,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
    )
  }
}
