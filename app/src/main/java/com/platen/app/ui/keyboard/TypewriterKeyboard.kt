package com.platen.app.ui.keyboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.platen.app.engine.KeyboardHeightMode
import com.platen.app.ui.theme.CourierPrimeFamily
import com.platen.app.ui.theme.PlatenColors
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Represents a single type-bar strike event so the 70ms Canvas swing animation can fire.
 */
data class StrikeEvent(
    val id: Long,
    val barIndex: Int,
    val cursorXFrac: Float,
)

/**
 * Full 1930s portable typewriter deck with daily-driver mobile ergonomics and 2 GB RAM optimization:
 *  - Cached key shaders via [drawWithCache] (zero shader allocation churn while typing).
 *  - Spacebar left/right cursor swipe (`KeyAction.MoveCursor`).
 *  - Swipe-left on Backspace to delete whole words (`KeyAction.DeleteWord`).
 *  - Long-press accent & punctuation popover bar (`á à â ä`, `? ! … —`, etc.).
 *  - Built-in vintage Emoji drawer (`KeyboardLayer.EMOJI`) for seamless WhatsApp/chat use.
 *  - Adjustable keyboard height (`Compact`, `Standard`, `Tall`) & `liteMode` for 2 GB RAM devices.
 */
@Composable
fun TypewriterKeyboard(
    onAction: (KeyAction) -> Unit,
    modifier: Modifier = Modifier,
    isRedRibbon: Boolean = false,
    onToggleRibbon: (() -> Unit)? = null,
    lastStrike: StrikeEvent? = null,
    compactHeader: Boolean = false,
    showImeSwitch: Boolean = false,
    carriageOffsetFraction: Float = 0.5f,
    heightMode: KeyboardHeightMode = KeyboardHeightMode.STANDARD,
    liteMode: Boolean = false,
    autoShiftSignal: Int = 0,
) {
    var shiftMode by remember { mutableStateOf(ShiftMode.OFF) }
    var lastShiftTapMs by remember { mutableLongStateOf(0L) }
    var layer by remember { mutableStateOf(KeyboardLayer.LETTERS) }
    var activeAlternates by remember { mutableStateOf<List<String>>(emptyList()) }

    // Allow the IME to request auto-capitalization at the start of sentences
    LaunchedEffect(autoShiftSignal) {
        if (autoShiftSignal > 0 && shiftMode == ShiftMode.OFF) {
            shiftMode = ShiftMode.ONCE
        }
    }

    // 70ms swinging type-bar animation (disabled in compact+lite IME mode on 2GB devices)
    val shouldAnimateBar = !(compactHeader && liteMode)
    val strikeProgress = remember { Animatable(0f) }
    LaunchedEffect(lastStrike?.id, shouldAnimateBar) {
        if (lastStrike != null && shouldAnimateBar) {
            strikeProgress.snapTo(0f)
            strikeProgress.animateTo(1f, animationSpec = tween(durationMillis = 42, easing = FastOutSlowInEasing))
            strikeProgress.animateTo(0f, animationSpec = tween(durationMillis = 28, easing = LinearEasing))
        }
    }

    fun dispatchKey(spec: KeySpec) {
        activeAlternates = emptyList()
        when (spec.type) {
            KeyType.SHIFT -> {
                val now = System.currentTimeMillis()
                shiftMode = when {
                    shiftMode == ShiftMode.LOCKED -> ShiftMode.OFF
                    shiftMode == ShiftMode.ONCE && now - lastShiftTapMs < 380L -> ShiftMode.LOCKED
                    shiftMode == ShiftMode.ONCE -> ShiftMode.OFF
                    else -> ShiftMode.ONCE
                }
                lastShiftTapMs = now
                onAction(KeyAction.Modifier)
            }
            KeyType.BACKSPACE -> onAction(KeyAction.Backspace)
            KeyType.SPACE -> onAction(KeyAction.Space)
            KeyType.RETURN -> onAction(KeyAction.Return)
            KeyType.LAYER_TOGGLE -> {
                layer = if (layer == KeyboardLayer.LETTERS) KeyboardLayer.SYMBOLS else KeyboardLayer.LETTERS
                onAction(KeyAction.Modifier)
            }
            KeyType.IME_SWITCH -> onAction(KeyAction.SwitchIme)
            KeyType.CHAR -> {
                val out = if (shiftMode != ShiftMode.OFF) spec.shifted else spec.primary
                onAction(KeyAction.Character(out, keyIndex = spec.barIndex))
                if (shiftMode == ShiftMode.ONCE) shiftMode = ShiftMode.OFF
            }
        }
    }

    val hScale = heightMode.scale
    val keyHeight = ((if (compactHeader) 39f else 42f) * hScale).dp
    val numHeight = ((if (compactHeader) 33f else 35f) * hScale).dp
    val bottomHeight = ((if (compactHeader) 40f else 43f) * hScale).dp

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        PlatenColors.EnamelSheen,
                        PlatenColors.EnamelBlack,
                        PlatenColors.EnamelDeep,
                    )
                )
            )
    ) {
        // Mechanical carriage, spools, dual ribbon, and type-bar basket
        TypewriterChassisHeader(
            compact = compactHeader,
            liteMode = liteMode,
            isRedRibbon = isRedRibbon,
            onToggleRibbon = onToggleRibbon,
            onCarriageReturn = { onAction(KeyAction.Return) },
            strikeBarIndex = lastStrike?.barIndex ?: -1,
            strikeProgress = strikeProgress.value,
            cursorXFrac = lastStrike?.cursorXFrac ?: carriageOffsetFraction,
        )

        // Brass trim lip separating basket from key bed
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            PlatenColors.BrassDark,
                            PlatenColors.BrassBright,
                            PlatenColors.BrassMid,
                            PlatenColors.BrassBright,
                            PlatenColors.BrassDark,
                        )
                    )
                )
        )

        // Long-press accents / quick-punctuation strip (appears smoothly when holding a key)
        AnimatedVisibility(
            visible = activeAlternates.isNotEmpty(),
            enter = fadeIn(tween(80)),
            exit = fadeOut(tween(80)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1A140F))
                    .border(1.dp, PlatenColors.BrassMid)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (alt in activeAlternates) {
                    val outChar = if (shiftMode != ShiftMode.OFF) alt.uppercase() else alt
                    Box(
                        modifier = Modifier
                            .background(PlatenColors.KeyFaceCenter, RoundedCornerShape(4.dp))
                            .border(1.dp, PlatenColors.BrassBright, RoundedCornerShape(4.dp))
                            .clickable {
                                onAction(KeyAction.Character(outChar, keyIndex = 16))
                                if (shiftMode == ShiftMode.ONCE) shiftMode = ShiftMode.OFF
                                activeAlternates = emptyList()
                            }
                            .padding(horizontal = 11.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = outChar,
                            color = PlatenColors.KeyLegend,
                            fontFamily = CourierPrimeFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clickable { activeAlternates = emptyList() }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                ) {
                    Text("✕", color = PlatenColors.KeySubLegend, fontSize = 12.sp)
                }
            }
        }

        // Recessed key bed (Letters / Symbols OR Vintage Emoji Drawer)
        if (layer == KeyboardLayer.EMOJI) {
            VintageEmojiPanel(
                totalHeight = numHeight + keyHeight * 3 + 22.dp,
                onPickEmoji = { emoji -> onAction(KeyAction.Character(emoji, keyIndex = 16)) },
                onBackspace = { onAction(KeyAction.Backspace) },
                onBackToLetters = {
                    layer = KeyboardLayer.LETTERS
                    onAction(KeyAction.Modifier)
                },
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF0A0908),
                                PlatenColors.EnamelBlack,
                                Color(0xFF0E0C0B),
                            )
                        )
                    )
                    .padding(horizontal = 4.dp, vertical = if (compactHeader) 5.dp else 7.dp),
                verticalArrangement = Arrangement.spacedBy(if (compactHeader) 4.5.dp else 5.5.dp),
            ) {
                val row1 = if (layer == KeyboardLayer.LETTERS) TypewriterLayout.qwertyRow1 else TypewriterLayout.symbolRow1
                val row2 = if (layer == KeyboardLayer.LETTERS) TypewriterLayout.qwertyRow2 else TypewriterLayout.symbolRow2
                val row3 = if (layer == KeyboardLayer.LETTERS) TypewriterLayout.qwertyRow3 else TypewriterLayout.symbolRow3

                // Numbers row
                KeyRow(
                    keys = TypewriterLayout.numberRow,
                    shiftMode = shiftMode,
                    keyHeight = numHeight,
                    liteMode = liteMode,
                    onKey = ::dispatchKey,
                    onLongPressAlternates = { alts ->
                        activeAlternates = alts
                        onAction(KeyAction.Modifier)
                    },
                    onDeleteWord = { onAction(KeyAction.DeleteWord) },
                )

                // QWERTY / Symbol row 1
                KeyRow(
                    keys = row1,
                    shiftMode = shiftMode,
                    keyHeight = keyHeight,
                    liteMode = liteMode,
                    onKey = ::dispatchKey,
                    onLongPressAlternates = { alts ->
                        activeAlternates = alts
                        onAction(KeyAction.Modifier)
                    },
                    onDeleteWord = { onAction(KeyAction.DeleteWord) },
                )

                // QWERTY / Symbol row 2 (staggered like a portable typewriter)
                KeyRow(
                    keys = row2,
                    shiftMode = shiftMode,
                    keyHeight = keyHeight,
                    horizontalInset = 6.dp,
                    liteMode = liteMode,
                    onKey = ::dispatchKey,
                    onLongPressAlternates = { alts ->
                        activeAlternates = alts
                        onAction(KeyAction.Modifier)
                    },
                    onDeleteWord = { onAction(KeyAction.DeleteWord) },
                )

                // QWERTY / Symbol row 3 (Shift ... Backspace with swipe-left word delete)
                KeyRow(
                    keys = row3,
                    shiftMode = shiftMode,
                    keyHeight = keyHeight,
                    liteMode = liteMode,
                    onKey = ::dispatchKey,
                    onLongPressAlternates = { alts ->
                        activeAlternates = alts
                        onAction(KeyAction.Modifier)
                    },
                    onDeleteWord = { onAction(KeyAction.DeleteWord) },
                )

                // Bottom mechanical bar: [123/ABC] [☺] [🌐?] [=== SPACEBAR (swipe cursor) ===] [⏎]
                BottomMechanicalRow(
                    layer = layer,
                    showImeSwitch = showImeSwitch,
                    isRedRibbon = isRedRibbon,
                    onToggleLayer = {
                        activeAlternates = emptyList()
                        layer = if (layer == KeyboardLayer.LETTERS) KeyboardLayer.SYMBOLS else KeyboardLayer.LETTERS
                        onAction(KeyAction.Modifier)
                    },
                    onToggleEmoji = {
                        activeAlternates = emptyList()
                        layer = KeyboardLayer.EMOJI
                        onAction(KeyAction.Modifier)
                    },
                    onSwitchIme = { onAction(KeyAction.SwitchIme) },
                    onSpace = {
                        activeAlternates = emptyList()
                        onAction(KeyAction.Space)
                    },
                    onCursorSwipe = { delta -> onAction(KeyAction.MoveCursor(delta)) },
                    onReturn = {
                        activeAlternates = emptyList()
                        onAction(KeyAction.Return)
                    },
                    onToggleRibbon = onToggleRibbon,
                    height = bottomHeight,
                )
            }
        }
    }
}

