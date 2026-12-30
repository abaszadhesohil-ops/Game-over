package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure procedural PCM synthesizer replacing WebAudio offline with zero external audio files.
 * Generates all 12 sounds from spec Section 19:
 * rain, door_bell, footstep, pipe_knock/pipe_drop/pipe_valve, fridge_hum/fridge_suck,
 * computer_beep/computer_key, coin, radio, heartbeat, whisper, jumpscare, ending_music.
 */
class AudioEngine {
    private val sampleRate = 22050
    private var audioTrack: AudioTrack? = null
    @Volatile private var running = false
    @Volatile private var paused = false
    private var synthThread: Thread? = null

    @Volatile var masterVolume: Float = 0.8f
    @Volatile var rainIntensity: Float = 0.6f
    @Volatile var fridgeProximity: Float = 0.1f
    @Volatile var whisperActive: Boolean = false
    @Volatile var endingMusicActive: Boolean = false
    @Volatile var sanityLevel: Float = 100f

    private class Voice(
        val type: String,
        val param: Float = 1f,
        var samplePos: Int = 0,
        val totalSamples: Int
    )

    private val voicesLock = Any()
    private val activeVoices = mutableListOf<Voice>()

    private var rainFilterState = 0f
    private var rainLfoPhase = 0f
    private var fridgePhase = 0f
    private var heartbeatTimer = 0f
    private var whisperPhase = 0f
    private var whisperFilterState = 0f
    private var endingPhase = 0f

    fun start() {
        if (running) return
        running = true
        paused = false
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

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
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .build()
            )
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(minBuf * 2)
            .build()

        audioTrack = track
        try {
            track.play()
        } catch (_: IllegalStateException) {
            return
        }

