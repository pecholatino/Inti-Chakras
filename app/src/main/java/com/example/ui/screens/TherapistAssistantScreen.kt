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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AssistantChatMessage
import com.example.ai.RecommendedProtocol
import com.example.ai.TherapistAssistantUiState
import com.example.ai.TherapistQuickPrompts
import com.example.model.QuickTreatmentCatalog
import com.example.ui.theme.CreamText
import com.example.ui.theme.DeepNightCard
import com.example.ui.theme.MoonGold
import com.example.ui.theme.MoonGoldWarm
import com.example.ui.theme.MutedLavender
import com.example.ui.theme.NightIndigoBg
import com.example.ui.theme.RecordCoral
import com.example.ui.theme.SlateCardSurface
import com.example.ui.theme.SuccessEmerald

private val AssistantTeal = Color(0xFF40E0D0)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TherapistAssistantScreen(
  state: TherapistAssistantUiState,
  onSendMessage: (String) -> Unit,
  onApplyProtocol: (RecommendedProtocol) -> Unit,
  onRecordSuggestedMantra: (RecommendedProtocol) -> Unit,
  onActivatePhoneDebugToken: () -> Unit,
  onResetChat: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler { onBack() }

  var inputText by rememberSaveable { mutableStateOf("") }
  val listState = rememberLazyListState()

  LaunchedEffect(state.messages.size, state.isLoading) {
    val targetIndex = (state.messages.size + if (state.isLoading) 1 else 0 - 1).coerceAtLeast(0)
    if (state.messages.isNotEmpty()) {
      listState.animateScrollToItem(targetIndex)
    }
  }

  fun submitCurrentInput() {
    val trimmed = inputText.trim()
    if (trimmed.isNotEmpty() && !state.isLoading) {
      inputText = ""
      onSendMessage(trimmed)
    }
  }

  Scaffold(
    containerColor = NightIndigoBg,
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        color = DeepNightCard,
        shadowElevation = 6.dp,
        border = BorderStroke(0.8.dp, MoonGoldWarm.copy(alpha = 0.24f)),
      ) {
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .statusBarsPadding()
              .padding(horizontal = 8.dp, vertical = 6.dp),
          contentAlignment = Alignment.Center,
        ) {
          Row(
            modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            IconButton(
              onClick = onBack,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_ai_volver"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Volver",
                tint = MoonGoldWarm,
              )
            }

            Column(
              modifier = Modifier.weight(1f),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.AutoAwesome,
                  contentDescription = null,
                  tint = MoonGold,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = "ASISTENTE TERAPÉUTICO IA",
                  fontSize = 13.5.sp,
                  fontWeight = FontWeight.Black,
                  letterSpacing = 0.8.sp,
                  color = MoonGold,
                )
              }
              Text(
                text = "Sugiere protocolos • Tú decides antes de iniciar",
                fontSize = 10.5.sp,
                color = MutedLavender,
                textAlign = TextAlign.Center,
                maxLines = 1,
              )
            }

            IconButton(
              onClick = onResetChat,
              enabled = !state.isLoading,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_ai_nueva_consulta"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = "Nueva consulta",
                tint = AssistantTeal,
              )
            }
          }
        }
      }
    },
    bottomBar = {
      Surface(
        modifier = Modifier.fillMaxWidth().imePadding(),
        color = DeepNightCard,
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.25f)),
      ) {
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .navigationBarsPadding()
              .padding(horizontal = 12.dp, vertical = 9.dp),
          contentAlignment = Alignment.Center,
        ) {
          Row(
            modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = inputText,
              onValueChange = { inputText = it },
              modifier = Modifier.weight(1f).testTag("input_ai_sintomas"),
              enabled = !state.isLoading,
              placeholder = {
                Text(
                  text = "Describe síntomas o meta del paciente...",
                  fontSize = 13.sp,
                  color = MutedLavender.copy(alpha = 0.8f),
                )
              },
              maxLines = 3,
              shape = RoundedCornerShape(18.dp),
              keyboardOptions =
                KeyboardOptions(
                  capitalization = KeyboardCapitalization.Sentences,
                  imeAction = ImeAction.Send,
                ),
              keyboardActions = KeyboardActions(onSend = { submitCurrentInput() }),
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedTextColor = Color.White,
                  unfocusedTextColor = Color.White,
                  focusedBorderColor = MoonGold,
                  unfocusedBorderColor = Color.White.copy(alpha = 0.24f),
                  focusedContainerColor = NightIndigoBg,
                  unfocusedContainerColor = NightIndigoBg,
                  cursorColor = MoonGold,
                ),
            )

            Surface(
              modifier =
                Modifier
                  .size(50.dp)
                  .clip(CircleShape)
                  .clickable(enabled = inputText.isNotBlank() && !state.isLoading) {
                    submitCurrentInput()
                  }
                  .testTag("btn_ai_enviar"),
              shape = CircleShape,
              color =
                if (inputText.isNotBlank() && !state.isLoading) MoonGold
                else Color.White.copy(alpha = 0.12f),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.Send,
                  contentDescription = "Enviar consulta",
                  tint =
                    if (inputText.isNotBlank() && !state.isLoading) DeepNightCard
                    else MutedLavender,
                  modifier = Modifier.size(22.dp),
                )
              }
            }
          }
        }
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier = Modifier.widthIn(max = 520.dp).fillMaxSize(),
      ) {
        // Quick-tap symptom presets strip
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState())
              .padding(horizontal = 12.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
          TherapistQuickPrompts.defaults.forEach { preset ->
            Surface(
              modifier =
                Modifier
                  .minimumInteractiveComponentSize()
                  .clip(CircleShape)
                  .clickable(enabled = !state.isLoading) { onSendMessage(preset.promptText) }
                  .testTag("chip_ai_${preset.label.lowercase().replace(" ", "_")}"),
              shape = CircleShape,
              color = SlateCardSurface,
              border = BorderStroke(1.dp, AssistantTeal.copy(alpha = 0.42f)),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Text(text = preset.emoji, fontSize = 13.sp)
                Text(
                  text = preset.label,
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.Bold,
                  color = CreamText,
                )
              }
            }
          }
        }

        LazyColumn(
          state = listState,
          modifier = Modifier.weight(1f).fillMaxWidth(),
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(items = state.messages, key = { it.id }) { msg ->
            ChatMessageBubble(
              message = msg,
              onApplyProtocol = onApplyProtocol,
              onRecordSuggestedMantra = onRecordSuggestedMantra,
              onActivatePhoneDebugToken = onActivatePhoneDebugToken,
              onRetry =
                if (msg.isError && state.lastFailedPrompt != null) {
                  { onSendMessage(state.lastFailedPrompt) }
                } else {
                  null
                },
            )
          }

          if (state.isLoading) {
            item(key = "loading_bubble") {
              AssistantThinkingBubble()
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatMessageBubble(
  message: AssistantChatMessage,
  onApplyProtocol: (RecommendedProtocol) -> Unit,
  onRecordSuggestedMantra: (RecommendedProtocol) -> Unit,
  onActivatePhoneDebugToken: () -> Unit,
  onRetry: (() -> Unit)?,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start,
  ) {
    Surface(
      modifier = Modifier.widthIn(max = 360.dp),
      shape =
        RoundedCornerShape(
          topStart = 18.dp,
          topEnd = 18.dp,
          bottomStart = if (message.isUser) 18.dp else 4.dp,
          bottomEnd = if (message.isUser) 4.dp else 18.dp,
        ),
      color =
        when {
          message.isUser -> Color(0xFF2B3560)
          message.isError -> Color(0xFF3A1D24)
          else -> DeepNightCard
        },
      border =
        BorderStroke(
          1.dp,
          when {
            message.isUser -> MoonGold.copy(alpha = 0.45f)
            message.isError -> RecordCoral.copy(alpha = 0.65f)
            else -> Color.White.copy(alpha = 0.14f)
          },
        ),
    ) {
      Column(
        modifier = Modifier.padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
      ) {
        if (!message.isUser) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Text(
              text = if (message.isError) "⚠️" else "✨",
              fontSize = 13.sp,
            )
            Text(
              text = if (message.isError) "Aviso del Asistente IA" else "Guía IA Inti Chakras",
              fontSize = 11.sp,
              fontWeight = FontWeight.Black,
              color = if (message.isError) Color(0xFFFFB4AB) else MoonGold,
            )
          }
        }

        Text(
          text = message.text,
          fontSize = 13.5.sp,
          lineHeight = 19.5.sp,
          color = if (message.isError) Color(0xFFFFE4E6) else CreamText,
        )

        message.appCheckDebugToken?.let { token ->
          val clipboardManager = LocalClipboardManager.current
          var copiedToken by remember(token) { mutableStateOf(false) }
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF1A1423),
            border = BorderStroke(1.dp, MoonGold.copy(alpha = 0.50f)),
          ) {
            Column(
              modifier = Modifier.padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = "🔑 Token de depuración de este teléfono:",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MoonGold,
              )
              Text(
                text = token,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
              )
              OutlinedButton(
                onClick = {
                  clipboardManager.setText(AnnotatedString(token))
                  copiedToken = true
                },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MoonGold.copy(alpha = 0.65f)),
                modifier = Modifier.height(40.dp).testTag("btn_ai_copiar_debug_token"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.ContentCopy,
                  contentDescription = null,
                  tint = MoonGold,
                  modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = if (copiedToken) "✅ Token copiado" else "Copiar token",
                  color = MoonGold,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }

        if (message.canSwitchToDebugToken && message.appCheckDebugToken == null) {
          OutlinedButton(
            onClick = onActivatePhoneDebugToken,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MoonGold.copy(alpha = 0.70f)),
            modifier = Modifier.fillMaxWidth().height(44.dp).testTag("btn_ai_activar_debug_token"),
          ) {
            Text(
              text = "🔑 Autorizar con token manual",
              color = MoonGold,
              fontWeight = FontWeight.Bold,
              fontSize = 12.sp,
            )
          }
        }

        if (onRetry != null) {
          Button(
            onClick = onRetry,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = RecordCoral),
            modifier = Modifier.height(44.dp).testTag("btn_ai_reintentar"),
          ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Reintentar", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
          }
        }

        message.protocol?.let { protocol ->
          ProtocolSuggestionCard(
            protocol = protocol,
            onApplyProtocol = { onApplyProtocol(protocol) },
            onRecordSuggestedMantra = { onRecordSuggestedMantra(protocol) },
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProtocolSuggestionCard(
  protocol: RecommendedProtocol,
  onApplyProtocol: () -> Unit,
  onRecordSuggestedMantra: () -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth().testTag("card_ai_protocolo_sugerido"),
    shape = RoundedCornerShape(15.dp),
    color = Color(0xFF171E3B),
    border = BorderStroke(1.3.dp, MoonGold.copy(alpha = 0.60f)),
  ) {
    Column(
      modifier =
        Modifier
          .background(
            Brush.verticalGradient(
              listOf(MoonGold.copy(alpha = 0.10f), Color.Transparent)
            )
          )
          .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      val matchedQuick = QuickTreatmentCatalog.findById(protocol.quickTreatmentId)
      if (matchedQuick != null) {
        Surface(
          shape = CircleShape,
          color = SuccessEmerald.copy(alpha = 0.22f),
          border = BorderStroke(1.dp, SuccessEmerald.copy(alpha = 0.7f)),
        ) {
          Text(
            text = "⚡ PROTOCOLO RÁPIDO #${matchedQuick.number} • SIN INTERNET",
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.6.sp,
            color = Color(0xFFA7F3D0),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
          )
        }
      } else {
        Surface(
          shape = CircleShape,
          color = AssistantTeal.copy(alpha = 0.18f),
          border = BorderStroke(1.dp, AssistantTeal.copy(alpha = 0.55f)),
        ) {
          Text(
            text = "${protocol.programType.emoji} ${protocol.programType.label.uppercase()}",
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.6.sp,
            color = Color(0xFF99F6E4),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
          )
        }
      }

      Text(
        text = protocol.title,
        fontSize = 14.5.sp,
        fontWeight = FontWeight.Black,
        color = MoonGold,
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        protocol.summaryChips().forEach { chip ->
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = Color.White.copy(alpha = 0.08f),
            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.18f)),
          ) {
            Text(
              text = chip,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
      }

      val suggestedMantra = protocol.suggestedMantra
      if (suggestedMantra != null) {
        Surface(
          modifier = Modifier.fillMaxWidth().testTag("card_ai_mantra_sugerido"),
          shape = RoundedCornerShape(12.dp),
          color = Color(0xFF211A36),
          border = BorderStroke(1.dp, MoonGold.copy(alpha = 0.50f)),
        ) {
          Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "🕉️ MANTRA SUGERIDO PARA LEER O GRABAR",
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.5.sp,
                color = MoonGold,
              )
              Surface(
                shape = CircleShape,
                color = MoonGold.copy(alpha = 0.16f),
              ) {
                Text(
                  text = suggestedMantra.tag,
                  fontSize = 9.5.sp,
                  fontWeight = FontWeight.Bold,
                  color = MoonGold,
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
              }
            }

            Text(
              text = "“${suggestedMantra.text}”",
              fontSize = 13.5.sp,
              lineHeight = 19.sp,
              fontWeight = FontWeight.Bold,
              color = Color.White,
            )

            if (suggestedMantra.meaning.isNotBlank()) {
              Text(
                text = suggestedMantra.meaning,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                color = MutedLavender,
              )
            }

            OutlinedButton(
              onClick = onRecordSuggestedMantra,
              modifier =
                Modifier
                  .fillMaxWidth()
                  .height(44.dp)
                  .testTag("btn_ai_grabar_mantra"),
              shape = RoundedCornerShape(11.dp),
              border = BorderStroke(1.dp, MoonGold.copy(alpha = 0.72f)),
            ) {
              Icon(
                imageVector = Icons.Rounded.Mic,
                contentDescription = null,
                tint = MoonGold,
                modifier = Modifier.size(17.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Grabar este mantra (opcional)",
                color = MoonGold,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
              )
            }
          }
        }
      } else {
        protocol.mantraDisplayLabel()?.let { mantraLabel ->
          Text(
            text = "🕉️ Mantra sugerido: $mantraLabel",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFFE9D5FF),
          )
        }
      }

      if (protocol.sessionTips.isNotBlank()) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = SuccessEmerald.copy(alpha = 0.12f),
          border = BorderStroke(0.8.dp, SuccessEmerald.copy(alpha = 0.35f)),
        ) {
          Text(
            text = "💡 ${protocol.sessionTips}",
            fontSize = 11.5.sp,
            lineHeight = 16.sp,
            color = Color(0xFFD1FAE5),
            modifier = Modifier.padding(8.dp),
          )
        }
      }

      Button(
        onClick = onApplyProtocol,
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_ai_apply_protocol"),
        shape = RoundedCornerShape(12.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MoonGold,
            contentColor = DeepNightCard,
          ),
      ) {
        Icon(
          imageVector = Icons.Rounded.Tune,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "✨ Cargar parámetros para revisar →",
          fontSize = 13.sp,
          fontWeight = FontWeight.Black,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

@Composable
private fun AssistantThinkingBubble() {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = DeepNightCard,
    border = BorderStroke(1.dp, MoonGold.copy(alpha = 0.35f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      CircularProgressIndicator(
        modifier = Modifier.size(18.dp),
        color = MoonGold,
        strokeWidth = 2.2.dp,
      )
      Text(
        text = "Analizando síntomas y armando el protocolo...",
        fontSize = 12.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = CreamText,
      )
    }
  }
}