@Composable
private fun VintageEmojiPanel(
    totalHeight: Dp,
    onPickEmoji: (String) -> Unit,
    onBackspace: () -> Unit,
    onBackToLetters: () -> Unit,
) {
    var selectedCategory by remember { mutableIntStateOf(0) }
    val categories = TypewriterLayout.emojiCategories
    val currentEmojis = categories[selectedCategory].second

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(totalHeight + 44.dp)
            .background(Color(0xFF0D0C0B))
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Category tabs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            categories.forEachIndexed { idx, (name, _) ->
                val active = idx == selectedCategory
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(
                            if (active) PlatenColors.BrassMid.copy(alpha = 0.3f) else Color(0xFF191614),
                            RoundedCornerShape(4.dp),
                        )
                        .border(
                            1.dp,
                            if (active) PlatenColors.BrassBright else PlatenColors.BrassDark,
                            RoundedCornerShape(4.dp),
                        )
                        .clickable { selectedCategory = idx }
                        .padding(vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = name,
                        color = if (active) PlatenColors.BrassBright else PlatenColors.KeySubLegend,
                        fontFamily = CourierPrimeFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp,
                    )
                }
            }
        }

        // 3 rows x 8 emojis
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 4.dp),
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            for (row in 0 until 3) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    for (col in 0 until 8) {
                        val idx = row * 8 + col
                        if (idx < currentEmojis.size) {
                            val emoji = currentEmojis[idx]
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onPickEmoji(emoji) }
                                    .padding(vertical = 5.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(text = emoji, fontSize = 21.sp)
                            }
                        }
                    }
                }
            }
        }

        // Bottom strip: [ABC] ... [⌫]
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BrassPillKey(
                label = "ABC",
                modifier = Modifier
                    .width(68.dp)
                    .height(36.dp),
                onPress = onBackToLetters,
            )
            Text(
                text = "PLATEN EMOJI",
                color = Color(0x55E8CA72),
                fontFamily = CourierPrimeFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 2.sp,
            )
            BrassPillKey(
                label = "⌫",
                modifier = Modifier
                    .width(56.dp)
                    .height(36.dp),
                onPress = onBackspace,
            )
        }
    }
}

