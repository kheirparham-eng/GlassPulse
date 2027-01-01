package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.model.AudioTrack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.liquidGlass

@Composable
fun VinylDiscArt(
    track: AudioTrack?,
    isPlaying: Boolean,
    isVinylMode: Boolean = false,
    onSwipeNext: () -> Unit = {},
    onSwipePrevious: () -> Unit = {},
    onDoubleTapPlayPause: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    // Always invoke latest lambdas inside pointerInput(Unit) to avoid stale closures
    val latestSwipeNext by rememberUpdatedState(onSwipeNext)
    val latestSwipePrevious by rememberUpdatedState(onSwipePrevious)
    val latestDoubleTap by rememberUpdatedState(onDoubleTapPlayPause)

    // Smooth continuous turntable rotation that holds its angle cleanly when paused
    val rotationAnim = remember { Animatable(0f) }
    LaunchedEffect(isPlaying, isVinylMode) {
        if (isPlaying && isVinylMode) {
            while (true) {
                val start = rotationAnim.value % 360f
                rotationAnim.snapTo(start)
                val remainingFraction = (360f - start) / 360f
                val durationMs = (18000f * remainingFraction).toInt().coerceAtLeast(100)
                rotationAnim.animateTo(
                    targetValue = 360f,
                    animationSpec = tween(durationMillis = durationMs, easing = LinearEasing)
                )
            }
        }
    }

    val artUri = track?.albumArtUri?.ifBlank { null }
    var artLoadFailed by remember(artUri) { mutableStateOf(false) }
    var totalDragX by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 360.dp)
            .aspectRatio(1f)
            .padding(14.dp)
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { latestDoubleTap() }
                )
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { totalDragX = 0f },
                    onDragEnd = {
                        if (totalDragX < -60f) {
                            latestSwipeNext()
                        } else if (totalDragX > 60f) {
                            latestSwipePrevious()
                        }
                        totalDragX = 0f
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        totalDragX += dragAmount
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        if (isVinylMode) {
            // --- Realistic Dynamic Vinyl Record View ---
            Box(
                modifier = Modifier
                    .fillMaxSize(0.96f)
                    .shadow(
                        elevation = 24.dp,
                        shape = CircleShape,
                        ambientColor = track?.ambientPrimaryColor ?: Color(0xFF8B5CF6),
                        spotColor = track?.ambientSecondaryColor ?: Color(0xFFEC4899)
                    )
                    .rotate(rotationAnim.value)
                    .clip(CircleShape)
                    .background(Color(0xFF0F1016))
                    .border(2.dp, Color(0xFF2A2D3D), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                // Vinyl record grooved rings
                Box(
                    modifier = Modifier
                        .fillMaxSize(0.88f)
                        .border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape)
                        .border(4.dp, Color.Black.copy(alpha = 0.6f), CircleShape)
                        .border(8.dp, Color.White.copy(alpha = 0.04f), CircleShape)
                        .border(14.dp, Color.Black.copy(alpha = 0.8f), CircleShape)
                        .border(20.dp, Color.White.copy(alpha = 0.03f), CircleShape)
                        .border(28.dp, Color.Black.copy(alpha = 0.7f), CircleShape)
                        .border(36.dp, Color.White.copy(alpha = 0.03f), CircleShape)
                )

                // High-gloss vinyl light sheen
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.12f),
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.12f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                // Center Album Label
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1E2130))
                        .border(2.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (!artUri.isNullOrEmpty() && !artLoadFailed) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(artUri)
                                .crossfade(true)
                                .build(),
                            contentDescription = "Vinyl Label",
                            contentScale = ContentScale.Crop,
                            onError = { artLoadFailed = true },
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    brush = Brush.linearGradient(
                                        listOf(
                                            track?.ambientPrimaryColor ?: Color(0xFFF97316),
                                            track?.ambientSecondaryColor ?: Color(0xFFA855F7)
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Album,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }

                    // Center Spindle Hole
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF07080D))
                            .border(1.5.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                    )
                }
            }
        } else {
            // --- Glossy Liquid Glass Sleeve Presentation ---
            Box(
                modifier = Modifier
                    .fillMaxSize(0.94f)
                    .shadow(
                        elevation = 28.dp,
                        shape = RoundedCornerShape(28.dp),
                        ambientColor = track?.ambientPrimaryColor ?: Color(0xFF8B5CF6),
                        spotColor = track?.ambientSecondaryColor ?: Color(0xFFEC4899)
                    )
            )

            Box(
                modifier = Modifier
                    .fillMaxSize(0.94f)
                    .liquidGlass(
                        shape = RoundedCornerShape(28.dp),
                        backgroundColor = Color(0x221B1E30),
                        borderColor = Color.White.copy(alpha = 0.28f),
                        borderWidth = 1.2.dp
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (!artUri.isNullOrEmpty() && !artLoadFailed) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(artUri)
                            .crossfade(true)
                            .build(),
                        contentDescription = "Album Artwork Sleeve",
                        contentScale = ContentScale.Crop,
                        onError = { artLoadFailed = true },
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(28.dp))
                    )
                } else {
                    GenerativeGlassAlbumArt(track = track)
                }

                // Glass Specular Shimmer Layer
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.16f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.32f)
                                )
                            )
                        )
                )

                // Format Pill
                if (track != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(14.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black.copy(alpha = 0.68f))
                            .border(
                                1.dp,
                                Color.White.copy(alpha = 0.25f),
                                RoundedCornerShape(10.dp)
                            )
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (track.isHiRes) "HI-RES LOSSLESS" else track.formatBadgeText,
                            color = if (track.isHiRes) Color(0xFF38BDF8) else Color(0xFFF3D58E),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GenerativeGlassAlbumArt(track: AudioTrack?) {
    val pColor = track?.ambientPrimaryColor ?: Color(0xFFF97316)
    val sColor = track?.ambientSecondaryColor ?: Color(0xFFA855F7)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        pColor.copy(alpha = 0.85f),
                        Color(0xFF0D0F1A),
                        sColor.copy(alpha = 0.80f)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(90.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.15f))
                .border(1.2.dp, Color.White.copy(alpha = 0.35f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (track?.isHiRes == true) Icons.Default.GraphicEq else Icons.Default.MusicNote,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(42.dp)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = track?.title ?: "GlassPulse Master",
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track?.artist ?: "Audiophile Soundlab",
                color = TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
