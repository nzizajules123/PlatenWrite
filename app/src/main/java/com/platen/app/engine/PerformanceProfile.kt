package com.platen.app.engine

import android.app.ActivityManager
import android.content.Context

enum class PerformanceMode(val label: String) {
    AUTO("Auto"),
    LITE("2GB Lite"),
    FULL("Full"),
}

enum class PerformanceTier {
    /** Devices with <= 2.5 GB RAM or ActivityManager.isLowRamDevice. */
    LITE,
    /** Devices with ~3–4 GB RAM. */
    BALANCED,
    /** Devices with 6 GB+ RAM. */
    FULL,
}

enum class KeyboardHeightMode(val label: String, val scale: Float) {
    COMPACT("Compact", 0.88f),
    STANDARD("Standard", 1.00f),
    TALL("Tall", 1.14f),
}

enum class PaperTheme(val label: String) {
    CREAM_RAG("Cream Rag"),
    PARCHMENT("Parchment"),
    TELEGRAPH("Telegraph"),
    CHARCOAL("Night Ink"),
}

/**
 * Runtime device capability detector so Platen runs smoothly on 2 GB RAM Android phones
 * while unlocking richer visuals & audio on 4 GB+ phones.
 */
data class PerformanceProfile(
    val tier: PerformanceTier,
    val totalRamGb: Float,
    val isLowRamDevice: Boolean,
) {
    /** Audio sample rate: 22.05 kHz on 2GB devices (50% less RAM, 2x faster synth), 44.1 kHz on 4GB+. */
    val audioSampleRate: Int get() = if (tier == PerformanceTier.LITE) 22_050 else 44_100

    /** Max simultaneous SoundPool streams. */
    val maxAudioStreams: Int get() = when (tier) {
        PerformanceTier.LITE -> 6
        PerformanceTier.BALANCED -> 10
        PerformanceTier.FULL -> 12
    }

    /** Whether to animate the 33-bar swinging type-bar inside the system IME. */
    val animateImeTypebar: Boolean get() = tier != PerformanceTier.LITE

    /** Paper fiber speckles cached on the sheet (fewer on 2GB devices). */
    val paperSpeckleCount: Int get() = when (tier) {
        PerformanceTier.LITE -> 36
        PerformanceTier.BALANCED -> 80
        PerformanceTier.FULL -> 120
    }

    /** Wood-grain bands cached on the mahogany desk. */
    val woodGrainBands: Int get() = when (tier) {
        PerformanceTier.LITE -> 24
        PerformanceTier.BALANCED -> 44
        PerformanceTier.FULL -> 58
    }

    companion object {
        fun detect(context: Context, mode: PerformanceMode = PerformanceMode.AUTO): PerformanceProfile {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(memInfo)
            val totalBytes = memInfo.totalMem
            val totalGb = if (totalBytes > 0L) totalBytes / (1024f * 1024f * 1024f) else 4f
            val lowRam = am?.isLowRamDevice == true

            val resolvedTier = when (mode) {
                PerformanceMode.LITE -> PerformanceTier.LITE
                PerformanceMode.FULL -> PerformanceTier.FULL
                PerformanceMode.AUTO -> when {
                    lowRam || totalGb <= 2.6f -> PerformanceTier.LITE
                    totalGb <= 4.6f -> PerformanceTier.BALANCED
                    else -> PerformanceTier.FULL
                }
            }
            return PerformanceProfile(
                tier = resolvedTier,
                totalRamGb = totalGb,
                isLowRamDevice = lowRam,
            )
        }
    }
}
