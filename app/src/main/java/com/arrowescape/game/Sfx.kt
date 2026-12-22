package com.arrowescape.game

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Small sound-effect player. The effects are synthesised at startup and written to the
 * cache as WAV files, so the app ships no audio assets.
 */
class Sfx(context: Context) {

    var muted = false

    private val pool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val rnd = Random(System.nanoTime())
    private val popId: Int
    private val blockId: Int
    private val clickId: Int
    private val winId: Int
    private val loseId: Int

    init {
        val dir = context.cacheDir
        popId = load(dir, "pop", tone(110, 520.0, 1250.0, ::sine, vol = 0.55))
        blockId = load(dir, "block", tone(190, 170.0, 120.0, ::buzz, vol = 0.45))
        clickId = load(dir, "click", tone(40, 900.0, 700.0, ::sine, vol = 0.35))
        winId = load(
            dir, "win",
            concat(
                tone(110, 523.0, 523.0, ::sine, vol = 0.5),
                tone(110, 659.0, 659.0, ::sine, vol = 0.5),
                tone(110, 784.0, 784.0, ::sine, vol = 0.5),
                tone(380, 1047.0, 1047.0, ::sine, vol = 0.5)
            )
        )
        loseId = load(
            dir, "lose",
            concat(
                tone(180, 392.0, 370.0, ::buzz, vol = 0.35),
                tone(180, 330.0, 311.0, ::buzz, vol = 0.35),
                tone(420, 262.0, 220.0, ::buzz, vol = 0.35)
            )
        )
    }

    /** An arrow flew away. Pitch varies slightly so repeated taps don't sound robotic. */
    fun pop() = play(popId, 0.9f, 0.9f + rnd.nextFloat() * 0.3f)
    fun blocked() = play(blockId, 1f, 1f)
    fun click() = play(clickId, 0.7f, 1f)
    fun win() = play(winId, 0.9f, 1f)
    fun lose() = play(loseId, 0.9f, 1f)

    fun release() = pool.release()

    private fun play(id: Int, vol: Float, rate: Float) {
        if (!muted) pool.play(id, vol, vol, 1, 0, rate)
    }

    private fun load(dir: File, name: String, pcm: ShortArray): Int {
        val f = File(dir, "sfx_$name.wav")
        f.writeBytes(wav(pcm))
        return pool.load(f.path, 1)
    }

    private companion object {
        const val SR = 22050

        fun sine(p: Double) = sin(p)
        fun buzz(p: Double) = tanh(3.0 * sin(p)) / tanh(3.0) * 0.7 + sin(2 * p) * 0.15

        fun tone(durMs: Int, f0: Double, f1: Double, wave: (Double) -> Double, vol: Double): ShortArray {
            val n = SR * durMs / 1000
            val out = ShortArray(n)
            var phase = 0.0
            val attack = 0.004 * SR
            for (i in 0 until n) {
                val t = i.toDouble() / n
                phase += 2 * PI * (f0 + (f1 - f0) * t) / SR
                val env = min(1.0, i / attack) * (1 - t).pow(2)
                out[i] = (wave(phase) * env * vol * Short.MAX_VALUE).toInt().toShort()
            }
            return out
        }

        fun concat(vararg parts: ShortArray): ShortArray {
            val out = ShortArray(parts.sumOf { it.size })
            var o = 0
            for (p in parts) { p.copyInto(out, o); o += p.size }
            return out
        }

        fun wav(pcm: ShortArray): ByteArray {
            val dataLen = pcm.size * 2
            val b = ByteBuffer.allocate(44 + dataLen).order(ByteOrder.LITTLE_ENDIAN)
            b.put("RIFF".toByteArray()).putInt(36 + dataLen).put("WAVE".toByteArray())
            b.put("fmt ".toByteArray()).putInt(16).putShort(1).putShort(1)
                .putInt(SR).putInt(SR * 2).putShort(2).putShort(16)
            b.put("data".toByteArray()).putInt(dataLen)
            for (s in pcm) b.putShort(s)
            return b.array()
        }
    }
}
