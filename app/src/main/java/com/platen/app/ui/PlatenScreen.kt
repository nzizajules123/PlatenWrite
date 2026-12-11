package com.platen.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.platen.app.data.PlatenDocument
import com.platen.app.engine.KeyboardHeightMode
import com.platen.app.engine.PaperTheme
import com.platen.app.engine.PerformanceMode
import com.platen.app.engine.PerformanceTier
import com.platen.app.ui.keyboard.TypewriterKeyboard
import com.platen.app.ui.paper.LampModeOverlay
import com.platen.app.ui.paper.PaperSheet
import com.platen.app.ui.paper.StampTrayDrawer
import com.platen.app.ui.paper.WoodDeskBackground
import com.platen.app.ui.theme.CourierPrimeFamily
import com.platen.app.ui.theme.PlatenColors
import com.platen.app.ui.theme.SpecialEliteFamily
import java.util.Locale

@Composable
fun PlatenScreen(
    viewModel: PlatenViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsState()

    if (state.showOnboarding) {
        OnboardingScreen(
            onDone = viewModel::dismissOnboarding,
            modifier = modifier,
        )
        return
    }

    var cursorRootOffset by remember { mutableStateOf(Offset.Zero) }
    var cursorXFrac by remember { mutableFloatStateOf(0.5f) }
    var showDocumentsDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    val profile = state.performanceProfile
    val isLite = profile.tier == PerformanceTier.LITE

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Cached dark mahogany wooden desk background
        WoodDeskBackground(grainBands = profile.woodGrainBands)

        // 2. Main vertical layout
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            TopBrassToolbar(
                lampMode = state.lampMode,
                stampTrayOpen = state.stampTrayOpen,
                wordCount = state.wordCount,
                onToggleLamp = viewModel::toggleLampMode,
                onToggleStamps = viewModel::toggleStampTray,
                onOpenSheets = { showDocumentsDialog = true },
                onExport = { showExportDialog = true },
                onOpenSettings = { showSettingsDialog = true },
                onOpenImeGuide = viewModel::openOnboarding,
            )

            // Collapsible Stamp Tray drawer
            StampTrayDrawer(
                visible = state.stampTrayOpen,
                onAddStamp = viewModel::addStamp,
                onClearStamps = viewModel::clearStamps,
                hasStamps = state.document.stamps.isNotEmpty(),
            )

            // Zero-allocation textured rag-paper emerging from the platen roller
            PaperSheet(
                text = state.document.text,
                isRedRibbon = state.isRedRibbon,
                lineLength = state.document.lineLength,
                stamps = state.document.stamps,
                onMoveStamp = viewModel::moveStamp,
                onRemoveStamp = viewModel::removeStamp,
                onCursorPositionChanged = { offset, xFrac ->
                    cursorRootOffset = offset
                    cursorXFrac = xFrac
                    viewModel.updateCursorXFrac(xFrac)
                },
                paperTheme = state.paperTheme,
                speckleCount = profile.paperSpeckleCount,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(top = 6.dp),
            )

            // 1930s portable typewriter body + circular brass-rimmed keyboard
            TypewriterKeyboard(
                onAction = viewModel::onKeyAction,
                isRedRibbon = state.isRedRibbon,
                onToggleRibbon = viewModel::toggleRibbon,
                lastStrike = state.lastStrike,
                compactHeader = false,
                showImeSwitch = false,
                carriageOffsetFraction = cursorXFrac,
                heightMode = state.keyboardHeightMode,
                liteMode = isLite,
            )
        }

        // 3. Lamp Mode focus spotlight overlay
        LampModeOverlay(
            enabled = state.lampMode,
            cursorPosition = cursorRootOffset,
            lastKeystrokeTimeMs = state.lastKeystrokeMs,
        )

        // 4. Status toast
        state.statusMessage?.let { msg ->
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 48.dp)
                    .background(Color(0xEE18110C), RoundedCornerShape(4.dp))
                    .border(1.dp, PlatenColors.BrassMid, RoundedCornerShape(4.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Text(
                    text = msg,
                    color = PlatenColors.BrassBright,
                    fontFamily = CourierPrimeFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                )
            }
        }
    }

    if (showDocumentsDialog) {
        DocumentsDialog(
            activeId = state.document.id,
            documents = state.savedDocuments,
            onSelect = {
                viewModel.openSheet(it)
                showDocumentsDialog = false
            },
            onNewSheet = {
                viewModel.createNewSheet()
                showDocumentsDialog = false
            },
            onDelete = viewModel::deleteSheet,
            onDismiss = { showDocumentsDialog = false },
        )
    }

    if (showExportDialog) {
        ExportDialog(
            onCopyText = {
                showExportDialog = false
                viewModel.copyTextToClipboard()
            },
            onExportPdf = {
                showExportDialog = false
                viewModel.exportAsPdf()
            },
            onExportPng = {
                showExportDialog = false
                viewModel.exportAsPng()
            },
            onDismiss = { showExportDialog = false },
        )
    }

    if (showSettingsDialog) {
        SettingsDialog(
            state = state,
            onSetPerformance = viewModel::setPerformanceMode,
            onSetHeight = viewModel::setKeyboardHeightMode,
            onSetPaper = viewModel::setPaperTheme,
            onToggleSound = viewModel::toggleSound,
            onSetVolume = viewModel::setSoundVolume,
            onToggleRespectSilent = viewModel::toggleRespectSilentMode,
            onToggleHaptics = viewModel::toggleHaptics,
            onToggleAutoCaps = viewModel::toggleAutoCaps,
            onToggleDoubleSpace = viewModel::toggleDoubleSpacePeriod,
            onDismiss = { showSettingsDialog = false },
        )
    }
}

