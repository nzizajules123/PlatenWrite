package com.platen.app.ui.paper

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.platen.app.R
import com.platen.app.data.PlacedStamp
import com.platen.app.engine.PaperTheme
import com.platen.app.ui.theme.PlatenColors
import kotlin.math.abs
import kotlin.math.sin

private data class PaperPalette(
    val top: Color,
    val mid: Color,
    val bottom: Color,
    val speckle: Color,
    val defaultInk: Color,
    val redInk: Color,
)

private fun paletteFor(theme: PaperTheme): PaperPalette = when (theme) {
    PaperTheme.CREAM_RAG -> PaperPalette(
        top = PlatenColors.PaperLight,
        mid = PlatenColors.PaperBase,
        bottom = PlatenColors.PaperEdge,
        speckle = PlatenColors.PaperShadow,
        defaultInk = PlatenColors.InkBlack,
        redInk = PlatenColors.InkRed,
    )
    PaperTheme.PARCHMENT -> PaperPalette(
        top = Color(0xFFE7D3AA),
        mid = Color(0xFFD8BE8E),
        bottom = Color(0xFFC2A36F),
        speckle = Color(0xFF7D633A),
        defaultInk = Color(0xFF23180E),
        redInk = Color(0xFF8E1B16),
    )
    PaperTheme.TELEGRAPH -> PaperPalette(
        top = Color(0xFFF2E2A4),
        mid = Color(0xFFE6D184),
        bottom = Color(0xFFD1B765),
        speckle = Color(0xFF8E7735),
        defaultInk = Color(0xFF1A1812),
        redInk = Color(0xFFA01E17),
    )
    PaperTheme.CHARCOAL -> PaperPalette(
        top = Color(0xFF23211E),
        mid = Color(0xFF1A1816),
        bottom = Color(0xFF121110),
        speckle = Color(0xFF47423B),
        defaultInk = Color(0xFFEAE1CD),
        redInk = Color(0xFFE05248),
    )
}

/**
 * Textured rag-paper sheet with torn/deckled edges emerging vertically from the platen.
 *
 * Performance optimizations for 2 GB RAM devices:
 *  - Deckled paper [Path]s, paper gradients, and fiber speckles are pre-computed ONCE per viewport
 *    size inside [drawWithCache] (zero Path/Brush allocations while typing).
 *  - Per-character ink stamping draws straight from a single `CharArray` buffer using
 *    `Canvas.drawText(charBuf, index, 1, x, y, paint)` — zero per-character `String` allocations.
 */
