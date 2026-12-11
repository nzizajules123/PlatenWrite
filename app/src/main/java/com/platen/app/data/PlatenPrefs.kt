package com.platen.app.data

import android.content.Context
import android.content.SharedPreferences
import com.platen.app.engine.KeyboardHeightMode
import com.platen.app.engine.PaperTheme
import com.platen.app.engine.PerformanceMode

/** Settings store shared between the writing studio and the system-wide IME. */
class PlatenPrefs(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("platen_prefs", Context.MODE_PRIVATE)

    var soundEnabled: Boolean
        get() = prefs.getBoolean(KEY_SOUND, true)
        set(v) = prefs.edit().putBoolean(KEY_SOUND, v).apply()

    var soundVolume: Float
        get() = prefs.getFloat(KEY_VOLUME, 0.85f).coerceIn(0f, 1f)
        set(v) = prefs.edit().putFloat(KEY_VOLUME, v.coerceIn(0f, 1f)).apply()

    var respectSilentMode: Boolean
        get() = prefs.getBoolean(KEY_RESPECT_SILENT, true)
        set(v) = prefs.edit().putBoolean(KEY_RESPECT_SILENT, v).apply()

    var hapticsEnabled: Boolean
        get() = prefs.getBoolean(KEY_HAPTICS, true)
        set(v) = prefs.edit().putBoolean(KEY_HAPTICS, v).apply()

    var onboardingDone: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDED, false)
        set(v) = prefs.edit().putBoolean(KEY_ONBOARDED, v).apply()

    var lastDocumentId: String?
        get() = prefs.getString(KEY_LAST_DOC, null)
        set(v) = prefs.edit().putString(KEY_LAST_DOC, v).apply()

    var lineLength: Int
        get() = prefs.getInt(KEY_LINE_LENGTH, DEFAULT_LINE_LENGTH)
        set(v) = prefs.edit().putInt(KEY_LINE_LENGTH, v).apply()

    var imeBellEnabled: Boolean
        get() = prefs.getBoolean(KEY_IME_BELL, true)
        set(v) = prefs.edit().putBoolean(KEY_IME_BELL, v).apply()

    var autoCapsEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_CAPS, true)
        set(v) = prefs.edit().putBoolean(KEY_AUTO_CAPS, v).apply()

    var doubleSpacePeriodEnabled: Boolean
        get() = prefs.getBoolean(KEY_DOUBLE_SPACE_PERIOD, true)
        set(v) = prefs.edit().putBoolean(KEY_DOUBLE_SPACE_PERIOD, v).apply()

    var performanceMode: PerformanceMode
        get() = runCatching {
            PerformanceMode.valueOf(prefs.getString(KEY_PERF_MODE, PerformanceMode.AUTO.name)!!)
        }.getOrDefault(PerformanceMode.AUTO)
        set(v) = prefs.edit().putString(KEY_PERF_MODE, v.name).apply()

    var keyboardHeightMode: KeyboardHeightMode
        get() = runCatching {
            KeyboardHeightMode.valueOf(prefs.getString(KEY_KB_HEIGHT, KeyboardHeightMode.STANDARD.name)!!)
        }.getOrDefault(KeyboardHeightMode.STANDARD)
        set(v) = prefs.edit().putString(KEY_KB_HEIGHT, v.name).apply()

    var paperTheme: PaperTheme
        get() = runCatching {
            PaperTheme.valueOf(prefs.getString(KEY_PAPER_THEME, PaperTheme.CREAM_RAG.name)!!)
        }.getOrDefault(PaperTheme.CREAM_RAG)
        set(v) = prefs.edit().putString(KEY_PAPER_THEME, v.name).apply()

    companion object {
        const val DEFAULT_LINE_LENGTH = 50
        private const val KEY_SOUND = "sound"
        private const val KEY_VOLUME = "sound_volume"
        private const val KEY_RESPECT_SILENT = "respect_silent"
        private const val KEY_HAPTICS = "haptics"
        private const val KEY_ONBOARDED = "onboarded"
        private const val KEY_LAST_DOC = "last_doc"
        private const val KEY_LINE_LENGTH = "line_length"
        private const val KEY_IME_BELL = "ime_bell"
        private const val KEY_AUTO_CAPS = "auto_caps"
        private const val KEY_DOUBLE_SPACE_PERIOD = "double_space_period"
        private const val KEY_PERF_MODE = "perf_mode"
        private const val KEY_KB_HEIGHT = "kb_height"
        private const val KEY_PAPER_THEME = "paper_theme"
    }
}
