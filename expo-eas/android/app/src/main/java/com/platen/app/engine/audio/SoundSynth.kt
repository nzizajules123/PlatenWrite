package com.platen.app.engine.audio

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural fallback for the typewriter sound set.
 *
 * Supports adaptive sample rates (`22_050 Hz` on 2 GB RAM devices to cut memory and CPU time in half,
 * `44_100 Hz` on 4 GB+ devices). Drop real recordings into `res/raw/` and [TypewriterSoundEngine]
 * will automatically prefer them.
 */
internal object SoundSynth {

    private const val VERSION = 4

    fun ensureFile(context: Context, sound: TypewriterSoundEngine.Sound, sampleRate: Int = 44_100): File {
        val dir = File(context.cacheDir, "platen_audio").apply { mkdirs() }
        val file = File(dir, "${sound.rawName}_${sampleRate}_v$VERSION.wav")
        if (!file.exists() || file.length() < 64) {
            val pcm = when (sound) {
                TypewriterSoundEngine.Sound.KEY_1 -> keyStrike(11, 1.00f, sampleRate)
                TypewriterSoundEngine.Sound.KEY_2 -> keyStrike(23, 0.94f, sampleRate)
                TypewriterSoundEngine.Sound.KEY_3 -> keyStrike(37, 1.07f, sampleRate)
                TypewriterSoundEngine.Sound.SPACE -> spacebar(sampleRate)
                TypewriterSoundEngine.Sound.RETURN -> carriageReturn(sampleRate)
                TypewriterSoundEngine.Sound.BELL -> marginBell(sampleRate)
                TypewriterSoundEngine.Sound.FEED -> paperFeed(sampleRate)
            }
            writeWav(file, pcm, sampleRate)
        }
        return file
    }

    private fun keyStrike(seed: Int, tone: Float, rate: Int): FloatArray {
        val out = buffer(0.10f, rate)
        val rnd = Random(seed)
        impact(out, 0, rnd, tone, amp = 1f, thunkHz = 165f * tone, decay = 95f, rate = rate)
        impact(out, ms(22f, rate), rnd, tone * 1.2f, amp = 0.28f, thunkHz = 240f * tone, decay = 160f, rate = rate)
        click(out, ms(34f, rate), rnd, amp = 0.22f, sharpness = 0.55f, rate = rate)
        return normalize(out, 0.92f, rate)
    }

    private fun spacebar(rate: Int): FloatArray {
        val out = buffer(0.13f, rate)
        val rnd = Random(5)
        impact(out, 0, rnd, 0.7f, amp = 0.75f, thunkHz = 105f, decay = 55f, rate = rate)
        click(out, ms(30f, rate), rnd, amp = 0.35f, sharpness = 0.5f, rate = rate)
        return normalize(out, 0.8f, rate)
    }

    private fun carriageReturn(rate: Int): FloatArray {
        val out = buffer(0.72f, rate)
        val rnd = Random(77)
        click(out, ms(4f, rate), rnd, 0.9f, 0.8f, rate)
        click(out, ms(26f, rate), rnd, 0.7f, 0.8f, rate)
        var lp = 0f
        var hp = 0f
        val slideStart = ms(40f, rate)
        val slideEnd = ms(520f, rate)
        for (i in slideStart until slideEnd) {
            val t = (i - slideStart).toFloat() / (slideEnd - slideStart)
            val env = sin(PI.toFloat() * t).let { it * it } * 0.22f
            val n = rnd.nextFloat() * 2f - 1f
            lp += 0.18f * (n - lp)
            hp = lp - hp * 0.6f
            out[i] += hp * env
        }
        var pos = slideStart
        var gap = ms(15f, rate)
        while (pos < slideEnd) {
            click(out, pos, rnd, 0.18f + rnd.nextFloat() * 0.1f, 0.65f, rate)
            pos += gap
            gap = (gap * 1.015f).toInt().coerceAtLeast(1)
        }
        impact(out, ms(535f, rate), rnd, 0.6f, amp = 1f, thunkHz = 88f, decay = 32f, rate = rate)
        click(out, ms(538f, rate), rnd, 0.6f, 0.9f, rate)
        return normalize(out, 0.95f, rate)
    }

