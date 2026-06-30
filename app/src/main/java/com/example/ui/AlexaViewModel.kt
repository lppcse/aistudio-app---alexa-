package com.example.ui

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.api.Content
import com.example.api.GeminiRepository
import com.example.api.Part
import com.example.ui.theme.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

data class Bubble(
    val id: Int,
    val x: Float, // Percentage 0f - 100f
    val y: Float, // Percentage 0f - 100f
    val size: Float, // dp
    val color: Color,
    val label: String,
    val speed: Float
)

data class ChatMessage(
    val isUser: Boolean,
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class AlexaUiState(
    val voiceState: String = "IDLE", // "IDLE", "LISTENING", "RECOGNIZING", "SPEAKING", "ERROR"
    val isThinking: Boolean = false,
    val currentAlexaResponse: String = "Hi Avyaan! I'm Alexa! Let's play together! tap my face or press a magic button! 🌸",
    val chatHistory: List<ChatMessage> = listOf(
        ChatMessage(false, "Hi Avyaan! I'm Alexa! Let's play together! tap my face or press a magic button! 🌸")
    ),
    val bubbles: List<Bubble> = emptyList(),
    val isMuted: Boolean = false,
    val currentSubCategory: String? = null
)

class AlexaViewModel : ViewModel() {
    private val repository = GeminiRepository()
    
    private val _uiState = MutableStateFlow(AlexaUiState())
    val uiState: StateFlow<AlexaUiState> = _uiState.asStateFlow()

    private val _speechEvents = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val speechEvents: SharedFlow<String> = _speechEvents.asSharedFlow()

    private var bubbleIdCounter = 0
    private val bubbleLabels = listOf(
        "🦁", "🐶", "🐱", "🐸", "🍎", "🍌", "🍓", "🚗", "✈️", "🎈", 
        "⭐", "🌙", "☁️", "🦖", "🍦", "🍭", "🧸", "🦄", "⚽", "🐝"
    )
    
    private val bubbleColors = listOf(
        CoralPink.copy(alpha = 0.65f),
        SkyBlue.copy(alpha = 0.65f),
        SunnyYellow.copy(alpha = 0.65f),
        SoftLavender.copy(alpha = 0.65f),
        MintGreen.copy(alpha = 0.65f),
        BubblePink.copy(alpha = 0.65f),
        BubbleBlue.copy(alpha = 0.65f)
    )

    init {
        generateInitialBubbles()
    }

    private fun generateInitialBubbles() {
        val initialList = List(8) { createRandomBubble(initialY = Random.nextFloat() * 80f) }
        _uiState.update { it.copy(bubbles = initialList) }
    }

    private fun createRandomBubble(initialY: Float = 100f): Bubble {
        return Bubble(
            id = bubbleIdCounter++,
            x = Random.nextFloat() * 85f + 5f,
            y = initialY,
            size = Random.nextFloat() * 30f + 50f, // 50dp - 80dp (easy touch targets)
            color = bubbleColors.random(),
            label = bubbleLabels.random(),
            speed = Random.nextFloat() * 0.5f + 0.3f
        )
    }

    fun updateBubbles() {
        _uiState.update { state ->
            val updated = state.bubbles.map { bubble ->
                var nextY = bubble.y - bubble.speed
                if (nextY < -15f) {
                    // Reset to bottom with new attributes
                    createRandomBubble()
                } else {
                    bubble.copy(y = nextY)
                }
            }
            state.copy(bubbles = updated)
        }
    }

    fun popBubble(bubbleId: Int) {
        _uiState.update { state ->
            val poppedBubble = state.bubbles.find { it.id == bubbleId }
            val newBubbles = state.bubbles.filter { it.id != bubbleId } + createRandomBubble()
            
            // Trigger a quick friendly speech feedback for the tapped emoji
            poppedBubble?.let {
                val emojiWord = getWordForEmoji(it.label)
                if (!state.isMuted) {
                    viewModelScope.launch {
                        _speechEvents.emit(emojiWord)
                    }
                }
            }
            
            state.copy(bubbles = newBubbles)
        }
    }

    private fun getWordForEmoji(emoji: String): String {
        return when (emoji) {
            "🦁" -> "Lion! Roar!"
            "🐶" -> "Puppy! Woof!"
            "🐱" -> "Kitty! Meow!"
            "🐸" -> "Frog! Ribbit!"
            "🍎" -> "Red Apple!"
            "🍌" -> "Yellow Banana!"
            "🍓" -> "Strawberry!"
            "🚗" -> "Zooming Car!"
            "✈️" -> "Flying Airplane!"
            "🎈" -> "Balloon!"
            "⭐" -> "Twinkling Star!"
            "🌙" -> "Sleepy Moon!"
            "☁️" -> "Fluffy Cloud!"
            "🦖" -> "Dino! Rawr!"
            "🍦" -> "Yummy Ice Cream!"
            "🍭" -> "Sweet Lollipop!"
            "🧸" -> "Teddy Bear!"
            "🦄" -> "Unicorn!"
            "⚽" -> "Rolling Ball!"
            "🐝" -> "Bumblebee! Buzz!"
            else -> "Pop!"
        }
    }

    fun setVoiceState(state: String) {
        _uiState.update { it.copy(voiceState = state) }
    }

    fun toggleMute() {
        _uiState.update { it.copy(isMuted = !it.isMuted) }
    }

    fun handleVoiceInput(recognizedSpeech: String) {
        if (recognizedSpeech.isBlank()) return
        sendToAlexa(recognizedSpeech)
    }

    fun sendToAlexa(prompt: String) {
        // Add to history
        val userMessage = ChatMessage(isUser = true, text = prompt)
        _uiState.update { state ->
            state.copy(
                chatHistory = state.chatHistory + userMessage,
                isThinking = true
            )
        }

        viewModelScope.launch {
            // Get conversation history formatted for Gemini REST API
            val history = _uiState.value.chatHistory
                .takeLast(4) // Only rolling 4 history entries to save tokens and maintain speed
                .map { msg ->
                    Content(parts = listOf(Part(text = if (msg.isUser) "Avyaan said: ${msg.text}" else "Alexa said: ${msg.text}")))
                }

            val response = repository.generateChildFriendlyResponse(prompt, history)
            
            _uiState.update { state ->
                val alexaMessage = ChatMessage(isUser = false, text = response)
                state.copy(
                    currentAlexaResponse = response,
                    chatHistory = state.chatHistory + alexaMessage,
                    isThinking = false
                )
            }

            if (!_uiState.value.isMuted) {
                _speechEvents.emit(response)
            }
        }
    }

    fun greetAvyaan() {
        val greeting = "Hi Avyaan! I'm your playmate Alexa! I am three years old, just like you! Let's talk, sing songs, or play safari! What do you want to do? 💖"
        _uiState.update { state ->
            state.copy(currentAlexaResponse = greeting)
        }
        viewModelScope.launch {
            _speechEvents.emit(greeting)
        }
    }

    fun selectCategory(category: String) {
        val prompt = when (category) {
            "Rhyme" -> "Sing a simple, fun four-line nursery rhyme for Avyaan. Start with a cheerful child giggle like 'Hehehe!'."
            "Animal" -> "Make an animal sound and ask Avyaan if he knows what animal it is! Be super playful!"
            "Story" -> "Tell a magical one-sentence fantasy bedtime story about toys that come alive for Avyaan."
            "Colors" -> "Pick a bright color like red, blue, or yellow, and tell Avyaan what yummy fruits or cool things are that color!"
            "Habits" -> "Explain how to brush teeth or wash hands like a champion in one fun, super easy sentence!"
            else -> "Say something super cute and playful to Avyaan!"
        }
        sendToAlexa(prompt)
    }
}
