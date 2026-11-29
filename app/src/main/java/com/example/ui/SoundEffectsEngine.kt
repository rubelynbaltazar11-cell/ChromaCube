package com.example.ui

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object SoundWaveformSynthesizer {
    const val SAMPLE_RATE = 44_100

    /**
     * Synthesizes a ~340ms metallic "sword being drawn from scabbard" sound:
     * an upward-sweeping steel resonance paired with a crisp filtered slide shimmer.
     */
    fun createSwordDrawSamples(): ShortArray {
        val durationSec = 0.34
        val count = (SAMPLE_RATE * durationSec).toInt()
        val raw = DoubleArray(count)

        var phase1 = 0.0
        var phase2 = 0.0
        var phase3 = 0.0
        var prevNoise = 0.0
        var hpNoise = 0.0
        var rng = 0x5A17_C0DE_1234_5679L

        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / count

            // Deterministic LCG white noise -> 1-pole high-pass for steel friction shimmer
            rng = rng * 6364136223846793005L + 1442695040888963407L
            val white = ((rng ushr 33).toDouble() / (1L shl 31).toDouble()) * 2.0 - 1.0
            hpNoise = 0.88 * (hpNoise + white - prevNoise)
            prevNoise = white

            // Rising pitch sweep (1380 Hz -> 3100 Hz) + metallic inharmonic overtones
            val baseFreq = 1380.0 + 1720.0 * (progress * progress * 0.7 + progress * 0.3)
            phase1 += 2.0 * PI * baseFreq / SAMPLE_RATE
            phase2 += 2.0 * PI * (baseFreq * 1.49) / SAMPLE_RATE
            phase3 += 2.0 * PI * (baseFreq * 2.23) / SAMPLE_RATE

            val metallic = sin(phase1) * 0.55 + sin(phase2) * 0.30 + sin(phase3) * 0.18
            val attack = (t / 0.025).coerceIn(0.0, 1.0)
            val tailDecay = if (progress < 0.58) 1.0 else exp(-(progress - 0.58) * 7.2)
            val shimmerEnv = sin(PI * progress.coerceIn(0.0, 1.0)) * (0.45 + 0.55 * progress)

            raw[i] = metallic * attack * tailDecay * 0.62 + hpNoise * shimmerEnv * 0.34
        }

        return normalizeToPcm16(raw, peakFraction = 0.74)
    }

    /**
     * Synthesizes a ~240ms crisp, sharp "sword slash" sound for beating a Personal Best:
     * fast downward air-cut swoosh + impact thump + bright steel edge transient.
     */
    fun createPbSlashSamples(): ShortArray {
        val durationSec = 0.24
        val count = (SAMPLE_RATE * durationSec).toInt()
        val raw = DoubleArray(count)

        var bladePhase = 0.0
        var sparklePhase1 = 0.0
        var sparklePhase2 = 0.0
        var thumpPhase = 0.0
        var lpState = 0.0
        var hpPrev = 0.0
        var rng = 0x1B87_3593_F00D_CAFEL

        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / count

            rng = rng * 6364136223846793005L + 1442695040888963407L
            val white = ((rng ushr 33).toDouble() / (1L shl 31).toDouble()) * 2.0 - 1.0

            // Swept air-cut filter (sharp bright start -> low whoosh)
            val lpAlpha = (0.62 * (1.0 - progress * 0.75)).coerceIn(0.08, 0.75)
            lpState += lpAlpha * (white - lpState)
            val bandNoise = lpState - 0.55 * hpPrev
            hpPrev = lpState

            // Downward blade sweep + subtle low cut punch + crisp bright ping
            val bladeFreq = 3900.0 * exp(-progress * 2.6) + 420.0
            bladePhase += 2.0 * PI * bladeFreq / SAMPLE_RATE

            val thumpFreq = 340.0 * exp(-progress * 5.0) + 95.0
            thumpPhase += 2.0 * PI * thumpFreq / SAMPLE_RATE

            sparklePhase1 += 2.0 * PI * 2480.0 / SAMPLE_RATE
            sparklePhase2 += 2.0 * PI * 3720.0 / SAMPLE_RATE

            val attack = (t / 0.004).coerceIn(0.0, 1.0)
            val whooshEnv = attack * exp(-t * 15.5)
            val sparkleEnv = attack * exp(-t * 21.0)
            val thumpEnv = attack * exp(-t * 32.0)

            raw[i] = bandNoise * whooshEnv * 0.95 +
                sin(bladePhase) * whooshEnv * 0.42 +
                sin(thumpPhase) * thumpEnv * 0.48 +
                (sin(sparklePhase1) * 0.55 + sin(sparklePhase2) * 0.45) * sparkleEnv * 0.36
        }

        return normalizeToPcm16(raw, peakFraction = 0.80)
    }

    private fun normalizeToPcm16(samples: DoubleArray, peakFraction: Double): ShortArray {
        var maxAbs = 1e-9
        for (s in samples) {
            val a = kotlin.math.abs(s)
            if (a > maxAbs) maxAbs = a
        }
        val scale = (Short.MAX_VALUE * peakFraction) / maxAbs
        return ShortArray(samples.size) { idx ->
            (samples[idx] * scale).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }
}

class SoundEffectsEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val swordDrawPcm by lazy { SoundWaveformSynthesizer.createSwordDrawSamples() }
    private val pbSlashPcm by lazy { SoundWaveformSynthesizer.createPbSlashSamples() }
        private var tts: TextToSpeech? = null
    private var ttsReady = false

    fun initVoice(context: Context) {
        if (tts != null) return
        val appCtx = context.applicationContext
        tts = TextToSpeech(appCtx) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                ttsReady = true
            }
        }
    }

    fun speakVoiceAlert(text: String) {
        if (ttsReady) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "inspection_alert")
        }
    }

    fun preload() {
        scope.launch {
            swordDrawPcm
            pbSlashPcm
        }
    }

    fun playSwordDraw() {
        playPcmAsync(swordDrawPcm)
    }

    fun playPbSlash() {
        playPcmAsync(pbSlashPcm)
    }

    private fun playPcmAsync(pcm: ShortArray) {
        scope.launch {
            var track: AudioTrack? = null
            try {
                val byteCount = pcm.size * 2
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SoundWaveformSynthesizer.SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(byteCount)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                val durationMs = (pcm.size * 1000L) / SoundWaveformSynthesizer.SAMPLE_RATE
                kotlinx.coroutines.delay(durationMs + 80L)
            } catch (_: Throwable) {
            } finally {
                try {
                    track?.stop()
                } catch (_: Throwable) {
                }
                try {
                    track?.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    fun release() {
                tts?.stop()
        tts?.shutdown()
        tts = null
        ttsReady = false
        scope.cancel()
    }
}
