package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue

/**
 * Returns a smooth pulsing intensity between 0.35f and 1.0f used to highlight
 * whichever tab is currently active on screen so it stands out unmistakably.
 */
@Composable
fun rememberActiveTabFlash(label: String = "active_tab_flash"): Float {
  val transition = rememberInfiniteTransition(label = label)
  val pulse by
    transition.animateFloat(
      initialValue = 0.35f,
      targetValue = 1.0f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 680, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "${label}_value",
    )
  return pulse
}
