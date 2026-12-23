package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.licensing.LicenseManager
import com.example.licensing.PackOption
import com.example.ui.theme.DeepNightCard
import com.example.ui.theme.HealingGreenDarkStart
import com.example.ui.theme.MoonGold

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PackRechargeDialog(
  deviceCode: String,
  currentCredits: Int,
  feedback: Pair<Boolean, String>?,
  onRedeemCode: (String) -> Unit,
  onClearFeedback: () -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current
  var selectedPack by remember { mutableStateOf(PackOption.PACK_25) }
  var packCodeInput by remember { mutableStateOf("") }
  val packChoices = remember {
    listOf(PackOption.PACK_15, PackOption.PACK_25, PackOption.PACK_50, PackOption.PACK_150)
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Color.White,
    titleContentColor = Color(0xFF111111),
    title = {
      Column {
        Text("Adquirir packs para usuarios", fontWeight = FontWeight.Black, fontSize = 17.sp)
        Text(
          text = "Saldo actual: $currentCredits usuarios • ID: $deviceCode",
          color = Color(0xFF4B5563),
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
        )
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                "• Mi código de teléfono: $deviceCode\n" +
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
            onClearFeedback()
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

        feedback?.let { (ok, msg) ->
          Surface(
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

        // 3 elegant action buttons: Pegar, Activar, Cerrar
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          OutlinedButton(
            onClick = {
              val clip = clipboardManager.getText()?.text?.trim().orEmpty()
              if (clip.isNotEmpty()) {
                packCodeInput = clip.uppercase()
                onClearFeedback()
              }
            },
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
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
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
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
            onClick = onDismiss,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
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
    },
    confirmButton = {},
    dismissButton = {},
  )
}
