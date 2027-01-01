package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AudioTrack
import com.example.model.ListeningStatsSummary
import com.example.ui.theme.LiquidCyan
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.bounceClickable
import com.example.ui.theme.liquidGlass

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListeningStatsSheet(
    stats: ListeningStatsSummary,
    currentTrackId: Long?,
    onPlayMostPlayed: (Int) -> Unit,
    onSelectArtist: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val palette = LocalGlassPalette.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0D101B),
        dragHandle = null,
        modifier = Modifier.testTag("listening_stats_sheet")
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(palette.primary.copy(alpha = 0.20f))
                                .border(1.dp, palette.primary.copy(alpha = 0.55f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_glass_stats),
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Listening Insights",
                                color = TextPrimary,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Your personal offline listening habits",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }

                    GlassIconButton(
                        onClick = onDismiss,
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close listening stats",
                        tint = TextMuted,
                        iconSize = 20.dp
                    )
                }
            }

            // KPI Metrics Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatKpiTile(
                        label = "LISTEN TIME",
                        value = stats.totalListeningFormatted,
                        accent = palette.primary,
                        modifier = Modifier.weight(1f)
                    )
                    StatKpiTile(
                        label = "TOTAL PLAYS",
                        value = "${stats.totalPlays}",
                        accent = palette.secondary,
                        modifier = Modifier.weight(1f)
                    )
                    StatKpiTile(
                        label = "TRACKS",
                        value = "${stats.uniqueTracksPlayed}",
                        accent = LiquidCyan,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (stats.topTracks.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(
                                shape = RoundedCornerShape(20.dp),
                                backgroundColor = Color.White.copy(alpha = 0.04f),
                                borderColor = Color.White.copy(alpha = 0.12f)
                            )
                            .padding(vertical = 36.dp, horizontal = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_glass_stats),
                                contentDescription = null,
                                tint = palette.primary.copy(alpha = 0.7f),
                                modifier = Modifier.size(38.dp)
                            )
                            Text(
                                text = "Start Listening to Build Stats",
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Play your favorite tracks for at least 10 seconds to unlock Most Played mixes, top artists, and listening time.",
                                color = TextSecondary,
                                fontSize = 12.5.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                // Top Artists Section
                if (stats.topArtists.isNotEmpty()) {
                    item {
                        Text(
                            text = "TOP ARTISTS",
                            color = palette.primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp
                        )
                    }

                    val maxArtistScore = stats.topArtists.maxOfOrNull {
                        (it.playCount * 60_000L + it.totalListeningMs).coerceAtLeast(1L)
                    } ?: 1L

                    itemsIndexed(stats.topArtists.take(4), key = { _, a -> "top_artist_${a.artist}" }) { idx, artistStat ->
                        val ratio = ((artistStat.playCount * 60_000L + artistStat.totalListeningMs).toFloat() / maxArtistScore.toFloat())
                            .coerceIn(0.12f, 1f)
                        val animatedRatio by animateFloatAsState(
                            targetValue = ratio,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy),
                            label = "artistBar"
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .bounceClickable(targetScale = 0.97f) {
                                    onDismiss()
                                    onSelectArtist(artistStat.artist)
                                }
                                .liquidGlass(
                                    shape = RoundedCornerShape(16.dp),
                                    backgroundColor = Color.White.copy(alpha = 0.05f),
                                    borderColor = Color.White.copy(alpha = 0.12f)
                                )
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "#${idx + 1}",
                                color = if (idx == 0) palette.primary else TextMuted,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.width(24.dp)
                            )

                            if (artistStat.sampleTrack != null) {
                                TrackCoverArt(
                                    track = artistStat.sampleTrack,
                                    size = 42.dp,
                                    cornerRadius = 21.dp,
                                    borderColor = palette.primary.copy(alpha = 0.45f),
                                    contentDescription = artistStat.artist
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = artistStat.artist,
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${artistStat.playCount} plays",
                                        color = TextSecondary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.10f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(animatedRatio)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.horizontalGradient(listOf(palette.primary, palette.secondary))
                                            )
                                    )
                                }
                            }
                        }
                    }
                }

                // Most Played Tracks Leaderboard
                item {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "MOST PLAYED SONGS",
                            color = palette.primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp
                        )

                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .bounceClickable(targetScale = 0.92f) {
                                    onPlayMostPlayed(0)
                                    onDismiss()
                                }
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.primary.copy(alpha = 0.20f))
                                .border(1.dp, palette.primary.copy(alpha = 0.50f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("stats_play_most_played_btn")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_glass_play),
                                    contentDescription = null,
                                    tint = palette.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Play Mix",
                                    color = palette.primary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                itemsIndexed(stats.topTracks.take(10), key = { _, s -> "top_track_${s.track.id}" }) { index, item ->
                    val isCurrent = currentTrackId == item.track.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bounceClickable(targetScale = 0.97f) {
                                onPlayMostPlayed(index)
                                onDismiss()
                            }
                            .clip(RoundedCornerShape(15.dp))
                            .background(if (isCurrent) palette.primary.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.04f))
                            .border(
                                width = if (isCurrent) 1.dp else 0.dp,
                                color = if (isCurrent) palette.primary.copy(alpha = 0.45f) else Color.Transparent,
                                shape = RoundedCornerShape(15.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "${index + 1}",
                            color = if (index < 3) palette.primary else TextMuted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.width(20.dp),
                            textAlign = TextAlign.Center
                        )

                        TrackCoverArt(
                            track = item.track,
                            size = 44.dp,
                            cornerRadius = 11.dp,
                            borderColor = if (isCurrent) palette.primary else Color.White.copy(alpha = 0.16f),
                            contentDescription = "${item.track.title} cover"
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.track.title,
                                color = if (isCurrent) palette.primary else TextPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.track.artist,
                                color = TextSecondary,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(palette.primary.copy(alpha = 0.16f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${item.playCount}×",
                                color = palette.primary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatKpiTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .liquidGlass(
                shape = RoundedCornerShape(18.dp),
                backgroundColor = accent.copy(alpha = 0.12f),
                borderColor = accent.copy(alpha = 0.35f)
            )
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            color = accent,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.1.sp,
            maxLines = 1
        )
        Text(
            text = value,
            color = TextPrimary,
            fontSize = 19.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
