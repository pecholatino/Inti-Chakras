package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ChakraCatalog
import com.example.model.SessionType
import com.example.ui.components.FlashingActiveDot
import com.example.ui.components.IntiChakrasCompactHeader
import com.example.ui.components.rememberActiveTabFlash
import com.example.ui.theme.CreamText
import com.example.ui.theme.DeepNightCard
import com.example.ui.theme.HealingGreenDarkEnd
import com.example.ui.theme.MoonGold
import com.example.ui.theme.MoonGoldWarm
import com.example.ui.theme.NightIndigoBg
import com.example.ui.theme.RecordCoral
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private enum class QuickVisualTest {
  NONE,
  FLICKER_67HZ,
  CHAKRA_7_COLORS,
  COLOR_SEQUENCE,
}

private enum class QuickAudioTest {
  NONE,
  PURE_528,
  BINAURAL_528,
  SPATIAL_8D_528,
}

@Composable
fun QuickTestsScreen(
  onPlayQuickSolfeggioTone: (Int) -> Unit,
  onPlayQuickBinauralTone: (Int) -> Unit,
  onPlayQuickSolfeggio8D: (Int) -> Unit,
  onStopQuickTone: () -> Unit,
  onStartQuickVitalTest: () -> Unit,
  onStartQuickChakraTest: () -> Unit,
  onStartQuickSessionTest: (SessionType) -> Unit,
  onBack: () -> Unit,
) {
  var activeVisualTest by remember { mutableStateOf(QuickVisualTest.NONE) }
  var activeAudioTest by remember { mutableStateOf(QuickAudioTest.NONE) }
  var visualTestColor by remember { mutableStateOf(NightIndigoBg) }
  var visualTestLabel by remember { mutableStateOf("") }
  val testFlash = rememberActiveTabFlash("quick_tests_active_flash")

  BackHandler {
    onStopQuickTone()
    activeAudioTest = QuickAudioTest.NONE
    if (activeVisualTest != QuickVisualTest.NONE) {
      activeVisualTest = QuickVisualTest.NONE
    } else {
      onBack()
    }
  }

  DisposableEffect(Unit) {
    onDispose { onStopQuickTone() }
  }

  LaunchedEffect(activeAudioTest) {
    when (activeAudioTest) {
      QuickAudioTest.PURE_528 -> {
        onPlayQuickSolfeggioTone(528)
        delay(5000L)
        activeAudioTest = QuickAudioTest.NONE
      }
      QuickAudioTest.BINAURAL_528 -> {
        onPlayQuickBinauralTone(528)
        delay(8000L)
        activeAudioTest = QuickAudioTest.NONE
      }
      QuickAudioTest.SPATIAL_8D_528 -> {
        onPlayQuickSolfeggio8D(528)
        delay(8000L)
        activeAudioTest = QuickAudioTest.NONE
      }
      QuickAudioTest.NONE -> {
        if (activeVisualTest == QuickVisualTest.NONE) {
          onStopQuickTone()
        }
      }
    }
  }

  LaunchedEffect(activeVisualTest) {
    when (activeVisualTest) {
      QuickVisualTest.FLICKER_67HZ -> {
        activeAudioTest = QuickAudioTest.NONE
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
        activeAudioTest = QuickAudioTest.NONE
        for (chakra in ChakraCatalog.sevenChakras) {
          if (activeVisualTest != QuickVisualTest.CHAKRA_7_COLORS) break
          visualTestColor = chakra.color
          visualTestLabel =
            "${chakra.emoji} ${chakra.hz} Hz • ${chakra.spanishName} (${chakra.bijaMantra})"
          onPlayQuickSolfeggioTone(chakra.hz)
          delay(1400L)
        }
        onStopQuickTone()
        activeVisualTest = QuickVisualTest.NONE
      }
      QuickVisualTest.COLOR_SEQUENCE -> {
        activeAudioTest = QuickAudioTest.NONE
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
      QuickVisualTest.NONE -> {
        if (activeAudioTest == QuickAudioTest.NONE) {
          onStopQuickTone()
        }
      }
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
        border = BorderStroke(2.dp, lerp(MoonGold.copy(alpha = 0.4f), Color.White, testFlash)),
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FlashingActiveDot(color = MoonGold, flash = testFlash, size = 9.dp)
            Text(
              text = visualTestLabel,
              color = Color.White,
              fontSize = 18.sp,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center,
            )
          }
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
              .clickable {
                onStopQuickTone()
                activeAudioTest = QuickAudioTest.NONE
                onBack()
              }
              .testTag("btn_pruebas_retornar"),
          shape = CircleShape,
          color = Color.Transparent,
          border = BorderStroke(1.dp, MoonGoldWarm.copy(alpha = 0.55f)),
        ) {
          Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "← RETORNAR A PORTADA",
              color = MoonGoldWarm,
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center,
            )
          }
        }
      }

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
              text =
                "Verifica en segundos audio Solfeggio limpio, tono binaural, sonido 8D envolvente, secuencia de 7 Chakras, parpadeo y curvas de 60 seg. Toca un test activo para detenerlo.",
              fontSize = 12.sp,
              lineHeight = 17.sp,
              color = CreamText.copy(alpha = 0.9f),
            )

            QuickTestButton(
              label = "✨ TEST Armonización Vital (Todos los Chakras • 10s c/u)",
              bgColor = MoonGold,
              fgColor = DeepNightCard,
              isRunning = false,
              flashAlpha = testFlash,
              testTag = "btn_test_vital_harmony",
              onClick = {
                activeAudioTest = QuickAudioTest.NONE
                onStopQuickTone()
                onStartQuickVitalTest()
              },
            )
            QuickTestButton(
              label = "🌈 Secuencia 7 Chakras (Luz + Tonos Solfeggio)",
              bgColor = Color(0xFF8E24AA),
              fgColor = Color.White,
              isRunning = activeVisualTest == QuickVisualTest.CHAKRA_7_COLORS,
              flashAlpha = testFlash,
              testTag = "btn_test_7_chakras",
              onClick = {
                activeAudioTest = QuickAudioTest.NONE
                activeVisualTest = QuickVisualTest.CHAKRA_7_COLORS
              },
            )
            QuickTestButton(
              label = "🟡 TEST Chakra 528 Hz (60 seg)",
              bgColor = Color(0xFFFDD835),
              fgColor = Color(0xFF1A1405),
              isRunning = false,
              flashAlpha = testFlash,
              testTag = "btn_test_528_60",
              onClick = {
                activeAudioTest = QuickAudioTest.NONE
                onStopQuickTone()
                onStartQuickChakraTest()
              },
            )
            QuickTestButton(
              label =
                if (activeAudioTest == QuickAudioTest.PURE_528) "⏹️ Probando tono puro 528 Hz..."
                else "🔔 Probar tono puro 528 Hz (5 seg)",
              bgColor = Color.White,
              fgColor = Color.Black,
              isRunning = activeAudioTest == QuickAudioTest.PURE_528,
              flashAlpha = testFlash,
              testTag = "btn_test_tono_528",
              onClick = {
                activeAudioTest =
                  if (activeAudioTest == QuickAudioTest.PURE_528) {
                    onStopQuickTone()
                    QuickAudioTest.NONE
                  } else {
                    QuickAudioTest.PURE_528
                  }
              },
            )
            QuickTestButton(
              label =
                if (activeAudioTest == QuickAudioTest.BINAURAL_528) "⏹️ Probando tono binaural 528 + 6 Hz..."
                else "🎧 Probar tono binaural 528 + 6 Hz (8 seg • Audífonos)",
              bgColor = Color(0xFF3F51B5),
              fgColor = Color.White,
              isRunning = activeAudioTest == QuickAudioTest.BINAURAL_528,
              flashAlpha = testFlash,
              testTag = "btn_test_binaural_528",
              onClick = {
                activeAudioTest =
                  if (activeAudioTest == QuickAudioTest.BINAURAL_528) {
                    onStopQuickTone()
                    QuickAudioTest.NONE
                  } else {
                    QuickAudioTest.BINAURAL_528
                  }
              },
            )
            QuickTestButton(
              label =
                if (activeAudioTest == QuickAudioTest.SPATIAL_8D_528) "⏹️ Probando 8D Envolvente 528 Hz..."
                else "🌀 Probar 8D Envolvente 528 Hz (8 seg • Audífonos)",
              bgColor = Color(0xFF00ACC1),
              fgColor = Color.White,
              isRunning = activeAudioTest == QuickAudioTest.SPATIAL_8D_528,
              flashAlpha = testFlash,
              testTag = "btn_test_8d_528",
              onClick = {
                activeAudioTest =
                  if (activeAudioTest == QuickAudioTest.SPATIAL_8D_528) {
                    onStopQuickTone()
                    QuickAudioTest.NONE
                  } else {
                    QuickAudioTest.SPATIAL_8D_528
                  }
              },
            )
            QuickTestButton(
              label = "🌙 TEST Tuta Killa Sueño (60 seg)",
              bgColor = RecordCoral,
              fgColor = Color.White,
              isRunning = false,
              flashAlpha = testFlash,
              testTag = "btn_test_suenio_60",
              onClick = {
                activeAudioTest = QuickAudioTest.NONE
                onStopQuickTone()
                onStartQuickSessionTest(SessionType.SUENIO)
              },
            )
            QuickTestButton(
              label = "💙 TEST Antiestrés (60 seg)",
              bgColor = RecordCoral,
              fgColor = Color.White,
              isRunning = false,
              flashAlpha = testFlash,
              testTag = "btn_test_estres_60",
              onClick = {
                activeAudioTest = QuickAudioTest.NONE
                onStopQuickTone()
                onStartQuickSessionTest(SessionType.ESTRES)
              },
            )
            QuickTestButton(
              label = "🌿 TEST Bienestar (60 seg)",
              bgColor = RecordCoral,
              fgColor = Color.White,
              isRunning = false,
              flashAlpha = testFlash,
              testTag = "btn_test_bienestar_60",
              onClick = {
                activeAudioTest = QuickAudioTest.NONE
                onStopQuickTone()
                onStartQuickSessionTest(SessionType.BIENESTAR)
              },
            )
            QuickTestButton(
              label = "👁️ Probar parpadeo 6.7 Hz (5 seg)",
              bgColor = Color(0xFFE2E8F0),
              fgColor = Color.Black,
              isRunning = activeVisualTest == QuickVisualTest.FLICKER_67HZ,
              flashAlpha = testFlash,
              testTag = "btn_test_67hz",
              onClick = {
                activeAudioTest = QuickAudioTest.NONE
                activeVisualTest = QuickVisualTest.FLICKER_67HZ
              },
            )
            QuickTestButton(
              label = "🎨 Secuencia colores Beta → Delta",
              bgColor = HealingGreenDarkEnd,
              fgColor = Color.White,
              isRunning = activeVisualTest == QuickVisualTest.COLOR_SEQUENCE,
              flashAlpha = testFlash,
              testTag = "btn_test_colores",
              onClick = {
                activeAudioTest = QuickAudioTest.NONE
                activeVisualTest = QuickVisualTest.COLOR_SEQUENCE
              },
            )
          }
        }
      }

      item { Spacer(modifier = Modifier.height(72.dp)) }
    }
  }
}

@Composable
private fun QuickTestButton(
  label: String,
  bgColor: Color,
  fgColor: Color,
  isRunning: Boolean,
  flashAlpha: Float,
  testTag: String,
  onClick: () -> Unit,
) {
  val containerColor =
    if (isRunning) lerp(bgColor.copy(alpha = 0.55f), MoonGold, flashAlpha * 0.45f)
    else bgColor
  val borderStroke =
    if (isRunning) {
      BorderStroke(3.dp, lerp(MoonGold, Color.White, flashAlpha))
    } else {
      null
    }
  Button(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth().height(48.dp).testTag(testTag),
    shape = RoundedCornerShape(12.dp),
    border = borderStroke,
    colors = ButtonDefaults.buttonColors(containerColor = containerColor, contentColor = fgColor),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (isRunning) {
        FlashingActiveDot(color = fgColor, flash = flashAlpha, size = 9.dp)
      }
      Text(
        text = label,
        fontSize = 13.sp,
        fontWeight = FontWeight.ExtraBold,
        textAlign = TextAlign.Center,
      )
    }
  }
}