@Composable
fun PaperSheet(
    text: String,
    isRedRibbon: Boolean,
    lineLength: Int,
    stamps: List<PlacedStamp>,
    onMoveStamp: (id: String, xFrac: Float, yLines: Float) -> Unit,
    onRemoveStamp: (id: String) -> Unit,
    onCursorPositionChanged: (rootOffset: Offset, xFrac: Float) -> Unit,
    paperTheme: PaperTheme = PaperTheme.CREAM_RAG,
    speckleCount: Int = 80,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    val typeface = remember(context) {
        ResourcesCompat.getFont(context, R.font.special_elite)
            ?: ResourcesCompat.getFont(context, R.font.courier_prime)
            ?: Typeface.MONOSPACE
    }

    val palette = remember(paperTheme) { paletteFor(paperTheme) }
    val lines = remember(text) { text.split('\n') }
    val lineCharArrays = remember(lines) { lines.map { it.toCharArray() } }

    var paperRootOrigin by remember { mutableStateOf(Offset.Zero) }
    var paperWidthPx by remember { mutableFloatStateOf(0f) }
    var paperHeightPx by remember { mutableFloatStateOf(0f) }
    var manualScrollOffsetPx by remember { mutableFloatStateOf(0f) }
    val lastReportedCursor = remember { FloatArray(3) { Float.NaN } }

    val lineHeightPx = with(density) { 24.dp.toPx() }
    val topMarginPx = with(density) { 56.dp.toPx() }
    val bottomPaddingPx = with(density) { 46.dp.toPx() }
    val maxMicroOffsetPx = with(density) { 0.4.dp.toPx() }
    val baseTextSizePx = with(density) { 15.5.sp.toPx() }

    val activeLineIndex = (lines.size - 1).coerceAtLeast(0)
    val contentBottomY = topMarginPx + (activeLineIndex + 1) * lineHeightPx
    val visibleWritingHeight = (paperHeightPx - bottomPaddingPx).coerceAtLeast(lineHeightPx * 3f)
    val autoScrollTarget = (contentBottomY - visibleWritingHeight).coerceAtLeast(0f)

    LaunchedEffect(lines.size, autoScrollTarget) {
        manualScrollOffsetPx = 0f
    }

    val targetScrollPx = (autoScrollTarget + manualScrollOffsetPx).coerceAtLeast(0f)
    val animatedScrollPx by animateFloatAsState(
        targetValue = targetScrollPx,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "paperCarriageSlide",
    )

    val inkPaint = remember(typeface, baseTextSizePx) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = baseTextSizePx
        }
    }

    Box(
        modifier = modifier
            .padding(horizontal = 18.dp)
            .clipToBounds()
            .onGloballyPositioned { coords ->
                paperRootOrigin = coords.positionInRoot()
                paperWidthPx = coords.size.width.toFloat()
                paperHeightPx = coords.size.height.toFloat()
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, dragAmount ->
                    change.consume()
                    manualScrollOffsetPx = (manualScrollOffsetPx - dragAmount)
                        .coerceIn(-autoScrollTarget, lineHeightPx * 3f)
                }
            }
    ) {
        // Layer 1: Cached paper sheet + deckled edges + speckles (rebuilt ONLY on resize/theme change)
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val inset = 4.dp.toPx()
                    val paperPath = buildDeckledPaperPath(w, h, inset)
                    val shadowPath = buildDeckledPaperPath(
                        w, h, inset - 1.5.dp.toPx(), offsetX = 2.dp.toPx(), offsetY = 4.dp.toPx()
                    )
                    val paperBrush = Brush.verticalGradient(
                        colors = listOf(palette.top, palette.mid, palette.bottom)
                    )
                    val edgeVignette = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color(0x248A734E)),
                        center = Offset(w * 0.5f, h * 0.45f),
                        radius = (maxOf(w, h) * 0.65f).coerceAtLeast(1f),
                    )
                    val platenShadowH = 22.dp.toPx()
                    val platenShadowBrush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color(0x45120A05)),
                        startY = h - platenShadowH,
                        endY = h,
                    )
                    val speckles = Array(speckleCount) { i ->
                        val fx = hash01(i * 31 + 7) * (w - inset * 2) + inset
                        val fy = hash01(i * 67 + 13) * h
                        val alpha = 0.04f + hash01(i * 19 + 3) * 0.06f
                        val r = (0.8f + hash01(i * 43) * 1.4f).dp.toPx()
                        Triple(Offset(fx, fy), r, palette.speckle.copy(alpha = alpha))
                    }

                    onDrawBehind {
                        drawPath(path = shadowPath, color = Color(0x66080402))
                        drawPath(path = paperPath, brush = paperBrush)
                        for (s in speckles) {
                            drawCircle(color = s.third, radius = s.second, center = s.first)
                        }
                        drawPath(path = paperPath, brush = edgeVignette)
                        drawRect(
                            brush = platenShadowBrush,
                            topLeft = Offset(inset, h - platenShadowH),
                            size = Size(w - inset * 2, platenShadowH),
                        )
                    }
                }
        )

        // Layer 2: Zero-allocation stamped typewriter text & cursor
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val padH = 22.dp.toPx()
                    inkPaint.textSize = baseTextSizePx
                    val baseAdvance = inkPaint.measureText("M").coerceAtLeast(8f)
                    val usableWidth = (w - padH * 2).coerceAtLeast(baseAdvance * 10f)
                    val fittedAdvance = minOf(baseAdvance, usableWidth / lineLength.coerceAtLeast(24))
                    val scaledSize = baseTextSizePx * (fittedAdvance / baseAdvance).coerceIn(0.65f, 1.0f)

                    onDrawBehind {
                        inkPaint.textSize = scaledSize
                        val stepX = inkPaint.measureText("M")

                        val baseInkColor = if (isRedRibbon) palette.redInk else palette.defaultInk
                        val rgbMask = baseInkColor.toArgb() and 0x00FFFFFF

                        var cursorX = padH
                        var cursorY = topMarginPx - animatedScrollPx

                        drawIntoCanvas { canvas ->
                            val native = canvas.nativeCanvas
                            var globalIdx = 0
                            for (lineIdx in lineCharArrays.indices) {
                                val chars = lineCharArrays[lineIdx]
                                val baselineY = topMarginPx + lineIdx * lineHeightPx - animatedScrollPx

                                if (baselineY >= -lineHeightPx && baselineY <= h + lineHeightPx) {
                                    var x = padH
                                    for (charIdx in chars.indices) {
                                        val ch = chars[charIdx]
                                        if (ch != ' ') {
                                            val seed = (globalIdx * 73856093) xor (charIdx * 19349663) xor (ch.code * 83492791)
                                            val yJitter = hashSigned(seed) * maxMicroOffsetPx
                                            val opacity = 0.85f + hash01(seed xor 0x5A5A5A) * 0.15f
                                            val alphaByte = (opacity * 255f).toInt().coerceIn(0, 255)
                                            inkPaint.color = (alphaByte shl 24) or rgbMask
                                            // Draw directly from CharArray: zero String allocations!
                                            native.drawText(chars, charIdx, 1, x, baselineY + yJitter, inkPaint)
                                        }
                                        x += stepX
                                        globalIdx++
                                    }
                                    if (lineIdx == lineCharArrays.lastIndex) {
                                        cursorX = x.coerceIn(padH, w - padH)
                                        cursorY = baselineY
                                    }
                                } else {
                                    globalIdx += chars.size
                                    if (lineIdx == lineCharArrays.lastIndex) {
                                        cursorX = (padH + chars.size * stepX).coerceIn(padH, w - padH)
                                        cursorY = baselineY
                                    }
                                }
                                globalIdx++
                            }
                        }

                        // Vintage typewriter underscore cursor
                        val clampedCursorY = cursorY.coerceIn(16.dp.toPx(), h - 12.dp.toPx())
                        drawLine(
                            color = baseInkColor.copy(alpha = 0.72f),
                            start = Offset(cursorX, clampedCursorY + 3.dp.toPx()),
                            end = Offset(cursorX + stepX * 0.85f, clampedCursorY + 3.dp.toPx()),
                            strokeWidth = 2.dp.toPx(),
                        )

                        if (w > 1f) {
                            val rx = paperRootOrigin.x + cursorX
                            val ry = paperRootOrigin.y + clampedCursorY
                            val xFrac = (cursorX / w).coerceIn(0.15f, 0.85f)
                            if (lastReportedCursor[0].isNaN() ||
                                abs(rx - lastReportedCursor[0]) > 1f ||
                                abs(ry - lastReportedCursor[1]) > 1f
                            ) {
                                lastReportedCursor[0] = rx
                                lastReportedCursor[1] = ry
                                lastReportedCursor[2] = xFrac
                                onCursorPositionChanged(Offset(rx, ry), xFrac)
                            }
                        }
                    }
                }
        )

        // Layer 3: Draggable rubber stamps & crimson wax seals
        if (paperWidthPx > 1f) {
            for (stamp in stamps) {
                DraggablePaperStamp(
                    stamp = stamp,
                    paperWidthPx = paperWidthPx,
                    lineHeightPx = lineHeightPx,
                    paperScrollPx = animatedScrollPx,
                    onMove = { nx, ny -> onMoveStamp(stamp.id, nx, ny) },
                    onRemove = { onRemoveStamp(stamp.id) },
                )
            }
        }
    }
}

