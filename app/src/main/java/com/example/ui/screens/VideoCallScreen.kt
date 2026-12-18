package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ClosedCaptionOff
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.SantaMood
import com.example.ui.CallPhase
import com.example.ui.InteractionPhase
import com.example.ui.SantaCallUiState
import com.example.ui.components.SelfCameraPreview
import com.example.ui.components.SnowfallOverlay
import com.example.ui.theme.BengaliFontFamily
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.ErrorRoseContainer
import com.example.ui.theme.FrostBorder
import com.example.ui.theme.FrostTextSecondary
import com.example.ui.theme.HearthGold
import com.example.ui.theme.HearthGoldSoft
import com.example.ui.theme.PineEmerald
import com.example.ui.theme.PolarCardElevated
import com.example.ui.theme.PolarCardSurface
import com.example.ui.theme.PolarDeepBlue
import com.example.ui.theme.PolarMidnight
import com.example.ui.theme.SantaCrimson
import com.example.ui.theme.SantaCrimsonDark
import com.example.ui.theme.SnowWhite

@Composable
fun VideoCallScreen(
    uiState: SantaCallUiState,
    hasCameraPermission: Boolean,
    hasAudioPermission: Boolean,
    onMicTap: () -> Unit,
    onToggleCamera: () -> Unit,
    onFlipCamera: () -> Unit,
    onToggleSubtitles: () -> Unit,
    onOpenQuickPhrases: () -> Unit,
    onCloseQuickPhrases: () -> Unit,
    onSendQuickPhrase: (String) -> Unit,
    onEndCall: () -> Unit,
    onCallAgain: () -> Unit,
    onReturnHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        if (uiState.callPhase == CallPhase.ENDED) {
            onReturnHome()
        } else {
            onEndCall()
        }
    }

    when (uiState.callPhase) {
        CallPhase.RINGING -> RingingView(
            kidName = uiState.kidProfile.kidName,
            onCancel = onEndCall,
            modifier = modifier
        )
        CallPhase.ACTIVE -> ActiveVideoCallView(
            uiState = uiState,
            hasCameraPermission = hasCameraPermission,
            hasAudioPermission = hasAudioPermission,
            onMicTap = onMicTap,
            onToggleCamera = onToggleCamera,
            onFlipCamera = onFlipCamera,
            onToggleSubtitles = onToggleSubtitles,
            onOpenQuickPhrases = onOpenQuickPhrases,
            onCloseQuickPhrases = onCloseQuickPhrases,
            onSendQuickPhrase = onSendQuickPhrase,
            onEndCall = onEndCall,
            modifier = modifier
        )
        CallPhase.ENDED -> CallEndedView(
            durationSeconds = uiState.callDurationSeconds,
            kidName = uiState.kidProfile.kidName,
            onCallAgain = onCallAgain,
            onReturnHome = onReturnHome,
            modifier = modifier
        )
        CallPhase.HOME -> Unit
    }
}

