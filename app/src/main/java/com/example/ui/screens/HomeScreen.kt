package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.KidProfile
import com.example.ui.components.SnowfallOverlay
import com.example.ui.theme.BengaliFontFamily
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
fun HomeScreen(
    kidProfile: KidProfile,
    onStartCall: () -> Unit,
    onOpenParentSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "homePulse")
    val haloScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "haloScale"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(PolarMidnight, PolarDeepBlue, Color(0xFF0A1428))
                )
            )
    ) {
        SnowfallOverlay(flakeCount = 36)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 580.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top bar: North Pole Live Pill + Parent Setup Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = PolarCardSurface.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(50),
                        border = androidx.compose.foundation.BorderStroke(1.dp, FrostBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(PineEmerald)
                            )
                            Text(
                                text = stringResource(R.string.home_north_pole_badge),
                                fontFamily = BengaliFontFamily,
                                style = MaterialTheme.typography.labelMedium,
                                color = SnowWhite
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenParentSetup,
                        shape = RoundedCornerShape(50),
                        border = androidx.compose.foundation.BorderStroke(1.dp, HearthGold.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("parent_setup_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = stringResource(R.string.cd_parent_settings),
                            tint = HearthGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Parent Setup",
                            style = MaterialTheme.typography.labelLarge,
                            color = HearthGoldSoft
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Hero North Pole Workshop Card + Overlapping Santa Avatar
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(195.dp),
                        shape = RoundedCornerShape(28.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, FrostBorder)
                    ) {
                        Box {
                            Image(
                                painter = painterResource(id = R.drawable.img_north_pole_banner),
                                contentDescription = stringResource(R.string.cd_north_pole_banner),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                PolarMidnight.copy(alpha = 0.65f)
                                            )
                                        )
                                    )
                            )
                        }
                    }

                    // Glowing Santa Portrait overlapping the bottom edge of the hero banner
                    Box(
                        modifier = Modifier
                            .padding(top = 115.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(144.dp)
                                .scale(haloScale)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            HearthGold.copy(alpha = 0.55f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                        Image(
                            painter = painterResource(id = R.drawable.img_santa_listening),
                            contentDescription = stringResource(R.string.cd_santa_avatar),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(126.dp)
                                .clip(CircleShape)
                                .border(3.dp, HearthGold, CircleShape)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Greeting Title in Bengali + English
                Text(
                    text = if (kidProfile.kidName.isNotBlank()) {
                        "হো হো হো, ${kidProfile.kidName}!"
                    } else {
                        stringResource(R.string.home_title)
                    },
                    fontFamily = BengaliFontFamily,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = SnowWhite,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = if (kidProfile.kidName.isNotBlank()) {
                        "স্যান্টা দাদু ${kidProfile.kidName}-এর সাথে বাংলায় গল্প করতে একদম প্রস্তুত!"
                    } else {
                        stringResource(R.string.home_subtitle)
                    },
                    fontFamily = BengaliFontFamily,
                    style = MaterialTheme.typography.bodyLarge,
                    color = FrostTextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Fluent Bengali Voice Chip
                Surface(
                    color = PolarCardElevated.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(50),
                    border = androidx.compose.foundation.BorderStroke(1.dp, HearthGold.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = HearthGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.home_voice_chip),
                            fontFamily = BengaliFontFamily,
                            style = MaterialTheme.typography.labelLarge,
                            color = HearthGoldSoft
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Primary Magical Video Call CTA
                Button(
                    onClick = onStartCall,
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = SnowWhite
                    ),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(SantaCrimsonDark, SantaCrimson, Color(0xFFE63946))
                            )
                        )
                        .border(1.5.dp, HearthGold.copy(alpha = 0.65f), RoundedCornerShape(28.dp))
                        .testTag("call_santa_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(SnowWhite.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Videocam,
                                contentDescription = null,
                                tint = HearthGold,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(horizontalAlignment = Alignment.Start) {
                            Text(
                                text = stringResource(R.string.home_call_cta),
                                fontFamily = BengaliFontFamily,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = SnowWhite
                            )
                            Text(
                                text = stringResource(R.string.home_call_cta_en),
                                style = MaterialTheme.typography.labelMedium,
                                color = HearthGoldSoft
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // 3-Step Kid-Friendly Magic Guide Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MagicFeatureCard(
                        icon = Icons.Rounded.Mic,
                        title = "বাংলায় বলো",
                        subtitle = "Speak Bangla",
                        modifier = Modifier.weight(1f)
                    )
                    MagicFeatureCard(
                        icon = Icons.Rounded.GraphicEq,
                        title = "স্যান্টা শোনে",
                        subtitle = "Understands",
                        modifier = Modifier.weight(1f)
                    )
                    MagicFeatureCard(
                        icon = Icons.Rounded.RecordVoiceOver,
                        title = "মিষ্টি উত্তর",
                        subtitle = "Replies Live",
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun MagicFeatureCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = PolarCardSurface.copy(alpha = 0.78f),
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, FrostBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(HearthGold.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = HearthGold,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                fontFamily = BengaliFontFamily,
                style = MaterialTheme.typography.labelLarge,
                color = SnowWhite,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = FrostTextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}
