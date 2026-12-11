package com.platen.app.ime

import android.content.ComponentCallbacks2
import android.content.Context
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.AbstractComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.platen.app.data.PlatenPrefs
import com.platen.app.engine.KeyboardHeightMode
import com.platen.app.engine.PerformanceProfile
import com.platen.app.engine.PerformanceTier
import com.platen.app.engine.TypewriterFeedback
import com.platen.app.ui.keyboard.KeyAction
import com.platen.app.ui.keyboard.StrikeEvent
import com.platen.app.ui.keyboard.TypewriterKeyboard
import com.platen.app.ui.theme.PlatenTheme

/**
 * System-wide Platen Typewriter Android keyboard ([InputMethodService]).
 *
 * Engineered to stay lean and lag-free on 2 GB RAM devices while feeling rich on 4 GB+ devices:
 *  - Uses [PerformanceProfile] to switch to 22.05 kHz IME-only audio and slim header on 2 GB phones.
 *  - Implements [onTrimMemory] to release audio buffers under OS memory pressure and reloads lazily.
 *  - Supports spacebar cursor swipe, backspace swipe word-delete, auto-capitalization,
 *    double-space period, long-press accents, and the vintage emoji drawer.
 */
class PlatenInputMethodService :
    InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    private lateinit var feedback: TypewriterFeedback
    private lateinit var prefs: PlatenPrefs

    private var strikeSeq by mutableLongStateOf(0L)
    private var lastStrike by mutableStateOf<StrikeEvent?>(null)
    private var heightMode by mutableStateOf(KeyboardHeightMode.STANDARD)
    private var liteMode by mutableStateOf(false)
    private var autoShiftSignal by mutableIntStateOf(0)

    private var currentLineChars = 0
    private var lastSpaceTapMs = 0L

    override fun onCreate() {
        super.onCreate()
        savedStateController.performAttach()
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

        prefs = PlatenPrefs(this)
        feedback = TypewriterFeedback(this, imeMode = true)
        syncRuntimeSettings()
    }

    override fun onCreateInputView(): View {
        window?.window?.decorView?.let { decor ->
            decor.setViewTreeLifecycleOwner(this)
            decor.setViewTreeViewModelStoreOwner(this)
            decor.setViewTreeSavedStateRegistryOwner(this)
        }

        return PlatenImeComposeView(this).apply {
            setViewTreeLifecycleOwner(this@PlatenInputMethodService)
            setViewTreeViewModelStoreOwner(this@PlatenInputMethodService)
            setViewTreeSavedStateRegistryOwner(this@PlatenInputMethodService)
        }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        syncRuntimeSettings()
        if (!lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }
        val before = currentInputConnection?.getTextBeforeCursor(80, 0)?.toString().orEmpty()
        currentLineChars = before.substringAfterLast('\n', before).length
        maybeRequestAutoCap(before)
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
            level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN
        ) {
            if (::feedback.isInitialized) {
                feedback.trimMemory()
            }
        }
    }

    override fun onDestroy() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        if (::feedback.isInitialized) feedback.release()
        super.onDestroy()
    }

    private fun syncRuntimeSettings() {
        feedback.refreshSettings()
        heightMode = prefs.keyboardHeightMode
        val profile = PerformanceProfile.detect(this, prefs.performanceMode)
        liteMode = profile.tier == PerformanceTier.LITE
    }

    private fun maybeRequestAutoCap(textBefore: String) {
        if (!prefs.autoCapsEnabled) return
        val inputType = currentInputEditorInfo?.inputType ?: 0
        val isPasswordOrUri = (inputType and InputType.TYPE_TEXT_VARIATION_PASSWORD) != 0 ||
            (inputType and InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS) != 0 ||
            (inputType and InputType.TYPE_TEXT_VARIATION_URI) != 0
        if (isPasswordOrUri) return

        val trimmed = textBefore.trimEnd(' ')
        val shouldCap = textBefore.isEmpty() ||
            textBefore.endsWith("\n") ||
            (textBefore.endsWith(" ") && (trimmed.endsWith(".") || trimmed.endsWith("!") || trimmed.endsWith("?")))
        if (shouldCap) {
            autoShiftSignal++
        }
    }

    private fun handleKeyAction(action: KeyAction) {
        val ic = currentInputConnection
        feedback.onKey(action)

        when (action) {
            is KeyAction.Character -> {
                lastSpaceTapMs = 0L
                ic?.commitText(action.text, 1)
                currentLineChars += action.text.length
                val lineLimit = prefs.lineLength
                if (prefs.imeBellEnabled && currentLineChars == lineLimit - 5) {
                    feedback.marginBell()
                }
                if (!liteMode) {
                    strikeSeq++
                    val frac = (currentLineChars.toFloat() / lineLimit.coerceAtLeast(20)).coerceIn(0.18f, 0.82f)
                    lastStrike = StrikeEvent(strikeSeq, action.keyIndex, frac)
                }
            }

            KeyAction.Space -> {
                val now = System.currentTimeMillis()
                val before = ic?.getTextBeforeCursor(4, 0)?.toString().orEmpty()
                if (prefs.doubleSpacePeriodEnabled &&
                    now - lastSpaceTapMs < 380L &&
                    before.endsWith(" ") &&
                    before.length >= 2 &&
                    before[before.length - 2].isLetterOrDigit()
                ) {
                    ic?.deleteSurroundingText(1, 0)
                    ic?.commitText(". ", 1)
                    lastSpaceTapMs = 0L
                    maybeRequestAutoCap(". ")
                } else {
                    ic?.commitText(" ", 1)
                    lastSpaceTapMs = now
                    maybeRequestAutoCap("$before ")
                }
                currentLineChars++
            }

            KeyAction.Backspace -> {
                lastSpaceTapMs = 0L
                ic?.deleteSurroundingText(1, 0)
                if (currentLineChars > 0) currentLineChars--
            }

            KeyAction.DeleteWord -> {
                lastSpaceTapMs = 0L
                val before = ic?.getTextBeforeCursor(48, 0)?.toString().orEmpty()
                if (before.isNotEmpty()) {
                    var idx = before.length
                    while (idx > 0 && before[idx - 1] == ' ') idx--
                    while (idx > 0 && before[idx - 1] != ' ' && before[idx - 1] != '\n') idx--
                    val deleteCount = (before.length - idx).coerceAtLeast(1)
                    ic?.deleteSurroundingText(deleteCount, 0)
                    currentLineChars = (currentLineChars - deleteCount).coerceAtLeast(0)
                }
            }

            is KeyAction.MoveCursor -> {
                val keyCode = if (action.delta < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
                repeat(kotlin.math.abs(action.delta).coerceAtMost(8)) {
                    sendDownUpKeyEvents(keyCode)
                }
            }

            KeyAction.Return -> {
                lastSpaceTapMs = 0L
                currentLineChars = 0
                val actionId = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
                val isMultiLine = (currentInputEditorInfo?.inputType ?: 0) and InputType.TYPE_TEXT_FLAG_MULTI_LINE != 0
                if (!isMultiLine && actionId in listOf(
                        EditorInfo.IME_ACTION_GO,
                        EditorInfo.IME_ACTION_SEARCH,
                        EditorInfo.IME_ACTION_SEND,
                        EditorInfo.IME_ACTION_DONE,
                        EditorInfo.IME_ACTION_NEXT,
                    )
                ) {
                    ic?.performEditorAction(actionId)
                } else {
                    sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
                    maybeRequestAutoCap("\n")
                }
            }

            KeyAction.Modifier -> Unit
            KeyAction.SwitchIme -> switchToNextKeyboard()
        }
    }

    private fun switchToNextKeyboard() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            if (!switchToNextInputMethod(false)) showImePicker()
        } else {
            showImePicker()
        }
    }

    private fun showImePicker() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showInputMethodPicker()
    }

    private inner class PlatenImeComposeView(context: Context) : AbstractComposeView(context) {
        @Composable
        override fun Content() {
            PlatenTheme {
                TypewriterKeyboard(
                    onAction = ::handleKeyAction,
                    lastStrike = lastStrike,
                    compactHeader = true,
                    showImeSwitch = true,
                    carriageOffsetFraction = (currentLineChars.toFloat() / 50f).coerceIn(0.2f, 0.8f),
                    heightMode = heightMode,
                    liteMode = liteMode,
                    autoShiftSignal = autoShiftSignal,
                )
            }
        }
    }
}
