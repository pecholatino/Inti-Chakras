package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ClientHistoryEntry
import com.example.model.ClientRecord
import com.example.model.PendingClinicSession
import com.example.ui.components.IntiChakrasCompactHeader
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private sealed class ClientViewMode {
  data object List : ClientViewMode()
  data class Detail(val clientId: String) : ClientViewMode()
  data class Editor(val existingClientId: String?) : ClientViewMode()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClientRecordsScreen(
  clients: List<ClientRecord>,
  canSendToPatient: Boolean,
  onSaveClient: (ClientRecord) -> Unit,
  onDeleteClient: (String) -> Unit,
  onAddSessionNote: (clientId: String, title: String, note: String) -> Unit,
  onSendQrToClient: (ClientRecord) -> Unit,
  onBackToPortada: () -> Unit,
) {
  var viewMode by remember { mutableStateOf<ClientViewMode>(ClientViewMode.List) }
  var searchQuery by remember { mutableStateOf("") }
  var showNoteDialogForId by remember { mutableStateOf<String?>(null) }
  var showDeleteConfirmFor by remember { mutableStateOf<ClientRecord?>(null) }

  BackHandler {
    when (val mode = viewMode) {
      is ClientViewMode.Editor -> {
        viewMode =
          if (mode.existingClientId != null) ClientViewMode.Detail(mode.existingClientId)
          else ClientViewMode.List
      }
      is ClientViewMode.Detail -> viewMode = ClientViewMode.List
      ClientViewMode.List -> onBackToPortada()
    }
  }

  val filteredClients =
    remember(clients, searchQuery) {
      clients.filter { it.matchesQuery(searchQuery) }
    }

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(NightIndigoBg),
    contentAlignment = Alignment.TopCenter,
  ) {
    when (val mode = viewMode) {
      ClientViewMode.List -> {
        LazyColumn(
          modifier =
            Modifier
              .widthIn(max = 480.dp)
              .fillMaxSize()
              .windowInsetsPadding(WindowInsets.safeDrawing),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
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
                    .testTag("btn_clientes_volver"),
                shape = CircleShape,
                color = MoonGoldWarm.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.45f)),
              ) {
                Text(
                  text = "← Portada",
                  color = MoonGoldWarm,
                  fontSize = 12.5.sp,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                )
              }

              Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = DeepNightCard,
                border = BorderStroke(1.dp, MoonGold.copy(alpha = 0.35f)),
              ) {
                Text(
                  text = "📋 ${clients.size} ficha${if (clients.size == 1) "" else "s"} en este teléfono",
                  color = MoonGold,
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.Bold,
                  textAlign = TextAlign.Center,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                )
              }
            }
          }

          item {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(18.dp),
              color = Color.Transparent,
              shadowElevation = 4.dp,
              border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
            ) {
              Column(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(listOf(HealingGreenDarkStart, HealingGreenDarkEnd)))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = "📋 FICHA DE CONSULTANTES",
                  color = HealingGreenText,
                  fontSize = 15.sp,
                  fontWeight = FontWeight.Black,
                )
                Text(
                  text =
                    "Guarda datos básicos, cédula o teléfono, alertas de luz/sonido e historial de QR de usuarios enviados. Todo queda guardado solo en este teléfono.",
                  color = HealingGreenText.copy(alpha = 0.92f),
                  fontSize = 11.5.sp,
                  lineHeight = 16.sp,
                )
                Button(
                  onClick = { viewMode = ClientViewMode.Editor(existingClientId = null) },
                  modifier =
                    Modifier
                      .fillMaxWidth()
                      .height(48.dp)
                      .testTag("btn_nuevo_consultante"),
                  shape = RoundedCornerShape(12.dp),
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = MoonGold,
                      contentColor = DeepNightCard,
                    ),
                ) {
                  Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(19.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "Nuevo consultante",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Black,
                  )
                }
              }
            }
          }

          item {
            OutlinedTextField(
              value = searchQuery,
              onValueChange = { searchQuery = it },
              modifier = Modifier.fillMaxWidth().testTag("input_buscar_consultante"),
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              leadingIcon = {
                Icon(
                  imageVector = Icons.Rounded.Search,
                  contentDescription = "Buscar",
                  tint = MoonGold,
                )
              },
              trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                  IconButton(onClick = { searchQuery = "" }) {
                    Icon(
                      imageVector = Icons.Rounded.Close,
                      contentDescription = "Limpiar búsqueda",
                      tint = MutedLavender,
                    )
                  }
                }
              },
              placeholder = {
                Text(
                  text = "Buscar por nombre, cédula o teléfono...",
                  color = MutedLavender.copy(alpha = 0.85f),
                  fontSize = 12.5.sp,
                )
              },
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedTextColor = Color.White,
                  unfocusedTextColor = Color.White,
                  focusedBorderColor = MoonGold,
                  unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                  focusedContainerColor = DeepNightCard,
                  unfocusedContainerColor = DeepNightCard,
                  cursorColor = MoonGold,
                ),
            )
          }

          if (filteredClients.isEmpty()) {
            item {
              Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = DeepNightCard,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(22.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(text = if (clients.isEmpty()) "📝" else "🔎", fontSize = 30.sp)
                  Text(
                    text =
                      if (clients.isEmpty()) "Aún no tienes consultantes registrados"
                      else "No se encontraron coincidencias",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                  )
                  Text(
                    text =
                      if (clients.isEmpty()) {
                        "Toca «Nuevo consultante» para crear la primera ficha con su cédula, teléfono, alertas e historial."
                      } else {
                        "Prueba buscando con otro nombre, número de cédula o teléfono."
                      },
                    color = MutedLavender,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                  )
                }
              }
            }
          } else {
            items(filteredClients, key = { it.id }) { client ->
              ClientSummaryCard(
                client = client,
                onOpen = { viewMode = ClientViewMode.Detail(clientId = client.id) },
              )
            }
          }
        }
      }

      is ClientViewMode.Detail -> {
        val selectedClient =
          remember(clients, mode.clientId) {
            clients.firstOrNull { it.id == mode.clientId }
          }
        if (selectedClient == null) {
          viewMode = ClientViewMode.List
        } else {
          ClientDetailView(
            client = selectedClient,
            canSendToPatient = canSendToPatient,
            onSendQrClick = { onSendQrToClient(selectedClient) },
            onEditClick = { viewMode = ClientViewMode.Editor(existingClientId = selectedClient.id) },
            onAddNoteClick = { showNoteDialogForId = selectedClient.id },
            onBackToList = { viewMode = ClientViewMode.List },
          )
        }
      }

      is ClientViewMode.Editor -> {
        val existingClient =
          remember(clients, mode.existingClientId) {
            mode.existingClientId?.let { id -> clients.firstOrNull { it.id == id } }
          }
        ClientEditorView(
          initialClient = existingClient,
          onSave = { saved ->
            onSaveClient(saved)
            viewMode = ClientViewMode.Detail(clientId = saved.id)
          },
          onDeleteClick = { existingClient?.let { showDeleteConfirmFor = it } },
          onBack = {
            viewMode =
              if (mode.existingClientId != null) ClientViewMode.Detail(mode.existingClientId)
              else ClientViewMode.List
          },
        )
      }
    }
  }

  showNoteDialogForId?.let { clientId ->
    AddSessionNoteDialog(
      onDismiss = { showNoteDialogForId = null },
      onConfirm = { title, note ->
        onAddSessionNote(clientId, title, note)
        showNoteDialogForId = null
      },
    )
  }

  showDeleteConfirmFor?.let { client ->
    AlertDialog(
      onDismissRequest = { showDeleteConfirmFor = null },
      containerColor = DeepNightCard,
      titleContentColor = RecordCoral,
      textContentColor = CreamText,
      title = {
        Text(text = "Eliminar ficha", fontWeight = FontWeight.Black)
      },
      text = {
        Text(
          text =
            "¿Seguro que deseas eliminar la ficha de «${client.fullName}» y todo su historial guardado en este teléfono?"
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onDeleteClient(client.id)
            showDeleteConfirmFor = null
            viewMode = ClientViewMode.List
          },
          colors = ButtonDefaults.buttonColors(containerColor = RecordCoral),
        ) {
          Text("Eliminar", color = Color.White, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirmFor = null }) {
          Text("Cancelar", color = MoonGoldWarm)
        }
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClientSummaryCard(
  client: ClientRecord,
  onOpen: () -> Unit,
) {
  Surface(
    modifier =
      Modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(16.dp))
        .clickable(onClick = onOpen)
        .testTag("card_cliente_${client.id}"),
    shape = RoundedCornerShape(16.dp),
    color = SlateCardSurface,
    border =
      BorderStroke(
        if (client.lightSensitivityEpilepsy) 1.6.dp else 1.dp,
        if (client.lightSensitivityEpilepsy) RecordCoral.copy(alpha = 0.85f)
        else Color.White.copy(alpha = 0.16f),
      ),
    shadowElevation = 3.dp,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(13.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = client.fullName,
          color = Color.White,
          fontSize = 15.sp,
          fontWeight = FontWeight.Black,
          modifier = Modifier.weight(1f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Surface(
          shape = CircleShape,
          color = DeepNightCard,
          border = BorderStroke(0.8.dp, MoonGold.copy(alpha = 0.45f)),
        ) {
          Text(
            text = "${client.history.size} reg.",
            color = MoonGold,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        if (client.cedula.isNotBlank()) {
          ClientMetaPill(icon = "🪪", text = client.cedula)
        }
        if (client.phone.isNotBlank()) {
          ClientMetaPill(icon = "📱", text = client.phone)
        }
        if (client.age.isNotBlank()) {
          ClientMetaPill(icon = "🎂", text = "${client.age} años")
        }
      }

      if (client.mainGoal.isNotBlank()) {
        Text(
          text = "Meta: ${client.mainGoal}",
          color = CreamText.copy(alpha = 0.90f),
          fontSize = 12.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      if (client.hasAnySafetyAlert) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          if (client.lightSensitivityEpilepsy) {
            SafetyTagPill(text = "⚠️ Luz / Epilepsia", bg = RecordCoral)
          }
          if (client.audioSensitivityTinnitus) {
            SafetyTagPill(text = "👂 Sensib. auditiva", bg = Color(0xFFD97706))
          }
          if (client.pregnancyOrPacemaker) {
            SafetyTagPill(text = "💛 Embarazo / implante", bg = Color(0xFFB45309))
          }
        }
      }

      val lastEntry = client.history.firstOrNull()
      if (lastEntry != null) {
        Text(
          text = "Último: ${lastEntry.title} • ${formatShortDate(lastEntry.createdAtMs)}",
          color = MutedLavender,
          fontSize = 11.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClientDetailView(
  client: ClientRecord,
  canSendToPatient: Boolean,
  onSendQrClick: () -> Unit,
  onEditClick: () -> Unit,
  onAddNoteClick: () -> Unit,
  onBackToList: () -> Unit,
) {
  LazyColumn(
    modifier =
      Modifier
        .widthIn(max = 480.dp)
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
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
              .clickable(onClick = onBackToList)
              .testTag("btn_detalle_volver_lista"),
          shape = CircleShape,
          color = MoonGoldWarm.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.45f)),
        ) {
          Text(
            text = "← Lista",
            color = MoonGoldWarm,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
          )
        }

        Text(
          text = "Consultante",
          color = MoonGold,
          fontSize = 15.sp,
          fontWeight = FontWeight.Black,
          modifier = Modifier.weight(1f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )

        Surface(
          modifier =
            Modifier
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .clickable(onClick = onEditClick)
              .testTag("btn_ficha_editar"),
          shape = CircleShape,
          color = DeepNightCard,
          border = BorderStroke(1.dp, MoonGold.copy(alpha = 0.7f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Edit,
              contentDescription = "Editar ficha",
              tint = MoonGold,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "Editar",
              color = MoonGold,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              softWrap = false,
            )
          }
        }
      }
    }

    // Compact read-only identity header
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = DeepNightCard,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = client.fullName,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Black,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            if (client.cedula.isNotBlank()) {
              ClientMetaPill(icon = "🪪", text = client.cedula)
            }
            if (client.phone.isNotBlank()) {
              ClientMetaPill(icon = "📱", text = client.phone)
            }
            if (client.age.isNotBlank()) {
              ClientMetaPill(icon = "🎂", text = "${client.age} años")
            }
          }
          if (client.mainGoal.isNotBlank()) {
            Text(
              text = "Meta: ${client.mainGoal}",
              color = CreamText.copy(alpha = 0.92f),
              fontSize = 12.5.sp,
            )
          }
          if (client.hasAnySafetyAlert) {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              if (client.lightSensitivityEpilepsy) {
                SafetyTagPill(text = "⚠️ Luz / Epilepsia", bg = RecordCoral)
              }
              if (client.audioSensitivityTinnitus) {
                SafetyTagPill(text = "👂 Sensib. auditiva", bg = Color(0xFFD97706))
              }
              if (client.pregnancyOrPacemaker) {
                SafetyTagPill(text = "💛 Embarazo / implante", bg = Color(0xFFB45309))
              }
            }
          }
          if (client.lightSensitivityEpilepsy) {
            Text(
              text = "Se mostrará alerta automática antes de generar QR de usuario con luz.",
              color = Color(0xFFFFB4AB),
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }

    // Primary action: Send QR
    item {
      Surface(
        modifier =
          Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onSendQrClick)
            .testTag("btn_ficha_enviar_qr"),
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        shadowElevation = 5.dp,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)),
      ) {
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .background(Brush.linearGradient(listOf(HealingGreenDarkStart, HealingGreenDarkEnd)))
              .padding(horizontal = 16.dp, vertical = 16.dp),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.QrCode2,
            contentDescription = null,
            tint = HealingGreenText,
            modifier = Modifier.size(22.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text =
              if (canSendToPatient) "Enviar plan QR a este usuario"
              else "Enviar plan QR (requiere Plan PRO)",
            color = HealingGreenText,
            fontSize = 14.sp,
            fontWeight = FontWeight.Black,
          )
        }
      }
    }

    // History Section
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = DeepNightCard,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = null,
                tint = MoonGold,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = "HISTORIAL (${client.history.size})",
                color = MoonGold,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.6.sp,
              )
            }
            OutlinedButton(
              onClick = onAddNoteClick,
              shape = CircleShape,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
              border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.65f)),
              modifier = Modifier.heightIn(min = 48.dp).testTag("btn_ficha_nueva_nota"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = MoonGoldWarm,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(3.dp))
              Text(
                text = "Nota",
                color = MoonGoldWarm,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
              )
            }
          }

          if (client.history.isEmpty()) {
            Text(
              text =
                "Aún no hay QR de usuarios ni notas en el historial. Cada QR que envíes se registrará aquí automáticamente.",
              color = MutedLavender,
              fontSize = 11.5.sp,
              lineHeight = 16.sp,
            )
          } else {
            client.history.forEach { entry ->
              HistoryEntryCard(entry = entry)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ClientEditorView(
  initialClient: ClientRecord?,
  onSave: (ClientRecord) -> Unit,
  onDeleteClick: () -> Unit,
  onBack: () -> Unit,
) {
  val clientKey = initialClient?.id ?: "NEW"
  var fullName by remember(clientKey) { mutableStateOf(initialClient?.fullName.orEmpty()) }
  var cedula by remember(clientKey) { mutableStateOf(initialClient?.cedula.orEmpty()) }
  var phone by remember(clientKey) { mutableStateOf(initialClient?.phone.orEmpty()) }
  var age by remember(clientKey) { mutableStateOf(initialClient?.age.orEmpty()) }
  var mainGoal by remember(clientKey) { mutableStateOf(initialClient?.mainGoal.orEmpty()) }
  var lightEpilepsy by remember(clientKey) {
    mutableStateOf(initialClient?.lightSensitivityEpilepsy ?: false)
  }
  var audioTinnitus by remember(clientKey) {
    mutableStateOf(initialClient?.audioSensitivityTinnitus ?: false)
  }
  var pregnancyPacemaker by remember(clientKey) {
    mutableStateOf(initialClient?.pregnancyOrPacemaker ?: false)
  }
  var notes by remember(clientKey) { mutableStateOf(initialClient?.notes.orEmpty()) }
  var consentAccepted by remember(clientKey) {
    mutableStateOf(initialClient?.consentAccepted ?: false)
  }
  var validationError by remember(clientKey) { mutableStateOf<String?>(null) }

  fun buildCurrentRecord(): ClientRecord =
    ClientRecord(
      id = initialClient?.id ?: java.util.UUID.randomUUID().toString(),
      fullName = fullName.trim(),
      cedula = cedula.trim(),
      phone = phone.trim(),
      age = age.filter { it.isDigit() }.take(3),
      mainGoal = mainGoal.trim(),
      lightSensitivityEpilepsy = lightEpilepsy,
      audioSensitivityTinnitus = audioTinnitus,
      pregnancyOrPacemaker = pregnancyPacemaker,
      notes = notes.trim(),
      consentAccepted = consentAccepted,
      consentDateMs = initialClient?.consentDateMs,
      createdAtMs = initialClient?.createdAtMs ?: System.currentTimeMillis(),
      updatedAtMs = System.currentTimeMillis(),
      history = initialClient?.history.orEmpty(),
    )

  LazyColumn(
    modifier =
      Modifier
        .widthIn(max = 480.dp)
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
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
              .testTag("btn_ficha_volver_lista"),
          shape = CircleShape,
          color = MoonGoldWarm.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.45f)),
        ) {
          Text(
            text = if (initialClient == null) "← Lista" else "← Ficha",
            color = MoonGoldWarm,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
          )
        }

        Text(
          text = if (initialClient == null) "Nueva Ficha" else "Editar Ficha",
          color = MoonGold,
          fontSize = 15.sp,
          fontWeight = FontWeight.Black,
          modifier = Modifier.weight(1f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )

        if (initialClient != null) {
          IconButton(
            onClick = onDeleteClick,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_ficha_eliminar"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Delete,
              contentDescription = "Eliminar ficha",
              tint = RecordCoral,
            )
          }
        }
      }
    }

    if (lightEpilepsy) {
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          color = Color(0xFF4A121C),
          border = BorderStroke(1.5.dp, RecordCoral),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Warning,
              contentDescription = null,
              tint = Color(0xFFFFD1DC),
              modifier = Modifier.size(22.dp),
            )
            Text(
              text =
                "ALERTA DE SEGURIDAD: Sensibilidad a luces parpadeantes o epilepsia marcada. Se mostrará un aviso automático al enviar QR de usuario.",
              color = Color.White,
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold,
              lineHeight = 16.sp,
            )
          }
        }
      }
    }

    // Core client fields
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = DeepNightCard,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "1. DATOS PRINCIPALES",
            color = MoonGold,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.6.sp,
          )
          ClientTextField(
            value = fullName,
            onValueChange = {
              fullName = it
              validationError = null
            },
            label = "Nombre completo *",
            placeholder = "Ej. María Pérez",
            testTag = "input_ficha_nombre",
          )
          ClientTextField(
            value = cedula,
            onValueChange = { cedula = it },
            label = "Cédula / Documento (para buscar rápido)",
            placeholder = "Ej. 1712345678",
            leadingIcon = {
              Icon(Icons.Rounded.Badge, contentDescription = null, tint = MoonGold, modifier = Modifier.size(18.dp))
            },
            testTag = "input_ficha_cedula",
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(modifier = Modifier.weight(1.5f)) {
              ClientTextField(
                value = phone,
                onValueChange = { phone = it },
                label = "Teléfono / WhatsApp",
                placeholder = "Ej. 593991234567",
                keyboardType = KeyboardType.Phone,
                leadingIcon = {
                  Icon(Icons.Rounded.Phone, contentDescription = null, tint = MoonGold, modifier = Modifier.size(18.dp))
                },
                testTag = "input_ficha_telefono",
              )
            }
            Box(modifier = Modifier.weight(0.75f)) {
              ClientTextField(
                value = age,
                onValueChange = { age = it.filter { ch -> ch.isDigit() }.take(3) },
                label = "Edad",
                placeholder = "35",
                keyboardType = KeyboardType.Number,
                testTag = "input_ficha_edad",
              )
            }
          }
          ClientTextField(
            value = mainGoal,
            onValueChange = { mainGoal = it },
            label = "Motivo o meta principal",
            placeholder = "Ej. Estrés, insomnio, dolor, equilibrio emocional",
            testTag = "input_ficha_meta",
          )
        }
      }
    }

    // Safety screening switches
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = DeepNightCard,
        border = BorderStroke(1.dp, MoonGold.copy(alpha = 0.25f)),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "2. CUIDADOS Y ALERTAS (LUZ Y SONIDO)",
            color = MoonGold,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.6.sp,
          )
          SafetySwitchRow(
            title = "Sensibilidad a luces parpadeantes / epilepsia",
            subtitle = "Activa alerta automática antes de enviar protocolos con luz.",
            checked = lightEpilepsy,
            isCritical = true,
            testTag = "switch_ficha_epilepsia",
            onCheckedChange = { lightEpilepsy = it },
          )
          HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
          SafetySwitchRow(
            title = "Tinnitus o sensibilidad auditiva / audífonos",
            subtitle = "Recomienda volumen suave o tono puro sin pulsos fuertes.",
            checked = audioTinnitus,
            isCritical = false,
            testTag = "switch_ficha_tinnitus",
            onCheckedChange = { audioTinnitus = it },
          )
          HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
          SafetySwitchRow(
            title = "Embarazo o marcapasos / implante electrónico",
            subtitle = "Usar frecuencias suaves y sin vibración directa sobre el cuerpo.",
            checked = pregnancyPacemaker,
            isCritical = false,
            testTag = "switch_ficha_embarazo",
            onCheckedChange = { pregnancyPacemaker = it },
          )

          Spacer(modifier = Modifier.height(2.dp))
          ClientTextField(
            value = notes,
            onValueChange = { notes = it },
            label = "Notas breves / observaciones",
            placeholder = "Preferencias de volumen, postura, antecedentes relevantes...",
            singleLine = false,
            minLines = 2,
            testTag = "input_ficha_notas",
          )

          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { consentAccepted = !consentAccepted }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Checkbox(
              checked = consentAccepted,
              onCheckedChange = { consentAccepted = it },
              colors =
                CheckboxDefaults.colors(
                  checkedColor = SuccessEmerald,
                  uncheckedColor = MutedLavender,
                  checkmarkColor = Color.White,
                ),
              modifier = Modifier.testTag("check_ficha_consentimiento"),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Consentimiento de bienestar informado",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text =
                  if (consentAccepted && initialClient?.consentDateMs != null) {
                    "Registrado el ${formatShortDate(initialClient.consentDateMs)}. No sustituye atención médica."
                  } else {
                    "La terapia es de bienestar holístico y no sustituye diagnóstico ni tratamiento médico."
                  },
                color = MutedLavender,
                fontSize = 10.5.sp,
                lineHeight = 14.sp,
              )
            }
          }
        }
      }
    }

    if (validationError != null) {
      item {
        Text(
          text = validationError.orEmpty(),
          color = RecordCoral,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 4.dp),
        )
      }
    }

    // Primary Action: Save only (Send QR & History live in the read-only Detail view)
    item {
      Button(
        onClick = {
          if (fullName.trim().isEmpty()) {
            validationError = "Ingresa al menos el nombre completo del consultante."
            return@Button
          }
          onSave(buildCurrentRecord())
        },
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("btn_ficha_guardar"),
        shape = RoundedCornerShape(14.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MoonGold,
            contentColor = DeepNightCard,
          ),
      ) {
        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(19.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = if (initialClient == null) "Guardar ficha" else "Guardar cambios",
          fontSize = 14.sp,
          fontWeight = FontWeight.Black,
        )
      }
    }
  }
}