    private fun marginBell(rate: Int): FloatArray {
        val out = buffer(1.1f, rate)
        val rnd = Random(3)
        val partials = floatArrayOf(2093f, 3141f, 5235f, 6930f)
        val amps = floatArrayOf(1f, 0.32f, 0.38f, 0.12f)
        val decays = floatArrayOf(3.2f, 4.8f, 5.8f, 9f)
        for (i in out.indices) {
            val t = i.toFloat() / rate
            var s = 0f
            for (p in partials.indices) {
                val f = partials[p] * (1f + 0.0015f * sin(2f * PI.toFloat() * 4.5f * t))
                s += amps[p] * sin(2f * PI.toFloat() * f * t) * exp(-decays[p] * t)
            }
            out[i] += s * 0.55f
        }
        click(out, 0, rnd, 0.45f, 1f, rate)
        return normalize(out, 0.85f, rate)
    }

    private fun paperFeed(rate: Int): FloatArray {
        val out = buffer(0.34f, rate)
        val rnd = Random(91)
        for (k in 0 until 6) click(out, ms(8f + k * 48f, rate), rnd, 0.55f - k * 0.05f, 0.75f, rate)
        var lp = 0f
        for (i in out.indices) {
            val t = i.toFloat() / out.size
            lp += 0.05f * ((rnd.nextFloat() * 2f - 1f) - lp)
            out[i] += lp * 0.25f * (1f - t)
        }
        return normalize(out, 0.7f, rate)
    }

    private fun impact(
        out: FloatArray,
        start: Int,
        rnd: Random,
        tone: Float,
        amp: Float,
        thunkHz: Float,
        decay: Float,
        rate: Int,
    ) {
        var lp = 0f
        val len = minOf(out.size - start, ms(85f, rate))
        for (j in 0 until len) {
            val t = j.toFloat() / rate
            val n = rnd.nextFloat() * 2f - 1f
            lp += 0.45f * (n - lp)
            val noise = lp * exp(-t * 260f)
            val thunk = sin(2f * PI.toFloat() * thunkHz * t) * exp(-t * decay) * 0.7f
            val metal = (sin(2f * PI.toFloat() * 2350f * tone * t) * 0.16f +
                sin(2f * PI.toFloat() * 3720f * tone * t) * 0.09f) * exp(-t * 70f)
            out[start + j] += amp * (noise * 0.9f + thunk + metal)
        }
    }

    private fun click(out: FloatArray, start: Int, rnd: Random, amp: Float, sharpness: Float, rate: Int) {
        val len = minOf(out.size - start, ms(12f, rate))
        var prev = 0f
        for (j in 0 until len) {
            val t = j.toFloat() / rate
            val n = rnd.nextFloat() * 2f - 1f
            val hp = n - prev * sharpness
            prev = n
            out[start + j] += hp * amp * exp(-t * 650f)
        }
    }

    private fun buffer(seconds: Float, rate: Int) = FloatArray((seconds * rate).toInt())
    private fun ms(v: Float, rate: Int) = (v / 1000f * rate).toInt()

    private fun normalize(data: FloatArray, peak: Float, rate: Int): FloatArray {
        var max = 1e-6f
        for (v in data) max = maxOf(max, abs(v))
        val g = peak / max
        val fade = ms(2f, rate).coerceAtLeast(1)
        for (i in data.indices) {
            var v = data[i] * g
            val fromEnd = data.size - i
            if (fromEnd < fade) v *= fromEnd.toFloat() / fade
            data[i] = v
        }
        return data
    }

    private fun writeWav(file: File, pcm: FloatArray, rate: Int) {
        val dataLen = pcm.size * 2
        val bb = ByteBuffer.allocate(44 + dataLen).order(ByteOrder.LITTLE_ENDIAN)
        bb.put("RIFF".toByteArray()); bb.putInt(36 + dataLen); bb.put("WAVE".toByteArray())
        bb.put("fmt ".toByteArray()); bb.putInt(16); bb.putShort(1); bb.putShort(1)
        bb.putInt(rate); bb.putInt(rate * 2); bb.putShort(2); bb.putShort(16)
        bb.put("data".toByteArray()); bb.putInt(dataLen)
        for (v in pcm) bb.putShort((v.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort())
        val tmp = File(file.parentFile, file.name + ".tmp")
        FileOutputStream(tmp).use { it.write(bb.array()) }
        tmp.renameTo(file)
    }
}