@Composable
private fun RingingView(
    kidName: String,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "ringPulse")
    val ringScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.32f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ringScale"
    )
    val ringAlpha by infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ringAlpha"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(PolarMidnight, Color(0xFF13203E), PolarMidnight)
                )
            )
    ) {
        SnowfallOverlay(flakeCount = 40)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 24.dp)
            ) {
                Surface(
                    color = HearthGold.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, HearthGold.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "উত্তর মেরু ভিডিও কল",
                        fontFamily = BengaliFontFamily,
                        style = MaterialTheme.typography.labelLarge,
                        color = HearthGoldSoft,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = stringResource(R.string.call_ringing_title),
                    fontFamily = BengaliFontFamily,
                    style = MaterialTheme.typography.headlineMedium,
                    color = SnowWhite,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (kidName.isNotBlank()) {
                        "$kidName-এর জন্য স্যান্টা দাদু ক্যামেরা অন করছেন…"
                    } else {
                        stringResource(R.string.call_ringing_subtitle)
                    },
                    fontFamily = BengaliFontFamily,
                    style = MaterialTheme.typography.bodyLarge,
                    color = FrostTextSecondary,
                    textAlign = TextAlign.Center
                )
            }

            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(190.dp)
                        .scale(ringScale)
                        .clip(CircleShape)
                        .border(3.dp, HearthGold.copy(alpha = ringAlpha), CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(170.dp)
                        .clip(CircleShape)
                        .background(HearthGold.copy(alpha = 0.22f))
                )
                Image(
                    painter = painterResource(id = R.drawable.img_santa_listening),
                    contentDescription = stringResource(R.string.cd_santa_avatar),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(156.dp)
                        .clip(CircleShape)
                        .border(3.dp, HearthGold, CircleShape)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                Surface(
                    onClick = onCancel,
                    shape = CircleShape,
                    color = SantaCrimson,
                    modifier = Modifier
                        .size(64.dp)
                        .testTag("cancel_call_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CallEnd,
                            contentDescription = stringResource(R.string.cd_end_call),
                            tint = SnowWhite,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Cancel",
                    style = MaterialTheme.typography.labelMedium,
                    color = FrostTextSecondary
                )
            }
        }
    }
}

