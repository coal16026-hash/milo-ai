package com.example.ui.screens

import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalMiloColors
import java.util.*

@Composable
fun VoiceCallScreen(
    onEndCall: () -> Unit,
    onSendMessage: (String) -> Unit
) {
    val colors = LocalMiloColors.current
    val context = LocalContext.current

    var callState by remember { mutableStateOf("Listening...") }
    var transcript by remember { mutableStateOf("Say something to Milo...") }
    var isMuted by remember { mutableStateOf(false) }
    var showTranscript by remember { mutableStateOf(false) }

    // Pulsing animation for central orb
    val infiniteTransition = rememberInfiniteTransition(label = "orb")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(colors.bgStart, colors.bgEnd)
                )
            )
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Status bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(colors.success, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Voice Call Active",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                    )
                }

                TextButton(onClick = { showTranscript = !showTranscript }) {
                    Text(
                        text = if (showTranscript) "Hide Transcript" else "View Transcript",
                        color = colors.accent
                    )
                }
            }

            // Central Orb (4-stop radial gradient per spec)
            Box(
                modifier = Modifier
                    .size(160.dp)
                    .background(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to colors.accent.copy(alpha = 0.9f),
                                0.3f to colors.accent.copy(alpha = 0.5f),
                                0.6f to colors.accent.copy(alpha = 0.2f),
                                1.0f to colors.accent.copy(alpha = 0.0f)
                            ),
                            radius = 300f
                        ),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(colors.accent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Mic,
                        contentDescription = null,
                        tint = colors.onAccent,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            // Caption Box / Transcript Card
            Card(
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = callState,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = colors.accent,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = transcript,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = colors.textPrimary
                        ),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Bottom controls row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Mute button
                IconButton(
                    onClick = { isMuted = !isMuted },
                    modifier = Modifier
                        .size(56.dp)
                        .background(colors.surface, CircleShape)
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.Outlined.MicOff else Icons.Outlined.Mic,
                        contentDescription = "Mute",
                        tint = colors.textSecondary
                    )
                }

                // End call button (red error exception per spec)
                IconButton(
                    onClick = onEndCall,
                    modifier = Modifier
                        .size(68.dp)
                        .background(colors.error, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CallEnd,
                        contentDescription = "End Call",
                        tint = Color.White
                    )
                }

                // Captions toggle
                IconButton(
                    onClick = { showTranscript = !showTranscript },
                    modifier = Modifier
                        .size(56.dp)
                        .background(colors.surface, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ClosedCaption,
                        contentDescription = "Captions",
                        tint = colors.textSecondary
                    )
                }
            }
        }
    }
}