@Composable
private fun KeyRow(
    keys: List<KeySpec>,
    shiftMode: ShiftMode,
    keyHeight: Dp,
    horizontalInset: Dp = 0.dp,
    liteMode: Boolean = false,
    onKey: (KeySpec) -> Unit,
    onLongPressAlternates: (List<String>) -> Unit,
    onDeleteWord: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalInset),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (spec in keys) {
            val isActiveShift = spec.type == KeyType.SHIFT && shiftMode != ShiftMode.OFF
            val isLockedShift = spec.type == KeyType.SHIFT && shiftMode == ShiftMode.LOCKED
            val mainText = when (spec.type) {
                KeyType.SHIFT -> if (isLockedShift) "⇪" else "⇧"
                KeyType.BACKSPACE -> "⌫"
                else -> if (shiftMode != ShiftMode.OFF) spec.shifted else spec.primary.uppercase()
            }
            val subText = if (spec.type == KeyType.CHAR) spec.subLabel else null

            BrassTypewriterKey(
                label = mainText,
                subLabel = subText,
                highlighted = isActiveShift,
                repeatable = spec.type == KeyType.BACKSPACE,
                isBackspace = spec.type == KeyType.BACKSPACE,
                alternates = spec.alternates,
                liteMode = liteMode,
                modifier = Modifier
                    .weight(spec.weight)
                    .height(keyHeight),
                onPress = { onKey(spec) },
                onLongPressAlternates = onLongPressAlternates,
                onSwipeLeftDeleteWord = onDeleteWord,
            )
        }
    }
}

