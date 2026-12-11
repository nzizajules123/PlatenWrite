package com.platen.app.ui.paper

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.platen.app.data.PlacedStamp
import com.platen.app.data.StampType
import com.platen.app.ui.theme.CourierPrimeFamily
import com.platen.app.ui.theme.PlatenColors
import com.platen.app.ui.theme.SpecialEliteFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

fun currentVintageDateStamp(): String {
    val fmt = SimpleDateFormat("MMM dd", Locale.US)
    return fmt.format(Date()).uppercase(Locale.US)
}

/**
 * Collapsible Stamp Tray drawer allowing users to add rubber stamps (DRAFT, CONFIDENTIAL, URGENT,
 * dynamic DATE) and a crimson wax seal onto the active sheet.
 */
@Composable
fun StampTrayDrawer(
    visible: Boolean,
    onAddStamp: (StampType) -> Unit,
    onClearStamps: () -> Unit,
    hasStamps: Boolean,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xEE18110C))
                .border(1.dp, PlatenColors.BrassDark)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "STAMP TRAY · TAP TO PLACE · DRAG ON PAPER · LONG-PRESS TO REMOVE",
                    color = PlatenColors.BrassBright,
                    fontFamily = CourierPrimeFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.7.sp,
                )
                if (hasStamps) {
                    Text(
                        text = "CLEAR",
                        color = PlatenColors.StampRed,
                        fontFamily = CourierPrimeFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        modifier = Modifier
                            .clickable(onClick = onClearStamps)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StampTrayChip("DRAFT", PlatenColors.StampRed) { onAddStamp(StampType.DRAFT) }
                StampTrayChip("CONFIDENTIAL", PlatenColors.StampRed) { onAddStamp(StampType.CONFIDENTIAL) }
                StampTrayChip("URGENT", Color(0xFFB52018)) { onAddStamp(StampType.URGENT) }
                StampTrayChip(currentVintageDateStamp(), Color(0xFF4A3728)) { onAddStamp(StampType.DATE) }
                StampTrayChip("● WAX SEAL", PlatenColors.WaxCrimson, isWax = true) { onAddStamp(StampType.WAX_SEAL) }
            }
        }
    }
}

@Composable
private fun StampTrayChip(
    label: String,
    accent: Color,
    isWax: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .background(
                color = if (isWax) PlatenColors.WaxCrimson.copy(alpha = 0.25f) else Color(0xFF261A12),
                shape = RoundedCornerShape(4.dp),
            )
            .border(1.2.dp, accent, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (isWax) PlatenColors.PaperLight else accent,
            fontFamily = SpecialEliteFamily,
            fontSize = 11.sp,
            letterSpacing = 1.sp,
        )
    }
}

/**
 * Draggable stamp or crimson wax seal rendered directly onto the rag paper.
 * Long-pressing removes the stamp.
 */