@Composable
private fun HistoryEntryCard(entry: ClientHistoryEntry) {
  val isClinicSession = !entry.isQrPrescription && entry.summary.startsWith("Centro de sanación")
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(12.dp),
    color = NightIndigoBg,
    border =
      BorderStroke(
        0.9.dp,
        when {
          entry.isQrPrescription -> SuccessEmerald.copy(alpha = 0.55f)
          isClinicSession -> MoonGold.copy(alpha = 0.55f)
          else -> Color.White.copy(alpha = 0.14f)
        },
      ),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(10.dp),
      verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text =
            when {
              entry.isQrPrescription -> "📲 ${entry.title}"
              isClinicSession -> "🧘 ${entry.title}"
              else -> "📝 ${entry.title}"
            },
          color = Color.White,
          fontSize = 12.5.sp,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.weight(1f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = formatShortDate(entry.createdAtMs),
          color = MutedLavender,
          fontSize = 10.sp,
        )
      }
      if (entry.isQrPrescription && entry.totalDoses > 0) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = Color(0xFF6EE7B7),
            modifier = Modifier.size(13.dp),
          )
          Text(
            text = "${entry.totalDoses} sesiones${if (entry.validDays > 0) " • ${entry.validDays} días" else ""}",
            color = Color(0xFFA7F3D0),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
      if (entry.summary.isNotBlank()) {
        Text(
          text = entry.summary,
          color = CreamText.copy(alpha = 0.85f),
          fontSize = 11.sp,
        )
      }
      if (entry.note.isNotBlank()) {
        Text(
          text = entry.note,
          color = MutedLavender,
          fontSize = 11.sp,
          lineHeight = 15.sp,
        )
      }
    }
  }
}