/**
 * Circular, concave, dark-faced typewriter key with an aged brass bezel.
 * Uses [drawWithCache] so all metallic gradients are allocated ONCE per key size,
 * keeping 2 GB RAM phones buttery smooth during rapid typing.
 */
@Composable
private fun BrassTypewriterKey(
    label: String,
    subLabel: String?,
    highlighted: Boolean,
    repeatable: Boolean,
    isBackspace: Boolean,
    alternates: List<String>,
    liteMode: Boolean,
    modifier: Modifier = Modifier,
    onPress: () -> Unit,
    onLongPressAlternates: (List<String>) -> Unit,
    onSwipeLeftDeleteWord: () -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    val pressOffset by animateDpAsState(
        targetValue = if (pressed) 2.2.dp else 0.dp,
        animationSpec = tween(durationMillis = if (liteMode) 15 else 42),
        label = "keyPress",
    )

    Box(
        modifier = modifier
            .pointerInput(label, repeatable, isBackspace, alternates) {
                coroutineScope {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        pressed = true
                        var longPressTriggered = false
                        var swipeWordDeleted = false

                        val longPressJob = if (alternates.isNotEmpty()) {
                            launch {
                                delay(380L)
                                longPressTriggered = true
                                onLongPressAlternates(alternates)
                            }
                        } else null

                        if (!isBackspace && alternates.isEmpty()) {
                            // Zero-lag fire on touch-down for standard keys
                            onPress()
                        } else if (isBackspace) {
                            onPress()
                        }

                        val repeatJob = if (repeatable) {
                            launch {
                                delay(360L)
                                while (!swipeWordDeleted) {
                                    onPress()
                                    delay(60L)
                                }
                            }
                        } else null

                        // Track pointer until up/cancel (supports swipe-left on Backspace)
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (isBackspace && !swipeWordDeleted && (down.position.x - change.position.x) > 42.dp.toPx()) {
                                swipeWordDeleted = true
                                repeatJob?.cancel()
                                onSwipeLeftDeleteWord()
                            }
                            if (!change.pressed) break
                        }

                        longPressJob?.cancel()
                        repeatJob?.cancel()
                        if (!isBackspace && alternates.isNotEmpty() && !longPressTriggered) {
                            onPress()
                        }
                        pressed = false
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .offset(y = pressOffset)
                .drawWithCache {
                    val diameter = minOf(size.width, size.height)
                    val radius = diameter * 0.48f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val shadowCenter = center + Offset(0f, 3.dp.toPx())

                    val rimBrush = Brush.linearGradient(
                        colors = if (highlighted) {
                            listOf(Color(0xFFFFE599), PlatenColors.BrassBright, PlatenColors.BrassMid, PlatenColors.BrassBright)
                        } else {
                            listOf(PlatenColors.BrassBright, PlatenColors.BrassMid, PlatenColors.BrassDark, PlatenColors.BrassMid)
                        },
                        start = Offset(center.x - radius, center.y - radius),
                        end = Offset(center.x + radius, center.y + radius),
                    )
                    val faceBrushUp = Brush.radialGradient(
                        colors = listOf(PlatenColors.KeyFaceCenter, PlatenColors.KeyFaceOuter),
                        center = center + Offset(0f, radius * 0.18f),
                        radius = (radius * 0.9f).coerceAtLeast(1f),
                    )
                    val arcTopLeft = Offset(center.x - radius * 0.72f, center.y - radius * 0.72f)
                    val arcSize = Size(radius * 1.44f, radius * 1.44f)
                    val arcStroke = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round)

                    onDrawBehind {
                        if (!pressed && !liteMode) {
                            drawCircle(color = Color(0xBB000000), radius = radius * 1.01f, center = shadowCenter)
                        }
                        drawCircle(brush = rimBrush, radius = radius, center = center)
                        drawCircle(color = PlatenColors.BrassDeep, radius = radius * 0.87f, center = center)
                        if (pressed) {
                            drawCircle(color = Color(0xFF0A0908), radius = radius * 0.82f, center = center)
                        } else {
                            drawCircle(brush = faceBrushUp, radius = radius * 0.82f, center = center)
                        }
                        if (!liteMode) {
                            drawArc(
                                color = Color(0x28FFF2D6),
                                startAngle = 205f,
                                sweepAngle = 110f,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = arcStroke,
                            )
                        }
                    }
                }
        )

        Column(
            modifier = Modifier.offset(y = pressOffset),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (subLabel != null) {
                Text(
                    text = subLabel,
                    color = PlatenColors.KeySubLegend,
                    fontFamily = CourierPrimeFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.sp,
                    lineHeight = 8.sp,
                )
            }
            Text(
                text = label,
                color = if (highlighted) PlatenColors.BrassBright else PlatenColors.KeyLegend,
                fontFamily = CourierPrimeFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (subLabel != null) 12.sp else 14.sp,
                lineHeight = 14.sp,
            )
        }
    }
}

