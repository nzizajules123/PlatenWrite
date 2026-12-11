package com.platen.app.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.platen.app.data.DocumentExporter
import com.platen.app.data.DocumentRepository
import com.platen.app.data.PlacedStamp
import com.platen.app.data.PlatenDocument
import com.platen.app.data.PlatenPrefs
import com.platen.app.data.StampType
import com.platen.app.engine.KeyboardHeightMode
import com.platen.app.engine.PaperTheme
import com.platen.app.engine.PerformanceMode
import com.platen.app.engine.PerformanceProfile
import com.platen.app.engine.PerformanceTier
import com.platen.app.engine.TypewriterFeedback
import com.platen.app.ui.keyboard.KeyAction
import com.platen.app.ui.keyboard.StrikeEvent
import com.platen.app.ui.paper.currentVintageDateStamp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

data class PlatenUiState(
    val document: PlatenDocument = PlatenDocument(),
    val savedDocuments: List<PlatenDocument> = emptyList(),
    val isRedRibbon: Boolean = false,
    val lampMode: Boolean = false,
    val stampTrayOpen: Boolean = false,
    val soundEnabled: Boolean = true,
    val soundVolume: Float = 0.85f,
    val respectSilentMode: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val autoCapsEnabled: Boolean = true,
    val doubleSpacePeriodEnabled: Boolean = true,
    val performanceMode: PerformanceMode = PerformanceMode.AUTO,
    val performanceProfile: PerformanceProfile = PerformanceProfile(PerformanceTier.BALANCED, 4f, false),
    val keyboardHeightMode: KeyboardHeightMode = KeyboardHeightMode.STANDARD,
    val paperTheme: PaperTheme = PaperTheme.CREAM_RAG,
    val lastStrike: StrikeEvent? = null,
    val lastKeystrokeMs: Long = 0L,
    val statusMessage: String? = null,
    val showOnboarding: Boolean = false,
) {
    val wordCount: Int
        get() = document.text.trim().takeIf { it.isNotEmpty() }?.split(Regex("\\s+"))?.size ?: 0

    val charCount: Int
        get() = document.text.length
}

class PlatenViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = DocumentRepository(application)
    private val prefs = PlatenPrefs(application)
    val feedback = TypewriterFeedback(application)

    private val _uiState = MutableStateFlow(
        PlatenUiState(
            soundEnabled = prefs.soundEnabled,
            soundVolume = prefs.soundVolume,
            respectSilentMode = prefs.respectSilentMode,
            hapticsEnabled = prefs.hapticsEnabled,
            autoCapsEnabled = prefs.autoCapsEnabled,
            doubleSpacePeriodEnabled = prefs.doubleSpacePeriodEnabled,
            performanceMode = prefs.performanceMode,
            performanceProfile = PerformanceProfile.detect(application, prefs.performanceMode),
            keyboardHeightMode = prefs.keyboardHeightMode,
            paperTheme = prefs.paperTheme,
            showOnboarding = !prefs.onboardingDone,
        )
    )
    val uiState: StateFlow<PlatenUiState> = _uiState.asStateFlow()

    private var strikeCounter = 0L
    private var cursorXFrac = 0.25f
    private var saveJob: Job? = null

    init {
        loadInitialDocument()
    }

    private fun loadInitialDocument() {
        viewModelScope.launch {
            val docs = repo.list()
            val lastId = prefs.lastDocumentId
            val active = docs.firstOrNull { it.id == lastId }
                ?: docs.firstOrNull()
                ?: createStarterDocument().also { repo.save(it) }

            prefs.lastDocumentId = active.id
            val updatedList = repo.list()
            _uiState.update {
                it.copy(
                    document = active,
                    savedDocuments = updatedList,
                )
            }
        }
    }

    private fun createStarterDocument(): PlatenDocument {
        val sampleText = buildString {
            append("CHAPTER ONE: THE MIDNIGHT LETTER\n\n")
            append("The carriage return chime echoed\n")
            append("softly through the quiet room. Each\n")
            append("strike of the key left a sharp,\n")
            append("ink-stained impression on the\n")
            append("textured rag paper-a slow,\n")
            append("deliberate rhythm that modern keys\n")
            append("had long forgotten.")
        }
        return PlatenDocument(
            text = sampleText,
            stamps = listOf(
                PlacedStamp(
                    type = StampType.DATE,
                    xFrac = 0.57f,
                    yLines = 1.1f,
                    rotation = 5f,
                    text = currentVintageDateStamp(),
                ),
                PlacedStamp(
                    type = StampType.DRAFT,
                    xFrac = 0.56f,
                    yLines = 2.0f,
                    rotation = -11f,
                    text = "DRAFT",
                ),
                PlacedStamp(
                    type = StampType.WAX_SEAL,
                    xFrac = 0.77f,
                    yLines = 1.7f,
                    rotation = -4f,
                    text = "SEAL",
                ),
            ),
            lineLength = prefs.lineLength,
        )
    }

    fun updateCursorXFrac(frac: Float) {
        cursorXFrac = frac
    }

    fun onKeyAction(action: KeyAction) {
        feedback.onKey(action)
        val now = System.currentTimeMillis()

        when (action) {
            is KeyAction.Character -> appendText(action.text, action.keyIndex, now)
            KeyAction.Space -> appendText(" ", 16, now)
            KeyAction.Backspace -> {
                _uiState.update { state ->
                    val current = state.document.text
                    if (current.isEmpty()) state
                    else state.copy(
                        document = state.document.copy(
                            text = current.dropLast(1),
                            updatedAt = now,
                        ),
                        lastKeystrokeMs = now,
                    )
                }
                scheduleSave()
            }
            KeyAction.DeleteWord -> {
                _uiState.update { state ->
                    val current = state.document.text
                    if (current.isEmpty()) state
                    else {
                        var idx = current.length
                        while (idx > 0 && current[idx - 1] == ' ') idx--
                        while (idx > 0 && current[idx - 1] != ' ' && current[idx - 1] != '\n') idx--
                        state.copy(
                            document = state.document.copy(
                                text = current.substring(0, idx),
                                updatedAt = now,
                            ),
                            lastKeystrokeMs = now,
                        )
                    }
                }
                scheduleSave()
            }
            KeyAction.Return -> {
                _uiState.update { state ->
                    state.copy(
                        document = state.document.copy(
                            text = state.document.text + "\n",
                            updatedAt = now,
                        ),
                        lastKeystrokeMs = now,
                    )
                }
                scheduleSave()
            }
            is KeyAction.MoveCursor, KeyAction.Modifier, KeyAction.SwitchIme -> Unit
        }
    }

    private fun appendText(chars: String, barIndex: Int, now: Long) {
        val state = _uiState.value
        val doc = state.document
        val lineLimit = doc.lineLength
        val bellColumn = (lineLimit - 5).coerceAtLeast(10)

        val currentLineLen = doc.text.substringAfterLast('\n', doc.text).length
        val nextText = if (currentLineLen >= lineLimit) {
            feedback.carriageReturn()
            doc.text + "\n" + chars
        } else {
            val newLen = currentLineLen + chars.length
            if (currentLineLen < bellColumn && newLen >= bellColumn) {
                feedback.marginBell()
            }
            doc.text + chars
        }

        strikeCounter++
        _uiState.update {
            it.copy(
                document = it.document.copy(text = nextText, updatedAt = now),
                lastStrike = StrikeEvent(strikeCounter, barIndex, cursorXFrac),
                lastKeystrokeMs = now,
            )
        }
        scheduleSave()
    }

    fun toggleRibbon() {
        feedback.haptics.lightTick()
        _uiState.update { it.copy(isRedRibbon = !it.isRedRibbon) }
    }

    fun toggleLampMode() {
        feedback.haptics.lightTick()
        _uiState.update {
            it.copy(
                lampMode = !it.lampMode,
                lastKeystrokeMs = System.currentTimeMillis(),
            )
        }
    }

    fun toggleStampTray() {
        feedback.haptics.lightTick()
        _uiState.update { it.copy(stampTrayOpen = !it.stampTrayOpen) }
    }

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        prefs.soundEnabled = next
        feedback.sound.enabled = next
        _uiState.update { it.copy(soundEnabled = next) }
    }

    fun setSoundVolume(vol: Float) {
        prefs.soundVolume = vol
        feedback.sound.masterVolume = vol
        _uiState.update { it.copy(soundVolume = vol) }
    }

    fun toggleRespectSilentMode() {
        val next = !_uiState.value.respectSilentMode
        prefs.respectSilentMode = next
        feedback.sound.respectSilentMode = next
        _uiState.update { it.copy(respectSilentMode = next) }
    }

    fun toggleHaptics() {
        val next = !_uiState.value.hapticsEnabled
        prefs.hapticsEnabled = next
        feedback.haptics.enabled = next
        if (next) feedback.haptics.keyClick()
        _uiState.update { it.copy(hapticsEnabled = next) }
    }

    fun toggleAutoCaps() {
        val next = !_uiState.value.autoCapsEnabled
        prefs.autoCapsEnabled = next
        _uiState.update { it.copy(autoCapsEnabled = next) }
    }

    fun toggleDoubleSpacePeriod() {
        val next = !_uiState.value.doubleSpacePeriodEnabled
        prefs.doubleSpacePeriodEnabled = next
        _uiState.update { it.copy(doubleSpacePeriodEnabled = next) }
    }

    fun setPerformanceMode(mode: PerformanceMode) {
        prefs.performanceMode = mode
        val profile = PerformanceProfile.detect(getApplication(), mode)
        _uiState.update { it.copy(performanceMode = mode, performanceProfile = profile) }
    }

    fun setKeyboardHeightMode(mode: KeyboardHeightMode) {
        prefs.keyboardHeightMode = mode
        _uiState.update { it.copy(keyboardHeightMode = mode) }
    }

    fun setPaperTheme(theme: PaperTheme) {
        prefs.paperTheme = theme
        _uiState.update { it.copy(paperTheme = theme) }
    }

    fun copyTextToClipboard() {
        val app = getApplication<Application>()
        val cm = app.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("Platen Sheet", _uiState.value.document.text))
        showStatus("Copied text to clipboard")
    }

    fun addStamp(type: StampType) {
        feedback.haptics.carriageReturn()
        val label = if (type == StampType.DATE) currentVintageDateStamp() else type.label
        val stamp = PlacedStamp(
            type = type,
            xFrac = 0.45f + Random.nextFloat() * 0.25f,
            yLines = 2.0f + Random.nextFloat() * 2.5f,
            rotation = (Random.nextFloat() - 0.5f) * 20f,
            text = label,
        )
        _uiState.update { state ->
            state.copy(
                document = state.document.copy(
                    stamps = state.document.stamps + stamp,
                    updatedAt = System.currentTimeMillis(),
                )
            )
        }
        scheduleSave()
    }

    fun moveStamp(id: String, xFrac: Float, yLines: Float) {
        _uiState.update { state ->
            state.copy(
                document = state.document.copy(
                    stamps = state.document.stamps.map {
                        if (it.id == id) it.copy(xFrac = xFrac, yLines = yLines) else it
                    },
                    updatedAt = System.currentTimeMillis(),
                )
            )
        }
        scheduleSave()
    }

    fun removeStamp(id: String) {
        feedback.haptics.lightTick()
        _uiState.update { state ->
            state.copy(
                document = state.document.copy(
                    stamps = state.document.stamps.filterNot { it.id == id },
                    updatedAt = System.currentTimeMillis(),
                )
            )
        }
        scheduleSave()
    }

    fun clearStamps() {
        feedback.haptics.lightTick()
        _uiState.update { state ->
            state.copy(
                document = state.document.copy(
                    stamps = emptyList(),
                    updatedAt = System.currentTimeMillis(),
                )
            )
        }
        scheduleSave()
    }

    fun createNewSheet() {
        feedback.paperFeed()
        val fresh = PlatenDocument(lineLength = prefs.lineLength)
        prefs.lastDocumentId = fresh.id
        _uiState.update { it.copy(document = fresh) }
        viewModelScope.launch {
            repo.save(fresh)
            _uiState.update { it.copy(savedDocuments = repo.list()) }
        }
    }

    fun openSheet(doc: PlatenDocument) {
        feedback.paperFeed()
        prefs.lastDocumentId = doc.id
        _uiState.update { it.copy(document = doc) }
    }

    fun deleteSheet(doc: PlatenDocument) {
        viewModelScope.launch {
            repo.delete(doc.id)
            val remaining = repo.list()
            val next = if (_uiState.value.document.id == doc.id) {
                remaining.firstOrNull() ?: PlatenDocument(lineLength = prefs.lineLength).also { repo.save(it) }
            } else {
                _uiState.value.document
            }
            prefs.lastDocumentId = next.id
            _uiState.update { it.copy(document = next, savedDocuments = repo.list()) }
        }
    }

    fun exportAsPdf() {
        val app = getApplication<Application>()
        val doc = _uiState.value.document
        viewModelScope.launch {
            val file = DocumentExporter.exportPdf(app, doc)
            DocumentExporter.shareFile(app, file, "application/pdf")
            showStatus("Exported PDF")
        }
    }

    fun exportAsPng() {
        val app = getApplication<Application>()
        val doc = _uiState.value.document
        viewModelScope.launch {
            val file = DocumentExporter.exportPng(app, doc)
            DocumentExporter.shareFile(app, file, "image/png")
            showStatus("Exported PNG")
        }
    }

    fun openOnboarding() {
        _uiState.update { it.copy(showOnboarding = true) }
    }

    fun dismissOnboarding() {
        prefs.onboardingDone = true
        _uiState.update { it.copy(showOnboarding = false) }
    }

    private fun showStatus(msg: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(statusMessage = msg) }
            delay(2000L)
            _uiState.update { it.copy(statusMessage = null) }
        }
    }

    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(450L)
            val doc = _uiState.value.document
            repo.save(doc)
            _uiState.update { it.copy(savedDocuments = repo.list()) }
        }
    }

    override fun onCleared() {
        feedback.release()
        super.onCleared()
    }
}