@Composable
private fun TopBrassToolbar(
    lampMode: Boolean,
    stampTrayOpen: Boolean,
    wordCount: Int,
    onToggleLamp: () -> Unit,
    onToggleStamps: () -> Unit,
    onOpenSheets: () -> Unit,
    onExport: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenImeGuide: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xBB140B06))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ToolbarPill("STAMPS", active = stampTrayOpen, onClick = onToggleStamps)
        ToolbarPill("LAMP", active = lampMode, onClick = onToggleLamp)
        ToolbarPill("SHEETS", active = false, onClick = onOpenSheets)
        ToolbarPill("EXPORT", active = false, onClick = onExport)
        ToolbarPill("SETTINGS", active = false, onClick = onOpenSettings)
        ToolbarPill("KEYBOARD", active = false, onClick = onOpenImeGuide)

        Text(
            text = "${wordCount}W",
            color = PlatenColors.BrassMid,
            fontFamily = CourierPrimeFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            modifier = Modifier.padding(start = 4.dp),
        )
    }
}

@Composable
private fun ToolbarPill(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .background(
                color = if (active) PlatenColors.BrassMid.copy(alpha = 0.35f) else Color(0xCC1E1510),
                shape = RoundedCornerShape(4.dp),
            )
            .border(
                width = 1.dp,
                color = if (active) PlatenColors.BrassBright else PlatenColors.BrassDark,
                shape = RoundedCornerShape(4.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (active) PlatenColors.BrassBright else PlatenColors.KeySubLegend,
            fontFamily = CourierPrimeFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 0.8.sp,
        )
    }
}

@Composable
private fun SettingsDialog(
    state: PlatenUiState,
    onSetPerformance: (PerformanceMode) -> Unit,
    onSetHeight: (KeyboardHeightMode) -> Unit,
    onSetPaper: (PaperTheme) -> Unit,
    onToggleSound: () -> Unit,
    onSetVolume: (Float) -> Unit,
    onToggleRespectSilent: () -> Unit,
    onToggleHaptics: () -> Unit,
    onToggleAutoCaps: () -> Unit,
    onToggleDoubleSpace: () -> Unit,
    onDismiss: () -> Unit,
) {
    val ramLabel = String.format(Locale.US, "%.1f GB RAM · %s", state.performanceProfile.totalRamGb, state.performanceProfile.tier.name)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1A130F),
        title = {
            Column {
                Text(
                    text = "PLATEN SETTINGS",
                    color = PlatenColors.BrassBright,
                    fontFamily = CourierPrimeFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    letterSpacing = 1.4.sp,
                )
                Text(
                    text = ramLabel,
                    color = PlatenColors.KeySubLegend,
                    fontFamily = CourierPrimeFamily,
                    fontSize = 10.sp,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SettingLabel("PERFORMANCE TIER (2GB / 4GB+ RAM)")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PerformanceMode.entries.forEach { mode ->
                        ToolbarPill(mode.label, active = state.performanceMode == mode) { onSetPerformance(mode) }
                    }
                }

                SettingLabel("KEYBOARD HEIGHT")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    KeyboardHeightMode.entries.forEach { mode ->
                        ToolbarPill(mode.label, active = state.keyboardHeightMode == mode) { onSetHeight(mode) }
                    }
                }

                SettingLabel("PAPER STYLE")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PaperTheme.entries.forEach { theme ->
                        ToolbarPill(theme.label, active = state.paperTheme == theme) { onSetPaper(theme) }
                    }
                }

                SettingLabel("AUDIO & HAPTICS")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ToolbarPill(if (state.soundEnabled) "SFX ON" else "SFX OFF", active = state.soundEnabled, onClick = onToggleSound)
                    ToolbarPill(if (state.hapticsEnabled) "HAPTIC ON" else "HAPTIC OFF", active = state.hapticsEnabled, onClick = onToggleHaptics)
                    ToolbarPill(if (state.respectSilentMode) "SILENT SAFE" else "ALWAYS", active = state.respectSilentMode, onClick = onToggleRespectSilent)
                }

                Slider(
                    value = state.soundVolume,
                    onValueChange = onSetVolume,
                    colors = SliderDefaults.colors(
                        thumbColor = PlatenColors.BrassBright,
                        activeTrackColor = PlatenColors.BrassMid,
                        inactiveTrackColor = PlatenColors.BrassDeep,
                    ),
                )

                SettingLabel("SYSTEM KEYBOARD TYPING")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ToolbarPill(if (state.autoCapsEnabled) "AUTO-CAP ON" else "AUTO-CAP OFF", active = state.autoCapsEnabled, onClick = onToggleAutoCaps)
                    ToolbarPill(if (state.doubleSpacePeriodEnabled) "2x SPACE ." else "2x SPACE OFF", active = state.doubleSpacePeriodEnabled, onClick = onToggleDoubleSpace)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("DONE", color = PlatenColors.BrassBright, fontFamily = CourierPrimeFamily, fontWeight = FontWeight.Bold)
            }
        },
    )
}

