package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ColorAnimationMode
import com.example.data.WallpaperConfig
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MotionTabContent(
    config: WallpaperConfig,
    batteryPercent: Int,
    onSelectColorAnimationMode: (ColorAnimationMode) -> Unit,
    onColorSpeedChange: (Float) -> Unit,
    onParallaxDepthChange: (Float) -> Unit,
    onMotionSpeedChange: (Float) -> Unit,
    onToggleTouchRipple: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Color Animation Modes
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Color Animation",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (config.colorAnimationMode == ColorAnimationMode.DYNAMIC_REACTIVE) {
                        Text(
                            text = "Battery $batteryPercent%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ColorAnimationMode.entries.forEach { mode ->
                        val selected = config.colorAnimationMode == mode
                        val icon = when (mode) {
                            ColorAnimationMode.STATIC -> Icons.Rounded.PauseCircleOutline
                            ColorAnimationMode.COLOR_FLOW -> Icons.Rounded.Animation
                            ColorAnimationMode.SLOW_PULSE -> Icons.Rounded.RadioButtonChecked
                            ColorAnimationMode.DYNAMIC_REACTIVE -> Icons.Rounded.BatteryChargingFull
                        }
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectColorAnimationMode(mode) },
                            label = { Text(mode.label) },
                            leadingIcon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("color_anim_${mode.id}")
                        )
                    }
                }
            }
        }

        // Sliders: Color Speed, Parallax Depth, Motion Speed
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
                MotionSliderItem(
                    label = "Color Speed",
                    value = config.colorSpeed,
                    valueRange = 0.2f..2.5f,
                    badge = String.format(Locale.US, "%.2fx", config.colorSpeed),
                    onValueChange = onColorSpeedChange,
                    testTag = "color_speed_slider"
                )
                MotionSliderItem(
                    label = "Parallax Depth",
                    value = config.parallaxDepth,
                    valueRange = 0.0f..2.0f,
                    badge = String.format(Locale.US, "%.2fx", config.parallaxDepth),
                    onValueChange = onParallaxDepthChange,
                    testTag = "parallax_depth_slider"
                )
                MotionSliderItem(
                    label = "Motion Speed",
                    value = config.motionSpeed,
                    valueRange = 0.2f..2.5f,
                    badge = String.format(Locale.US, "%.2fx", config.motionSpeed),
                    onValueChange = onMotionSpeedChange,
                    testTag = "motion_speed_slider"
                )
            }
        }

        // Touch Ripple Toggle
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable { onToggleTouchRipple(!config.touchRippleEnabled) },
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.TouchApp,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Touch Ripple & Repulsion",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Spawn ripples and deflect layers on tap & drag",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = config.touchRippleEnabled,
                    onCheckedChange = onToggleTouchRipple,
                    modifier = Modifier.testTag("touch_ripple_switch")
                )
            }
        }
    }
}

@Composable
private fun MotionSliderItem(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    badge: String,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
    }
}
