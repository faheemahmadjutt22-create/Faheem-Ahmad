package com.example.data

import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

class AudioSynthManager {
    private var audioTrack: AudioTrack? = null
    private var synthJob: Job? = null
    private val sampleRate = 44100
    private var isPlaying = false

    // Sound configuration state
    @Volatile private var bgmType: String = "Eerie Drone"
    @Volatile private var sfxType: String? = null
    @Volatile private var volumeScale: Float = 0.5f

    fun startSynth(scope: CoroutineScope) {
        if (isPlaying) return
        isPlaying = true

        val bufferSize = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ) * 2

        try {
            audioTrack = AudioTrack(
                AudioManager.STREAM_MUSIC,
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize,
                AudioTrack.MODE_STREAM
            ).apply {
                play()
            }
        } catch (e: Exception) {
            Log.e("AudioSynthManager", "Failed to initialize AudioTrack: ${e.message}")
            return
        }

        synthJob = scope.launch(Dispatchers.Default) {
            val shortBuffer = ShortArray(4096)
            var phase = 0.0
            var lfoPhase = 0.0
            var heartbeatTimer = 0
            var sfxPhase = 0.0
            var sfxTimer = 0

            while (isPlaying) {
                for (i in shortBuffer.indices) {
                    var sampleSum = 0.0

                    // 1. Synthesize Background Music
                    when (bgmType) {
                        "Eerie Drone" -> {
                            // Deep sub-bass at 55Hz, modulated by an LFO at 0.5Hz for a swelling/breathing scare effect
                            val lfo = 0.7 + 0.3 * sin(lfoPhase)
                            lfoPhase += 2.0 * Math.PI * 0.5 / sampleRate

                            val freq = 55.0
                            sampleSum += sin(phase) * 12000.0 * lfo
                            phase += 2.0 * Math.PI * freq / sampleRate

                            // Add a minor-third harmonics (65.4Hz) for terrifying dissonance
                            sampleSum += sin(phase * 1.19) * 4000.0 * lfo
                        }
                        "Heartbeat Tension" -> {
                            // Repeating double heartbeat thump
                            // Each thump is a quick sine wave pulse around 60Hz
                            val beatRateMs = 1000 // approx 60 BPM
                            val beatSampleLength = sampleRate * beatRateMs / 1000
                            val sampleIdx = heartbeatTimer % beatSampleLength
                            
                            val thump = if (sampleIdx < 6000) {
                                // First thump
                                val t = sampleIdx.toDouble() / 6000.0
                                sin(2.0 * Math.PI * 60.0 * t * t) * (1.0 - t) * 20000.0
                            } else if (sampleIdx in 10000..16000) {
                                // Second thump (slightly quieter)
                                val t = (sampleIdx - 10000).toDouble() / 6000.0
                                sin(2.0 * Math.PI * 58.0 * t * t) * (1.0 - t) * 16000.0
                            } else {
                                0.0
                            }
                            sampleSum += thump
                            heartbeatTimer++
                        }
                        "Spooky Violins" -> {
                            // Creepy high pitch violin vibrato/discord
                            val lfo = sin(lfoPhase)
                            lfoPhase += 2.0 * Math.PI * 6.0 / sampleRate // 6Hz intense pitch vibrato

                            val baseFreq = 880.0
                            val freq = baseFreq + lfo * 25.0 // heavy pitch sliding
                            sampleSum += sin(phase) * 5000.0
                            phase += 2.0 * Math.PI * freq / sampleRate

                            // Discordant second violin tone at 895Hz
                            val freq2 = 895.0 + sin(lfoPhase * 0.7) * 20.0
                            sampleSum += sin(phase * 1.02) * 3500.0
                        }
                        else -> {
                            // Silent or simple hum
                            sampleSum += sin(phase) * 1000.0
                            phase += 2.0 * Math.PI * 100.0 / sampleRate
                        }
                    }

                    // 2. Synthesize Active Sound Effects (SFX)
                    val currentSfx = sfxType
                    if (currentSfx != null) {
                        sfxTimer++
                        val sfxDurationSamples = sampleRate * 2.0 // 2 seconds duration
                        if (sfxTimer > sfxDurationSamples) {
                            sfxType = null
                            sfxTimer = 0
                            sfxPhase = 0.0
                        } else {
                            val progress = sfxTimer.toDouble() / sfxDurationSamples
                            when (currentSfx) {
                                "Sudden Screech", "Scream" -> {
                                    // High frequency pitch rising combined with distorted white noise
                                    val pitch = 1000.0 + progress * 2000.0
                                    val rawSignal = sin(sfxPhase) * (1.0 - progress) * 12000.0
                                    val noise = (Math.random() * 2.0 - 1.0) * (1.0 - progress) * 8000.0
                                    sampleSum += (rawSignal + noise)
                                    sfxPhase += 2.0 * Math.PI * pitch / sampleRate
                                }
                                "Wind Howl" -> {
                                    // Modulated random white noise filtering
                                    val windLfo = sin(progress * Math.PI * 4) // rise and fall gusts
                                    val noise = (Math.random() * 2.0 - 1.0) * (0.3 + 0.4 * windLfo) * 14000.0
                                    sampleSum += noise
                                }
                                "Door Creak" -> {
                                    // Low frequency gritty staccato square wave
                                    if (sfxTimer % 400 < 200) { // pulsating creak friction
                                        val pitch = 220.0 - progress * 50.0
                                        sampleSum += if (sin(sfxPhase) > 0) 6000.0 * (1.0 - progress) else -6000.0 * (1.0 - progress)
                                        sfxPhase += 2.0 * Math.PI * pitch / sampleRate
                                    }
                                }
                                "Whispers" -> {
                                    // Chattering low pitch white noise
                                    val chatter = sin(sfxPhase) * 3000.0
                                    val noise = (Math.random() * 2.0 - 1.0) * 5000.0
                                    sampleSum += (chatter + noise) * (1.0 - progress)
                                    sfxPhase += 2.0 * Math.PI * (120.0 + sin(progress * 40) * 30) / sampleRate
                                }
                            }
                        }
                    }

                    // Write clamped PCM 16-bit values
                    val finalSample = (sampleSum * volumeScale).coerceIn(-32768.0, 32767.0).toInt().toShort()
                    shortBuffer[i] = finalSample
                }
                audioTrack?.write(shortBuffer, 0, shortBuffer.size)
            }
        }
    }

    fun setBgmType(type: String) {
        bgmType = type
        Log.d("AudioSynthManager", "BGM changed to: $type")
    }

    fun triggerSfx(type: String) {
        sfxType = type
        Log.d("AudioSynthManager", "SFX triggered: $type")
    }

    fun stopSynth() {
        isPlaying = false
        synthJob?.cancel()
        synthJob = null
        try {
            audioTrack?.apply {
                stop()
                release()
            }
        } catch (e: Exception) {
            Log.e("AudioSynthManager", "Error stopping AudioTrack: ${e.message}")
        }
        audioTrack = null
    }
}
