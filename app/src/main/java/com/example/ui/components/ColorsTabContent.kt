package com.example.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BackgroundSurfaceMode
import com.example.data.ColorPreset
import com.example.data.ColorPresets
import com.example.data.GradientType
import com.example.data.PresetToneGroup
import com.example.data.WallpaperConfig
import kotlin.math.roundToInt

private val QuickStopSwatches = listOf(
    0xFF00E5FFL,
    0xFF2962FFL,
    0xFF7C4DFFL,
    0xFFFF007FL,
    0xFFFF6E40L,
    0xFFFFB300L,
    0xFF00E676L,
    0xFFF5F7FAL
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorsTabContent(
    config: WallpaperConfig,
    onSelectPreset: (ColorPreset) -> Unit,
    onToggleCustomGradient: (Boolean) -> Unit,
    onSelectGradientType: (GradientType) -> Unit,
    onSetGradientStopColor: (Int, Long) -> Unit,
    onSetGradientThreeStops: (Boolean) -> Unit,
    onSetGradientAngle: (Float) -> Unit,
    onSelectSurfaceMode: (BackgroundSurfaceMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Background Surface Selector (Dark, AMOLED, Tinted)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.DarkMode,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Background Surface",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    BackgroundSurfaceMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = config.backgroundSurfaceMode == mode,
                            onClick = { onSelectSurfaceMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = BackgroundSurfaceMode.entries.size
                            ),
                            modifier = Modifier.testTag("surface_mode_${mode.id}")
                        ) {
                            Text(mode.label)
                        }
                    }
                }
            }
        }

        // Custom Gradient Builder Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onToggleCustomGradient(!config.useCustomGradient) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Gradient,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Custom Gradient Builder",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (config.useCustomGradient) {
                                "${config.gradientConfig.type.label} · ${config.gradientConfig.angleDegrees.roundToInt()}°"
                            } else {
                                "Enable to customize 2–3 stops, type & angle"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = config.useCustomGradient,
                        onCheckedChange = onToggleCustomGradient,
                        modifier = Modifier.testTag("custom_gradient_switch")
                    )
                }

                AnimatedVisibility(visible = config.useCustomGradient) {
                    CustomGradientEditor(
                        config = config,
                        onSelectGradientType = onSelectGradientType,
                        onSetGradientStopColor = onSetGradientStopColor,
                        onSetGradientThreeStops = onSetGradientThreeStops,
                        onSetGradientAngle = onSetGradientAngle
                    )
                }
            }
        }

        // 16 Curated Color Presets Grouped by Tone
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "16 Curated Presets",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                PresetToneGroup.entries.forEach { group ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = group.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ColorPresets.byGroup(group).forEach { preset ->
                                val selected = !config.useCustomGradient && config.presetId == preset.id
                                PresetCircleItem(
                                    preset = preset,
                                    selected = selected,
                                    onClick = { onSelectPreset(preset) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetCircleItem(
    preset: ColorPreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag("preset_circle_${preset.id}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(48.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(preset.primaryArgb),
                            Color(preset.secondaryArgb),
                            Color(preset.tertiaryArgb)
                        )
                    )
                )
                .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Surface(
                    modifier = Modifier.size(22.dp),
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.55f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "${preset.name} selected",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
        Text(
            text = preset.name,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomGradientEditor(
    config: WallpaperConfig,
    onSelectGradientType: (GradientType) -> Unit,
    onSetGradientStopColor: (Int, Long) -> Unit,
    onSetGradientThreeStops: (Boolean) -> Unit,
    onSetGradientAngle: (Float) -> Unit
) {
    val gc = config.gradientConfig
    var activeStop by remember { mutableIntStateOf(0) }
    val clampedStop = if (!gc.useThreeStops && activeStop == 2) 0 else activeStop
    val activeArgb = when (clampedStop) {
        0 -> gc.primaryArgb
        1 -> gc.secondaryArgb
        else -> gc.accentArgb
    }
    val hsv = remember(activeArgb) {
        FloatArray(3).also { AndroidColor.colorToHSV(activeArgb.toInt(), it) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val stops = if (gc.useThreeStops) {
            listOf(Color(gc.primaryArgb), Color(gc.secondaryArgb), Color(gc.accentArgb))
        } else {
            listOf(Color(gc.primaryArgb), Color(gc.secondaryArgb))
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.horizontalGradient(stops))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GradientType.entries.forEach { type ->
                FilterChip(
                    selected = gc.type == type,
                    onClick = { onSelectGradientType(type) },
                    label = { Text(type.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("gradient_type_${type.id}")
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Color Stops",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            FilterChip(
                selected = gc.useThreeStops,
                onClick = { onSetGradientThreeStops(!gc.useThreeStops) },
                label = { Text(if (gc.useThreeStops) "3 Stops" else "2 Stops") },
                modifier = Modifier.testTag("gradient_three_stops_chip")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StopPill("Primary", Color(gc.primaryArgb), clampedStop == 0, { activeStop = 0 }, Modifier.weight(1f))
            StopPill("Secondary", Color(gc.secondaryArgb), clampedStop == 1, { activeStop = 1 }, Modifier.weight(1f))
            if (gc.useThreeStops) {
                StopPill("Accent", Color(gc.accentArgb), clampedStop == 2, { activeStop = 2 }, Modifier.weight(1f))
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickStopSwatches.forEach { swatch ->
                val isMatch = swatch == activeArgb
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(swatch))
                        .border(
                            width = if (isMatch) 2.5.dp else 1.dp,
                            color = if (isMatch) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant,
                            shape = CircleShape
                        )
                        .clickable { onSetGradientStopColor(clampedStop, swatch) }
                )
            }
        }

        // Hue slider
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Stop Hue (${hsv[0].roundToInt()}°)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)
                        )
                    )
            )
            Slider(
                value = hsv[0],
                onValueChange = { hue ->
                    val argb = AndroidColor.HSVToColor(
                        floatArrayOf(hue, hsv[1].coerceAtLeast(0.5f), hsv[2].coerceAtLeast(0.6f))
                    )
                    onSetGradientStopColor(clampedStop, argb.toLong() and 0xFFFFFFFFL)
                },
                valueRange = 0f..360f,
                colors = SliderDefaults.colors(
                    thumbColor = Color(activeArgb),
                    activeTrackColor = Color.Transparent,
                    inactiveTrackColor = Color.Transparent
                ),
                modifier = Modifier.testTag("gradient_hue_slider")
            )
        }

        // Gradient Angle slider
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Gradient Angle",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${gc.angleDegrees.roundToInt()}°",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = gc.angleDegrees,
                onValueChange = onSetGradientAngle,
                valueRange = 0f..360f,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gradient_angle_slider")
            )
        }
    }
}

@Composable
private fun StopPill(
    label: String,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Tab, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
