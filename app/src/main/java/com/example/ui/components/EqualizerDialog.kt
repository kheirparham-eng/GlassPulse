package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.EqualizerSettings
import com.example.ui.theme.LiquidCyan
import com.example.ui.theme.LiquidPink
import com.example.ui.theme.LiquidViolet
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.liquidGlass
import com.example.ui.theme.liquidGlassPill

data class PresetConfig(
    val name: String,
    val bands: List<Float>,
    val bass: Float,
    val virt: Float
)

val EQ_PRESETS = listOf(
    PresetConfig("Audiophile Flat", listOf(0f, 0f, 0f, 0f, 0f), 0.1f, 0.1f),
    PresetConfig("Bass Boost Max", listOf(6.5f, 4.0f, 0f, 1.5f, 2.0f), 0.8f, 0.3f),
    PresetConfig("Vocal Clarity", listOf(-2f, 2.5f, 6.0f, 4.0f, 2.0f), 0.1f, 0.4f),
    PresetConfig("Acoustic Warmth", listOf(3.5f, 2.0f, 0.5f, 3.0f, 4.5f), 0.3f, 0.5f),
    PresetConfig("Electronic Pulse", listOf(6.0f, 3.5f, -1.0f, 3.5f, 5.5f), 0.7f, 0.6f),
    PresetConfig("Rock & Live", listOf(4.5f, 2.0f, -1.5f, 3.0f, 5.0f), 0.5f, 0.4f),
    PresetConfig("Classical Dynamic", listOf(3.0f, 1.5f, 0f, 2.5f, 4.0f), 0.2f, 0.7f)
)

val BAND_LABELS = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")
val SPEEDS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

