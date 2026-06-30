package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale

class AlexaSpeechManager(
    private val context: Context,
    private val onInitComplete: (Boolean) -> Unit,
    private val onSpeechResult: (String) -> Unit,
    private val onSpeechStateChange: (VoiceState) -> Unit
) {
    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var isTtsInitialized = false

    enum class VoiceState {
        IDLE,
        LISTENING,
        RECOGNIZING,
        SPEAKING,
        ERROR
    }

    init {
        // Initialize TTS
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val result = tts?.setLanguage(Locale.US)
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    Log.e("AlexaSpeechManager", "Language not supported")
                    onInitComplete(false)
                } else {
                    // Child-like voice parameters
                    tts?.setPitch(1.35f)       // Child-like high pitch
                    tts?.setSpeechRate(0.85f)   // Slightly slower for 3yo comprehension
                    isTtsInitialized = true
                    onInitComplete(true)

                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            onSpeechStateChange(VoiceState.SPEAKING)
                        }

                        override fun onDone(utteranceId: String?) {
                            onSpeechStateChange(VoiceState.IDLE)
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            onSpeechStateChange(VoiceState.ERROR)
                        }
                    })
                }
            } else {
                Log.e("AlexaSpeechManager", "TTS Initialization failed")
                onInitComplete(false)
            }
        }

        // Initialize SpeechRecognizer if available
        initializeSpeechRecognizer()
    }

    fun initializeSpeechRecognizer() {
        if (speechRecognizer != null) return
        
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        onSpeechStateChange(VoiceState.LISTENING)
                    }

                    override fun onBeginningOfSpeech() {}

                    override fun onRmsChanged(rmsdB: Float) {}

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        onSpeechStateChange(VoiceState.RECOGNIZING)
                    }

                    override fun onError(error: Int) {
                        Log.e("AlexaSpeechManager", "Speech error: $error")
                        onSpeechStateChange(VoiceState.ERROR)
                    }

                    override fun onResults(results: Bundle?) {
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull() ?: ""
                        if (text.isNotEmpty()) {
                            onSpeechResult(text)
                        } else {
                            onSpeechStateChange(VoiceState.IDLE)
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {}

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }
        }
    }

    fun speak(text: String) {
        if (!isTtsInitialized) return
        stopListening()
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "alexa_utterance")
    }

    fun startListening() {
        if (speechRecognizer == null) {
            initializeSpeechRecognizer()
        }
        
        if (speechRecognizer == null) {
            Log.e("AlexaSpeechManager", "Speech recognition not available")
            onSpeechStateChange(VoiceState.ERROR)
            return
        }
        
        stopSpeaking()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.US.toString())
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try {
            speechRecognizer?.startListening(intent)
            onSpeechStateChange(VoiceState.LISTENING)
        } catch (e: Exception) {
            e.printStackTrace()
            onSpeechStateChange(VoiceState.ERROR)
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun stopSpeaking() {
        if (tts?.isSpeaking == true) {
            tts?.stop()
        }
    }

    fun isSpeaking(): Boolean {
        return tts?.isSpeaking == true
    }

    fun onDestroy() {
        try {
            tts?.shutdown()
            speechRecognizer?.destroy()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
