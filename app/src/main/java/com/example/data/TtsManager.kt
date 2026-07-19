package com.example.data

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale

class TtsManager(context: Context, private val onDoneSpeaking: () -> Unit) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var isInitialized = false

    init {
        tts = TextToSpeech(context.applicationContext, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isInitialized = true
            // Attempt to set locale to Urdu or Hindi by default, or fallback to English if not installed
            val result = tts?.setLanguage(Locale("ur", "PK"))
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale("hi", "IN"))
            }
            
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    Log.d("TtsManager", "TTS started speaking: $utteranceId")
                }

                override fun onDone(utteranceId: String?) {
                    Log.d("TtsManager", "TTS done speaking")
                    onDoneSpeaking()
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {}
                
                override fun onError(utteranceId: String?, errorCode: Int) {
                    Log.e("TtsManager", "TTS Error: $errorCode")
                    onDoneSpeaking() // Call anyway to prevent getting stuck
                }
            })
        } else {
            Log.e("TtsManager", "Failed to initialize TextToSpeech engine")
        }
    }

    fun speak(text: String, voiceName: String, isUrdu: Boolean) {
        if (!isInitialized) return
        stop()

        // Set Language based on selection
        val locale = if (isUrdu) Locale("ur", "PK") else Locale("hi", "IN")
        tts?.setLanguage(locale)

        // Set spooky pitch and speech rate based on voice selection
        when {
            voiceName.contains("Kabir", ignoreCase = true) -> {
                tts?.setPitch(0.55f) // Deep low pitch
                tts?.setSpeechRate(0.70f) // Slow, scary pace
            }
            voiceName.contains("Aisha", ignoreCase = true) -> {
                tts?.setPitch(1.1f) // Slightly higher, whispering soft tone
                tts?.setSpeechRate(0.75f) // Slow
            }
            voiceName.contains("Raj", ignoreCase = true) -> {
                tts?.setPitch(0.6f) // Low pitch
                tts?.setSpeechRate(0.75f)
            }
            voiceName.contains("Priya", ignoreCase = true) -> {
                tts?.setPitch(1.0f) // Standard
                tts?.setSpeechRate(0.72f) // Very dramatic pauses
            }
            voiceName.contains("Cloned", ignoreCase = true) -> {
                // Modulated cloned voice representation
                tts?.setPitch(0.8f) // Deepened
                tts?.setSpeechRate(0.82f)
            }
            else -> {
                tts?.setPitch(0.7f)
                tts?.setSpeechRate(0.75f)
            }
        }

        val params = android.os.Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "scary_narrator_utterance")
        }

        // Speak
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, params, "scary_narrator_utterance")
    }

    fun stop() {
        tts?.stop()
    }

    fun shutDown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        isInitialized = false
    }
}
