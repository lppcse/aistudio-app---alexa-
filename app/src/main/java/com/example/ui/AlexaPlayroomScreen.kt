package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.VolumeMute
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ui.theme.*
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlexaPlayroomScreen(
    viewModel: AlexaViewModel,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onSpeak: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    isSpeakingNow: () -> Boolean
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp
    val screenHeight = configuration.screenHeightDp.dp

    // Speech permissions launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            onStartListening()
        } else {
            Toast.makeText(context, "Oh no! Alexa can't hear without the microphone. 🎤 Please enable it in Settings!", Toast.LENGTH_LONG).show()
        }
    }

    // Tick the floating bubbles game-loop
    LaunchedEffect(Unit) {
        while (true) {
            viewModel.updateBubbles()
            delay(18) // ~55 FPS smooth floating effect
        }
    }

    // Collect speech events and trigger the native TextToSpeech
    LaunchedEffect(Unit) {
        viewModel.speechEvents.collect { speechText ->
            onSpeak(speechText)
        }
    }

    // Animated bounce for the Alexa avatar
    val infiniteTransition = rememberInfiniteTransition(label = "bouncing")
    val avatarBounceY by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = if (uiState.voiceState == "SPEAKING" || isSpeakingNow()) -15f else -4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "avatar_bounce"
    )

    // Pulsing circle for speech listening mode
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (uiState.voiceState == "LISTENING") 1.4f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "microphone_pulse"
    )

    // Main Layout - Playful Theme Container
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        WarmBackground,
                        WarmBackground.copy(alpha = 0.95f),
                        Color(0xFFFFECD1)
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {

        // --- FLOATING BUBBLES CANVAS INTERACTIVE OVERLAY ---
        uiState.bubbles.forEach { bubble ->
            val bubbleX = (bubble.x / 100f) * screenWidth.value
            val bubbleY = (bubble.y / 100f) * screenHeight.value

            Box(
                modifier = Modifier
                    .offset(x = bubbleX.dp, y = bubbleY.dp)
                    .size(bubble.size.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                bubble.color.copy(alpha = 0.9f),
                                bubble.color.copy(alpha = 0.4f),
                                Color.Transparent
                            )
                        )
                    )
                    .border(1.5.dp, bubble.color.copy(alpha = 0.8f), CircleShape)
                    .clickable {
                        viewModel.popBubble(bubble.id)
                    }
                    .testTag("bubble_${bubble.id}"),
                contentAlignment = Alignment.Center
            ) {
                // Shiny reflection on bubble
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bubble.size.dp * 0.15f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(bubble.size.dp * 0.25f)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.6f))
                            .align(Alignment.TopStart)
                    )
                }

                // Child emoji in bubble
                Text(
                    text = bubble.label,
                    fontSize = (bubble.size * 0.45f).sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        // --- MAIN USER INTERFACE PANEL ---
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {

            // 1. Header Toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Alexa's Playroom",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = CharcoalBrown,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Best Friend of Avyaan 🌸",
                        fontSize = 14.sp,
                        color = CharcoalBrown.copy(alpha = 0.7f),
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Mute/Unmute button for toddler-safe operation
                IconButton(
                    onClick = { viewModel.toggleMute() },
                    modifier = Modifier
                        .size(48.dp)
                        .background(MilkWhite, CircleShape)
                        .shadow(3.dp, CircleShape)
                        .border(1.5.dp, CoralPink.copy(alpha = 0.3f), CircleShape)
                        .testTag("mute_toggle")
                ) {
                    Icon(
                        imageVector = if (uiState.isMuted) Icons.Default.VolumeMute else Icons.Default.VolumeUp,
                        contentDescription = "Mute or Unmute Alexa",
                        tint = CoralPink,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // 2. The Interactive Alexa Character Companion
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .offset(y = avatarBounceY.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(170.dp)
                ) {
                    // Pulsing Ring for active states
                    if (uiState.voiceState == "LISTENING" || uiState.voiceState == "RECOGNIZING" || uiState.isThinking) {
                        Box(
                            modifier = Modifier
                                .size(170.dp)
                                .scale(pulseScale)
                                .clip(CircleShape)
                                .background(
                                    if (uiState.isThinking) SunnyYellow.copy(alpha = 0.35f)
                                    else CoralPink.copy(alpha = 0.35f)
                                )
                        )
                    }

                    // Rounded Avatar of Alexa Companion
                    Image(
                        painter = painterResource(id = R.drawable.img_alexa_companion),
                        contentDescription = "Friendly companion Alexa",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(140.dp)
                            .clip(CircleShape)
                            .border(6.dp, MilkWhite, CircleShape)
                            .border(8.dp, CoralPink.copy(alpha = 0.8f), CircleShape)
                            .shadow(8.dp, CircleShape)
                            .clickable {
                                viewModel.greetAvyaan()
                            }
                            .testTag("alexa_avatar")
                    )

                    // Thinking/Listening Indicator Badge
                    if (uiState.isThinking) {
                        CircularProgressIndicator(
                            color = SunnyYellow,
                            strokeWidth = 4.dp,
                            modifier = Modifier.size(150.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Alexa Greeting/Status text
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MilkWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .border(1.5.dp, CoralPink.copy(alpha = 0.15f), RoundedCornerShape(20.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = uiState.currentAlexaResponse,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            color = CharcoalBrown,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("alexa_speech_bubble")
                        )
                    }
                }
            }

            // 3. Playroom Theme Activities (Nursery Rhymes, Animals, Story, etc)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Text(
                    text = "Pick a Magic Activity! ✨",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = CharcoalBrown,
                    modifier = Modifier.padding(start = 8.dp, bottom = 6.dp)
                )

                // horizontal scrolling magic list
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        ActivityCard(
                            title = "Animal Safari",
                            subtitle = "Make rawr sounds! 🦁",
                            imageRes = R.drawable.img_animal_friends,
                            backgroundColor = MintGreen,
                            onClick = { viewModel.selectCategory("Animal") }
                        )
                    }
                    item {
                        ActivityCard(
                            title = "Nursery Rhymes",
                            subtitle = "Sing songs together! 🎵",
                            imageRes = R.drawable.img_nursery_rhymes,
                            backgroundColor = SkyBlue,
                            onClick = { viewModel.selectCategory("Rhyme") }
                        )
                    }
                    item {
                        ActivityCard(
                            title = "Magical Stories",
                            subtitle = "Short fun stories! 📚",
                            imageRes = null,
                            icon = "🏰",
                            backgroundColor = SoftLavender,
                            onClick = { viewModel.selectCategory("Story") }
                        )
                    }
                    item {
                        ActivityCard(
                            title = "Color Box",
                            subtitle = "Learn pretty colors! 🎨",
                            imageRes = null,
                            icon = "🎨",
                            backgroundColor = SunnyYellow,
                            onClick = { viewModel.selectCategory("Colors") }
                        )
                    }
                    item {
                        ActivityCard(
                            title = "Super Habits",
                            subtitle = "Brush teeth like a hero! 🦷",
                            imageRes = null,
                            icon = "🧼",
                            backgroundColor = CoralPink,
                            onClick = { viewModel.selectCategory("Habits") }
                        )
                    }
                }
            }

            // 4. Large Interactive Speech Bar (Microphone and manual backup)
            var parentTextQuery by remember { mutableStateOf("") }
            var showParentTyping by remember { mutableStateOf(false) }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    // Parent typing keyboard expansion button
                    IconButton(
                        onClick = { showParentTyping = !showParentTyping },
                        modifier = Modifier
                            .size(52.dp)
                            .background(MilkWhite, CircleShape)
                            .shadow(3.dp, CircleShape)
                            .border(1.dp, CharcoalBrown.copy(alpha = 0.1f), CircleShape)
                    ) {
                        Text(
                            text = "⌨️",
                            fontSize = 22.sp
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    // Giant Bouncing Mic Button for Avyaan's tiny hands
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(90.dp)
                            .scale(pulseScale)
                            .clickable {
                                onStopSpeaking()
                                val permissionCheck = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                )
                                if (permissionCheck == PackageManager.PERMISSION_GRANTED) {
                                    if (uiState.voiceState == "LISTENING") {
                                        onStopListening()
                                    } else {
                                        onStartListening()
                                    }
                                } else {
                                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                            .testTag("mic_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            CoralPink,
                                            CoralPink.copy(alpha = 0.85f),
                                            CoralPink.copy(alpha = 0.3f)
                                        )
                                    )
                                )
                                .shadow(8.dp, CircleShape)
                        )

                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Talk to Alexa",
                            tint = Color.White,
                            modifier = Modifier.size(42.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    // Sparkles giggling button
                    IconButton(
                        onClick = { viewModel.greetAvyaan() },
                        modifier = Modifier
                            .size(52.dp)
                            .background(MilkWhite, CircleShape)
                            .shadow(3.dp, CircleShape)
                            .border(1.dp, CharcoalBrown.copy(alpha = 0.1f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Play Giggle",
                            tint = SunnyYellow,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                // Show voice recording helper message
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = when (uiState.voiceState) {
                        "LISTENING" -> "Alexa is listening... Say something! 🎈"
                        "RECOGNIZING" -> "Hearing Avyaan... 🎀"
                        "SPEAKING" -> "Alexa is talking... 🌸"
                        "ERROR" -> "Oh! Press Mic to try again! 🧸"
                        else -> "Tap the Pink Mic to Talk to Alexa!"
                    },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (uiState.voiceState == "LISTENING") CoralPink else CharcoalBrown.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center
                )

                // Sliding parents input row
                AnimatedVisibility(
                    visible = showParentTyping,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut() + scaleOut()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                            .background(MilkWhite, RoundedCornerShape(16.dp))
                            .border(1.dp, CharcoalBrown.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextField(
                            value = parentTextQuery,
                            onValueChange = { parentTextQuery = it },
                            placeholder = { Text("Parent helper typing...") },
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                disabledContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("parent_input_text")
                        )

                        IconButton(
                            onClick = {
                                if (parentTextQuery.isNotBlank()) {
                                    viewModel.sendToAlexa(parentTextQuery)
                                    parentTextQuery = ""
                                    showParentTyping = false
                                }
                            },
                            modifier = Modifier.testTag("parent_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Send,
                                contentDescription = "Send helper text",
                                tint = SkyBlue
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ActivityCard(
    title: String,
    subtitle: String,
    imageRes: Int?,
    icon: String = "",
    backgroundColor: Color,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MilkWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
        modifier = Modifier
            .width(155.dp)
            .height(150.dp)
            .clickable { onClick() }
            .border(2.dp, backgroundColor.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
            .testTag("activity_card_${title.lowercase().replace(" ", "_")}")
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(85.dp)
                    .background(backgroundColor)
            ) {
                if (imageRes != null) {
                    Image(
                        painter = painterResource(id = imageRes),
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Text(
                            text = icon,
                            fontSize = 40.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = CharcoalBrown,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = CharcoalBrown.copy(alpha = 0.7f),
                    maxLines = 1
                )
            }
        }
    }
}
