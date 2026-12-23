package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.licensing.UpdateChecker
import com.example.ui.components.IntiChakrasCompactHeader
import com.example.ui.theme.DeepNightCard
import com.example.ui.theme.HealingGreenDarkStart
import com.example.ui.theme.MoonGoldWarm
import com.example.ui.theme.NightIndigoBg
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun QrTestScreen(
  qrUrl: String,
  onUrlChange: (String) -> Unit,
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current
  var showFullscreenQr by remember { mutableStateOf(false) }

  val trimmedUrl = qrUrl.trim()
  val qrBitmap by
    produceState<ImageBitmap?>(initialValue = null, key1 = trimmedUrl) {
      value =
        if (trimmedUrl.isNotEmpty()) {
          withContext(Dispatchers.Default) { generateQrBitmap(trimmedUrl, 768) }
        } else {
          null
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
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      item { IntiChakrasCompactHeader() }

      item {
        Surface(
          modifier =
            Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .clickable(onClick = onBack)
              .testTag("btn_qr_retornar"),
          shape = CircleShape,
          color = Color.Transparent,
          border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.55f)),
        ) {
          Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "← RETORNAR",
              color = MoonGoldWarm,
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center,
            )
          }
        }
      }

      // Dedicated QR Code Sharing card
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          color = Color.White,
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = "📲 COMPARTE INTI CHAKRAS POR QR",
              fontSize = 16.sp,
              fontWeight = FontWeight.Black,
              color = Color(0xFF111111),
              textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text =
                "Escanea este código con la cámara de otro celular Android para compartir el enlace de descarga (7 días gratis).",
              fontSize = 12.5.sp,
              lineHeight = 18.sp,
              color = Color(0xFF444444),
              textAlign = TextAlign.Center,
              modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(12.dp))

            val bmp = qrBitmap
            if (bmp != null) {
              Surface(
                modifier =
                  Modifier
                    .size(210.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { showFullscreenQr = true },
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(2.dp, Color(0xFF111111)),
                shadowElevation = 4.dp,
              ) {
                Image(
                  bitmap = bmp,
                  contentDescription = "Código QR para descargar INTI CHAKRAS",
                  filterQuality = FilterQuality.None,
                  modifier = Modifier.fillMaxSize().padding(12.dp).testTag("img_qr_code"),
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "🔍 Toca el QR para ampliarlo a pantalla completa",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = HealingGreenDarkStart,
                textAlign = TextAlign.Center,
              )
            } else {
              Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFFF3F4F6),
                border = BorderStroke(1.5.dp, Color(0xFFD1D5DB)),
              ) {
                Column(
                  modifier = Modifier.padding(16.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.QrCode2,
                    contentDescription = "Esperando enlace",
                    tint = Color(0xFF111111),
                    modifier = Modifier.size(48.dp),
                  )
                  Spacer(modifier = Modifier.height(6.dp))
                  Text(
                    text = "Pega un enlace abajo para generar tu QR",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF111111),
                    textAlign = TextAlign.Center,
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
              value = qrUrl,
              onValueChange = onUrlChange,
              modifier = Modifier.fillMaxWidth().testTag("input_qr_url"),
              label = { Text("Enlace de descarga o prueba") },
              placeholder = { Text("https://...") },
              singleLine = true,
              trailingIcon = {
                if (qrUrl.isNotEmpty()) {
                  IconButton(
                    onClick = { onUrlChange("") },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Clear,
                      contentDescription = "Limpiar enlace",
                      tint = Color(0xFF666666),
                    )
                  }
                }
              },
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedTextColor = Color(0xFF111111),
                  unfocusedTextColor = Color(0xFF111111),
                  focusedBorderColor = HealingGreenDarkStart,
                  unfocusedBorderColor = Color(0xFFCCCCCC),
                  focusedLabelColor = HealingGreenDarkStart,
                  unfocusedLabelColor = Color(0xFF666666),
                ),
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = {
                  val clipText = clipboardManager.getText()?.text?.trim().orEmpty()
                  if (clipText.isNotEmpty()) onUrlChange(clipText)
                },
                modifier = Modifier.weight(1f).height(46.dp).testTag("btn_qr_pegar"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, HealingGreenDarkStart),
              ) {
                Icon(
                  Icons.Rounded.ContentPaste,
                  contentDescription = null,
                  tint = HealingGreenDarkStart,
                  modifier = Modifier.size(17.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                  "Pegar",
                  color = HealingGreenDarkStart,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Bold,
                )
              }

              if (trimmedUrl.isNotEmpty()) {
                Button(
                  onClick = {
                    val shareText =
                      "☀️ Te recomiendo INTI CHAKRAS (7 Chakras, frecuencias Solfeggio 174–963 Hz, luz sincronizada y mantras). Pruébala 7 días gratis aquí:\n$trimmedUrl"
                    val shareIntent =
                      Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                      }
                    context.startActivity(
                      Intent.createChooser(shareIntent, "Compartir INTI CHAKRAS")
                    )
                  },
                  modifier = Modifier.weight(1.2f).height(46.dp).testTag("btn_qr_compartir"),
                  shape = RoundedCornerShape(12.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = DeepNightCard),
                ) {
                  Icon(
                    Icons.Rounded.Share,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(17.dp),
                  )
                  Spacer(modifier = Modifier.width(5.dp))
                  Text(
                    "Enviar enlace",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }

            if (UpdateChecker.FALLBACK_APK_URL.isNotBlank() && trimmedUrl != UpdateChecker.FALLBACK_APK_URL) {
              Spacer(modifier = Modifier.height(8.dp))
              OutlinedButton(
                onClick = { onUrlChange(UpdateChecker.FALLBACK_APK_URL) },
                modifier = Modifier.fillMaxWidth().height(42.dp).testTag("btn_qr_enlace_oficial"),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(0xFF9CA3AF)),
              ) {
                Text(
                  text = "🔗 Restaurar enlace oficial",
                  color = Color(0xFF111111),
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(20.dp)) }
    }
  }

  val fullscreenBmp = qrBitmap
  if (showFullscreenQr && fullscreenBmp != null) {
    Dialog(
      onDismissRequest = { showFullscreenQr = false },
      properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
      Surface(
        modifier = Modifier.fillMaxSize().clickable { showFullscreenQr = false },
        color = Color.White,
      ) {
        Column(
          modifier = Modifier.fillMaxSize().padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Text(
            text = "Escanea con la cámara de tu teléfono",
            fontSize = 17.sp,
            fontWeight = FontWeight.Black,
            color = Color.Black,
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(20.dp))
          Image(
            bitmap = fullscreenBmp,
            contentDescription = "Código QR ampliado",
            filterQuality = FilterQuality.None,
            modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
          )
          Spacer(modifier = Modifier.height(20.dp))
          Button(
            onClick = { showFullscreenQr = false },
            colors = ButtonDefaults.buttonColors(containerColor = DeepNightCard),
          ) {
            Text("Cerrar vista grande", color = Color.White, fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

private fun generateQrBitmap(content: String, sizePx: Int): ImageBitmap? =
  runCatching {
    val hints = mapOf(EncodeHintType.MARGIN to 1)
    val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    for (x in 0 until sizePx) {
      for (y in 0 until sizePx) {
        bitmap.setPixel(x, y, if (bitMatrix[x, y]) AndroidColor.BLACK else AndroidColor.WHITE)
      }
    }
    bitmap.asImageBitmap()
  }.getOrNull()