@Composable
fun DraggablePaperStamp(
    stamp: PlacedStamp,
    paperWidthPx: Float,
    lineHeightPx: Float,
    paperScrollPx: Float,
    onMove: (newXFrac: Float, newYLines: Float) -> Unit,
    onRemove: () -> Unit,
) {
    var dragDx by remember(stamp.id, stamp.xFrac) { mutableFloatStateOf(0f) }
    var dragDy by remember(stamp.id, stamp.yLines) { mutableFloatStateOf(0f) }

    val centerX = stamp.xFrac * paperWidthPx + dragDx
    val centerY = stamp.yLines * lineHeightPx - paperScrollPx + dragDy

    val isWax = stamp.type == StampType.WAX_SEAL
    val halfW = if (isWax) 32.dp else 56.dp
    val halfH = if (isWax) 32.dp else 20.dp

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    x = (centerX - halfW.toPx()).roundToInt(),
                    y = (centerY - halfH.toPx()).roundToInt(),
                )
            }
            .rotate(stamp.rotation)
            .pointerInput(stamp.id) {
                detectTapGestures(onLongPress = { onRemove() })
            }
            .pointerInput(stamp.id, paperWidthPx, lineHeightPx) {
                detectDragGestures(
                    onDragEnd = {
                        if (paperWidthPx > 1f && lineHeightPx > 1f) {
                            val finalX = ((stamp.xFrac * paperWidthPx + dragDx) / paperWidthPx).coerceIn(0.12f, 0.88f)
                            val finalY = ((stamp.yLines * lineHeightPx + dragDy) / lineHeightPx).coerceAtLeast(0.8f)
                            dragDx = 0f
                            dragDy = 0f
                            onMove(finalX, finalY)
                        }
                    },
                    onDragCancel = {
                        dragDx = 0f
                        dragDy = 0f
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        dragDx += amount.x
                        dragDy += amount.y
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        if (isWax) {
            WaxSealGraphic(modifier = Modifier.size(64.dp))
        } else {
            RubberStampGraphic(
                text = stamp.text.ifEmpty { stamp.type.label },
                isDate = stamp.type == StampType.DATE,
            )
        }
    }
}

@Composable
private fun RubberStampGraphic(
    text: String,
    isDate: Boolean,
) {
    val inkColor = if (isDate) Color(0xBB563A28) else PlatenColors.StampRed.copy(alpha = 0.82f)
    Box(
        modifier = Modifier
            .padding(2.dp)
            .border(width = if (isDate) 1.5.dp else 2.2.dp, color = inkColor, shape = RoundedCornerShape(3.dp))
            .padding(2.dp)
            .border(width = 0.8.dp, color = inkColor.copy(alpha = 0.65f), shape = RoundedCornerShape(2.dp))
            .padding(horizontal = 8.dp, vertical = if (isDate) 2.dp else 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = inkColor,
            fontFamily = SpecialEliteFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (isDate) 11.sp else 15.sp,
            letterSpacing = 1.6.sp,
        )
    }
}

@Composable
private fun WaxSealGraphic(modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val baseR = size.minDimension * 0.44f

            // Organic melted wax blob silhouette
            val blob = Path()
            val pts = 48
            for (i in 0..pts) {
                val a = (i.toDouble() / pts) * 2.0 * PI
                val wobble = 1f + 0.08f * sin(a * 5.0).toFloat() + 0.05f * cos(a * 8.0 + 1.1).toFloat()
                val r = baseR * wobble
                val px = c.x + (cos(a) * r).toFloat()
                val py = c.y + (sin(a) * r).toFloat()
                if (i == 0) blob.moveTo(px, py) else blob.lineTo(px, py)
            }
            blob.close()

            // Soft drop shadow on paper
            drawCircle(
                color = Color(0x5529150A),
                radius = baseR * 1.04f,
                center = c + Offset(2.dp.toPx(), 3.dp.toPx()),
            )

            // Melted wax body
            drawPath(
                path = blob,
                brush = Brush.radialGradient(
                    colors = listOf(
                        PlatenColors.WaxHighlight,
                        PlatenColors.WaxCrimson,
                        PlatenColors.WaxDeep,
                    ),
                    center = c - Offset(baseR * 0.25f, baseR * 0.25f),
                    radius = baseR * 1.25f,
                ),
            )

            // Embossed inner ring
            drawCircle(
                color = PlatenColors.WaxDeep.copy(alpha = 0.7f),
                radius = baseR * 0.72f,
                center = c,
                style = Stroke(width = 2.4.dp.toPx()),
            )
            drawCircle(
                color = PlatenColors.WaxHighlight.copy(alpha = 0.55f),
                radius = baseR * 0.67f,
                center = c - Offset(0.8.dp.toPx(), 0.8.dp.toPx()),
                style = Stroke(width = 1.dp.toPx()),
            )

            // Embossed wax crest emblem
            val shield = Path().apply {
                moveTo(c.x - baseR * 0.26f, c.y - baseR * 0.24f)
                lineTo(c.x + baseR * 0.26f, c.y - baseR * 0.24f)
                lineTo(c.x + baseR * 0.22f, c.y + baseR * 0.10f)
                lineTo(c.x, c.y + baseR * 0.30f)
                lineTo(c.x - baseR * 0.22f, c.y + baseR * 0.10f)
                close()
            }
            drawPath(
                path = shield,
                color = PlatenColors.WaxDeep.copy(alpha = 0.55f),
                style = Stroke(width = 1.6.dp.toPx()),
            )
            drawRect(
                color = PlatenColors.WaxHighlight.copy(alpha = 0.35f),
                topLeft = Offset(c.x - baseR * 0.06f, c.y - baseR * 0.16f),
                size = Size(baseR * 0.12f, baseR * 0.32f),
            )
            drawRoundRect(
                color = PlatenColors.WaxHighlight.copy(alpha = 0.35f),
                topLeft = Offset(c.x - baseR * 0.16f, c.y - baseR * 0.05f),
                size = Size(baseR * 0.32f, baseR * 0.10f),
                cornerRadius = CornerRadius(1.dp.toPx()),
            )
        }
    }
}
