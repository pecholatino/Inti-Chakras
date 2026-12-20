package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Unmistakable pulsing intensity from 0.0f to 1.0f (~480ms half-cycle)
 * so active tabs clearly flash against surrounding colorful controls.
 */
@Composable
fun rememberActiveTabFlash(label: String = "active_tab_flash"): Float {
  val transition = rememberInfiniteTransition(label = label)
  val pulse by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 480, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "${label}_value",
    )
  return pulse
}

/**
 * Crisp blinking indicator dot rendered inside active tabs/cards.
 */
@Composable
fun FlashingActiveDot(
  color: Color,
  flash: Float,
  size: Dp = 8.dp,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier =
      modifier
        .size(size)
        .scale(0.75f + 0.42f * flash)
        .alpha(0.18f + 0.82f * flash)
        .clip(CircleShape)
        .background(color)
  )
}
