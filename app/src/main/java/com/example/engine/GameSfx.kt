package com.example.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Bộ phát âm thanh (SFX) tổng hợp nhẹ bằng AudioTrack PCM (không cần file raw hay quyền bổ sung).
 * An toàn tuyệt đối trong Robolectric / emulator không có phần cứng âm thanh.
 */
object GameSfx {
    private const val SAMPLE_RATE = 22050
    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "YourAdventure-SFX").apply { isDaemon = true }
    }

    private val cache = mutableMapOf<SfxId, ShortArray>()

    enum class SfxId {
        MOC_SUMMON,
        MOC_MERGE,
        MOC_ROOT_CAST,
        HOA_BOI_RE,
        THO_METEOR_CALL,
        THO_METEOR_HIT,
        THO_HOA_THAN_ON,
        THO_SLAM,
        WIND_VORTEX_BLAST,
        LOI_DASH,
        LOI_CHAIN
    }

    fun play(id: SfxId) {
        executor.execute {
            try {
                val pcm = synchronized(cache) {
                    cache.getOrPut(id) { synthesize(id) }
                }
                val bytes = pcm.size * 2
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(bytes.coerceAtLeast(1024))
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                val durMs = (pcm.size * 1000L / SAMPLE_RATE) + 40L
                Thread.sleep(durMs)
                track.stop()
                track.release()
            } catch (_: Throwable) {
                // Safe no-op on headless JVM tests or unavailable audio devices
            }
        }
    }

    private fun synthesize(id: SfxId): ShortArray = when (id) {
        SfxId.MOC_SUMMON -> genSweep(durSec = 0.16f, f0 = 320f, f1 = 560f, vol = 0.28f)
        SfxId.MOC_MERGE -> genChord(durSec = 0.36f, freqs = floatArrayOf(220f, 330f, 440f, 660f), vol = 0.34f)
        SfxId.MOC_ROOT_CAST -> genNoiseSweep(durSec = 0.22f, f0 = 420f, f1 = 180f, noiseMix = 0.35f, vol = 0.30f)
        SfxId.HOA_BOI_RE -> genNoiseSweep(durSec = 0.34f, f0 = 190f, f1 = 680f, noiseMix = 0.55f, vol = 0.38f)
        SfxId.THO_METEOR_CALL -> genSweep(durSec = 0.26f, f0 = 620f, f1 = 140f, vol = 0.26f)
        SfxId.THO_METEOR_HIT -> genNoiseSweep(durSec = 0.24f, f0 = 130f, f1 = 46f, noiseMix = 0.55f, vol = 0.36f)
        SfxId.THO_HOA_THAN_ON -> genChord(durSec = 0.42f, freqs = floatArrayOf(110f, 165f, 220f), vol = 0.36f)
        SfxId.THO_SLAM -> genNoiseSweep(durSec = 0.30f, f0 = 145f, f1 = 42f, noiseMix = 0.62f, vol = 0.42f)
        SfxId.WIND_VORTEX_BLAST -> genNoiseSweep(durSec = 0.28f, f0 = 260f, f1 = 780f, noiseMix = 0.50f, vol = 0.38f)
        SfxId.LOI_DASH -> genNoiseSweep(durSec = 0.14f, f0 = 980f, f1 = 260f, noiseMix = 0.42f, vol = 0.34f)
        SfxId.LOI_CHAIN -> genNoiseSweep(durSec = 0.26f, f0 = 1280f, f1 = 340f, noiseMix = 0.52f, vol = 0.40f)
    }

    private fun genSweep(durSec: Float, f0: Float, f1: Float, vol: Float): ShortArray {
        val n = (SAMPLE_RATE * durSec).toInt()
        val out = ShortArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val freq = f0 + (f1 - f0) * t
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = sin(t * PI).toFloat() * exp(-t * 2.2f)
            out[i] = (sin(phase) * env * vol * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun genChord(durSec: Float, freqs: FloatArray, vol: Float): ShortArray {
        val n = (SAMPLE_RATE * durSec).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / SAMPLE_RATE
            val norm = i.toFloat() / n
            var sum = 0.0
            for (f in freqs) {
                sum += sin(2.0 * PI * f * t)
            }
            val env = (1f - norm).coerceIn(0f, 1f) * (norm * 14f).coerceIn(0f, 1f)
            out[i] = ((sum / freqs.size) * env * vol * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun genNoiseSweep(durSec: Float, f0: Float, f1: Float, noiseMix: Float, vol: Float): ShortArray {
        val n = (SAMPLE_RATE * durSec).toInt()
        val out = ShortArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val freq = f0 + (f1 - f0) * t
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val tone = sin(phase)
            val noise = Random.nextDouble(-1.0, 1.0)
            val sample = tone * (1.0 - noiseMix) + noise * noiseMix
            val env = (1f - t) * exp(-t * 2.8f)
            out[i] = (sample * env * vol * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }
}
