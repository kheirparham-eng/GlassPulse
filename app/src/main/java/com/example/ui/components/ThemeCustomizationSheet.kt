package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AppThemeStyle
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.bounceClickable
import com.example.ui.theme.liquidGlass

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeCustomizationSheet(
    currentStyle: AppThemeStyle,
    isVinylMode: Boolean,
    showVisualizer: Boolean,
    crossfadeSeconds: Int = 2,
    onSelectThemeStyle: (AppThemeStyle) -> Unit,
    onToggleVinylMode: () -> Unit,
    onToggleVisualizer: () -> Unit,
    onSelectCrossfadeSeconds: (Int) -> Unit = {},
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val palette = LocalGlassPalette.current
    val crossfadeOptions = listOf(0, 2, 4, 6)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0E101A),
        dragHandle = null,
        modifier = Modifier.testTag("theme_customization_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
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
                            .border(1.dp, palette.primary.copy(alpha = 0.50f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_glass_palette),
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Appearance & Playback",
                            color = TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Liquid Glass themes, motion & crossfade",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                GlassIconButton(
                    onClick = onDismiss,
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close appearance sheet",
                    tint = TextMuted,
                    iconSize = 20.dp
                )
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

            // Theme Style Cards
            Text(
                text = "LIQUID GLASS THEME",
                color = palette.primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AppThemeStyle.entries.forEach { style ->
                    val isSelected = style == currentStyle
                    val previewColors = when (style) {
                        AppThemeStyle.DYNAMIC_GLASS -> listOf(palette.primary, Color(0xFF14182B), palette.secondary)
                        AppThemeStyle.OLED_OBSIDIAN -> listOf(Color(0xFF000000), Color(0xFF090A0F), palette.primary.copy(alpha = 0.65f))
                        AppThemeStyle.FROST_PRISM -> listOf(palette.primary.copy(alpha = 0.9f), Color(0xFF283457), palette.secondary.copy(alpha = 0.9f))
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bounceClickable(targetScale = 0.97f) { onSelectThemeStyle(style) }
                            .liquidGlass(
                                shape = RoundedCornerShape(18.dp),
                                backgroundColor = if (isSelected) palette.primary.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.04f),
                                borderColor = if (isSelected) palette.primary else Color.White.copy(alpha = 0.12f),
                                borderWidth = if (isSelected) 1.4.dp else 1.dp
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("theme_option_${style.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.linearGradient(previewColors))
                                .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = style.displayName,
                                color = TextPrimary,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = style.subtitle,
                                color = TextSecondary,
                                fontSize = 11.5.sp
                            )
                        }

                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(palette.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

            // Smooth Crossfade Selector
            Text(
                text = "SMOOTH CROSSFADE",
                color = palette.primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(
                        shape = RoundedCornerShape(18.dp),
                        backgroundColor = Color.White.copy(alpha = 0.04f),
                        borderColor = Color.White.copy(alpha = 0.12f)
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_glass_crossfade),
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(21.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Track Crossfade",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (crossfadeSeconds == 0) "Gapless direct transition between tracks"
                            else "Blend songs seamlessly over ${crossfadeSeconds}s",
                            color = TextSecondary,
                            fontSize = 11.5.sp
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    crossfadeOptions.forEach { sec ->
                        val isSelected = crossfadeSeconds == sec
                        val bg by animateColorAsState(
                            targetValue = if (isSelected) palette.primary else Color.White.copy(alpha = 0.06f),
                            animationSpec = tween(200),
                            label = "cfBg"
                        )
                        val borderCol by animateColorAsState(
                            targetValue = if (isSelected) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.12f),
                            animationSpec = tween(200),
                            label = "cfBorder"
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .bounceClickable(targetScale = 0.92f) { onSelectCrossfadeSeconds(sec) }
                                .height(42.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(bg)
                                .border(1.dp, borderCol, RoundedCornerShape(13.dp))
                                .testTag("crossfade_opt_${sec}s"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (sec == 0) "Off" else "${sec}s",
                                color = if (isSelected) Color.White else TextSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

            // Now Playing Visual Toggles
            Text(
                text = "NOW PLAYING VISUALS",
                color = palette.primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(
                        shape = RoundedCornerShape(16.dp),
                        backgroundColor = Color.White.copy(alpha = 0.04f),
                        borderColor = Color.White.copy(alpha = 0.10f)
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_glass_waves),
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text("Live Audio Visualizer", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("Reactive album-colored bars in Now Playing", color = TextSecondary, fontSize = 11.5.sp)
                }
                Switch(
                    checked = showVisualizer,
                    onCheckedChange = { onToggleVisualizer() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = palette.primary
                    )
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(
                        shape = RoundedCornerShape(16.dp),
                        backgroundColor = Color.White.copy(alpha = 0.04f),
                        borderColor = Color.White.copy(alpha = 0.10f)
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_glass_albums_filled),
                    contentDescription = null,
                    tint = palette.secondary,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text("Spinning Vinyl Disc Mode", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("Switch between Vinyl turntable and Glossy Sleeve", color = TextSecondary, fontSize = 11.5.sp)
                }
                Switch(
                    checked = isVinylMode,
                    onCheckedChange = { onToggleVinylMode() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = palette.secondary
                    )
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
