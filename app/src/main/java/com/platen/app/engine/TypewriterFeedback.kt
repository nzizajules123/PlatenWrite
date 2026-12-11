package com.platen.app.engine

import android.content.Context
import com.platen.app.data.PlatenPrefs
import com.platen.app.engine.audio.TypewriterSoundEngine
import com.platen.app.engine.haptics.TypewriterHaptics
import com.platen.app.ui.keyboard.KeyAction

/**
 * Combines [TypewriterSoundEngine] and [TypewriterHaptics] into one place so the writing screen
 * and the system keyboard (IME) share identical mechanical feedback and memory trimming.
 */
class TypewriterFeedback(
    context: Context,
    imeMode: Boolean = false,
) {
    private val prefs = PlatenPrefs(context)
    val profile: PerformanceProfile = PerformanceProfile.detect(context, prefs.performanceMode)
    val sound = TypewriterSoundEngine(context, profile = profile, imeSubsetOnly = imeMode)
    val haptics = TypewriterHaptics(context)

    init {
        refreshSettings()
    }

    fun refreshSettings() {
        sound.enabled = prefs.soundEnabled
        sound.masterVolume = prefs.soundVolume
        sound.respectSilentMode = prefs.respectSilentMode
        haptics.enabled = prefs.hapticsEnabled
        sound.ensureLoaded()
    }

    fun onKey(action: KeyAction) {
        when (action) {
            is KeyAction.Character -> { sound.keyStrike(); haptics.keyClick() }
            KeyAction.Space -> { sound.spacebar(); haptics.keyClick() }
            KeyAction.Backspace, KeyAction.DeleteWord -> { sound.keyStrike(soft = true); haptics.lightTick() }
            KeyAction.Return -> carriageReturn()
            KeyAction.Modifier, KeyAction.SwitchIme, is KeyAction.MoveCursor -> haptics.lightTick()
        }
    }

    fun carriageReturn() {
        sound.carriageReturn()
        haptics.carriageReturn()
    }

    fun marginBell() = sound.marginBell()
    fun paperFeed() { sound.paperFeed(); haptics.lightTick() }

    fun trimMemory() = sound.trimMemory()
    fun release() = sound.release()
}
