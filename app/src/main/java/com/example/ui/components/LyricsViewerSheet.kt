package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AudioTrack
import com.example.model.SongLyrics
import com.example.ui.theme.BadgeOrangeBg
import com.example.ui.theme.BadgeOrangeText
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.ImmersiveOrange
import com.example.ui.theme.ImmersivePurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.liquidGlass
import java.io.BufferedReader
import java.io.InputStreamReader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsViewerSheet(
    track: AudioTrack?,
    lyrics: SongLyrics?,
    currentPositionMs: Long,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onSeekToMs: (Long) -> Unit,
    onSaveLyrics: (Long, String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val listState = rememberLazyListState()

    var isEditingLyrics by remember { mutableStateOf(false) }
    var editedLyricsText by remember { mutableStateOf(lyrics?.rawText ?: "") }

    // File Picker for .lrc or .txt
    val lyricsFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null && track != null) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val reader = BufferedReader(InputStreamReader(stream))
                    val content = reader.readText()
                    onSaveLyrics(track.id, content)
                    editedLyricsText = content
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // Determine current active lyric index
    val activeIndex = remember(lyrics, currentPositionMs) {
        if (lyrics == null || !lyrics.isSynced || lyrics.lines.isEmpty()) {
            -1
        } else {
            var found = -1
            for (i in lyrics.lines.indices) {
                val lineTime = lyrics.lines[i].timestampMs
                if (lineTime in 0..currentPositionMs) {
                    found = i
                } else if (lineTime > currentPositionMs) {
                    break
                }
            }
            found
        }
    }

    // Auto-scroll to active index with smooth centering
    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0 && lyrics != null && lyrics.lines.isNotEmpty()) {
            val targetScroll = (activeIndex - 2).coerceAtLeast(0)
            listState.animateScrollToItem(targetScroll)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF06070B),
        dragHandle = null,
        modifier = Modifier.fillMaxSize().testTag("lyrics_viewer_sheet")
    ) {
        val palette = com.example.ui.theme.LocalGlassPalette.current
        val accentColor = palette.primary

        Box(modifier = Modifier.fillMaxSize()) {
            // Ambient glow background reacting to active artwork colors and theme style
            AmbientMeshBackground(
                currentTrack = track,
                isPlaying = isPlaying,
                primaryColorOverride = palette.primary,
                secondaryColorOverride = palette.secondary,
                themeStyle = palette.themeStyle,
                modifier = Modifier.fillMaxSize()
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                // Top Action Bar (48dp accessible touch targets)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_lyrics_btn")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(GlassSurface)
                                .border(1.dp, GlassBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Close lyrics",
                                tint = TextPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    // Track & Lyric Tag Header
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (lyrics?.isSynced == true) "SYNCHRONIZED LYRICS" else "LYRICS",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                letterSpacing = 2.sp
                            )
                        }
                        Text(
                            text = track?.title ?: "No Track",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = {
                            editedLyricsText = lyrics?.rawText ?: ""
                            isEditingLyrics = !isEditingLyrics
                        },
                        modifier = Modifier.testTag("edit_lyrics_btn")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(GlassSurface)
                                .border(1.dp, GlassBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isEditingLyrics) Icons.Default.Close else Icons.Default.Edit,
                                contentDescription = if (isEditingLyrics) "Cancel editing" else "Edit Lyrics",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Content View (Editor or Lyrics List or Fallback Empty State)
                if (isEditingLyrics) {
                    // In-Place Lyrics Editor
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .liquidGlass(
                                shape = RoundedCornerShape(24.dp),
                                backgroundColor = Color(0x30161825),
                                borderColor = GlassBorderLight
                            )
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "EDIT LYRICS (.LRC or PLAIN TEXT)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = ImmersiveOrange,
                            letterSpacing = 1.2.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = editedLyricsText,
                            onValueChange = { editedLyricsText = it },
                            placeholder = {
                                Text(
                                    "[00:12.50] Paste or write synchronized .lrc lines here...\nOr plain text lyrics...",
                                    color = TextMuted,
                                    fontSize = 13.sp
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedBorderColor = ImmersiveOrange,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
                                cursorColor = ImmersiveOrange
                            ),
                            textStyle = androidx.compose.ui.text.TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                lineHeight = 20.sp
                            )
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = {
                                    lyricsFilePicker.launch(arrayOf("text/*", "application/octet-stream", "*/*"))
                                }
                            ) {
                                Icon(Icons.Default.FileOpen, contentDescription = null, tint = Color(0xFF06B6D4), modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Import .LRC File", color = Color(0xFF06B6D4), fontSize = 12.sp)
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { isEditingLyrics = false }) {
                                    Text("Cancel", color = TextSecondary)
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ImmersiveOrange)
                                        .clickable {
                                            if (track != null) {
                                                onSaveLyrics(track.id, editedLyricsText)
                                                isEditingLyrics = false
                                            }
                                        }
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                        Text("Save Lyrics", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }
                                }
                            }
                        }
                    }
                } else if (lyrics != null && lyrics.lines.isNotEmpty()) {
                    // Synchronized / Plain Lyrics Stream
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(top = 80.dp, bottom = 120.dp),
                        verticalArrangement = Arrangement.spacedBy(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        itemsIndexed(lyrics.lines) { index, line ->
                            val isActive = index == activeIndex
                            val isPast = activeIndex >= 0 && index < activeIndex

                            val animatedScale by animateFloatAsState(
                                targetValue = if (isActive) 1.08f else 1.0f,
                                animationSpec = tween(durationMillis = 300),
                                label = "scale"
                            )

                            val textColor by animateColorAsState(
                                targetValue = when {
                                    isActive -> Color.White
                                    isPast -> Color.White.copy(alpha = 0.55f)
                                    else -> Color.White.copy(alpha = 0.35f)
                                },
                                animationSpec = tween(durationMillis = 300),
                                label = "textColor"
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .scale(animatedScale)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        if (line.timestampMs >= 0) {
                                            onSeekToMs(line.timestampMs)
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = line.text,
                                        color = textColor,
                                        fontSize = if (isActive) 22.sp else 17.sp,
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                        textAlign = TextAlign.Center,
                                        lineHeight = if (isActive) 30.sp else 24.sp
                                    )

                                    if (isActive && line.timestampMs >= 0) {
                                        Text(
                                            text = formatTimestamp(line.timestampMs),
                                            color = ImmersiveOrange,
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(top = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Empty State / Fallback Card
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth(0.9f)
                                .liquidGlass(
                                    shape = RoundedCornerShape(28.dp),
                                    backgroundColor = Color(0x35141724),
                                    borderColor = GlassBorderLight
                                )
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .border(1.dp, Color.White.copy(alpha = 0.15f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FormatQuote,
                                    contentDescription = null,
                                    tint = ImmersiveOrange,
                                    modifier = Modifier.size(32.dp)
                                )
                            }

                            Text(
                                text = "No Lyrics Available",
                                color = TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                text = "Place a matching .lrc file next to this song, import one below, or paste synced lyrics to follow along live.",
                                color = TextSecondary,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 18.sp
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                // Import .LRC button
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.White.copy(alpha = 0.1f))
                                        .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
                                        .clickable {
                                            lyricsFilePicker.launch(arrayOf("text/*", "application/octet-stream", "*/*"))
                                        }
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Default.FileOpen, contentDescription = null, tint = Color(0xFF06B6D4), modifier = Modifier.size(16.dp))
                                        Text("Import .LRC", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }

                                // Write Lyrics button
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(ImmersiveOrange)
                                        .clickable {
                                            editedLyricsText = ""
                                            isEditingLyrics = true
                                        }
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                        Text("Write Lyrics", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Floating Mini Player Control Bar inside Lyrics View
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 16.dp,
                            shape = RoundedCornerShape(24.dp),
                            ambientColor = ImmersiveOrange.copy(alpha = 0.3f),
                            spotColor = ImmersivePurple.copy(alpha = 0.3f)
                        )
                        .liquidGlass(
                            shape = RoundedCornerShape(24.dp),
                            backgroundColor = Color(0x60121422),
                            borderColor = GlassBorderLight
                        )
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track?.title ?: "",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${formatTimestamp(currentPositionMs)} • ${track?.artist ?: ""}",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Play / Pause Circle (48dp touch target)
                        IconButton(
                            onClick = onTogglePlay,
                            modifier = Modifier.testTag("lyrics_play_pause_btn")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(accentColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatTimestamp(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}
