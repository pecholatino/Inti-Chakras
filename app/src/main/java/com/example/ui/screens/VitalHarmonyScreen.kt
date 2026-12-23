package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.IntroVoiceUiState
import com.example.model.BinauralWavePreset
import com.example.model.ChakraAudioStyle
import com.example.model.IntroVoiceKey
import com.example.model.PlaybackMode
import com.example.model.Spatial8DSpeed
import com.example.model.VitalJourneyMode
import com.example.ui.VitalHarmonyConfig
import androidx.compose.ui.graphics.lerp
import com.example.ui.components.FlashingActiveDot
import com.example.ui.components.IntiChakrasCompactHeader
import com.example.ui.components.rememberActiveTabFlash
import com.example.ui.theme.CreamText
import com.example.ui.theme.DeepNightCard
import com.example.ui.theme.HealingGreenDarkEnd
import com.example.ui.theme.HealingGreenDarkStart
import com.example.ui.theme.HealingGreenText
import com.example.ui.theme.HealingSageEnd
import com.example.ui.theme.HealingSageStart
import com.example.ui.theme.HealingSageText
import com.example.ui.theme.MoonGold
import com.example.ui.theme.MoonGoldWarm
import com.example.ui.theme.MutedLavender
import com.example.ui.theme.NightIndigoBg
import com.example.ui.theme.SlateCardSurface
import com.example.ui.theme.SuccessEmerald

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VitalHarmonyScreen(
  config: VitalHarmonyConfig,
  hasAnyMusic: Boolean,
  canSendToPatient: Boolean = true,
  introVoiceEnabled: Boolean,
  introVoiceState: IntroVoiceUiState,
  hasCustomIntroAudio: Boolean,
  onSelectJourneyMode: (VitalJourneyMode) -> Unit,
  onSelectMinutesPerChakra: (Int) -> Unit,
  onSelectAudioStyle: (ChakraAudioStyle) -> Unit,
  onSelectBinauralPreset: (BinauralWavePreset) -> Unit,
  onSelect8DSpeed: (Spatial8DSpeed) -> Unit,
  onToggleIntroVoice: (Boolean) -> Unit,
  onPreviewIntroVoice: (IntroVoiceKey) -> Unit,
  onImportCustomIntroAudio: (Uri) -> Unit,
  onDeleteCustomIntroAudio: () -> Unit,
  onSendToPatient: () -> Unit = {},
  onStartVitalSession: (PlaybackMode) -> Unit,
  onOpenMantras: () -> Unit,
  onBackToPortada: () -> Unit,
) {
  val sequence = config.journeyMode.sequence()
  val totalMinutes = sequence.size * config.minutesPerChakra
  val activeIntroKey = IntroVoiceKey.forChakra(config.audioStyle, isVitalJourney = true)
  val spectrumColors = sequence.map { it.color }
  val customIntroPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) onImportCustomIntroAudio(uri)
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
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      IntiChakrasCompactHeader()

      // Compact Top Navigation Bar
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
      ) {
        Surface(
          modifier =
            Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .clickable(onClick = onBackToPortada)
              .testTag("btn_vital_volver"),
          shape = CircleShape,
          color = MoonGoldWarm.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.45f)),
        ) {
          Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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
      }

      // Radiant Hero Card: ARMONIZACIÓN VITAL — Todos los Chakras
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = SlateCardSurface,
        border = BorderStroke(1.5.dp, MoonGold.copy(alpha = 0.65f)),
        shadowElevation = 6.dp,
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          // 7-Chakra glowing spectrum ribbon
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .height(6.dp)
                .background(Brush.horizontalGradient(spectrumColors))
          )

          Column(
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 13.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = "✨ ARMONIZACIÓN VITAL",
              fontSize = 20.sp,
              fontWeight = FontWeight.Black,
              letterSpacing = 1.4.sp,
              color = MoonGold,
              textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = "TODOS LOS CHAKRAS • SANACIÓN Y ENERGIZACIÓN TOTAL",
              fontSize = 10.5.sp,
              fontWeight = FontWeight.ExtraBold,
              letterSpacing = 0.8.sp,
              color = CreamText.copy(alpha = 0.9f),
              textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Interactive visual journey chips showing every chakra in order
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
              verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              sequence.forEach { freq ->
                Surface(
                  shape = CircleShape,
                  color = freq.color,
                  border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                ) {
                  Text(
                    text = "${freq.hz}",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Black,
                    color = if (freq.isLightColor) Color(0xFF1A1405) else Color.White,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(9.dp))

            Surface(
              shape = CircleShape,
              color = MoonGold.copy(alpha = 0.16f),
              border = BorderStroke(1.dp, MoonGold.copy(alpha = 0.4f)),
            ) {
              Text(
                text = "⏱️ $totalMinutes MIN TOTAL • ${config.minutesPerChakra} min por chakra (${sequence.size} etapas)",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = MoonGold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
              )
            }
          }
        }
      }

      // Card 1: Journey Order & Duration Per Chakra
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = DeepNightCard,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
      ) {
        Column(
          modifier = Modifier.padding(13.dp),
          verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
          Text(
            text = "🧭 RECORRIDO ENERGÉTICO",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.8.sp,
            color = MoonGold,
          )

          val vitalSelectionFlash = rememberActiveTabFlash("vital_selection_flash")
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            VitalJourneyMode.entries.forEach { mode ->
              val selected = config.journeyMode == mode
              Surface(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectJourneyMode(mode) }
                    .testTag("opt_vital_journey_${mode.name.lowercase()}"),
                shape = RoundedCornerShape(12.dp),
                color =
                  if (selected) lerp(MoonGold.copy(alpha = 0.12f), MoonGold.copy(alpha = 0.48f), vitalSelectionFlash)
                  else NightIndigoBg,
                border =
                  BorderStroke(
                    if (selected) 2.5.dp else 1.dp,
                    if (selected) lerp(MoonGold.copy(alpha = 0.35f), Color.White, vitalSelectionFlash)
                    else Color.White.copy(alpha = 0.14f),
                  ),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(text = mode.emoji, fontSize = 19.sp)
                  Spacer(modifier = Modifier.width(10.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = mode.title,
                      fontSize = 12.5.sp,
                      fontWeight = FontWeight.Bold,
                      color = if (selected) lerp(MoonGold, Color.White, vitalSelectionFlash) else Color.White,
                    )
                    Text(
                      text = mode.subtitle,
                      fontSize = 10.5.sp,
                      color = if (selected) CreamText else MutedLavender,
                    )
                  }
                  if (selected) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                      FlashingActiveDot(color = Color.White, flash = vitalSelectionFlash, size = 8.dp)
                      Surface(
                        shape = CircleShape,
                        color = lerp(MoonGold.copy(alpha = 0.65f), Color.White, vitalSelectionFlash),
                      ) {
                        Text(
                          text = "✓",
                          fontSize = 11.sp,
                          fontWeight = FontWeight.Black,
                          color = DeepNightCard,
                          modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                      }
                    }
                  }
                }
              }
            }
          }

          HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(
                text = "⏱️ TIEMPO POR CHAKRA",
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                color = MoonGold,
              )
              Text(
                text = "Transición suave luz + Hz",
                fontSize = 10.sp,
                color = MutedLavender,
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
              listOf(1, 2, 3, 5).forEach { mins ->
                val active = config.minutesPerChakra == mins
                Surface(
                  modifier =
                    Modifier
                      .clip(CircleShape)
                      .clickable { onSelectMinutesPerChakra(mins) }
                      .testTag("opt_vital_mins_$mins"),
                  shape = CircleShape,
                  color =
                    if (active) lerp(MoonGold.copy(alpha = 0.25f), MoonGold, vitalSelectionFlash)
                    else NightIndigoBg,
                  border =
                    BorderStroke(
                      if (active) 2.2.dp else 1.dp,
                      if (active) lerp(MoonGold.copy(alpha = 0.35f), Color.White, vitalSelectionFlash)
                      else Color.White.copy(alpha = 0.2f),
                    ),
                ) {
                  Text(
                    text = "${mins}m",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (active) lerp(Color.White, DeepNightCard, vitalSelectionFlash) else Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  )
                }
              }
            }
          }
        }
      }

      // Card 2: Sound Mode (Puro / Binaural / 8D Biofónico Total) + Intro Voice Toggle
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = DeepNightCard,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
      ) {
        Column(
          modifier = Modifier.padding(13.dp),
          verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
          Text(
            text = "🎧 MODO DE SONIDO SANADOR",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.8.sp,
            color = MoonGold,
          )

          val flashAlpha = rememberActiveTabFlash("vital_mode_flash")
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            ChakraAudioStyle.entries.forEach { style ->
              val selected = config.audioStyle == style
              val styleTitle =
                when (style) {
                  ChakraAudioStyle.PURE_SOLFEGGIO -> "🎵 Puro"
                  ChakraAudioStyle.SOLFEGGIO_BINAURAL -> "🎧 Binaural"
                  ChakraAudioStyle.SOLFEGGIO_8D -> "🌀 8D 360°"
                }
              val styleSub =
                when (style) {
                  ChakraAudioStyle.PURE_SOLFEGGIO -> "Solfeggio puro"
                  ChakraAudioStyle.SOLFEGGIO_BINAURAL -> "Hz + pulso"
                  ChakraAudioStyle.SOLFEGGIO_8D -> "Biofónico 8D"
                }
              Surface(
                modifier =
                  Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectAudioStyle(style) }
                    .testTag("opt_vital_audio_${style.name.lowercase()}"),
                shape = RoundedCornerShape(12.dp),
                color =
                  if (selected) lerp(MoonGold.copy(alpha = 0.14f), MoonGold.copy(alpha = 0.72f), flashAlpha)
                  else NightIndigoBg,
                border =
                  BorderStroke(
                    if (selected) 2.5.dp else 1.dp,
                    if (selected) lerp(MoonGold.copy(alpha = 0.3f), Color.White, flashAlpha)
                    else Color.White.copy(alpha = 0.16f),
                  ),
              ) {
                Column(
                  modifier = Modifier.padding(horizontal = 5.dp, vertical = 8.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    if (selected) {
                      FlashingActiveDot(color = Color.White, flash = flashAlpha, size = 6.dp)
                    }
                    Text(
                      text = styleTitle,
                      fontSize = 11.sp,
                      fontWeight = FontWeight.Black,
                      color = Color.White,
                      textAlign = TextAlign.Center,
                      maxLines = 1,
                    )
                  }
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = styleSub,
                    fontSize = 9.5.sp,
                    color = MutedLavender,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                  )
                }
              }
            }
          }

          if (config.audioStyle == ChakraAudioStyle.SOLFEGGIO_BINAURAL) {
            Text(
              text = "Pulso binaural sincronizado con la luz (usa audífonos):",
              fontSize = 11.sp,
              color = CreamText.copy(alpha = 0.88f),
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              BinauralWavePreset.entries.forEach { preset ->
                val active = config.binauralPreset == preset
                Surface(
                  modifier =
                    Modifier
                      .clip(CircleShape)
                      .clickable { onSelectBinauralPreset(preset) }
                      .testTag("opt_vital_binaural_${preset.name.lowercase()}"),
                  shape = CircleShape,
                  color =
                    if (active) lerp(MoonGold.copy(alpha = 0.25f), MoonGold, flashAlpha)
                    else NightIndigoBg,
                  border =
                    BorderStroke(
                      if (active) 2.2.dp else 1.dp,
                      if (active) lerp(MoonGold.copy(alpha = 0.35f), Color.White, flashAlpha)
                      else Color.White.copy(alpha = 0.2f),
                    ),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    if (active) {
                      FlashingActiveDot(color = Color.White, flash = flashAlpha, size = 6.dp)
                    }
                    Text(
                      text = preset.label,
                      fontSize = 11.sp,
                      fontWeight = FontWeight.Bold,
                      color = if (active) lerp(Color.White, DeepNightCard, flashAlpha) else Color.White,
                    )
                  }
                }
              }
            }
          } else if (config.audioStyle == ChakraAudioStyle.SOLFEGGIO_8D) {
            Text(
              text = "Sonido biofónico envolvente 360° en cada chakra (usa audífonos):",
              fontSize = 11.sp,
              color = CreamText.copy(alpha = 0.88f),
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Spatial8DSpeed.entries.forEach { speed ->
                val active = config.spatial8DSpeed == speed
                Surface(
                  modifier =
                    Modifier
                      .clip(CircleShape)
                      .clickable { onSelect8DSpeed(speed) }
                      .testTag("opt_vital_8d_${speed.name.lowercase()}"),
                  shape = CircleShape,
                  color =
                    if (active) lerp(MoonGold.copy(alpha = 0.25f), MoonGold, flashAlpha)
                    else NightIndigoBg,
                  border =
                    BorderStroke(
                      if (active) 2.2.dp else 1.dp,
                      if (active) lerp(MoonGold.copy(alpha = 0.35f), Color.White, flashAlpha)
                      else Color.White.copy(alpha = 0.2f),
                    ),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    if (active) {
                      FlashingActiveDot(color = Color.White, flash = flashAlpha, size = 6.dp)
                    }
                    Text(
                      text = speed.label,
                      fontSize = 11.sp,
                      fontWeight = FontWeight.Bold,
                      color = if (active) lerp(Color.White, DeepNightCard, flashAlpha) else Color.White,
                    )
                  }
                }
              }
            }
          }

          HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

          // Soothing Human Intro Voice Toggle + Instant Preview
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "🎙️ Voz guía de bienestar al iniciar y cerrar",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
              )
              Text(
                text =
                  when (introVoiceState) {
                    is IntroVoiceUiState.Preparing -> "✨ Preparando voz cálida..."
                    is IntroVoiceUiState.Speaking -> "🔊 ${introVoiceState.detail}"
                    is IntroVoiceUiState.Error -> "⚠️ ${introVoiceState.message}"
                    IntroVoiceUiState.Idle ->
                      if (hasCustomIntroAudio) {
                        "Audio propio cargado • listo sin internet"
                      } else {
                        "Voz relajante adaptada a ${activeIntroKey.soundDescriptor}"
                      }
                  },
                fontSize = 10.5.sp,
                color =
                  when (introVoiceState) {
                    is IntroVoiceUiState.Error -> Color(0xFFFFB4AB)
                    is IntroVoiceUiState.Preparing, is IntroVoiceUiState.Speaking -> MoonGold
                    IntroVoiceUiState.Idle -> MutedLavender
                  },
              )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Switch(
              checked = introVoiceEnabled,
              onCheckedChange = onToggleIntroVoice,
              modifier = Modifier.testTag("switch_vital_intro_voice"),
              colors =
                SwitchDefaults.colors(
                  checkedThumbColor = DeepNightCard,
                  checkedTrackColor = MoonGold,
                ),
            )
          }

          if (introVoiceEnabled) {
            FlowRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Surface(
                modifier =
                  Modifier
                    .clip(CircleShape)
                    .clickable { onPreviewIntroVoice(activeIntroKey) }
                    .testTag("btn_vital_preview_intro_voice"),
                shape = CircleShape,
                color = SuccessEmerald.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, SuccessEmerald.copy(alpha = 0.55f)),
              ) {
                Text(
                  text =
                    when (introVoiceState) {
                      is IntroVoiceUiState.Preparing -> "⏳ Preparando voz..."
                      is IntroVoiceUiState.Speaking -> "⏹️ Detener vista previa"
                      else -> "🎧 Escuchar voz guía"
                    },
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  color = Color(0xFFA7F3D0),
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
              }

              Surface(
                modifier =
                  Modifier
                    .clip(CircleShape)
                    .clickable { customIntroPicker.launch(arrayOf("audio/*")) }
                    .testTag("btn_vital_import_intro_voice"),
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, MoonGold.copy(alpha = 0.45f)),
              ) {
                Text(
                  text = if (hasCustomIntroAudio) "📂 Cambiar audio propio" else "📂 Audio propio (MP3)",
                  fontSize = 10.5.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = MoonGold,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
              }

              if (hasCustomIntroAudio) {
                Surface(
                  modifier =
                    Modifier
                      .clip(CircleShape)
                      .clickable { onDeleteCustomIntroAudio() }
                      .testTag("btn_vital_delete_intro_voice"),
                  shape = CircleShape,
                  color = Color(0xFF4C1D24),
                  border = BorderStroke(1.dp, Color(0xFFFFB4AB).copy(alpha = 0.45f)),
                ) {
                  Text(
                    text = "✕ Quitar",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFB4AB),
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                  )
                }
              }
            }
          }
        }
      }

      // Launch Action Buttons
      Surface(
        modifier =
          Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onStartVitalSession(PlaybackMode.SCREEN_ONLY) }
            .testTag("btn_vital_iniciar"),
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        shadowElevation = 5.dp,
      ) {
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .background(Brush.linearGradient(listOf(HealingGreenDarkStart, HealingGreenDarkEnd)))
              .padding(horizontal = 16.dp, vertical = 15.dp),
          contentAlignment = Alignment.Center,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = "✨ INICIAR ARMONIZACIÓN VITAL",
              fontSize = 15.sp,
              fontWeight = FontWeight.Black,
              color = HealingGreenText,
              textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = "${sequence.size} Chakras • $totalMinutes min · Luz, ${activeIntroKey.soundDescriptor} y mantras",
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              color = HealingGreenText.copy(alpha = 0.88f),
              textAlign = TextAlign.Center,
            )
          }
        }
      }

      Surface(
        modifier =
          Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .alpha(if (hasAnyMusic) 1f else 0.72f)
            .clip(RoundedCornerShape(14.dp))
            .clickable {
              if (hasAnyMusic) onStartVitalSession(PlaybackMode.MUSIC)
              else onOpenMantras()
            }
            .testTag("btn_vital_iniciar_musica"),
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, HealingSageEnd),
      ) {
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .background(Brush.linearGradient(listOf(HealingSageStart, HealingSageEnd)))
              .padding(horizontal = 14.dp, vertical = 12.dp),
          contentAlignment = Alignment.Center,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = "🎵 Ejecutar con audio/música / mantras",
              fontSize = 13.5.sp,
              fontWeight = FontWeight.Black,
              color = HealingSageText,
              textAlign = TextAlign.Center,
            )
            Text(
              text =
                if (hasAnyMusic) "Combina tu música suave con los ${sequence.size} chakras"
                else "Sube una música en Mantras para activar esta opción",
              fontSize = 10.5.sp,
              fontWeight = FontWeight.Bold,
              color = HealingSageText.copy(alpha = 0.82f),
              textAlign = TextAlign.Center,
            )
          }
        }
      }

      Surface(
        modifier =
          Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onSendToPatient)
            .testTag("btn_vital_enviar_paciente"),
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
      ) {
        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .background(Brush.linearGradient(listOf(HealingGreenDarkStart, HealingGreenDarkEnd)))
              .padding(horizontal = 14.dp, vertical = 12.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text =
              if (canSendToPatient) "📲 Enviar esta Armonización a Consultante (QR)"
              else "🔒 Enviar a Consultante por QR (Plan PRO)",
            color = HealingGreenText,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
          )
          Text(
            text = "Prepara el plan diario de usuario con el número de sesiones para casa",
            color = HealingGreenText.copy(alpha = 0.90f),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
    }
  }
}