@Composable
private fun BottomMechanicalRow(
    layer: KeyboardLayer,
    showImeSwitch: Boolean,
    isRedRibbon: Boolean,
    onToggleLayer: () -> Unit,
    onToggleEmoji: () -> Unit,
    onSwitchIme: () -> Unit,
    onSpace: () -> Unit,
    onCursorSwipe: (Int) -> Unit,
    onReturn: () -> Unit,
    onToggleRibbon: (() -> Unit)?,
    height: Dp,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Layer toggle (123 / ABC)
        BrassPillKey(
            label = if (layer == KeyboardLayer.LETTERS) "123" else "ABC",
            modifier = Modifier
                .width(44.dp)
                .height(height - 4.dp),
            onPress = onToggleLayer,
        )

        // Vintage Emoji drawer toggle
        BrassPillKey(
            label = "☺",
            modifier = Modifier
                .width(36.dp)
                .height(height - 4.dp),
            onPress = onToggleEmoji,
        )

        if (showImeSwitch) {
            BrassPillKey(
                label = "🌐",
                modifier = Modifier
                    .width(36.dp)
                    .height(height - 4.dp),
                onPress = onSwitchIme,
            )
        } else if (onToggleRibbon != null) {
            RibbonToggleKey(
                isRed = isRedRibbon,
                modifier = Modifier
                    .width(36.dp)
                    .height(height - 4.dp),
                onPress = onToggleRibbon,
            )
        }

        // Long metallic-trimmed ebonite spacebar with horizontal cursor swipe!
        SpacebarKey(
            modifier = Modifier
                .weight(1f)
                .height(height - 4.dp),
            onPress = onSpace,
            onCursorSwipe = onCursorSwipe,
        )

        // Metallic Carriage Return key
        BrassPillKey(
            label = "⏎",
            accentBrass = true,
            modifier = Modifier
                .width(56.dp)
                .height(height - 4.dp),
            onPress = onReturn,
        )
    }
}

@Composable
private fun SpacebarKey(
    modifier: Modifier = Modifier,
    onPress: () -> Unit,
    onCursorSwipe: (Int) -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    val offset by animateDpAsState(if (pressed) 2.2.dp else 0.dp, tween(40), label = "space")

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                val stepPx = 18.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    var lastX = down.position.x
                    var swiped = false

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        val dx = change.position.x - lastX
                        if (abs(dx) >= stepPx) {
                            swiped = true
                            val steps = (dx / stepPx).toInt()
                            if (steps != 0) {
                                onCursorSwipe(steps)
                                lastX += steps * stepPx
                            }
                        }
                        if (!change.pressed) break
                    }

                    if (!swiped) onPress()
                    pressed = false
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .offset(y = offset)
                .drawWithCache {
                    val cr = CornerRadius(size.height * 0.38f, size.height * 0.38f)
                    val frameBrush = Brush.verticalGradient(
                        listOf(PlatenColors.BrassMid, PlatenColors.BrassDark, PlatenColors.BrassMid)
                    )
                    val faceBrush = Brush.verticalGradient(
                        listOf(Color(0xFF2B2825), Color(0xFF141210), Color(0xFF0A0908))
                    )
                    val pad = 2.dp.toPx()
                    val innerCr = CornerRadius(cr.x - pad, cr.y - pad)
                    val innerSize = Size(size.width - pad * 2, size.height - pad * 2)

                    onDrawBehind {
                        if (!pressed) {
                            drawRoundRect(
                                color = Color(0xBB000000),
                                topLeft = Offset(0f, 3.dp.toPx()),
                                size = size,
                                cornerRadius = cr,
                            )
                        }
                        drawRoundRect(brush = frameBrush, size = size, cornerRadius = cr)
                        drawRoundRect(brush = faceBrush, topLeft = Offset(pad, pad), size = innerSize, cornerRadius = innerCr)
                        drawLine(
                            color = Color(0x30FFF2D6),
                            start = Offset(size.width * 0.1f, pad + 3.dp.toPx()),
                            end = Offset(size.width * 0.9f, pad + 3.dp.toPx()),
                            strokeWidth = 1.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }
        )
        Text(
            text = "◀  PLATEN  ▶",
            color = Color(0x55E8CA72),
            fontFamily = CourierPrimeFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            letterSpacing = 2.5.sp,
            modifier = Modifier.offset(y = offset),
        )
    }
}

