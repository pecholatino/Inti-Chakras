package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.DeepNightCard
import com.example.ui.theme.MoonGold
import com.example.ui.theme.MoonGoldWarm
import com.example.ui.theme.MutedLavender
import com.example.ui.theme.NightIndigoBg
import com.example.ui.theme.SuccessEmerald
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.QRCodeWriter
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

fun generatePrescriptionQrBitmap(content: String, sizePx: Int = 720): ImageBitmap? =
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

fun decodeQrFromImageUri(context: Context, uri: Uri): String? =
  runCatching {
    context.contentResolver.openInputStream(uri)?.use { stream ->
      val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
      val rawBitmap = BitmapFactory.decodeStream(stream, null, opts) ?: return@use null
      val scaled =
        if (rawBitmap.width > 1200 || rawBitmap.height > 1200) {
          val ratio = minOf(1200f / rawBitmap.width, 1200f / rawBitmap.height)
          Bitmap.createScaledBitmap(
            rawBitmap,
            (rawBitmap.width * ratio).toInt().coerceAtLeast(1),
            (rawBitmap.height * ratio).toInt().coerceAtLeast(1),
            true,
          )
        } else {
          rawBitmap
        }
      val w = scaled.width
      val h = scaled.height
      val pixels = IntArray(w * h)
      scaled.getPixels(pixels, 0, w, 0, 0, w, h)
      val source = RGBLuminanceSource(w, h, pixels)
      val binary = BinaryBitmap(HybridBinarizer(source))
      val hints = mapOf(DecodeHintType.TRY_HARDER to true)
      QRCodeReader().decode(binary, hints).text
    }
  }.getOrNull()

@Composable
fun QrCameraScannerDialog(
  onQrScanned: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  var hasPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    )
  }
  var permissionDenied by remember { mutableStateOf(false) }

  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasPermission = granted
      permissionDenied = !granted
    }

  LaunchedEffect(Unit) {
    if (!hasPermission) {
      permissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier.fillMaxSize(),
      color = NightIndigoBg,
    ) {
      Column(
        modifier = Modifier.fillMaxSize().padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Spacer(modifier = Modifier.height(14.dp))
          Text(
            text = "📷 ESCANEAR QR DEL TERAPEUTA",
            color = MoonGold,
            fontSize = 17.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "Apunta la cámara al código QR que generó tu naturópata.",
            color = MutedLavender,
            fontSize = 12.5.sp,
            textAlign = TextAlign.Center,
          )
        }

        if (hasPermission) {
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 18.dp)
                .clip(RoundedCornerShape(22.dp)),
            contentAlignment = Alignment.Center,
          ) {
            QrCameraPreview(onQrScanned = onQrScanned)
            Canvas(modifier = Modifier.fillMaxSize()) {
              val side = size.minDimension * 0.68f
              val left = (size.width - side) / 2f
              val top = (size.height - side) / 2f
              drawRoundRect(
                color = MoonGold,
                topLeft = Offset(left, top),
                size = Size(side, side),
                cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                style = Stroke(width = 3.5.dp.toPx()),
              )
            }
          }
        } else {
          Surface(
            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
            shape = RoundedCornerShape(18.dp),
            color = DeepNightCard,
            border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.45f)),
          ) {
            Column(
              modifier = Modifier.padding(18.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text =
                  if (permissionDenied) {
                    "Se necesita permiso de cámara para escanear el código QR directamente. También puedes cargar una imagen QR desde tu galería o pegar el código recibido por WhatsApp."
                  } else {
                    "Solicitando permiso de cámara..."
                  },
                color = Color.White,
                fontSize = 13.5.sp,
                textAlign = TextAlign.Center,
              )
              if (permissionDenied) {
                Button(
                  onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                  colors = ButtonDefaults.buttonColors(containerColor = SuccessEmerald),
                ) {
                  Text("Permitir Cámara", color = Color.White, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }

        OutlinedButton(
          onClick = onDismiss,
          modifier = Modifier.fillMaxWidth().height(50.dp),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.2.dp, MoonGoldWarm.copy(alpha = 0.65f)),
        ) {
          Text(
            text = "Cerrar escáner",
            color = MoonGoldWarm,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

@Composable
private fun QrCameraPreview(onQrScanned: (String) -> Unit) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }
  val handled = remember { AtomicBoolean(false) }

  DisposableEffect(Unit) {
    onDispose {
      analyzerExecutor.shutdown()
    }
  }

  AndroidView(
    modifier = Modifier.fillMaxSize(),
    factory = { ctx ->
      val previewView = PreviewView(ctx)
      val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
      cameraProviderFuture.addListener(
        {
          val cameraProvider = runCatching { cameraProviderFuture.get() }.getOrNull() ?: return@addListener
          val preview =
            Preview.Builder().build().also {
              it.surfaceProvider = previewView.surfaceProvider
            }
          val reader = QRCodeReader()
          val hints = mapOf(DecodeHintType.TRY_HARDER to true)
          val analysis =
            ImageAnalysis.Builder()
              .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
              .build()
              .also { imageAnalysis ->
                imageAnalysis.setAnalyzer(analyzerExecutor) { imageProxy ->
                  if (handled.get()) {
                    imageProxy.close()
                    return@setAnalyzer
                  }
                  val decoded = decodeYuvQr(imageProxy, reader, hints)
                  imageProxy.close()
                  if (!decoded.isNullOrBlank() && handled.compareAndSet(false, true)) {
                    previewView.post { onQrScanned(decoded) }
                  }
                }
              }
          runCatching {
            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
              lifecycleOwner,
              CameraSelector.DEFAULT_BACK_CAMERA,
              preview,
              analysis,
            )
          }
        },
        ContextCompat.getMainExecutor(ctx),
      )
      previewView
    },
  )
}

private fun decodeYuvQr(
  image: ImageProxy,
  reader: QRCodeReader,
  hints: Map<DecodeHintType, Any>,
): String? =
  runCatching {
    val plane = image.planes.firstOrNull() ?: return null
    val buffer = plane.buffer
    val data = ByteArray(buffer.remaining())
    buffer.get(data)
    val width = image.width
    val height = image.height
    val rowStride = plane.rowStride

    val yData =
      if (rowStride == width) {
        data
      } else {
        ByteArray(width * height).also { out ->
          for (y in 0 until height) {
            val srcPos = y * rowStride
            if (srcPos + width <= data.size) {
              System.arraycopy(data, srcPos, out, y * width, width)
            }
          }
        }
      }

    val source = PlanarYUVLuminanceSource(yData, width, height, 0, 0, width, height, false)
    val bitmap = BinaryBitmap(HybridBinarizer(source))
    reader.decode(bitmap, hints).text
  }.getOrNull()
