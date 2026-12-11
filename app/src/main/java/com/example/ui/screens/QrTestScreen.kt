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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import com.example.model.ChakraCatalog
import com.example.model.SessionType
import com.example.ui.components.IntiChakrasCompactHeader
import com.example.ui.theme.DeepNightCard
import com.example.ui.theme.HealingGreenDarkEnd
import com.example.ui.theme.HealingGreenDarkStart
import com.example.ui.theme.MoonGold
import com.example.ui.theme.MoonGoldWarm
import com.example.ui.theme.NightIndigoBg
import com.example.ui.theme.RecordCoral
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private enum class QuickVisualTest {
  NONE,
  FLICKER_67HZ,
  CHAKRA_7_COLORS,
  COLOR_SEQUENCE,
}

@Composable
fun QrTestScreen(
  qrUrl: String,
  onUrlChange: (String) -> Unit,
  onPlayQuickSolfeggioTone: (Int) -> Unit,
  onPlayQuickSolfeggio8D: (Int) -> Unit,
  onStopQuickTone: () -> Unit,
  onStartQuickVitalTest: () -> Unit,
  onStartQuickChakraTest: () -> Unit,
  onStartQuickSessionTest: (SessionType) -> Unit,
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current
  var activeVisualTest by remember { mutableStateOf(QuickVisualTest.NONE) }
  var visualTestColor by remember { mutableStateOf(NightIndigoBg) }
  var visualTestLabel by remember { mutableStateOf("") }
  var showFullscreenQr by remember { mutableStateOf(false) }

  DisposableEffect(Unit) {
    onDispose { onStopQuickTone() }
  }

  LaunchedEffect(activeVisualTest) {
    when (activeVisualTest) {
      QuickVisualTest.FLICKER_67HZ -> {
        val startMs = System.currentTimeMillis()
        var lastMs = startMs
        var phase = 0.0
        while (activeVisualTest == QuickVisualTest.FLICKER_67HZ) {
          val now = System.currentTimeMillis()
          val elapsedSec = (now - startMs) / 1000.0
          if (elapsedSec > 5.0) {
            activeVisualTest = QuickVisualTest.NONE
            break
          }
          var dt = (now - lastMs) / 1000.0
          if (dt > 0.05 || dt < 0.0) dt = 0.016
          lastMs = now
          phase += 6.7 * dt
          val pulso = if ((phase % 1.0) < 0.5) 1.0 else 0.45
          val factor = ((1.0 - 0.55) + (0.55 * pulso)).coerceAtLeast(0.35)
          visualTestColor =
            Color(
              (55 * factor).roundToInt(),
              (70 * factor).roundToInt(),
              (170 * factor).roundToInt(),
            )
          visualTestLabel = "👁️ Probando 6.7 Hz (${(5.0 - elapsedSec).roundToInt()}s)"
          delay(16L)
        }
      }
      QuickVisualTest.CHAKRA_7_COLORS -> {
        for (chakra in ChakraCatalog.sevenChakras) {
          if (activeVisualTest != QuickVisualTest.CHAKRA_7_COLORS) break
          visualTestColor = chakra.color
          visualTestLabel = "${chakra.emoji} ${chakra.hz} Hz • ${chakra.spanishName} (${chakra.bijaMantra})"
          onPlayQuickSolfeggioTone(chakra.hz)
          delay(1400L)
        }
        onStopQuickTone()
        activeVisualTest = QuickVisualTest.NONE
      }
      QuickVisualTest.COLOR_SEQUENCE -> {
        val steps =
          listOf(
            Color(255, 248, 214) to "⚡ BETA — Amarillo cálido",
            Color(64, 224, 208) to "☁️ ALFA — Turquesa calma",
            Color(63, 81, 181) to "💜 THETA — Índigo meditación",
            Color(5, 8, 40) to "🌙 DELTA — Azul noche profundo",
          )
        for ((color, label) in steps) {
          if (activeVisualTest != QuickVisualTest.COLOR_SEQUENCE) break
          visualTestColor = color
          visualTestLabel = label
          delay(1000L)
        }
        activeVisualTest = QuickVisualTest.NONE
      }
      QuickVisualTest.NONE -> onStopQuickTone()
    }
  }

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

  if (activeVisualTest != QuickVisualTest.NONE) {
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(visualTestColor)
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .clickable {
            onStopQuickTone()
            activeVisualTest = QuickVisualTest.NONE
          }
          .padding(24.dp),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.Black.copy(alpha = 0.65f),
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = visualTestLabel,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = "Toca la pantalla para detener",
            color = MoonGoldWarm,
            fontSize = 13.sp,
          )
        }
      }
    }
    return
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

      // Card 1: Instant QR Code Sharing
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
                Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = HealingGreenDarkStart, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("Pegar", color = HealingGreenDarkStart, fontSize = 13.sp, fontWeight = FontWeight.Bold)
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
                    context.startActivity(Intent.createChooser(shareIntent, "Compartir INTI CHAKRAS"))
                  },
                  modifier = Modifier.weight(1.2f).height(46.dp).testTag("btn_qr_compartir"),
                  shape = RoundedCornerShape(12.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = DeepNightCard),
                ) {
                  Icon(Icons.Rounded.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                  Spacer(modifier = Modifier.width(5.dp))
                  Text("Enviar enlace", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
              }
            }

            if (trimmedUrl != UpdateChecker.FALLBACK_APK_URL) {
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

      // Card 2: Quick Chakra + Tuta Killa Device Tests
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          color = DeepNightCard,
          border = BorderStroke(1.dp, MoonGold.copy(alpha = 0.55f)),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "🧪 PRUEBAS RÁPIDAS (CHAKRAS Y TUTA KILLA)",
              fontSize = 14.5.sp,
              fontWeight = FontWeight.Black,
              color = MoonGold,
            )
            Text(
              text = "Verifica audio Solfeggio limpio, secuencia de 7 Chakras y curvas de 60 seg.",
              fontSize = 12.sp,
              color = Color(0xFFD6D9EE),
            )

            QuickTestButton(
              label = "✨ TEST Armonización Vital (Todos los Chakras • 10s c/u)",
              bgColor = MoonGold,
              fgColor = DeepNightCard,
              testTag = "btn_test_vital_harmony",
              onClick = onStartQuickVitalTest,
            )
            QuickTestButton(
              label = "🌈 Secuencia 7 Chakras (Luz + Tonos Solfeggio)",
              bgColor = Color(0xFF8E24AA),
              fgColor = Color.White,
              testTag = "btn_test_7_chakras",
              onClick = { activeVisualTest = QuickVisualTest.CHAKRA_7_COLORS },
            )
            QuickTestButton(
              label = "🟡 TEST Chakra 528 Hz (60 seg)",
              bgColor = Color(0xFFFDD835),
              fgColor = Color(0xFF1A1405),
              testTag = "btn_test_528_60",
              onClick = onStartQuickChakraTest,
            )
            QuickTestButton(
              label = "🔔 Probar tono puro 528 Hz (5 seg)",
              bgColor = Color.White,
              fgColor = Color.Black,
              testTag = "btn_test_tono_528",
              onClick = { onPlayQuickSolfeggioTone(528) },
            )
            QuickTestButton(
              label = "🌀 Probar 8D Envolvente 528 Hz (8 seg • Audífonos)",
              bgColor = Color(0xFF00ACC1),
              fgColor = Color.White,
              testTag = "btn_test_8d_528",
              onClick = { onPlayQuickSolfeggio8D(528) },
            )
            QuickTestButton(
              label = "🌙 TEST Tuta Killa Sueño (60 seg)",
              bgColor = RecordCoral,
              fgColor = Color.White,
              testTag = "btn_test_suenio_60",
              onClick = { onStartQuickSessionTest(SessionType.SUENIO) },
            )
            QuickTestButton(
              label = "💙 TEST Antiestrés (60 seg)",
              bgColor = RecordCoral,
              fgColor = Color.White,
              testTag = "btn_test_estres_60",
              onClick = { onStartQuickSessionTest(SessionType.ESTRES) },
            )
            QuickTestButton(
              label = "🌿 TEST Bienestar (60 seg)",
              bgColor = RecordCoral,
              fgColor = Color.White,
              testTag = "btn_test_bienestar_60",
              onClick = { onStartQuickSessionTest(SessionType.BIENESTAR) },
            )
            QuickTestButton(
              label = "👁️ Probar parpadeo 6.7 Hz (5 seg)",
              bgColor = Color(0xFFE2E8F0),
              fgColor = Color.Black,
              testTag = "btn_test_67hz",
              onClick = { activeVisualTest = QuickVisualTest.FLICKER_67HZ },
            )
            QuickTestButton(
              label = "🎨 Secuencia colores Beta → Delta",
              bgColor = HealingGreenDarkEnd,
              fgColor = Color.White,
              testTag = "btn_test_colores",
              onClick = { activeVisualTest = QuickVisualTest.COLOR_SEQUENCE },
            )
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

@Composable
private fun QuickTestButton(
  label: String,
  bgColor: Color,
  fgColor: Color,
  testTag: String,
  onClick: () -> Unit,
) {
  Button(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth().height(48.dp).testTag(testTag),
    shape = RoundedCornerShape(12.dp),
    colors = ButtonDefaults.buttonColors(containerColor = bgColor, contentColor = fgColor),
  ) {
    Text(
      text = label,
      fontSize = 13.sp,
      fontWeight = FontWeight.ExtraBold,
      textAlign = TextAlign.Center,
    )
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
