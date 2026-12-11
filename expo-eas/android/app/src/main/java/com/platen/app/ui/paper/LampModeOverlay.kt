package com.platen.app.ui.paper

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.platen.app.ui.theme.PlatenColors
import kotlinx.coroutines.delay

/**
 * Lamp Mode focus overlay:
 *  - Draws a warm dark vignette with a [Brush.radialGradient] spotlight centered on the current
 *    typing cursor `(cursorX, cursorY)`.
 *  - Smoothly brightens the screen back up if the user pauses typing for 2.5 seconds.
 */
@Composable
fun LampModeOverlay(
    enabled: Boolean,
    cursorPosition: Offset,
    lastKeystrokeTimeMs: Long,
    modifier: Modifier = Modifier,
) {
    var isDimmed by remember { mutableStateOf(false) }

    LaunchedEffect(enabled, lastKeystrokeTimeMs) {
        if (!enabled) {
            isDimmed = false
            return@LaunchedEffect
        }
        isDimmed = true
        delay(2_500L)
        // User paused typing for 2.5s -> smoothly brighten back up
        isDimmed = false
    }

    val vignetteAlpha by animateFloatAsState(
        targetValue = when {
            !enabled -> 0f
            isDimmed -> 0.86f
            else -> 0.24f
        },
        animationSpec = tween(durationMillis = if (isDimmed) 280 else 900),
        label = "lampAlpha",
    )

    if (vignetteAlpha <= 0.01f) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val center = if (cursorPosition == Offset.Zero) {
            Offset(size.width * 0.5f, size.height * 0.48f)
        } else {
            cursorPosition
        }
        val spotlightRadius = minOf(size.width, size.height) * 0.62f

        // Warm amber glow at the focal point
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    PlatenColors.LampAmber.copy(alpha = 0.16f * vignetteAlpha),
                    Color.Transparent,
                ),
                center = center,
                radius = spotlightRadius * 0.65f,
            ),
            center = center,
            radius = spotlightRadius * 0.65f,
        )

        // Surrounding dark vignette spotlight
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color.Transparent,
                    0.34f to Color(0x220A0603).copy(alpha = 0.15f * vignetteAlpha),
                    0.68f to Color(0xFF0A0603).copy(alpha = 0.72f * vignetteAlpha),
                    1.0f to Color(0xFF050301).copy(alpha = 0.96f * vignetteAlpha),
                ),
                center = center,
                radius = spotlightRadius * 1.35f,
            )
        )
    }
}
