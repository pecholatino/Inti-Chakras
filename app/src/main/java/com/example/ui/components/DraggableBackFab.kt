package com.example.ui.components

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import com.example.ui.theme.MoonGold
import com.example.ui.theme.MoonGoldWarm
import kotlin.math.roundToInt

private const val PREFS_NAME = "inti_chakras_back_fab_prefs"
private const val KEY_X_FRAC = "fab_x_frac"
private const val KEY_Y_FRAC = "fab_y_frac"

/**
 * Floating "Retornar atrás" button that can be dragged anywhere on screen
 * and automatically remembers its normalized position across all screens and restarts.
 */
@Composable
fun DraggableBackFab(
  defaultBottomPadding: Dp = 16.dp,
  onClick: () -> Unit,
) {
  val context = LocalContext.current
  val density = LocalDensity.current
  val prefs = remember { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }

  var xFrac by remember { mutableFloatStateOf(prefs.getFloat(KEY_X_FRAC, 1f).coerceIn(0f, 1f)) }
  var yFrac by remember { mutableFloatStateOf(prefs.getFloat(KEY_Y_FRAC, 1f).coerceIn(0f, 1f)) }
  var hasCustomPosition by remember {
    mutableStateOf(prefs.contains(KEY_X_FRAC) && prefs.contains(KEY_Y_FRAC))
  }
  var isDragging by remember { mutableStateOf(false) }

  var containerSize by remember { mutableStateOf(IntSize.Zero) }
  var fabSize by remember { mutableStateOf(IntSize.Zero) }

  val sideMarginPx = with(density) { 12.dp.toPx() }
  val topMarginPx = with(density) { 12.dp.toPx() }
  val bottomMarginPx = with(density) { defaultBottomPadding.toPx() }

  val maxX = (containerSize.width - fabSize.width - sideMarginPx).coerceAtLeast(sideMarginPx)
  val maxY = (containerSize.height - fabSize.height - bottomMarginPx).coerceAtLeast(topMarginPx)

  val currentX =
    if (!hasCustomPosition) {
      maxX
    } else {
      sideMarginPx + (maxX - sideMarginPx) * xFrac
    }
  val currentY =
    if (!hasCustomPosition) {
      maxY
    } else {
      topMarginPx + (maxY - topMarginPx) * yFrac
    }

  val latestMaxX by rememberUpdatedState(maxX)
  val latestMaxY by rememberUpdatedState(maxY)
  val latestCurrentX by rememberUpdatedState(currentX)
  val latestCurrentY by rememberUpdatedState(currentY)

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .onSizeChanged { containerSize = it },
  ) {
    Surface(
      modifier =
        Modifier
          .offset {
            IntOffset(
              x = currentX.roundToInt(),
              y = currentY.roundToInt(),
            )
          }
          .onSizeChanged { fabSize = it }
          .pointerInput(Unit) {
            var dragX = 0f
            var dragY = 0f
            detectDragGestures(
              onDragStart = {
                isDragging = true
                dragX = latestCurrentX
                dragY = latestCurrentY
              },
              onDragEnd = {
                isDragging = false
                prefs
                  .edit()
                  .putFloat(KEY_X_FRAC, xFrac)
                  .putFloat(KEY_Y_FRAC, yFrac)
                  .apply()
              },
              onDragCancel = {
                isDragging = false
              },
            ) { change, dragAmount ->
              change.consume()
              val mX = latestMaxX
              val mY = latestMaxY
              dragX = (dragX + dragAmount.x).coerceIn(sideMarginPx, mX)
              dragY = (dragY + dragAmount.y).coerceIn(topMarginPx, mY)
              val spanX = (mX - sideMarginPx).coerceAtLeast(1f)
              val spanY = (mY - topMarginPx).coerceAtLeast(1f)
              xFrac = ((dragX - sideMarginPx) / spanX).coerceIn(0f, 1f)
              yFrac = ((dragY - topMarginPx) / spanY).coerceIn(0f, 1f)
              hasCustomPosition = true
            }
          }
          .minimumInteractiveComponentSize()
          .clip(CircleShape)
          .clickable(onClick = onClick)
          .testTag("fab_retornar_atras"),
      shape = CircleShape,
      color = if (isDragging) Color(0xFF283D68) else Color(0xFF1A2A48),
      border =
        BorderStroke(
          if (isDragging) 2.dp else 1.4.dp,
          if (isDragging) Color.White else MoonGoldWarm.copy(alpha = 0.85f),
        ),
      shadowElevation = if (isDragging) 12.dp else 8.dp,
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = "Retornar atrás (mantén presionado y arrastra para mover)",
          tint = MoonGold,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = "Retornar atrás",
          color = MoonGoldWarm,
          fontSize = 12.5.sp,
          fontWeight = FontWeight.Black,
        )
      }
    }
  }
}
