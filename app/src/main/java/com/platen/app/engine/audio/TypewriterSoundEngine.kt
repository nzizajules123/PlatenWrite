package com.platen.app.engine.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import com.platen.app.engine.PerformanceProfile
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.random.Random

/**
 * Zero-lag typewriter audio built on [SoundPool].
 *
 * Adapts to 2 GB RAM devices (22.05 kHz samples, 6 streams, IME-only subset option) and supports
 * [trimMemory] + lazy reload when Android requests memory back in the background.
 */
class TypewriterSoundEngine(
    context: Context,
    private val profile: PerformanceProfile = PerformanceProfile.detect(context),
    private val imeSubsetOnly: Boolean = false,
) {

    enum class Sound(val rawName: String, val volume: Float, val neededInIme: Boolean) {
        KEY_1("tw_key_1", 0.9f, true),
        KEY_2("tw_key_2", 0.9f, true),
        KEY_3("tw_key_3", 0.9f, false),
        SPACE("tw_space", 0.85f, true),
        RETURN("tw_return", 0.95f, true),
        BELL("tw_bell", 0.75f, true),
        FEED("tw_feed", 0.8f, false),
    }

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    @Volatile private var pool: SoundPool? = null
    private val soundIds = ConcurrentHashMap<Sound, Int>()
    private val loaded: MutableSet<Int> = Collections.newSetFromMap(ConcurrentHashMap())
    private val loader = Executors.newSingleThreadExecutor()
    private val random = Random(System.nanoTime())

    @Volatile var enabled: Boolean = true
    @Volatile var respectSilentMode: Boolean = true
    @Volatile var masterVolume: Float = 0.85f

    init {
        ensureLoaded()
    }

    fun ensureLoaded() {
        if (pool != null) return
        val newPool = SoundPool.Builder()
            .setMaxStreams(profile.maxAudioStreams)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .build()
        newPool.setOnLoadCompleteListener { _, sampleId, status -> if (status == 0) loaded += sampleId }
        pool = newPool

        val targets = if (imeSubsetOnly) Sound.entries.filter { it.neededInIme } else Sound.entries
        loader.execute {
            targets.forEach { load(newPool, it) }
        }
    }

    @SuppressLint("DiscouragedApi")
    private fun load(targetPool: SoundPool, sound: Sound) {
        val rawId = appContext.resources.getIdentifier(sound.rawName, "raw", appContext.packageName)
        val id = if (rawId != 0) {
            targetPool.load(appContext, rawId, 1)
        } else {
            targetPool.load(
                SoundSynth.ensureFile(appContext, sound, profile.audioSampleRate).absolutePath,
                1,
            )
        }
        soundIds[sound] = id
    }

    fun keyStrike(soft: Boolean = false) {
        val variant = if (imeSubsetOnly) {
            if (random.nextBoolean()) Sound.KEY_1 else Sound.KEY_2
        } else {
            when (random.nextInt(3)) {
                0 -> Sound.KEY_1
                1 -> Sound.KEY_2
                else -> Sound.KEY_3
            }
        }
        play(variant, volumeScale = if (soft) 0.55f else 1f)
    }

    fun spacebar() = play(Sound.SPACE)
    fun carriageReturn() = play(Sound.RETURN, jitter = false)
    fun marginBell() = play(Sound.BELL, jitter = false)
    fun paperFeed() = play(Sound.FEED)

    fun play(sound: Sound, jitter: Boolean = true, volumeScale: Float = 1f) {
        if (!enabled) return
        if (respectSilentMode) {
            val mode = audioManager?.ringerMode
            if (mode == AudioManager.RINGER_MODE_SILENT || mode == AudioManager.RINGER_MODE_VIBRATE) return
        }
        val activePool = pool ?: return
        val id = soundIds[sound] ?: return
        if (id !in loaded) return
        val rate = if (jitter) 0.95f + random.nextFloat() * 0.10f else 1f
        val v = (sound.volume * masterVolume * volumeScale).coerceIn(0f, 1f)
        val pan = if (jitter) (random.nextFloat() - 0.5f) * 0.12f else 0f
        activePool.play(id, (v * (1f - pan)).coerceIn(0f, 1f), (v * (1f + pan)).coerceIn(0f, 1f), 1, 0, rate)
    }

    /** Releases native audio buffers under memory pressure; [ensureLoaded] restores them when needed. */
    fun trimMemory() {
        val old = pool
        pool = null
        soundIds.clear()
        loaded.clear()
        old?.release()
    }

    fun release() {
        loader.shutdownNow()
        trimMemory()
    }
}