@Composable
fun EqualizerDialog(
    settings: EqualizerSettings,
    onSettingsChanged: (EqualizerSettings) -> Unit,
    onDismiss: () -> Unit
) {
    EqualizerSheet(
        settings = settings,
        onSettingsChanged = onSettingsChanged,
        onDismiss = onDismiss
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerSheet(
    settings: EqualizerSettings,
    onSettingsChanged: (EqualizerSettings) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0F111B),
        dragHandle = null,
        modifier = Modifier.testTag("equalizer_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(LiquidViolet.copy(alpha = 0.2f))
                            .border(1.dp, LiquidViolet.copy(alpha = 0.4f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = null,
                            tint = LiquidViolet,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Audiophile Equalizer",
                            color = TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "5-Band DSP Studio Tuning",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Switch(
                        checked = settings.isEnabled,
                        onCheckedChange = {
                            onSettingsChanged(settings.copy(isEnabled = it))
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = LiquidViolet,
                            uncheckedThumbColor = TextTertiary,
                            uncheckedTrackColor = Color(0x33FFFFFF)
                        ),
                        modifier = Modifier.testTag("eq_switch")
                    )

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_eq_btn")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }
            }

            AnimatedVisibility(visible = settings.isEnabled) {
                Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {

                    // Frequency Curve Canvas
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .liquidGlass(
                                shape = RoundedCornerShape(20.dp),
                                backgroundColor = ObsidianSurfaceElevated.copy(alpha = 0.6f)
                            )
                            .padding(14.dp)
                    ) {
                        FrequencyResponseCurve(bandLevels = settings.bandLevels)
                    }

                    // Presets Carousel
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Acoustic Presets",
                                color = TextSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = settings.presetName,
                                color = LiquidCyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(EQ_PRESETS) { preset ->
                                val isSelected = settings.presetName == preset.name
                                Box(
                                    modifier = Modifier
                                        .liquidGlassPill(isSelected = isSelected, activeColor = LiquidViolet)
                                        .clickable {
                                            onSettingsChanged(
                                                settings.copy(
                                                    presetName = preset.name,
                                                    bandLevels = preset.bands,
                                                    bassBoost = preset.bass,
                                                    virtualizer = preset.virt
                                                )
                                            )
                                        }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = preset.name,
                                        color = if (isSelected) Color.White else TextSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }

                    // 5-Band Sliders
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(shape = RoundedCornerShape(20.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Band Gains (dB)",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        BAND_LABELS.forEachIndexed { index, label ->
                            val currentDb = settings.bandLevels.getOrElse(index) { 0f }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = label,
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    modifier = Modifier.width(60.dp)
                                )
                                Slider(
                                    value = currentDb,
                                    onValueChange = { newVal ->
                                        val newBands = settings.bandLevels.toMutableList()
                                        if (index < newBands.size) {
                                            newBands[index] = (newVal * 10).toInt() / 10f
                                        }
                                        onSettingsChanged(
                                            settings.copy(
                                                bandLevels = newBands,
                                                presetName = "Custom"
                                            )
                                        )
                                    },
                                    valueRange = -10f..10f,
                                    steps = 20,
                                    colors = SliderDefaults.colors(
                                        thumbColor = Color.White,
                                        activeTrackColor = LiquidViolet,
                                        inactiveTrackColor = Color(0x22FFFFFF)
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${if (currentDb > 0f) "+" else ""}${currentDb.toInt()} dB",
                                    color = if (currentDb != 0f) LiquidViolet else TextTertiary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.width(55.dp)
                                )
                            }
                        }
                    }

                    // Bass Boost & Virtualizer
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Bass Boost Card
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .liquidGlass(shape = RoundedCornerShape(20.dp))
                                .padding(14.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Bass Boost", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text("${(settings.bassBoost * 100).toInt()}%", color = LiquidPink, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Slider(
                                    value = settings.bassBoost,
                                    onValueChange = {
                                        onSettingsChanged(settings.copy(bassBoost = it, presetName = "Custom"))
                                    },
                                    valueRange = 0f..1f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = LiquidPink,
                                        activeTrackColor = LiquidPink,
                                        inactiveTrackColor = Color(0x22FFFFFF)
                                    )
                                )
                            }
                        }

                        // 3D Virtualizer Card
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .liquidGlass(shape = RoundedCornerShape(20.dp))
                                .padding(14.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("3D Spatial", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text("${(settings.virtualizer * 100).toInt()}%", color = LiquidCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Slider(
                                    value = settings.virtualizer,
                                    onValueChange = {
                                        onSettingsChanged(settings.copy(virtualizer = it, presetName = "Custom"))
                                    },
                                    valueRange = 0f..1f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = LiquidCyan,
                                        activeTrackColor = LiquidCyan,
                                        inactiveTrackColor = Color(0x22FFFFFF)
                                    )
                                )
                            }
                        }
                    }

                    // Playback Speed
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(shape = RoundedCornerShape(20.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Speed, contentDescription = null, tint = LiquidCyan, modifier = Modifier.size(18.dp))
                            Text("Playback Speed", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            SPEEDS.forEach { speed ->
                                val isSelected = (settings.playbackSpeed == speed)
                                Box(
                                    modifier = Modifier
                                        .liquidGlassPill(isSelected = isSelected, activeColor = LiquidCyan)
                                        .clickable {
                                            onSettingsChanged(settings.copy(playbackSpeed = speed))
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "${speed}x",
                                        color = if (isSelected) ObsidianSurfaceElevated else TextSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun FrequencyResponseCurve(bandLevels: List<Float>) {
    Canvas(modifier = Modifier.fillMaxWidth().height(80.dp)) {
        val w = size.width
        val h = size.height
        val midY = h / 2f

        // Center line
        drawLine(
            color = Color.White.copy(alpha = 0.1f),
            start = Offset(0f, midY),
            end = Offset(w, midY),
            strokeWidth = 1f
        )

        val points = mutableListOf<Offset>()
        val count = bandLevels.size
        for (i in 0 until count) {
            val x = (i.toFloat() / (count - 1)) * w
            val db = bandLevels.getOrElse(i) { 0f }.coerceIn(-10f, 10f)
            // -10db at bottom, +10db at top
            val y = midY - (db / 10f) * (midY * 0.8f)
            points.add(Offset(x, y))
        }

        if (points.isNotEmpty()) {
            val path = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 0 until points.size - 1) {
                    val p0 = points[i]
                    val p1 = points[i + 1]
                    val controlX = (p0.x + p1.x) / 2f
                    cubicTo(controlX, p0.y, controlX, p1.y, p1.x, p1.y)
                }
            }

            // Fill gradient under curve
            val fillPath = Path().apply {
                addPath(path)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        LiquidViolet.copy(alpha = 0.35f),
                        Color.Transparent
                    )
                )
            )

            // Stroke line
            drawPath(
                path = path,
                brush = Brush.horizontalGradient(
                    colors = listOf(LiquidViolet, LiquidPink, LiquidCyan)
                ),
                style = Stroke(width = 3.dp.toPx())
            )

            // Draw frequency control points
            points.forEach { pt ->
                drawCircle(color = Color.White, radius = 3.dp.toPx(), center = pt)
            }
        }
    }
}