@Composable
private fun BrassPillKey(
    label: String,
    modifier: Modifier = Modifier,
    accentBrass: Boolean = false,
    onPress: () -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    val offset by animateDpAsState(if (pressed) 2.dp else 0.dp, tween(40), label = "pill")

    Box(
        modifier = modifier
            .pointerInput(label) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onPress()
                    waitForUpOrCancellation()
                    pressed = false
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .offset(y = offset)
                .drawWithCache {
                    val cr = CornerRadius(size.height * 0.4f, size.height * 0.4f)
                    val rimBrush = Brush.linearGradient(
                        listOf(PlatenColors.BrassBright, PlatenColors.BrassDark, PlatenColors.BrassMid)
                    )
                    val faceBrush = Brush.verticalGradient(
                        if (accentBrass) {
                            listOf(Color(0xFF4A3714), Color(0xFF281D09))
                        } else {
                            listOf(PlatenColors.KeyFaceCenter, PlatenColors.KeyFaceOuter)
                        }
                    )
                    val pad = 2.dp.toPx()
                    val innerCr = CornerRadius(cr.x - pad, cr.y - pad)
                    val innerSize = Size(size.width - pad * 2, size.height - pad * 2)

                    onDrawBehind {
                        if (!pressed) {
                            drawRoundRect(
                                color = Color(0xBB000000),
                                topLeft = Offset(0f, 2.5.dp.toPx()),
                                size = size,
                                cornerRadius = cr,
                            )
                        }
                        drawRoundRect(brush = rimBrush, size = size, cornerRadius = cr)
                        drawRoundRect(brush = faceBrush, topLeft = Offset(pad, pad), size = innerSize, cornerRadius = innerCr)
                    }
                }
        )
        Text(
            text = label,
            color = if (accentBrass) PlatenColors.BrassBright else PlatenColors.KeyLegend,
            fontFamily = CourierPrimeFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            modifier = Modifier.offset(y = offset),
        )
    }
}

@Composable
private fun RibbonToggleKey(
    isRed: Boolean,
    modifier: Modifier = Modifier,
    onPress: () -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    val offset by animateDpAsState(if (pressed) 2.dp else 0.dp, tween(40), label = "ribbon")

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onPress()
                    waitForUpOrCancellation()
                    pressed = false
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .offset(y = offset)
        ) {
            val cr = CornerRadius(size.height * 0.4f, size.height * 0.4f)
            drawRoundRect(
                brush = Brush.linearGradient(listOf(PlatenColors.BrassBright, PlatenColors.BrassDark)),
                size = size,
                cornerRadius = cr,
            )
            val pad = 2.dp.toPx()
            drawRoundRect(
                color = PlatenColors.KeyFaceOuter,
                topLeft = Offset(pad, pad),
                size = Size(size.width - pad * 2, size.height - pad * 2),
                cornerRadius = CornerRadius(cr.x - pad, cr.y - pad),
            )
            val r = size.height * 0.22f
            drawCircle(
                color = if (isRed) PlatenColors.InkRed else Color(0xFF33302D),
                radius = r,
                center = center,
            )
            drawCircle(
                color = PlatenColors.BrassBright,
                radius = r,
                center = center,
                style = Stroke(width = 1.2.dp.toPx()),
            )
        }
    }
}