@Composable
private fun SafetySwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  isCritical: Boolean,
  testTag: String,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        color = if (checked && isCritical) Color(0xFFFFB4AB) else Color.White,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = subtitle,
        color = MutedLavender,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = Color.White,
          checkedTrackColor = if (isCritical) RecordCoral else MoonGold,
        ),
    )
  }
}

@Composable
private fun ClientTextField(
  value: String,
  onValueChange: (String) -> Unit,
  label: String,
  placeholder: String,
  keyboardType: KeyboardType = KeyboardType.Text,
  singleLine: Boolean = true,
  minLines: Int = 1,
  leadingIcon: (@Composable () -> Unit)? = null,
  testTag: String,
) {
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    modifier = Modifier.fillMaxWidth().testTag(testTag),
    label = { Text(label, fontSize = 11.5.sp) },
    placeholder = { Text(placeholder, fontSize = 12.sp, color = MutedLavender.copy(alpha = 0.7f)) },
    leadingIcon = leadingIcon,
    singleLine = singleLine,
    minLines = minLines,
    shape = RoundedCornerShape(12.dp),
    keyboardOptions =
      KeyboardOptions(
        capitalization = if (keyboardType == KeyboardType.Text) KeyboardCapitalization.Sentences else KeyboardCapitalization.None,
        keyboardType = keyboardType,
      ),
    colors =
      OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedLabelColor = MoonGold,
        unfocusedLabelColor = MutedLavender,
        focusedBorderColor = MoonGold,
        unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
        focusedContainerColor = NightIndigoBg,
        unfocusedContainerColor = NightIndigoBg,
        cursorColor = MoonGold,
      ),
  )
}

