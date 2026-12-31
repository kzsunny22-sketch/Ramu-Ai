package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.model.UiStrings

data class QuickVoiceUiState(
    val visible: Boolean = false,
    val isListeningQuestion: Boolean = false,
    val isGenerating: Boolean = false,
    val isSpeaking: Boolean = false,
    val transcript: String = "",
    val reply: String = "",
    val error: String? = null,
    val savedConversationId: Long? = null,
)

@Composable
fun RamuVoiceOverlay(
    state: QuickVoiceUiState,
    strings: UiStrings,
    onAskAgain: () -> Unit,
    onToggleSpeak: () -> Unit,
    onOpenInChat: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = state.visible,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier,
    ) {
        val pulse = rememberInfiniteTransition(label = "voice_pulse")
        val orbScale by pulse.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
            label = "orb_scale",
        )
        val isActive = state.isListeningQuestion || state.isGenerating || state.isSpeaking
        val primary = MaterialTheme.colorScheme.primary
        val secondary = MaterialTheme.colorScheme.secondary

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(colors = listOf(primary.copy(alpha = 0.7f), secondary.copy(alpha = 0.7f))),
                ),
                shadowElevation = 8.dp,
                tonalElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .testTag("ramu_voice_overlay"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Header row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(42.dp),
                        ) {
                            if (isActive) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .scale(orbScale)
                                        .clip(CircleShape)
                                        .background(primary.copy(alpha = 0.24f)),
                                )
                            }
                            AloAvatar(size = 30.dp)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ramu Ai",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            val statusText = when {
                                state.isListeningQuestion -> if (strings.isBengali) "শুনছি, বলুন…" else "Listening, go ahead…"
                                state.isGenerating -> if (strings.isBengali) "উত্তর তৈরি হচ্ছে…" else "Replying…"
                                state.isSpeaking -> if (strings.isBengali) "উত্তর বলছি…" else "Speaking…"
                                state.error != null -> if (strings.isBengali) "সমস্যা হয়েছে" else "Something went wrong"
                                else -> if (strings.isBengali) "চ্যাটে সেভ হয়েছে" else "Saved to chat history"
                            }
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isActive) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("voice_overlay_close"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = if (strings.isBengali) "বন্ধ করুন" else "Close",
                            )
                        }
                    }

                    // User transcript
                    if (state.transcript.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = state.transcript,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }

                    // Streaming reply or error
                    when {
                        state.error != null -> {
                            Text(
                                text = state.error,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        state.isGenerating && state.reply.isBlank() -> {
                            TypingPulseIndicator(strings = strings)
                        }
                        state.reply.isNotBlank() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 220.dp)
                                    .verticalScroll(rememberScrollState()),
                            ) {
                                MarkdownText(
                                    markdown = state.reply,
                                    textStyle = MaterialTheme.typography.bodyMedium,
                                    textColor = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    // Action row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        TextButton(
                            onClick = onAskAgain,
                            colors = ButtonDefaults.textButtonColors(contentColor = primary),
                            modifier = Modifier.testTag("voice_overlay_ask_again"),
                        ) {
                            Icon(Icons.Outlined.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (strings.isBengali) "আবার বলুন" else "Ask again")
                        }
                        if (state.reply.isNotBlank()) {
                            IconButton(
                                onClick = onToggleSpeak,
                                modifier = Modifier.testTag("voice_overlay_speak"),
                            ) {
                                Icon(
                                    imageVector = if (state.isSpeaking) Icons.Outlined.StopCircle else Icons.AutoMirrored.Outlined.VolumeUp,
                                    contentDescription = if (strings.isBengali) "শুনে নিন" else "Read aloud",
                                    tint = if (state.isSpeaking) secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        if (state.savedConversationId != null) {
                            TextButton(
                                onClick = onOpenInChat,
                                modifier = Modifier.testTag("voice_overlay_open_chat"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (strings.isBengali) "চ্যাটে খুলুন" else "Open in Chat")
                            }
                        }
                    }
                }
            }
        }
    }
}