@Composable
private fun TypewriterChassisHeader(
    compact: Boolean,
    liteMode: Boolean,
    isRedRibbon: Boolean,
    onToggleRibbon: (() -> Unit)?,
    onCarriageReturn: () -> Unit,
    strikeBarIndex: Int,
    strikeProgress: Float,
    cursorXFrac: Float,
) {
    // Ultra-slim header in compact + liteMode (2 GB RAM IME) so typing latency stays minimal
    val headerHeight = when {
        compact && liteMode -> 24.dp
        compact -> 44.dp
        else -> 92.dp
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(headerHeight)
            .clipToBounds()
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF1C1B19), Color(0xFF11100F), Color(0xFF0A0908))
                )
            )

            val rollerH = when {
                compact && liteMode -> h * 0.55f
                compact -> h * 0.28f
                else -> h * 0.22f
            }
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A0A0A), Color(0xFF383633), Color(0xFF1A1918), Color(0xFF050505)),
                    startY = 0f,
                    endY = rollerH,
                ),
                topLeft = Offset(w * 0.04f, 0f),
                size = Size(w * 0.92f, rollerH),
            )

            val bailY = rollerH * 0.55f
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(PlatenColors.SteelDark, PlatenColors.SteelLight, PlatenColors.SteelMid, PlatenColors.SteelLight, PlatenColors.SteelDark)
                ),
                start = Offset(w * 0.03f, bailY),
                end = Offset(w * 0.97f, bailY),
                strokeWidth = 2.dp.toPx(),
            )

            val knobW = w * 0.035f
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(PlatenColors.BrassBright, PlatenColors.BrassDark)),
                topLeft = Offset(2.dp.toPx(), 1.dp.toPx()),
                size = Size(knobW, rollerH - 2.dp.toPx()),
                cornerRadius = CornerRadius(3.dp.toPx()),
            )
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(PlatenColors.BrassBright, PlatenColors.BrassDark)),
                topLeft = Offset(w - knobW - 2.dp.toPx(), 1.dp.toPx()),
                size = Size(knobW, rollerH - 2.dp.toPx()),
                cornerRadius = CornerRadius(3.dp.toPx()),
            )

            if (!compact) {
                val ribbonY = rollerH + 5.dp.toPx()
                val ribbonH = 9.dp.toPx()
                val ribbonLeft = w * 0.17f
                val ribbonRight = w * 0.83f
                drawRect(
                    color = Color(0xFF161514),
                    topLeft = Offset(ribbonLeft, ribbonY),
                    size = Size(ribbonRight - ribbonLeft, ribbonH * 0.52f),
                )
                drawRect(
                    color = if (isRedRibbon) Color(0xFFB5221B) else Color(0xFF6E1A16),
                    topLeft = Offset(ribbonLeft, ribbonY + ribbonH * 0.52f),
                    size = Size(ribbonRight - ribbonLeft, ribbonH * 0.48f),
                )

                val strikeX = w * cursorXFrac.coerceIn(0.22f, 0.78f)
                val strikeY = rollerH * 0.85f
                drawLine(
                    color = PlatenColors.SteelLight,
                    start = Offset(strikeX - 6.dp.toPx(), ribbonY + ribbonH + 3.dp.toPx()),
                    end = Offset(strikeX - 4.dp.toPx(), strikeY),
                    strokeWidth = 1.6.dp.toPx(),
                )
                drawLine(
                    color = PlatenColors.SteelLight,
                    start = Offset(strikeX + 6.dp.toPx(), ribbonY + ribbonH + 3.dp.toPx()),
                    end = Offset(strikeX + 4.dp.toPx(), strikeY),
                    strokeWidth = 1.6.dp.toPx(),
                )

                val spoolRadius = h * 0.22f
                val spoolY = rollerH + spoolRadius + 6.dp.toPx()
                drawRibbonSpool(Offset(w * 0.13f, spoolY), spoolRadius)
                drawRibbonSpool(Offset(w * 0.87f, spoolY), spoolRadius)

                val basketCenter = Offset(w * 0.5f, h * 0.26f)
                val basketOuterR = h * 0.70f
                val basketInnerR = h * 0.34f
                val barCount = if (liteMode) 21 else 33

                drawArc(
                    color = Color(0xFF060606),
                    startAngle = 12f,
                    sweepAngle = 156f,
                    useCenter = true,
                    topLeft = Offset(basketCenter.x - basketOuterR, basketCenter.y - basketOuterR),
                    size = Size(basketOuterR * 2f, basketOuterR * 2f),
                )

                for (i in 0 until barCount) {
                    val frac = i.toFloat() / (barCount - 1)
                    val angleRad = (18.0 + frac * 144.0) * PI / 180.0
                    val mappedIdx = (frac * 32f).toInt()
                    if (abs(mappedIdx - strikeBarIndex) <= 1 && strikeProgress > 0.01f) continue

                    val p1 = Offset(
                        basketCenter.x + (cos(angleRad) * basketInnerR).toFloat(),
                        basketCenter.y + (sin(angleRad) * basketInnerR).toFloat(),
                    )
                    val p2 = Offset(
                        basketCenter.x + (cos(angleRad) * basketOuterR).toFloat(),
                        basketCenter.y + (sin(angleRad) * basketOuterR).toFloat(),
                    )
                    drawLine(
                        color = PlatenColors.SteelMid,
                        start = p1,
                        end = p2,
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawCircle(color = PlatenColors.SteelLight, radius = 1.7.dp.toPx(), center = p2)
                }

                drawArc(
                    brush = Brush.horizontalGradient(
                        listOf(PlatenColors.BrassDark, PlatenColors.BrassBright, PlatenColors.BrassDark)
                    ),
                    startAngle = 14f,
                    sweepAngle = 152f,
                    useCenter = false,
                    topLeft = Offset(basketCenter.x - basketOuterR, basketCenter.y - basketOuterR),
                    size = Size(basketOuterR * 2f, basketOuterR * 2f),
                    style = Stroke(width = 2.dp.toPx()),
                )

                if (strikeBarIndex in 0..32 && strikeProgress > 0.01f) {
                    val frac = strikeBarIndex.toFloat() / 32f
                    val angleRad = (18.0 + frac * 144.0) * PI / 180.0
                    val pivot = Offset(
                        basketCenter.x + (cos(angleRad) * basketInnerR).toFloat(),
                        basketCenter.y + (sin(angleRad) * basketInnerR).toFloat(),
                    )
                    val restTip = Offset(
                        basketCenter.x + (cos(angleRad) * basketOuterR).toFloat(),
                        basketCenter.y + (sin(angleRad) * basketOuterR).toFloat(),
                    )
                    val targetTip = Offset(strikeX, strikeY)
                    val currentTip = Offset(
                        restTip.x + (targetTip.x - restTip.x) * strikeProgress,
                        restTip.y + (targetTip.y - restTip.y) * strikeProgress,
                    )
                    drawLine(
                        color = Color(0xFFE6E2D8),
                        start = pivot,
                        end = currentTip,
                        strokeWidth = (2.2f + strikeProgress * 1.3f).dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawRoundRect(
                        color = Color(0xFFE6E2D8),
                        topLeft = Offset(currentTip.x - 3.5.dp.toPx(), currentTip.y - 4.5.dp.toPx()),
                        size = Size(7.dp.toPx(), 9.dp.toPx()),
                        cornerRadius = CornerRadius(1.5.dp.toPx()),
                    )
                }
            } else if (!liteMode) {
                val basketCenter = Offset(w * 0.5f, h * 0.35f)
                val rOut = h * 0.58f
                val rIn = h * 0.25f
                val barCount = 21
                for (i in 0 until barCount) {
                    val frac = i.toFloat() / (barCount - 1)
                    val angleRad = (20.0 + frac * 140.0) * PI / 180.0
                    drawLine(
                        color = PlatenColors.SteelMid.copy(alpha = 0.7f),
                        start = Offset(
                            basketCenter.x + (cos(angleRad) * rIn).toFloat(),
                            basketCenter.y + (sin(angleRad) * rIn).toFloat(),
                        ),
                        end = Offset(
                            basketCenter.x + (cos(angleRad) * rOut).toFloat(),
                            basketCenter.y + (sin(angleRad) * rOut).toFloat(),
                        ),
                        strokeWidth = 1.2.dp.toPx(),
                    )
                }
                if (strikeProgress > 0.01f) {
                    val sx = w * cursorXFrac.coerceIn(0.2f, 0.8f)
                    drawLine(
                        color = PlatenColors.SteelLight,
                        start = Offset(w * 0.5f, h * 0.9f),
                        end = Offset(sx, rollerH * (1f - strikeProgress * 0.6f)),
                        strokeWidth = 2.5.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }

            if (!(compact && liteMode)) {
                val leverPath = Path().apply {
                    moveTo(w * 0.055f, rollerH * 0.65f)
                    lineTo(w * 0.055f, h * 0.55f)
                    quadraticTo(w * 0.055f, h * 0.68f, w * 0.14f, h * 0.68f)
                }
                drawPath(
                    path = leverPath,
                    brush = Brush.linearGradient(
                        listOf(PlatenColors.SteelLight, PlatenColors.SteelMid, PlatenColors.SteelLight)
                    ),
                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }

        if (!(compact && liteMode)) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .width(64.dp)
                    .height(headerHeight * 0.75f)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            onCarriageReturn()
                            waitForUpOrCancellation()
                        }
                    }
            )
        }

        if (!compact && onToggleRibbon != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 10.dp, bottom = 6.dp)
                    .width(34.dp)
                    .height(18.dp)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            onToggleRibbon()
                            waitForUpOrCancellation()
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(PlatenColors.BrassDark, PlatenColors.BrassBright)),
                        cornerRadius = CornerRadius(4.dp.toPx()),
                    )
                    drawCircle(
                        color = if (isRedRibbon) PlatenColors.InkRed else Color(0xFF141312),
                        radius = size.height * 0.34f,
                        center = Offset(if (isRedRibbon) size.width * 0.72f else size.width * 0.28f, size.height * 0.5f),
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawRibbonSpool(center: Offset, radius: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            listOf(PlatenColors.EnamelSheen, Color(0xFF0A0908)),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
    drawCircle(
        color = PlatenColors.BrassMid,
        radius = radius,
        center = center,
        style = Stroke(width = 1.6.dp.toPx()),
    )
    for (k in 0 until 4) {
        val a = k * PI / 2.0 + PI / 4.0
        drawCircle(
            color = Color(0xFF050505),
            radius = radius * 0.16f,
            center = Offset(
                center.x + (cos(a) * radius * 0.52f).toFloat(),
                center.y + (sin(a) * radius * 0.52f).toFloat(),
            ),
        )
    }
    drawCircle(color = PlatenColors.BrassBright, radius = radius * 0.2f, center = center)
}