@Composable
private fun ClientMetaPill(icon: String, text: String) {
  Surface(
    shape = CircleShape,
    color = NightIndigoBg.copy(alpha = 0.8f),
  ) {
    Text(
      text = "$icon $text",
      color = CreamText,
      fontSize = 10.5.sp,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
    )
  }
}

@Composable
private fun SafetyTagPill(text: String, bg: Color) {
  Surface(
    shape = CircleShape,
    color = bg,
  ) {
    Text(
      text = text,
      color = Color.White,
      fontSize = 10.sp,
      fontWeight = FontWeight.Black,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
    )
  }
}

@Composable
private fun AddSessionNoteDialog(
  onDismiss: () -> Unit,
  onConfirm: (title: String, note: String) -> Unit,
) {
  var title by remember { mutableStateOf("Sesión en consulta") }
  var note by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = DeepNightCard,
    titleContentColor = MoonGold,
    title = { Text("Registrar nota de sesión", fontWeight = FontWeight.Black) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ClientTextField(
          value = title,
          onValueChange = { title = it },
          label = "Título / protocolo",
          placeholder = "Ej. Armonización Vital 528 Hz",
          testTag = "input_nota_titulo",
        )
        ClientTextField(
          value = note,
          onValueChange = { note = it },
          label = "Observaciones / evolución",
          placeholder = "Cómo se sintió el consultante...",
          singleLine = false,
          minLines = 3,
          testTag = "input_nota_texto",
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onConfirm(title.trim().ifEmpty { "Sesión en consulta" }, note.trim())
        },
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MoonGold,
            contentColor = DeepNightCard,
          ),
      ) {
        Text("Guardar nota", fontWeight = FontWeight.Black)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancelar", color = MutedLavender)
      }
    },
  )
}