        synthThread = Thread({
            val framesPerChunk = 1024
            val pcm = ShortArray(framesPerChunk * 2)
            val twoPi = (2.0 * PI).toFloat()

            while (running) {
                if (paused) {
                    try {
                        Thread.sleep(60)
                    } catch (_: InterruptedException) {
                        break
                    }
                    continue
                }

                val vol = masterVolume.coerceIn(0f, 1f)
                val rainLevel = rainIntensity.coerceIn(0f, 1f)
                val fridgeLevel = fridgeProximity.coerceIn(0f, 1f)
                val sanity = sanityLevel.coerceIn(0f, 100f)
                val heartbeatPeriod = if (sanity < 65f) (0.48f + (sanity / 65f) * 0.85f) else 1.8f

                for (i in 0 until framesPerChunk) {
                    var left = 0f
                    var right = 0f

                    // 1. Rain: filtered noise with slow swell
                    rainLfoPhase += 0.08f / sampleRate
                    val swell = 0.72f + 0.28f * sin(rainLfoPhase * twoPi)
                    val white = Random.nextFloat() * 2f - 1f
                    rainFilterState += (white - rainFilterState) * 0.12f
                    val rainSig = rainFilterState * 0.18f * rainLevel * swell
                    left += rainSig * 0.95f
                    right += rainSig * 1.05f

                    // 2. Fridge hum (low 60Hz + 120Hz harmonic)
                    fridgePhase += 58f / sampleRate
                    if (fridgePhase > 1f) fridgePhase -= 1f
                    val hum = (sin(fridgePhase * twoPi) * 0.6f + sin(fridgePhase * 2f * twoPi) * 0.25f) *
                        0.09f * fridgeLevel
                    left += hum
                    right += hum

                    // 3. Heartbeat (two low thumps speeding up as sanity drops)
                    if (sanity < 60f) {
                        heartbeatTimer += 1f / sampleRate
                        if (heartbeatTimer >= heartbeatPeriod) heartbeatTimer -= heartbeatPeriod
                        val hbEnv = when {
                            heartbeatTimer < 0.10f -> sin(heartbeatTimer / 0.10f * PI.toFloat())
                            heartbeatTimer in 0.18f..0.28f -> sin((heartbeatTimer - 0.18f) / 0.10f * PI.toFloat()) * 0.75f
                            else -> 0f
                        }
                        val hbIntensity = ((60f - sanity) / 60f).coerceIn(0f, 1f) * 0.26f
                        val hbSig = sin(heartbeatTimer * 52f * twoPi) * hbEnv * hbIntensity
                        left += hbSig
                        right += hbSig
                    }

                    // 4. Whispers (bandpass noise panning left-right when sanity < 50)
                    if (whisperActive) {
                        whisperPhase += 0.27f / sampleRate
                        val wRaw = Random.nextFloat() * 2f - 1f
                        whisperFilterState += (wRaw - whisperFilterState) * 0.24f
                        val hp = wRaw - whisperFilterState
                        val mod = (0.5f + 0.5f * sin(whisperPhase * twoPi * 3.1f))
                        val pan = 0.5f + 0.5f * sin(whisperPhase * twoPi * 0.6f)
                        val wSig = hp * mod * 0.085f
                        left += wSig * (1f - pan)
                        right += wSig * pan
                    }

                    // 5. Ending music (calm sustained minor chords)
                    if (endingMusicActive) {
                        endingPhase += 1f / sampleRate
                        val chord = (
                            sin(endingPhase * 196.0 * twoPi) * 0.35 +
                                sin(endingPhase * 233.08 * twoPi) * 0.25 +
                                sin(endingPhase * 293.66 * twoPi) * 0.28 +
                                sin(endingPhase * 392.0 * twoPi) * 0.14
                            ).toFloat()
                        val breath = 0.65f + 0.35f * sin(endingPhase * 0.45f)
                        val eSig = chord * 0.18f * breath
                        left += eSig
                        right += eSig
                    }

                    // Mix one-shot SFX voices (capped to prevent stacking clipping)
                    synchronized(voicesLock) {
                        var vi = activeVoices.size - 1
                        while (vi >= 0) {
                            val v = activeVoices[vi]
                            val t = v.samplePos.toFloat() / sampleRate
                            val dur = v.totalSamples.toFloat() / sampleRate
                            val p = (v.samplePos.toFloat() / v.totalSamples.toFloat()).coerceIn(0f, 1f)
                            val s = renderVoice(v.type, t, p, dur, v.param, twoPi)
                            left += s
                            right += s
                            v.samplePos++
                            if (v.samplePos >= v.totalSamples) {
                                activeVoices.removeAt(vi)
                            }
                            vi--
                        }
                    }

                    val outL = (left * vol).coerceIn(-0.92f, 0.92f)
                    val outR = (right * vol).coerceIn(-0.92f, 0.92f)
                    pcm[i * 2] = (outL * Short.MAX_VALUE).toInt().toShort()
                    pcm[i * 2 + 1] = (outR * Short.MAX_VALUE).toInt().toShort()
                }

                try {
                    track.write(pcm, 0, pcm.size)
                } catch (_: Exception) {
                    break
                }
            }
        }, "SeventhShiftAudio").apply {
            isDaemon = true
            priority = Thread.MAX_PRIORITY - 1
            start()
        }
    }

    private fun renderVoice(type: String, t: Float, p: Float, dur: Float, param: Float, twoPi: Float): Float {
        return when (type) {
            "door_bell" -> {
                val env1 = exp(-t * 5.2f)
                val env2 = if (t > 0.14f) exp(-(t - 0.14f) * 4.5f) else 0f
                val n1 = sin(t * 1046f * twoPi) * env1 * 0.22f
                val n2 = if (t > 0.14f) sin((t - 0.14f) * 1318f * twoPi) * env2 * 0.24f else 0f
                n1 + n2
            }
            "footstep" -> {
                val env = exp(-t * 22f)
                val thump = sin(t * (95f - t * 60f) * twoPi) * env * 0.34f
                val creak = if (param > 0.5f) sin(t * 420f * twoPi) * exp(-t * 14f) * 0.08f else 0f
                thump + creak
            }
            "pipe_knock" -> {
                // Three metallic knocks + deep rumble
                val rumble = sin(t * 48f * twoPi) * sin(p * PI.toFloat()) * 0.16f
                val k1 = if (t in 0.0f..0.15f) sin(t * 320f * twoPi) * exp(-t * 25f) * 0.35f else 0f
                val k2 = if (t in 0.32f..0.47f) sin((t - 0.32f) * 340f * twoPi) * exp(-(t - 0.32f) * 25f) * 0.35f else 0f
                val k3 = if (t in 0.64f..0.82f) sin((t - 0.64f) * 300f * twoPi) * exp(-(t - 0.64f) * 22f) * 0.4f else 0f
                rumble + k1 + k2 + k3
            }
            "pipe_drop" -> {
                val env = exp(-t * 12f)
                val clank = sin(t * 210f * twoPi) * env * 0.3f + (Random.nextFloat() * 2f - 1f) * env * 0.12f
                clank
            }
            "pipe_valve" -> {
                val env = exp(-t * 6f)
                sin(t * (160f + t * 90f) * twoPi) * env * 0.2f
            }
            "fridge_suck" -> {
                val env = sin(p * PI.toFloat())
                (Random.nextFloat() * 2f - 1f) * env * 0.14f + sin(t * 110f * twoPi) * env * 0.12f
            }
            "computer_beep" -> {
                val env = if (t < 0.09f) 1f else exp(-(t - 0.09f) * 20f)
                sin(t * 880f * twoPi) * env * 0.16f
            }
            "computer_key" -> {
                val env = exp(-t * 65f)
                (Random.nextFloat() * 2f - 1f) * env * 0.18f
            }
            "coin" -> {
                val e1 = exp(-t * 14f)
                val e2 = if (t > 0.07f) exp(-(t - 0.07f) * 12f) else 0f
                sin(t * 1480f * twoPi) * e1 * 0.2f + (if (t > 0.07f) sin((t - 0.07f) * 1975f * twoPi) * e2 * 0.22f else 0f)
            }
            "radio" -> {
                val sweep = 620f + cos(t * 11f) * 280f
                val env = sin(p * PI.toFloat())
                ((Random.nextFloat() * 2f - 1f) * 0.16f + sin(t * sweep * twoPi) * 0.07f) * env
            }
            "ui_click" -> {
                val env = exp(-t * 85f)
                val body = sin(t * 280f * twoPi) * 0.14f + sin(t * 1420f * twoPi) * 0.08f
                val snap = (Random.nextFloat() * 2f - 1f) * 0.10f * exp(-t * 130f)
                (body + snap) * env
            }
            "jumpscare" -> {
                // Dissonant sudden scream with safe ceiling
                val env = if (t < 0.03f) t / 0.03f else exp(-(t - 0.03f) * 2.2f)
                val s1 = sin(t * 310f * twoPi)
                val s2 = sin(t * 467f * twoPi)
                val s3 = sin(t * 920f * twoPi)
                val noise = (Random.nextFloat() * 2f - 1f) * 0.65f
                (s1 * 0.35f + s2 * 0.35f + s3 * 0.25f + noise) * env * 0.32f * param.coerceIn(0.25f, 1f)
            }
            else -> {
                // Gentle pickup sound
                val env = exp(-t * 18f)
                sin(t * 520f * twoPi) * env * 0.14f
            }
        }
    }

    fun play(type: String, param: Float = 1f) {
        val durationSec = when (type) {
            "door_bell" -> 0.9f
            "footstep" -> 0.22f
            "pipe_knock" -> 0.95f
            "pipe_drop" -> 0.4f
            "pipe_valve" -> 0.45f
            "fridge_suck" -> 0.35f
            "computer_beep" -> 0.2f
            "computer_key" -> 0.08f
            "ui_click" -> 0.06f
            "coin" -> 0.35f
            "radio" -> 1.1f
            "jumpscare" -> 0.85f
            else -> 0.18f
        }
        synchronized(voicesLock) {
            // Avoid stacking duplicates of the same sound
            activeVoices.removeAll { it.type == type && it.samplePos < it.totalSamples / 3 }
            if (activeVoices.size < 8) {
                activeVoices.add(Voice(type, param, 0, (sampleRate * durationSec).toInt()))
            }
        }
    }

    fun pause() {
        paused = true
        try {
            audioTrack?.pause()
        } catch (_: IllegalStateException) {}
    }

    fun resume() {
        paused = false
        try {
            audioTrack?.play()
        } catch (_: IllegalStateException) {}
    }

    fun release() {
        running = false
        paused = false
        try {
            synthThread?.join(250)
        } catch (_: InterruptedException) {}
        synthThread = null
        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (_: Exception) {}
        audioTrack = null
    }
}