@Composable
private fun SettingLabel(text: String) {
    Text(
        text = text,
        color = PlatenColors.BrassMid,
        fontFamily = CourierPrimeFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        letterSpacing = 1.sp,
    )
}

@Composable
private fun DocumentsDialog(
    activeId: String,
    documents: List<PlatenDocument>,
    onSelect: (PlatenDocument) -> Unit,
    onNewSheet: () -> Unit,
    onDelete: (PlatenDocument) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1A130F),
        title = {
            Text(
                text = "FOLIO ARCHIVE",
                color = PlatenColors.BrassBright,
                fontFamily = CourierPrimeFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                letterSpacing = 1.5.sp,
            )
        },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(documents, key = { it.id }) { doc ->
                    val isActive = doc.id == activeId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (isActive) Color(0xFF2B2017) else Color(0xFF120D0A),
                                RoundedCornerShape(5.dp),
                            )
                            .border(
                                1.dp,
                                if (isActive) PlatenColors.BrassBright else PlatenColors.BrassDark,
                                RoundedCornerShape(5.dp),
                            )
                            .clickable { onSelect(doc) }
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = doc.title,
                            color = PlatenColors.PaperLight,
                            fontFamily = SpecialEliteFamily,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (documents.size > 1) {
                            Text(
                                text = "✕",
                                color = PlatenColors.StampRed,
                                fontFamily = CourierPrimeFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                modifier = Modifier
                                    .clickable { onDelete(doc) }
                                    .padding(start = 10.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onNewSheet) {
                Text("NEW SHEET", color = PlatenColors.BrassBright, fontFamily = CourierPrimeFamily, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CLOSE", color = PlatenColors.KeySubLegend, fontFamily = CourierPrimeFamily)
            }
        },
    )
}

@Composable
private fun ExportDialog(
    onCopyText: () -> Unit,
    onExportPdf: () -> Unit,
    onExportPng: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1A130F),
        title = {
            Text(
                text = "EXPORT SHEET",
                color = PlatenColors.BrassBright,
                fontFamily = CourierPrimeFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                letterSpacing = 1.5.sp,
            )
        },
        text = {
            Text(
                text = "Copy plain text or render your textured rag-paper sheet, stamped typography, and wax seals into a shareable file.",
                color = PlatenColors.KeyLegend,
                fontFamily = CourierPrimeFamily,
                fontSize = 13.sp,
            )
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onCopyText) {
                    Text("COPY", color = PlatenColors.KeySubLegend, fontFamily = CourierPrimeFamily, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = onExportPng) {
                    Text("PNG", color = PlatenColors.BrassMid, fontFamily = CourierPrimeFamily, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = onExportPdf) {
                    Text("PDF", color = PlatenColors.BrassBright, fontFamily = CourierPrimeFamily, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = PlatenColors.KeySubLegend, fontFamily = CourierPrimeFamily)
            }
        },
    )
}