private fun formatShortDate(ms: Long): String {
  if (ms <= 0L) return ""
  return SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(ms))
}

@Composable
fun RegisterClinicSessionDialog(
  session: PendingClinicSession,
  clients: List<ClientRecord>,
  onSave: (clientId: String, note: String) -> Unit,
  onOpenClientRecords: () -> Unit,
  onDismiss: () -> Unit,
) {
  var searchQuery by remember { mutableStateOf("") }
  var selectedClientId by remember { mutableStateOf<String?>(null) }
  var note by remember { mutableStateOf("") }
  val filtered =
    remember(clients, searchQuery) {
      clients.filter { it.matchesQuery(searchQuery) }
    }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = DeepNightCard,
    titleContentColor = MoonGold,
    textContentColor = CreamText,
    title = {
      Text(
        text = "Registrar sesión en consulta",
        fontWeight = FontWeight.Black,
        fontSize = 17.sp,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(12.dp),
          color = NightIndigoBg,
          border = BorderStroke(1.dp, MoonGold.copy(alpha = 0.45f)),
        ) {
          Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Text(
              text = "🧘 ${session.title}",
              color = Color.White,
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "${session.summary} • ${formatShortDate(session.createdAtMs)}",
              color = MutedLavender,
              fontSize = 11.sp,
              lineHeight = 15.sp,
            )
          }
        }

        if (clients.isEmpty()) {
          Text(
            text =
              "Aún no tienes fichas guardadas. Crea una ficha en «Ficha Consultantes» para registrar sus sesiones.",
            color = CreamText,
            fontSize = 12.5.sp,
            lineHeight = 18.sp,
          )
        } else {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            leadingIcon = {
              Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Buscar consultante",
                tint = MoonGold,
                modifier = Modifier.size(18.dp),
              )
            },
            placeholder = {
              Text(
                text = "Buscar nombre, cédula o tlf...",
                color = MutedLavender.copy(alpha = 0.8f),
                fontSize = 12.sp,
              )
            },
            modifier = Modifier.fillMaxWidth().testTag("input_clinic_buscar_cliente"),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = MoonGold,
                unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                focusedContainerColor = NightIndigoBg,
                unfocusedContainerColor = NightIndigoBg,
                cursorColor = MoonGold,
              ),
          )

          LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 180.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            items(filtered, key = { it.id }) { client ->
              val isSelected = client.id == selectedClientId
              Surface(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { selectedClientId = client.id }
                    .testTag("pick_clinic_cliente_${client.id}"),
                shape = RoundedCornerShape(10.dp),
                color = if (isSelected) HealingGreenDarkStart.copy(alpha = 0.35f) else NightIndigoBg,
                border =
                  BorderStroke(
                    if (isSelected) 1.6.dp else 1.dp,
                    if (isSelected) SuccessEmerald else Color.White.copy(alpha = 0.14f),
                  ),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 9.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = client.fullName,
                      color = Color.White,
                      fontSize = 12.5.sp,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    val meta =
                      listOfNotNull(
                        client.cedula.takeIf { it.isNotBlank() }?.let { "C.I. $it" },
                        client.phone.takeIf { it.isNotBlank() },
                      ).joinToString(" • ")
                    if (meta.isNotBlank()) {
                      Text(
                        text = meta,
                        color = MutedLavender,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                  if (isSelected) {
                    Icon(
                      imageVector = Icons.Rounded.CheckCircle,
                      contentDescription = "Seleccionado",
                      tint = SuccessEmerald,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }
          }

          ClientTextField(
            value = note,
            onValueChange = { note = it },
            label = "Observación breve (opcional)",
            placeholder = "Cómo se sintió el consultante...",
            singleLine = false,
            minLines = 2,
            testTag = "input_clinic_nota",
          )
        }
      }
    },
    confirmButton = {
      if (clients.isEmpty()) {
        Button(
          onClick = {
            onDismiss()
            onOpenClientRecords()
          },
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MoonGold,
              contentColor = DeepNightCard,
            ),
          modifier = Modifier.heightIn(min = 48.dp),
        ) {
          Text("Ir a fichas", fontWeight = FontWeight.Black)
        }
      } else {
        Button(
          onClick = {
            selectedClientId?.let { id -> onSave(id, note) }
          },
          enabled = selectedClientId != null,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = HealingGreenDarkStart,
              contentColor = HealingGreenText,
            ),
          modifier = Modifier.heightIn(min = 48.dp).testTag("btn_clinic_guardar"),
        ) {
          Text("Guardar en historial", fontWeight = FontWeight.Black)
        }
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.heightIn(min = 48.dp),
      ) {
        Text("Omitir", color = MutedLavender)
      }
    },
  )
}