private fun buildDeckledPaperPath(
    w: Float,
    h: Float,
    inset: Float,
    offsetX: Float = 0f,
    offsetY: Float = 0f,
): Path {
    val path = Path()
    val topSteps = 28
    val sideSteps = 30

    for (i in 0..topSteps) {
        val t = i.toFloat() / topSteps
        val x = inset + t * (w - inset * 2) + offsetX
        val jag = sin(i * 1.9f) * 1.8f + sin(i * 4.7f) * 1.1f
        val y = inset + abs(jag) + offsetY
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }

    for (i in 1..sideSteps) {
        val t = i.toFloat() / sideSteps
        val jag = sin(i * 2.3f + 0.7f) * 1.8f + sin(i * 5.3f) * 0.9f
        val x = w - inset - abs(jag) + offsetX
        val y = inset + t * (h - inset) + offsetY
        path.lineTo(x, y)
    }

    path.lineTo(inset + offsetX, h + offsetY)

    for (i in sideSteps downTo 1) {
        val t = i.toFloat() / sideSteps
        val jag = sin(i * 2.1f + 1.4f) * 1.7f + sin(i * 4.9f) * 0.9f
        val x = inset + abs(jag) + offsetX
        val y = inset + t * (h - inset) + offsetY
        path.lineTo(x, y)
    }

    path.close()
    return path
}

private fun hash01(seed: Int): Float {
    var x = seed
    x = x xor (x ushr 16)
    x *= -0x7a143595
    x = x xor (x ushr 15)
    x *= -0x3d4d51cb
    x = x xor (x ushr 16)
    return ((x and 0x7FFFFFFF).toFloat() / Int.MAX_VALUE.toFloat()).coerceIn(0f, 1f)
}

private fun hashSigned(seed: Int): Float = hash01(seed) * 2f - 1f
