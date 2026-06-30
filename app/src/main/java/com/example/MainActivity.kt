package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.example.ui.AlexaPlayroomScreen
import com.example.ui.AlexaViewModel
import com.example.ui.theme.MyApplicationTheme
import com.example.voice.AlexaSpeechManager

class MainActivity : ComponentActivity() {
    private val viewModel: AlexaViewModel by viewModels()
    private var speechManager: AlexaSpeechManager? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize Speech Manager to bridge TTS and Speech Recognition
        speechManager = AlexaSpeechManager(
            context = this,
            onInitComplete = { isSuccess ->
                if (isSuccess) {
                    // Welcome Avyaan immediately with Alexa's child voice
                    viewModel.greetAvyaan()
                }
            },
            onSpeechResult = { text ->
                viewModel.handleVoiceInput(text)
            },
            onSpeechStateChange = { state ->
                viewModel.setVoiceState(state.name)
            }
        )

        setContent {
            MyApplicationTheme {
                AlexaPlayroomScreen(
                    viewModel = viewModel,
                    onStartListening = { speechManager?.startListening() },
                    onStopListening = { speechManager?.stopListening() },
                    onSpeak = { text -> speechManager?.speak(text) },
                    onStopSpeaking = { speechManager?.stopSpeaking() },
                    isSpeakingNow = { speechManager?.isSpeaking() == true }
                )
            }
        }
    }

    override fun onPause() {
        super.onPause()
        speechManager?.stopSpeaking()
        speechManager?.stopListening()
    }

    override fun onDestroy() {
        super.onDestroy()
        speechManager?.onDestroy()
    }
}
