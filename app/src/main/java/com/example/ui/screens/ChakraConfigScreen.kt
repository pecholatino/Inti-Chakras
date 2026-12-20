package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.IntroVoiceUiState
import com.example.model.BinauralWavePreset
import com.example.model.ChakraAudioStyle
import com.example.model.IntroVoiceKey
import com.example.model.MantraItem
import com.example.model.PlaybackMode
import com.example.model.Spatial8DSpeed
import com.example.ui.ChakraSessionConfig
import androidx.compose.ui.graphics.lerp
import com.example.ui.components.FlashingActiveDot
import com.example.ui.components.IntiChakrasCompactHeader
import com.example.ui.components.rememberActiveTabFlash
import com.example.ui.theme.CreamText
import com.example.ui.theme.DeepNightCard
import com.example.ui.theme.HealingGreenDarkEnd
import com.example.ui.theme.HealingGreenDarkStart
import com.example.ui.theme.HealingGreenText
import com.example.ui.theme.HealingMintEnd
import com.example.ui.theme.HealingMintStart
import com.example.ui.theme.HealingMintText
import com.example.ui.theme.HealingSageEnd
import com.example.ui.theme.HealingSageStart
import com.example.ui.theme.HealingSageText
import com.example.ui.theme.MoonGold
import com.example.ui.theme.MoonGoldWarm
import com.example.ui.theme.MutedLavender
import com.example.ui.theme.NightIndigoBg
import com.example.ui.theme.RecordCoral
import com.example.ui.theme.RecordCoralSoft
import com.example.ui.theme.SuccessEmerald

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChakraConfigScreen(
  config: ChakraSessionConfig,
  selectedMantra: MantraItem,
  allMantras: List<MantraItem>,
  mantraVoiceSet: Set<String>,
  mantraMusicSet: Set<String>,
  canUseVoice: Boolean,
  canSendToPatient: Boolean = true,
  isPlayingVoicePreview: Boolean,
  isPlayingMusicPreview: Boolean,
  previewProgress: Float,
  introVoiceEnabled: Boolean,
  introVoiceState: IntroVoiceUiState,
  onSelectAudioStyle: (ChakraAudioStyle) -> Unit,
  onSelectBinauralPreset: (BinauralWavePreset) -> Unit,
  onSelect8DSpeed: (Spatial8DSpeed) -> Unit,
  onSelectDuration: (Int) -> Unit,
  onSelectVoiceRepeat: (Int) -> Unit,
  onSelectMantra: (String) -> Unit,
  onToggleIntroVoice: (Boolean) -> Unit,
  onPreviewIntroVoice: (IntroVoiceKey) -> Unit,
  onOpenMantraStudio: (String) -> Unit,
  onToggleVoicePreview: () -> Unit,
  onToggleMusicPreview: () -> Unit,
  onUpgradeToPro: () -> Unit,
  onSendToPatient: () -> Unit = {},
  onStartSession: (PlaybackMode) -> Unit,
  onBack: () -> Unit,
) {
  val freq = config.frequency
  val hasSelectedVoice = mantraVoiceSet.contains(selectedMantra.id)
  val hasAnyMusic = mantraMusicSet.contains(selectedMantra.id) || mantraMusicSet.isNotEmpty()
  val cardTextColor = if (freq.isLightColor) Color(0xFF171206) else Color.White
  val cardSubtleColor = if (freq.isLightColor) Color(0xFF3E3012) else Color.White.copy(alpha = 0.88f)

  var showMantraPicker by remember { mutableStateOf(false) }
  var showProUpgradeDialog by remember { mutableStateOf(false) }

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

      // Top bar: Back + Record/Edit Mantra
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          modifier =
            Modifier
              .weight(1.2f)
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .clickable(onClick = onBack)
              .testTag("btn_chakra_cfg_volver"),
          shape = CircleShape,
          color = MoonGoldWarm.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.45f)),
        ) {
          Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "← Otros Chakras",
              color = MoonGoldWarm,
              fontSize = 12.sp,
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
              .clickable {
                if (canUseVoice) onOpenMantraStudio(selectedMantra.id)
                else showProUpgradeDialog = true
              }
              .testTag("btn_chakra_cfg_grabar"),
          shape = CircleShape,
          color = RecordCoral.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, RecordCoral.copy(alpha = 0.40f)),
        ) {
          Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = if (canUseVoice) "🎙️ Grabar Mantra" else "🔒 Grabar (PRO)",
              color = RecordCoralSoft,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      // Synchronized Chakra Color Hero Card
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = freq.color,
        shadowElevation = 6.dp,
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
          ) {
            Text(
              text = "${freq.emoji} ${freq.hz} Hz • ${freq.spanishName.uppercase()}",
              fontSize = 18.sp,
              fontWeight = FontWeight.Black,
              color = cardTextColor,
              textAlign = TextAlign.Center,
            )
            Surface(
              shape = CircleShape,
              color = cardTextColor.copy(alpha = 0.16f),
            ) {
              Text(
                text = "${config.durationMinutes} MIN",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Black,
                color = cardTextColor,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
              )
            }
          }

          Spacer(modifier = Modifier.height(3.dp))
          Text(
            text = "${freq.sanskritName} • ${freq.purpose}",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = cardSubtleColor,
            textAlign = TextAlign.Center,
          )

          Spacer(modifier = Modifier.height(9.dp))
          HorizontalDivider(color = cardTextColor.copy(alpha = 0.22f), thickness = 1.dp)
          Spacer(modifier = Modifier.height(9.dp))

          Text(
            text = "MANTRA ACTIVO • ${selectedMantra.bijaOrTag}",
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.9.sp,
            color = cardSubtleColor,
          )
          Spacer(modifier = Modifier.height(3.dp))
          Text(
            text = "“${selectedMantra.text}”",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            fontStyle = FontStyle.Italic,
            lineHeight = 19.sp,
            color = cardTextColor,
            textAlign = TextAlign.Center,
          )

          Spacer(modifier = Modifier.height(8.dp))
          Surface(
            modifier =
              Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable { showMantraPicker = true }
                .testTag("btn_cambiar_mantra"),
            shape = CircleShape,
            color = cardTextColor.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, cardTextColor.copy(alpha = 0.35f)),
          ) {
            Text(
              text = "🔄 Cambiar mantra guía",
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold,
              color = cardTextColor,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }
        }
      }

      // Audio Mode & Duration Configuration Card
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
            text = "🎧 MODO DE FRECUENCIA",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.8.sp,
            color = MoonGold,
          )

          val flashAlpha = rememberActiveTabFlash("chakra_mode_flash")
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
                  ChakraAudioStyle.PURE_SOLFEGGIO -> "${freq.hz} Hz"
                  ChakraAudioStyle.SOLFEGGIO_BINAURAL -> "${freq.hz} + pulso"
                  ChakraAudioStyle.SOLFEGGIO_8D -> "${freq.hz} envolvente"
                }
              Surface(
                modifier =
                  Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectAudioStyle(style) }
                    .testTag("opt_audio_${style.name.lowercase()}"),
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
                    color = if (selected) CreamText else MutedLavender,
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
                      .testTag("opt_binaural_${preset.name.lowercase()}"),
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
              text = "Sonido envolvente 360° a ${freq.hz} Hz alrededor de tu cabeza (usa audífonos):",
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
                      .testTag("opt_8d_${speed.name.lowercase()}"),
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

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "⏱️ DURACIÓN",
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Black,
              color = MoonGold,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
              listOf(5, 10, 15, 20, 30).forEach { mins ->
                val active = config.durationMinutes == mins
                Surface(
                  modifier =
                    Modifier
                      .clip(CircleShape)
                      .clickable { onSelectDuration(mins) }
                      .testTag("opt_dur_$mins"),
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
                  Text(
                    text = "${mins}m",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (active) lerp(Color.White, DeepNightCard, flashAlpha) else Color.White,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                  )
                }
              }
            }
          }

          if (canUseVoice && hasSelectedVoice) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "🔁 Repetir mi voz cada",
                fontSize = 11.sp,
                color = MutedLavender,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(20, 30, 45).forEach { sec ->
                  val active = config.voiceRepeatSeconds == sec
                  Surface(
                    modifier =
                      Modifier
                        .clip(CircleShape)
                        .clickable { onSelectVoiceRepeat(sec) },
                    shape = CircleShape,
                    color =
                      if (active) lerp(SuccessEmerald.copy(alpha = 0.28f), SuccessEmerald, flashAlpha)
                      else NightIndigoBg,
                    border =
                      BorderStroke(
                        if (active) 2.2.dp else 1.dp,
                        if (active) lerp(SuccessEmerald.copy(alpha = 0.4f), Color.White, flashAlpha)
                        else Color.White.copy(alpha = 0.2f),
                      ),
                  ) {
                    Text(
                      text = "${sec}s",
                      fontSize = 10.5.sp,
                      fontWeight = FontWeight.Bold,
                      color = Color.White,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                  }
                }
              }
            }
          }

          HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

          val introKey = IntroVoiceKey.forChakra(config.audioStyle, isVitalJourney = false)
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "🎙️ Voz guía relajante al iniciar y cerrar",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
              )
              Text(
                text =
                  when (introVoiceState) {
                    is IntroVoiceUiState.Preparing -> "✨ Preparando voz guía..."
                    is IntroVoiceUiState.Speaking -> "🔊 ${introVoiceState.detail}"
                    is IntroVoiceUiState.Error -> "⚠️ ${introVoiceState.message}"
                    IntroVoiceUiState.Idle -> introKey.soundDescriptor
                  },
                fontSize = 10.sp,
                color =
                  when (introVoiceState) {
                    is IntroVoiceUiState.Error -> Color(0xFFFFB4AB)
                    is IntroVoiceUiState.Preparing, is IntroVoiceUiState.Speaking -> MoonGold
                    IntroVoiceUiState.Idle -> MutedLavender
                  },
              )
            }
            if (introVoiceEnabled) {
              Surface(
                modifier =
                  Modifier
                    .clip(CircleShape)
                    .clickable { onPreviewIntroVoice(introKey) }
                    .testTag("btn_chakra_preview_intro_voice"),
                shape = CircleShape,
                color = SuccessEmerald.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, SuccessEmerald.copy(alpha = 0.5f)),
              ) {
                Text(
                  text = if (introVoiceState is IntroVoiceUiState.Speaking) "⏹️" else "▶ Oír",
                  fontSize = 10.5.sp,
                  fontWeight = FontWeight.Bold,
                  color = Color(0xFFA7F3D0),
                  modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                )
              }
            }
            Switch(
              checked = introVoiceEnabled,
              onCheckedChange = onToggleIntroVoice,
              modifier = Modifier.padding(start = 6.dp).testTag("switch_chakra_intro_voice"),
              colors =
                SwitchDefaults.colors(
                  checkedThumbColor = DeepNightCard,
                  checkedTrackColor = MoonGold,
                ),
            )
          }
        }
      }

      // 3 Launch Modes matching Tuta Killa's clear healing-green UX
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        // 1) Con mi voz (Mantra) + Escuchar
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ChakraLaunchButton(
              modifier = Modifier.weight(1f).fillMaxHeight(),
              title = if (canUseVoice) "🔊 Ejecutar con mi voz" else "🔒 Ejecutar con mi voz (PRO)",
              subtitle =
                when {
                  !canUseVoice -> "Exclusivo Plan PRO • Toca"
                  hasSelectedVoice -> "Mantra cada ${config.voiceRepeatSeconds}s"
                  else -> "Falta grabar • Toca aquí"
                },
              gradient = Brush.linearGradient(listOf(HealingGreenDarkStart, HealingGreenDarkEnd)),
              textColor = HealingGreenText,
              enabledStyle = canUseVoice && hasSelectedVoice,
              clickableEnabled = true,
              border = null,
              testTag = "btn_chakra_iniciar_voz",
              onClick = {
                when {
                  !canUseVoice -> showProUpgradeDialog = true
                  hasSelectedVoice -> onStartSession(PlaybackMode.VOICE)
                  else -> onOpenMantraStudio(selectedMantra.id)
                }
              },
            )

            ChakraLaunchButton(
              modifier = Modifier.weight(0.55f).fillMaxHeight(),
              title = if (isPlayingVoicePreview) "⏹️ Detener" else "🎧 Oír",
              subtitle =
                if (canUseVoice && hasSelectedVoice) "Mi voz"
                else if (!canUseVoice) "PRO"
                else "Sin voz",
              gradient = Brush.linearGradient(listOf(HealingGreenDarkStart, HealingGreenDarkEnd)),
              textColor = HealingGreenText,
              enabledStyle = canUseVoice && hasSelectedVoice,
              clickableEnabled = canUseVoice && hasSelectedVoice,
              border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
              testTag = "btn_chakra_oir_voz",
              onClick = onToggleVoicePreview,
            )
          }

          if (isPlayingVoicePreview) {
            Spacer(modifier = Modifier.height(5.dp))
            LinearProgressIndicator(
              progress = { previewProgress },
              modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
              color = MoonGoldWarm,
              trackColor = Color.White.copy(alpha = 0.16f),
            )
          }
        }

        // 2) Con audio / música de mantra + Escuchar
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ChakraLaunchButton(
              modifier = Modifier.weight(1f).fillMaxHeight(),
              title = "🎵 Ejecutar con audio/música",
              subtitle =
                if (hasAnyMusic) "Audio de mantra + ${freq.hz} Hz"
                else "Sube un audio • Toca aquí",
              gradient = Brush.linearGradient(listOf(HealingSageStart, HealingSageEnd)),
              textColor = HealingSageText,
              enabledStyle = hasAnyMusic,
              clickableEnabled = true,
              border = null,
              testTag = "btn_chakra_iniciar_musica",
              onClick = {
                if (hasAnyMusic) onStartSession(PlaybackMode.MUSIC)
                else onOpenMantraStudio(selectedMantra.id)
              },
            )

            ChakraLaunchButton(
              modifier = Modifier.weight(0.55f).fillMaxHeight(),
              title = if (isPlayingMusicPreview) "⏹️ Detener" else "🎧 Oír",
              subtitle = if (hasAnyMusic) "Audio" else "Sin audio",
              gradient = Brush.linearGradient(listOf(HealingSageStart, HealingSageEnd)),
              textColor = HealingSageText,
              enabledStyle = hasAnyMusic,
              clickableEnabled = hasAnyMusic,
              border = BorderStroke(1.dp, HealingGreenDarkStart.copy(alpha = 0.35f)),
              testTag = "btn_chakra_oir_musica",
              onClick = onToggleMusicPreview,
            )
          }

          if (isPlayingMusicPreview) {
            Spacer(modifier = Modifier.height(5.dp))
            LinearProgressIndicator(
              progress = { previewProgress },
              modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
              color = MoonGoldWarm,
              trackColor = Color.White.copy(alpha = 0.16f),
            )
          }
        }

        // 3) Solo luz + frecuencia
        ChakraLaunchButton(
          modifier = Modifier.fillMaxWidth(),
          title = "✨ Ejecutar solo luz + ${freq.hz} Hz",
          subtitle = "Color sincronizado + mantra guía en pantalla",
          gradient = Brush.linearGradient(listOf(HealingMintStart, HealingMintEnd)),
          textColor = HealingMintText,
          enabledStyle = true,
          clickableEnabled = true,
          border = BorderStroke(1.dp, HealingSageEnd),
          testTag = "btn_chakra_iniciar_pantalla",
          onClick = { onStartSession(PlaybackMode.SCREEN_ONLY) },
        )

        // 4) Enviar este tratamiento por QR a paciente
        Surface(
          modifier =
            Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(14.dp))
              .clickable(onClick = onSendToPatient)
              .testTag("btn_chakra_enviar_paciente"),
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
                if (canSendToPatient) "📲 Enviar Guía Diaria a Consultante (QR)"
                else "🔒 Enviar a Consultante por QR (Plan PRO)",
              color = HealingGreenText,
              fontSize = 13.5.sp,
              fontWeight = FontWeight.Black,
              textAlign = TextAlign.Center,
            )
            Text(
              text = "Configura cuántas sesiones diarias llevará a casa",
              color = HealingGreenText.copy(alpha = 0.90f),
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold,
              textAlign = TextAlign.Center,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))
    }
  }

  // Mantra Picker Dialog
  if (showMantraPicker) {
    AlertDialog(
      onDismissRequest = { showMantraPicker = false },
      containerColor = DeepNightCard,
      titleContentColor = MoonGold,
      title = {
        Text(
          text = "🕉️ Elige un mantra guía",
          fontWeight = FontWeight.Black,
          fontSize = 17.sp,
        )
      },
      text = {
        LazyColumn(
          modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(allMantras, key = { it.id }) { m ->
            val isCurrent = m.id == selectedMantra.id
            val hasV = mantraVoiceSet.contains(m.id)
            val hasM = mantraMusicSet.contains(m.id)
            Surface(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable {
                    onSelectMantra(m.id)
                    showMantraPicker = false
                  },
              shape = RoundedCornerShape(12.dp),
              color = if (isCurrent) m.accentColor.copy(alpha = 0.22f) else NightIndigoBg,
              border =
                BorderStroke(
                  if (isCurrent) 1.5.dp else 1.dp,
                  if (isCurrent) MoonGold else Color.White.copy(alpha = 0.14f),
                ),
            ) {
              Column(modifier = Modifier.padding(10.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = m.title,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                  )
                  if (hasV) {
                    Text(text = "🎙️", fontSize = 12.sp)
                  }
                  if (hasM) {
                    Text(text = "🎵", fontSize = 12.sp)
                  }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = "“${m.text}”",
                  fontSize = 11.5.sp,
                  fontStyle = FontStyle.Italic,
                  color = CreamText.copy(alpha = 0.88f),
                )
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showMantraPicker = false }) {
          Text("Cerrar", color = MoonGoldWarm, fontWeight = FontWeight.Bold)
        }
      },
    )
  }

  if (showProUpgradeDialog) {
    AlertDialog(
      onDismissRequest = { showProUpgradeDialog = false },
      containerColor = DeepNightCard,
      titleContentColor = MoonGoldWarm,
      textContentColor = Color(0xFFE8EAF6),
      title = {
        Text(text = "👑 Función del Plan PRO", fontWeight = FontWeight.Black)
      },
      text = {
        Text(
          text =
            "Tu Plan Básico incluye los 7 Chakras, 174/285 Hz, luz sincronizada, tono puro/binaural/8D, mantras guía y música.\n\nPara grabar y escuchar tus mantras con tu propia voz, actualiza al Plan PRO."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showProUpgradeDialog = false
            onUpgradeToPro()
          },
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
        ) {
          Text("Subir a Plan PRO", color = Color.White, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showProUpgradeDialog = false }) {
          Text("Ahora no", color = MoonGoldWarm)
        }
      },
    )
  }
}

@Composable
private fun ChakraLaunchButton(
  modifier: Modifier = Modifier,
  title: String,
  subtitle: String?,
  gradient: Brush,
  textColor: Color,
  enabledStyle: Boolean,
  clickableEnabled: Boolean,
  border: BorderStroke?,
  testTag: String,
  onClick: () -> Unit,
) {
  Surface(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .alpha(if (enabledStyle) 1f else 0.50f)
        .clip(RoundedCornerShape(14.dp))
        .clickable(enabled = clickableEnabled, onClick = onClick)
        .testTag(testTag),
    shape = RoundedCornerShape(14.dp),
    color = Color.Transparent,
    shadowElevation = if (enabledStyle) 4.dp else 0.dp,
    border = border,
  ) {
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(gradient)
          .padding(horizontal = 10.dp, vertical = 13.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = title,
          fontSize = 14.sp,
          fontWeight = FontWeight.Black,
          color = textColor,
          textAlign = TextAlign.Center,
        )
        if (subtitle != null) {
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = subtitle,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = textColor.copy(alpha = 0.85f),
            textAlign = TextAlign.Center,
          )
        }
      }
    }
  }
}
