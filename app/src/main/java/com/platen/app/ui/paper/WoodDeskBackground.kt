package com.platen.app.ui.paper

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import com.platen.app.ui.theme.PlatenColors
import kotlin.math.sin

/**
 * Procedural dark mahogany wooden desk surface.
 *
 * Uses [drawWithCache] so all wood-grain [Path]s and [Brush]es are constructed ONCE per viewport
 * size instead of on every frame — keeping GPU/GC overhead near zero on 2 GB RAM devices.
 */
@Composable
fun WoodDeskBackground(
    grainBands: Int = 44,
    modifier: Modifier = Modifier,
) {
    Spacer(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val w = size.width
                val h = size.height

                val baseBrush = Brush.verticalGradient(
                    colors = listOf(
                        PlatenColors.MahoganyMid,
                        PlatenColors.MahoganyBase,
                        PlatenColors.MahoganyDark,
                    )
                )
                val lampBrush = Brush.radialGradient(
                    colors = listOf(Color(0x26D99B4E), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.18f),
                    radius = (w * 0.85f).coerceAtLeast(1f),
                )
                val vignetteBrush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color(0x990B0502)),
                    center = Offset(w * 0.5f, h * 0.45f),
                    radius = (maxOf(w, h) * 0.75f).coerceAtLeast(1f),
                )

                val cachedLines = List(grainBands) { i ->
                    val baseY = (i.toFloat() / grainBands) * h
                    val phase = i * 0.73f
                    val amp = 2.5f + (i % 5) * 1.1f
                    val path = Path().apply {
                        moveTo(0f, baseY)
                        val steps = 12
                        for (s in 1..steps) {
                            val x = (s.toFloat() / steps) * w
                            val y = baseY + sin(s * 0.65f + phase) * amp
                            lineTo(x, y)
                        }
                    }
                    val color = when {
                        i % 7 == 0 -> PlatenColors.MahoganyHighlight.copy(alpha = 0.22f)
                        i % 3 == 0 -> Color(0x280D0603)
                        else -> Color(0x16140904)
                    }
                    val stroke = Stroke(width = if (i % 5 == 0) 3.2f else 1.5f)
                    Triple(path, color, stroke)
                }

                onDrawBehind {
                    drawRect(brush = baseBrush)
                    for ((path, color, stroke) in cachedLines) {
                        drawPath(path = path, color = color, style = stroke)
                    }
                    drawRect(brush = lampBrush)
                    drawRect(brush = vignetteBrush)
                }
            }
    )
}
