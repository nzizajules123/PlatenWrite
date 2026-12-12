package com.platen.app.ui.paper

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.withTransform
import com.platen.app.ui.theme.PlatenColors
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Curved Desk-Lamp Focus Overlay (Lamp Mode):
 *  - Anchors a warm 1930s brass banker's lamp light source at the upper-left of the desk.
 *  - Casts a smooth Bézier-curved amber beam that arches and bends dynamically toward the live
 *    `(cursorX, cursorY)` typing position using spring physics.
 *  - Projects a tilted elliptical pool of warm light onto the paper aligned to the lamp angle,
 *    surrounded by a cozy dark vignette that smoothly brightens back up after 2.5s of inactivity.
 *  - Pure lightweight Canvas paths & transforms (no blur shaders) so it runs at 60fps on 2GB RAM.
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
        // Smoothly brighten the desk back up when the writer pauses for 2.5 seconds
        isDimmed = false
    }

    val vignetteAlpha by animateFloatAsState(
        targetValue = when {
            !enabled -> 0f
            isDimmed -> 0.88f
            else -> 0.28f
        },
        animationSpec = tween(durationMillis = if (isDimmed) 260 else 900),
        label = "lampAlpha",
    )

    // Smoothly glide the curved lamp beam as the writer types across the line
    val trackedTarget by animateOffsetAsState(
        targetValue = cursorPosition,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "lampTarget",
    )

    if (vignetteAlpha <= 0.01f) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Virtual 1930s brass banker's lamp positioned at the top-left of the desk
        val lampOrigin = Offset(w * 0.08f, h * 0.04f)
        val target = if (trackedTarget == Offset.Zero) {
            Offset(w * 0.52f, h * 0.42f)
        } else {
            Offset(
                x = trackedTarget.x.coerceIn(w * 0.12f, w * 0.88f),
                y = trackedTarget.y.coerceIn(h * 0.14f, h * 0.66f),
            )
        }

        val dx = target.x - lampOrigin.x
        val dy = target.y - lampOrigin.y
        val distance = hypot(dx, dy).coerceAtLeast(1f)
        val beamAngleRad = atan2(dy, dx)
        val beamAngleDeg = (beamAngleRad * 180.0 / PI).toFloat()

        // Perpendicular unit vector for beam cone width
        val perpX = -sin(beamAngleRad)
        val perpY = cos(beamAngleRad)

        val originHalfW = w * 0.045f
        val targetHalfW = minOf(w, h) * 0.34f

        // Curved gooseneck arc control points — gently bow outward toward the paper center
        val midPoint = Offset((lampOrigin.x + target.x) * 0.5f, (lampOrigin.y + target.y) * 0.5f)
        val curveBow = distance * 0.14f

        val upperStart = Offset(lampOrigin.x + perpX * originHalfW, lampOrigin.y + perpY * originHalfW)
        val lowerStart = Offset(lampOrigin.x - perpX * originHalfW, lampOrigin.y - perpY * originHalfW)
        val upperEnd = Offset(target.x + perpX * targetHalfW, target.y + perpY * targetHalfW)
        val lowerEnd = Offset(target.x - perpX * targetHalfW, target.y - perpY * targetHalfW)

        val upperCtrl = Offset(
            midPoint.x + perpX * (targetHalfW * 0.58f + curveBow * 0.35f),
            midPoint.y + perpY * (targetHalfW * 0.58f - curveBow * 0.2f),
        )
        val lowerCtrl = Offset(
            midPoint.x - perpX * (targetHalfW * 0.48f - curveBow * 0.55f),
            midPoint.y - perpY * (targetHalfW * 0.48f + curveBow * 0.25f),
        )

        // 1. Cozy surrounding dark vignette centered on the tilted typing zone
        val spotlightRadius = minOf(w, h) * 0.66f
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color.Transparent,
                    0.28f to Color(0xFF0A0603).copy(alpha = 0.10f * vignetteAlpha),
                    0.62f to Color(0xFF0A0603).copy(alpha = 0.68f * vignetteAlpha),
                    1.0f to Color(0xFF040201).copy(alpha = 0.94f * vignetteAlpha),
                ),
                center = target,
                radius = spotlightRadius * 1.38f,
            )
        )

        // 2. Curved Bézier light shaft arching from the top-left desk lamp down to the cursor
        val curvedBeamPath = Path().apply {
            moveTo(upperStart.x, upperStart.y)
            quadraticTo(upperCtrl.x, upperCtrl.y, upperEnd.x, upperEnd.y)
            // Soft curved leading edge around the cursor pool
            quadraticTo(
                target.x + cos(beamAngleRad) * (targetHalfW * 0.45f),
                target.y + sin(beamAngleRad) * (targetHalfW * 0.45f),
                lowerEnd.x,
                lowerEnd.y,
            )
            quadraticTo(lowerCtrl.x, lowerCtrl.y, lowerStart.x, lowerStart.y)
            close()
        }

        drawPath(
            path = curvedBeamPath,
            brush = Brush.linearGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFFFFEAB5).copy(alpha = 0.26f * vignetteAlpha),
                    0.45f to PlatenColors.LampAmber.copy(alpha = 0.14f * vignetteAlpha),
                    0.85f to Color(0xFFD99438).copy(alpha = 0.08f * vignetteAlpha),
                    1.0f to Color.Transparent,
                ),
                start = lampOrigin,
                end = Offset(
                    target.x + cos(beamAngleRad) * targetHalfW * 0.4f,
                    target.y + sin(beamAngleRad) * targetHalfW * 0.4f,
                ),
            ),
        )

        // 3. Angled elliptical pool of warm incandescent light on the paper around the cursor
        withTransform({
            translate(left = target.x, top = target.y)
            rotate(degrees = beamAngleDeg, pivot = Offset.Zero)
            scale(scaleX = 1.32f, scaleY = 0.86f, pivot = Offset.Zero)
        }) {
            val poolRadius = minOf(w, h) * 0.30f
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFFFFEFC2).copy(alpha = 0.24f * vignetteAlpha),
                        0.45f to PlatenColors.LampAmber.copy(alpha = 0.13f * vignetteAlpha),
                        1.0f to Color.Transparent,
                    ),
                    center = Offset.Zero,
                    radius = poolRadius,
                ),
                radius = poolRadius,
                center = Offset.Zero,
            )
        }

        // 4. Warm incandescent bulb halo at the top-left brass desk lamp shade
        val bulbRadius = w * 0.18f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFF0C4).copy(alpha = 0.34f * vignetteAlpha),
                    PlatenColors.LampAmber.copy(alpha = 0.12f * vignetteAlpha),
                    Color.Transparent,
                ),
                center = lampOrigin,
                radius = bulbRadius,
            ),
            radius = bulbRadius,
            center = lampOrigin,
        )
    }
}
