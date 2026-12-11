package com.example.ui.screens

import android.net.Uri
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ChakraCatalog
import com.example.model.MantraCategory
import com.example.model.MantraItem
import com.example.model.TreatmentAudioSlot
import com.example.model.TreatmentAudioStudioState
import com.example.ui.components.IntiChakrasCompactHeader
import com.example.ui.components.TreatmentAudioStudioPanel
import com.example.ui.theme.CreamText
import com.example.ui.theme.DeepNightCard
import com.example.ui.theme.HealingGreenDarkEnd
import com.example.ui.theme.MoonGold
import com.example.ui.theme.MoonGoldWarm
import com.example.ui.theme.MutedLavender
import com.example.ui.theme.NightIndigoBg
import com.example.ui.theme.RecordCoral
import com.example.ui.theme.SlateCardSurface
import com.example.ui.theme.SuccessEmerald

enum class MantraHubTab {
  WELCOME,
  CLOSING,
  CHAKRA,
  SACRED,
  CUSTOM,
}

@Composable
fun MantraHubScreen(
  customMantras: List<MantraItem>,
  mantraVoiceSet: Set<String>,
  mantraMusicSet: Set<String>,
  treatmentAudioState: TreatmentAudioStudioState,
  initialTab: MantraHubTab = MantraHubTab.WELCOME,
  onStartTreatmentRecording: (TreatmentAudioSlot) -> Unit,
  onStopAndSaveTreatmentRecording: () -> Unit,
  onCancelTreatmentRecording: () -> Unit,
  onImportTreatmentAudio: (TreatmentAudioSlot, Uri) -> Unit,
  onToggleTreatmentPreview: (TreatmentAudioSlot) -> Unit,
  onDeleteTreatmentAudio: (TreatmentAudioSlot) -> Unit,
  onTreatmentPermissionResult: (TreatmentAudioSlot, Boolean, Boolean) -> Unit,
  onDismissTreatmentPermissionHelp: () -> Unit,
  onStopTreatmentStudioOnExit: () -> Unit,
  onOpenMantraStudio: (MantraItem) -> Unit,
  onUseMantraInSession: (MantraItem) -> Unit,
  onCreateCustomMantra: (title: String, tag: String, text: String, meaning: String) -> Unit,
  onDeleteCustomMantra: (String) -> Unit,
  onBackToPortada: () -> Unit,
) {
  var activeTab by remember { mutableStateOf(initialTab) }
  var showCreateDialog by remember { mutableStateOf(false) }
  var deleteTarget by remember { mutableStateOf<MantraItem?>(null) }

  LaunchedEffect(initialTab) {
    activeTab = initialTab
  }

  DisposableEffect(Unit) {
    onDispose {
      onStopTreatmentStudioOnExit()
    }
  }

  val displayedMantras =
    when (activeTab) {
      MantraHubTab.CHAKRA -> ChakraCatalog.chakraMantras
      MantraHubTab.SACRED -> ChakraCatalog.sacredMantras
      MantraHubTab.CUSTOM -> customMantras
      MantraHubTab.WELCOME, MantraHubTab.CLOSING -> emptyList()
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
                .weight(1f)
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(onClick = onBackToPortada)
                .testTag("btn_mantras_volver"),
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
                .weight(1.2f)
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable { showCreateDialog = true }
                .testTag("btn_crear_mantra"),
            shape = CircleShape,
            color = SuccessEmerald.copy(alpha = 0.22f),
            border = BorderStroke(1.dp, SuccessEmerald.copy(alpha = 0.7f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = Color(0xFFA7F3D0),
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "Crear mi mantra",
                color = Color(0xFFA7F3D0),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }

      // Dedicated 2 Tabs: Audio de Inicio (Bienvenida) & Audio de Cierre (Final)
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val treatmentTabs =
            listOf(
              Triple(
                MantraHubTab.WELCOME,
                if (treatmentAudioState.hasWelcomeAudio) "🌅 Inicio • Bienvenida ✅"
                else "🌅 Inicio • Bienvenida",
                Color(0xFFF5D36F),
              ),
              Triple(
                MantraHubTab.CLOSING,
                if (treatmentAudioState.hasClosingAudio) "🌙 Cierre • Final ✅"
                else "🌙 Cierre • Final",
                Color(0xFFA78BFA),
              ),
            )
          treatmentTabs.forEach { (tab, label, accent) ->
            val selected = activeTab == tab
            Surface(
              modifier =
                Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .clip(RoundedCornerShape(14.dp))
                  .clickable { activeTab = tab }
                  .testTag("tab_treatment_${tab.name.lowercase()}"),
              shape = RoundedCornerShape(14.dp),
              color = if (selected) accent else DeepNightCard,
              border =
                BorderStroke(
                  if (selected) 1.5.dp else 1.dp,
                  if (selected) accent else accent.copy(alpha = 0.45f),
                ),
            ) {
              Box(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = label,
                  color = if (selected) DeepNightCard else accent,
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.Black,
                  maxLines = 1,
                )
              }
            }
          }
        }
      }

      // 3 Mantra Category tabs
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          val tabs =
            listOf(
              MantraHubTab.CHAKRA to "🌈 Chakras (9)",
              MantraHubTab.SACRED to "🕉️ Sagrados (6)",
              MantraHubTab.CUSTOM to "✨ Míos (${customMantras.size})",
            )
          tabs.forEach { (cat, label) ->
            val selected = activeTab == cat
            Surface(
              modifier =
                Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .clip(CircleShape)
                  .clickable { activeTab = cat }
                  .testTag("tab_mantra_${cat.name.lowercase()}"),
              shape = CircleShape,
              color = if (selected) MoonGold else DeepNightCard,
              border =
                BorderStroke(
                  1.dp,
                  if (selected) MoonGold else Color.White.copy(alpha = 0.18f),
                ),
            ) {
              Box(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = label,
                  color = if (selected) DeepNightCard else CreamText,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                )
              }
            }
          }
        }
      }

      if (activeTab == MantraHubTab.WELCOME || activeTab == MantraHubTab.CLOSING) {
        val activeSlot =
          if (activeTab == MantraHubTab.WELCOME) TreatmentAudioSlot.WELCOME
          else TreatmentAudioSlot.CLOSING
        item(key = "treatment_studio_${activeSlot.name}") {
          TreatmentAudioStudioPanel(
            slot = activeSlot,
            state = treatmentAudioState,
            onStartRecording = onStartTreatmentRecording,
            onStopAndSaveRecording = onStopAndSaveTreatmentRecording,
            onCancelRecording = onCancelTreatmentRecording,
            onImportAudio = onImportTreatmentAudio,
            onTogglePreview = onToggleTreatmentPreview,
            onDeleteAudio = onDeleteTreatmentAudio,
            onPermissionResult = onTreatmentPermissionResult,
            onDismissPermissionHelp = onDismissTreatmentPermissionHelp,
          )
        }
      } else if (displayedMantras.isEmpty()) {
        item {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = DeepNightCard,
            border = BorderStroke(1.dp, MoonGold.copy(alpha = 0.3f)),
          ) {
            Column(
              modifier = Modifier.padding(20.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(text = "🕉️", fontSize = 34.sp)
              Text(
                text = "Aún no has creado mantras propios",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MoonGold,
                textAlign = TextAlign.Center,
              )
              Text(
                text =
                  "Escribe tus propias afirmaciones o mantras favoritos para verlos en pantalla, grabarlos con tu voz o combinarlos con cualquier frecuencia Solfeggio.",
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                color = CreamText,
                textAlign = TextAlign.Center,
              )
              Button(
                onClick = { showCreateDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = SuccessEmerald),
                shape = RoundedCornerShape(12.dp),
              ) {
                Text("+ Crear mi primer mantra", color = Color.White, fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      } else {
        items(displayedMantras, key = { it.id }) { mantra ->
          MantraLibraryCard(
            mantra = mantra,
            hasVoice = mantraVoiceSet.contains(mantra.id),
            hasMusic = mantraMusicSet.contains(mantra.id),
            onOpenStudio = { onOpenMantraStudio(mantra) },
            onUseInSession = { onUseMantraInSession(mantra) },
            onDeleteCustom =
              if (mantra.category == MantraCategory.CUSTOM) {
                { deleteTarget = mantra }
              } else null,
          )
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }

  if (showCreateDialog) {
    CreateMantraDialog(
      onDismiss = { showCreateDialog = false },
      onSave = { title, tag, text, meaning ->
        onCreateCustomMantra(title, tag, text, meaning)
        activeTab = MantraHubTab.CUSTOM
        showCreateDialog = false
      },
    )
  }

  deleteTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      containerColor = DeepNightCard,
      titleContentColor = Color.White,
      textContentColor = Color(0xFFE8EAF6),
      title = { Text("¿Eliminar \"${target.title}\"?", fontWeight = FontWeight.Bold) },
      text = { Text("También se borrará la grabación o audio asociado a este mantra.") },
      confirmButton = {
        Button(
          onClick = {
            onDeleteCustomMantra(target.id)
            deleteTarget = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = RecordCoral),
        ) {
          Text("Eliminar", color = Color.White, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { deleteTarget = null }) {
          Text("Cancelar", color = MoonGoldWarm)
        }
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MantraLibraryCard(
  mantra: MantraItem,
  hasVoice: Boolean,
  hasMusic: Boolean,
  onOpenStudio: () -> Unit,
  onUseInSession: () -> Unit,
  onDeleteCustom: (() -> Unit)?,
) {
  Surface(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .clickable(onClick = onOpenStudio)
        .testTag("card_mantra_${mantra.id}"),
    shape = RoundedCornerShape(16.dp),
    color = SlateCardSurface,
    border = BorderStroke(1.dp, mantra.accentColor.copy(alpha = 0.45f)),
    shadowElevation = 3.dp,
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Surface(shape = CircleShape, color = mantra.accentColor.copy(alpha = 0.25f)) {
              Text(
                text = mantra.bijaOrTag,
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
              )
            }
            if (hasVoice) {
              Surface(shape = CircleShape, color = SuccessEmerald) {
                Text(
                  text = "✅ Voz",
                  color = Color.White,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
              }
            }
            if (hasMusic) {
              Surface(shape = CircleShape, color = HealingGreenDarkEnd) {
                Text(
                  text = "🎵 Audio",
                  color = Color.White,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
              }
            }
          }
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = mantra.title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
          )
        }

        if (onDeleteCustom != null) {
          IconButton(
            onClick = onDeleteCustom,
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = "Eliminar mantra",
              tint = Color(0xFFFCA5A5),
            )
          }
        }
      }

      Text(
        text = "“${mantra.text}”",
        fontSize = 13.sp,
        fontStyle = FontStyle.Italic,
        lineHeight = 18.sp,
        color = MoonGold,
      )

      Text(
        text = mantra.meaning,
        fontSize = 11.5.sp,
        color = MutedLavender,
      )

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Surface(
          modifier =
            Modifier
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(10.dp))
              .clickable(onClick = onOpenStudio),
          shape = RoundedCornerShape(10.dp),
          color = RecordCoral.copy(alpha = 0.22f),
          border = BorderStroke(1.dp, RecordCoral.copy(alpha = 0.6f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Mic,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
              text = "Grabar / Subir audio",
              color = Color.White,
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold,
            )
          }
        }

        Surface(
          modifier =
            Modifier
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(10.dp))
              .clickable(onClick = onUseInSession),
          shape = RoundedCornerShape(10.dp),
          color = HealingGreenDarkEnd,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.PlayArrow,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "Usar en sesión",
              color = Color.White,
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CreateMantraDialog(
  onDismiss: () -> Unit,
  onSave: (title: String, tag: String, text: String, meaning: String) -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var tag by remember { mutableStateOf("") }
  var text by remember { mutableStateOf("") }
  var meaning by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = DeepNightCard,
    titleContentColor = MoonGold,
    textContentColor = Color.White,
    title = { Text("✨ Crear mi propio mantra", fontWeight = FontWeight.Black) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Título del mantra") },
          placeholder = { Text("Ej. Paz en mi hogar") },
          singleLine = true,
          colors = dialogFieldColors(),
        )
        OutlinedTextField(
          value = tag,
          onValueChange = { tag = it },
          label = { Text("Palabra clave / Bija (opcional)") },
          placeholder = { Text("Ej. OM / PAZ") },
          singleLine = true,
          colors = dialogFieldColors(),
        )
        OutlinedTextField(
          value = text,
          onValueChange = { text = it },
          label = { Text("Frase o mantra para recitar") },
          placeholder = { Text("Ej. Respiro luz, suelto el miedo...") },
          minLines = 2,
          maxLines = 4,
          colors = dialogFieldColors(),
        )
        OutlinedTextField(
          value = meaning,
          onValueChange = { meaning = it },
          label = { Text("Intención (opcional)") },
          placeholder = { Text("Ej. Calma diaria y gratitud") },
          singleLine = true,
          colors = dialogFieldColors(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(title, tag, text, meaning) },
        enabled = title.isNotBlank() && text.isNotBlank(),
        colors = ButtonDefaults.buttonColors(containerColor = SuccessEmerald),
      ) {
        Text("Guardar mantra", color = Color.White, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancelar", color = MoonGoldWarm)
      }
    },
  )
}

@Composable
private fun dialogFieldColors() =
  OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedBorderColor = MoonGold,
    unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
    focusedLabelColor = MoonGold,
    unfocusedLabelColor = MutedLavender,
  )
