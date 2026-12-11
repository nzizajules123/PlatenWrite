package com.platen.app.engine.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Mechanical haptics for the typewriter.
 *
 * Uses [VibrationEffect.Composition] primitives where the hardware supports them (rich actuators on
 * Pixel / Samsung flagships), falls back to predefined effects, and finally to tiny one-shots on
 * older devices so every Android phone gets some tactile feedback.
 */
class TypewriterHaptics(context: Context) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    @Volatile var enabled: Boolean = true

    private val supportsClickPrimitive: Boolean by lazy {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            vibrator?.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK) == true
    }

    private val supportsThudPrimitive: Boolean by lazy {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            vibrator?.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_THUD) == true
    }

    private val supportsTickPrimitive: Boolean by lazy {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            vibrator?.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK) == true
    }

    /** Crisp click for a regular type key. */
    fun keyClick() = vibrate(clickEffect)

    /** Lighter tick for modifier keys (shift, symbols). */
    fun lightTick() = vibrate(tickEffect)

    /** Heavy thud for the carriage-return lever. */
    fun carriageReturn() = vibrate(thudEffect)

    private val clickEffect: VibrationEffect by lazy {
        when {
            supportsClickPrimitive -> VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.9f)
                .compose()
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
            else -> VibrationEffect.createOneShot(14, 200)
        }
    }

    private val tickEffect: VibrationEffect by lazy {
        when {
            supportsTickPrimitive -> VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.7f)
                .compose()
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
            else -> VibrationEffect.createOneShot(8, 120)
        }
    }

    private val thudEffect: VibrationEffect by lazy {
        when {
            supportsThudPrimitive -> VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 1f)
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.6f, 60)
                .compose()
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
            else -> VibrationEffect.createWaveform(longArrayOf(0, 30, 40, 18), intArrayOf(0, 255, 0, 180), -1)
        }
    }

    private fun vibrate(effect: VibrationEffect) {
        if (!enabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            v.vibrate(effect)
        } catch (_: SecurityException) {
        }
    }
}