@Composable
private fun ActiveVideoCallView(
    uiState: SantaCallUiState,
    hasCameraPermission: Boolean,
    hasAudioPermission: Boolean,
    onMicTap: () -> Unit,
    onToggleCamera: () -> Unit,
    onFlipCamera: () -> Unit,
    onToggleSubtitles: () -> Unit,
    onOpenQuickPhrases: () -> Unit,
    onCloseQuickPhrases: () -> Unit,
    onSendQuickPhrase: (String) -> Unit,
    onEndCall: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSpeaking = uiState.interactionPhase == InteractionPhase.SPEAKING
    val isListening = uiState.interactionPhase == InteractionPhase.LISTENING
    val isThinking = uiState.interactionPhase == InteractionPhase.THINKING

    // Gentle lifelike breathing & head sway animation on Santa's video portrait
    val infiniteTransition = rememberInfiniteTransition(label = "santaLife")
    val breathScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.032f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathScale"
    )
    val swayX by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "swayX"
    )
    val speakingGlow by animateFloatAsState(
        targetValue = if (isSpeaking) 0.48f else 0.12f,
        animationSpec = tween(300),
        label = "speakingGlow"
    )

    val showAnimatedSpeakingPose = isSpeaking || uiState.santaMood == SantaMood.LAUGHING

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PolarMidnight)
    ) {
        // 1. Full-bleed Santa Video Feed
        Crossfade(
            targetState = showAnimatedSpeakingPose,
            animationSpec = tween(380),
            label = "santaExpressionCrossfade",
            modifier = Modifier.fillMaxSize()
        ) { speakingPose ->
            Image(
                painter = painterResource(
                    id = if (speakingPose) {
                        R.drawable.img_santa_speaking
                    } else {
                        R.drawable.img_santa_listening
                    }
                ),
                contentDescription = stringResource(R.string.cd_santa_avatar),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = breathScale
                        scaleY = breathScale
                        translationX = swayX
                    }
            )
        }

        // Top and bottom cinematic vignettes so status bar & controls always stay high-contrast
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to PolarMidnight.copy(alpha = 0.65f),
                        0.22f to Color.Transparent,
                        0.55f to Color.Transparent,
                        1.0f to PolarMidnight.copy(alpha = 0.92f)
                    )
                )
        )

        // Subtle warm golden aura when Santa speaks
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            HearthGold.copy(alpha = speakingGlow * 0.25f),
                            Color.Transparent
                        )
                    )
                )
        )

        SnowfallOverlay(flakeCount = 24)

        // 2. Top Header Bar + PiP Self Camera
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Left: Santa Live Call Header Pill
            Surface(
                color = PolarMidnight.copy(alpha = 0.62f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, FrostBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(PineEmerald)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.call_santa_name),
                            fontFamily = BengaliFontFamily,
                            style = MaterialTheme.typography.labelLarge,
                            color = SnowWhite
                        )
                        Text(
                            text = "${stringResource(R.string.call_live_badge)} • ${formatDuration(uiState.callDurationSeconds)}",
                            fontFamily = BengaliFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = HearthGoldSoft
                        )
                    }
                }
            }

            // Right: Subtitles / Flip Camera + Floating PiP Self-View
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onToggleSubtitles,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = PolarMidnight.copy(alpha = 0.62f),
                            contentColor = if (uiState.kidProfile.showSubtitles) HearthGold else FrostTextSecondary
                        ),
                        modifier = Modifier.testTag("toggle_subtitles_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.kidProfile.showSubtitles) {
                                Icons.Rounded.ClosedCaption
                            } else {
                                Icons.Rounded.ClosedCaptionOff
                            },
                            contentDescription = stringResource(R.string.cd_subtitles_toggle),
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    IconButton(
                        onClick = onFlipCamera,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = PolarMidnight.copy(alpha = 0.62f),
                            contentColor = SnowWhite
                        ),
                        modifier = Modifier.testTag("flip_camera_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Cameraswitch,
                            contentDescription = stringResource(R.string.cd_camera_flip),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                SelfCameraPreview(
                    hasCameraPermission = hasCameraPermission,
                    isCameraEnabled = uiState.isCameraEnabled,
                    useFrontCamera = uiState.useFrontCamera,
                    kidLabel = uiState.kidProfile.kidName,
                    modifier = Modifier.size(width = 104.dp, height = 144.dp)
                )
            }
        }

        // 3. Lower-Third Bengali Subtitle / Status Card + Bottom Control Dock
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Error Banner (transparent real error feedback)
            AnimatedVisibility(
                visible = uiState.interactionPhase == InteractionPhase.ERROR && !uiState.errorMessage.isNullOrBlank(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    color = ErrorRoseContainer.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, ErrorRose.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = uiState.errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = SnowWhite,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onMicTap) {
                            Text("Retry", color = HearthGold)
                        }
                    }
                }
            }

            // Live Bengali Subtitles & Conversation Card
            val shouldShowConversationCard = uiState.kidProfile.showSubtitles &&
                (uiState.lastSantaBengali.isNotBlank() ||
                    uiState.lastKidBengali.isNotBlank() ||
                    isListening ||
                    isThinking)

            AnimatedVisibility(
                visible = shouldShowConversationCard,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    color = PolarMidnight.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isSpeaking) HearthGold.copy(alpha = 0.55f) else FrostBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Status line
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            when {
                                isListening -> {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        tint = PineEmerald,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.call_listening_hint),
                                        fontFamily = BengaliFontFamily,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = PineEmerald
                                    )
                                }
                                isThinking -> {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = HearthGold
                                    )
                                    Text(
                                        text = stringResource(R.string.call_thinking_hint),
                                        fontFamily = BengaliFontFamily,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = HearthGold
                                    )
                                }
                                isSpeaking -> {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = HearthGold,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.call_speaking_hint),
                                        fontFamily = BengaliFontFamily,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = HearthGold
                                    )
                                }
                                else -> {
                                    Text(
                                        text = stringResource(R.string.call_tap_to_talk),
                                        fontFamily = BengaliFontFamily,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = FrostTextSecondary
                                    )
                                }
                            }
                        }

                        if (uiState.lastKidBengali.isNotBlank() && !isListening) {
                            Text(
                                text = "তুমি: \"${uiState.lastKidBengali}\"",
                                fontFamily = BengaliFontFamily,
                                style = MaterialTheme.typography.bodySmall,
                                color = HearthGoldSoft
                            )
                        }

                        if (uiState.lastSantaBengali.isNotBlank() && !isListening) {
                            Text(
                                text = uiState.lastSantaBengali,
                                fontFamily = BengaliFontFamily,
                                fontSize = 17.sp,
                                lineHeight = 25.sp,
                                color = SnowWhite
                            )
                        }
                    }
                }
            }

            // Status hint pill above buttons when subtitles are hidden
            if (!uiState.kidProfile.showSubtitles) {
                Surface(
                    color = PolarMidnight.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, FrostBorder)
                ) {
                    Text(
                        text = when {
                            isListening -> stringResource(R.string.call_listening_hint)
                            isThinking -> stringResource(R.string.call_thinking_hint)
                            isSpeaking -> stringResource(R.string.call_speaking_hint)
                            else -> stringResource(R.string.call_tap_to_talk)
                        },
                        fontFamily = BengaliFontFamily,
                        style = MaterialTheme.typography.labelLarge,
                        color = HearthGoldSoft,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
            }

            // Bottom Video Call Control Bar
            Surface(
                color = PolarCardSurface.copy(alpha = 0.88f),
                shape = RoundedCornerShape(36.dp),
                border = BorderStroke(1.dp, FrostBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Camera Toggle (>= 48.dp)
                    IconButton(
                        onClick = onToggleCamera,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = if (uiState.isCameraEnabled) {
                                PolarCardElevated
                            } else {
                                SantaCrimson.copy(alpha = 0.35f)
                            },
                            contentColor = SnowWhite
                        ),
                        modifier = Modifier.testTag("toggle_camera_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.isCameraEnabled) {
                                Icons.Rounded.Videocam
                            } else {
                                Icons.Rounded.VideocamOff
                            },
                            contentDescription = stringResource(R.string.cd_camera_toggle),
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    // Quick Phrases / Type Bengali (>= 48.dp)
                    IconButton(
                        onClick = onOpenQuickPhrases,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = PolarCardElevated,
                            contentColor = HearthGold
                        ),
                        modifier = Modifier.testTag("quick_phrase_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChatBubbleOutline,
                            contentDescription = stringResource(R.string.cd_quick_phrases),
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    // Big Central Talk / Mic Button with Audio-Reactive Ring
                    val pulseScale by animateFloatAsState(
                        targetValue = if (isListening) 1.08f + (uiState.micAmplitude * 0.28f) else 1.0f,
                        animationSpec = tween(90),
                        label = "micPulse"
                    )

                    Box(contentAlignment = Alignment.Center) {
                        if (isListening) {
                            Box(
                                modifier = Modifier
                                    .size(74.dp)
                                    .scale(pulseScale)
                                    .clip(CircleShape)
                                    .background(PineEmerald.copy(alpha = 0.35f))
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isListening -> Brush.linearGradient(
                                            listOf(PineEmerald, Color(0xFF1F7A44))
                                        )
                                        isThinking -> Brush.linearGradient(
                                            listOf(HearthGold.copy(alpha = 0.45f), PolarCardElevated)
                                        )
                                        else -> Brush.linearGradient(
                                            listOf(SantaCrimsonDark, SantaCrimson)
                                        )
                                    }
                                )
                                .border(
                                    width = 2.dp,
                                    color = if (isListening) SnowWhite else HearthGold,
                                    shape = CircleShape
                                )
                                .clickable(enabled = !isThinking, onClick = onMicTap)
                                .testTag("talk_mic_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when {
                                    isListening -> Icons.Rounded.Stop
                                    isThinking -> Icons.Rounded.GraphicEq
                                    else -> Icons.Rounded.Mic
                                },
                                contentDescription = stringResource(R.string.cd_mic_button),
                                tint = SnowWhite,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    // End Call Button (56.dp >= 48.dp)
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFD32F2F))
                            .clickable(onClick = onEndCall)
                            .testTag("end_call_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CallEnd,
                            contentDescription = stringResource(R.string.cd_end_call),
                            tint = SnowWhite,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            if (!hasAudioPermission) {
                Text(
                    text = "Tip: Tap the chat bubble to send Bangla phrases if microphone access is off.",
                    style = MaterialTheme.typography.labelSmall,
                    color = FrostTextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    if (uiState.isPhraseSheetOpen) {
        QuickBanglaPhraseSheet(
            onDismiss = onCloseQuickPhrases,
            onSend = onSendQuickPhrase
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun QuickBanglaPhraseSheet(
    onDismiss: () -> Unit,
    onSend: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var typedText by remember { mutableStateOf("") }

    val starterPhrases = remember {
        listOf(
            "হ্যালো স্যান্টা দাদু! কেমন আছো?",
            "আমি এবার খুব ভালো ছেলে ছিলাম!",
            "আমার একটা লাল সাইকেল চাই!",
            "তুমি উত্তর মেরু থেকে কবে আসবে?",
            "স্যান্টা দাদু, একটা চকলেট দেবে?",
            "শুভ বড়দিন স্যান্টা দাদু!"
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PolarDeepBlue,
        contentColor = SnowWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "বাংলায় স্যান্টাকে বলো বা লেখো",
                fontFamily = BengaliFontFamily,
                style = MaterialTheme.typography.titleLarge,
                color = HearthGold
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                starterPhrases.forEach { phrase ->
                    SuggestionChip(
                        onClick = { onSend(phrase) },
                        label = {
                            Text(
                                text = phrase,
                                fontFamily = BengaliFontFamily,
                                color = SnowWhite
                            )
                        },
                        colors = SuggestionChipDefaults.suggestionChipColors(
                            containerColor = PolarCardElevated
                        ),
                        border = BorderStroke(1.dp, HearthGold.copy(alpha = 0.4f))
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = typedText,
                    onValueChange = { typedText = it },
                    placeholder = {
                        Text(
                            text = "বাংলা বা Banglish লিখুন…",
                            fontFamily = BengaliFontFamily,
                            color = FrostTextSecondary
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = HearthGold,
                        unfocusedBorderColor = FrostBorder,
                        focusedTextColor = SnowWhite,
                        unfocusedTextColor = SnowWhite
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_phrase_input")
                )

                IconButton(
                    onClick = {
                        if (typedText.isNotBlank()) {
                            onSend(typedText)
                        }
                    },
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = SantaCrimson,
                        contentColor = SnowWhite
                    ),
                    modifier = Modifier.testTag("send_quick_phrase_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send message"
                    )
                }
            }
        }
    }
}

@Composable
private fun CallEndedView(
    durationSeconds: Int,
    kidName: String,
    onCallAgain: () -> Unit,
    onReturnHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(PolarMidnight, PolarDeepBlue, PolarMidnight)
                )
            )
    ) {
        SnowfallOverlay(flakeCount = 34)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_santa_speaking),
                    contentDescription = stringResource(R.string.cd_santa_avatar),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(164.dp)
                        .clip(CircleShape)
                        .border(3.dp, HearthGold, CircleShape)
                )

                Spacer(modifier = Modifier.height(22.dp))

                Surface(
                    color = PineEmerald.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, PineEmerald.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = "Call Duration • ${formatDuration(durationSeconds)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = SnowWhite,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = if (kidName.isNotBlank()) {
                        "হো হো হো! বিদায় $kidName সোনা!"
                    } else {
                        stringResource(R.string.call_ended_title)
                    },
                    fontFamily = BengaliFontFamily,
                    style = MaterialTheme.typography.headlineMedium,
                    color = HearthGold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(R.string.call_ended_subtitle),
                    fontFamily = BengaliFontFamily,
                    style = MaterialTheme.typography.bodyLarge,
                    color = FrostTextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(28.dp))

                Button(
                    onClick = onCallAgain,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SantaCrimson,
                        contentColor = SnowWhite
                    ),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("call_again_button")
                ) {
                    Icon(Icons.Rounded.Videocam, contentDescription = null)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.call_again),
                        fontFamily = BengaliFontFamily,
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = onReturnHome,
                    border = BorderStroke(1.dp, FrostBorder),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("return_home_button")
                ) {
                    Icon(Icons.Rounded.Home, contentDescription = null, tint = SnowWhite)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.back_home),
                        fontFamily = BengaliFontFamily,
                        color = SnowWhite
                    )
                }
            }
        }
    }
}

private fun formatDuration(totalSeconds: Int): String {
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    return "%02d:%02d".format(mins, secs)
}
