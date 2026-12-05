package com.example.ui

import android.app.WallpaperManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.StyleCategory
import com.example.ui.components.ColorsTabContent
import com.example.ui.components.LivePreviewCard
import com.example.ui.components.MotionTabContent
import com.example.ui.components.StylesTabContent
import com.example.wallpaper.ZxFlowWallpaperService
import kotlinx.coroutines.launch

@Composable
fun StudioScreen(
    viewModel: WallpaperViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isFullscreen by viewModel.isFullscreenPreview.collectAsStateWithLifecycle()
    val showSettings by viewModel.showSettingsSheet.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshActiveWallpaperStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val launchWallpaperPicker: () -> Unit = {
        val launched = launchLiveWallpaperSetter(context)
        if (!launched) {
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Live wallpaper picker is unavailable on this device.")
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                BoxWithConstraints {
                    if (maxWidth < 840.dp) {
                        StickyBottomSetWallpaperBar(
                            isWallpaperActive = uiState.isWallpaperActive,
                            onSetWallpaper = launchWallpaperPicker
                        )
                    }
                }
            }
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val isExpanded = maxWidth >= 840.dp

                if (isExpanded) {
                    // Canonical tablet / foldable two-pane studio
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.95f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            StudioTopBar(
                                isWallpaperActive = uiState.isWallpaperActive,
                                onRandomize = viewModel::randomize,
                                onOpenSettings = { viewModel.setShowSettingsSheet(true) }
                            )
                            LivePreviewCard(
                                config = uiState.config,
                                palette = uiState.resolvedPalette,
                                onExpandFullscreen = { viewModel.setFullscreenPreview(true) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            )
                            SetWallpaperPillButton(
                                isWallpaperActive = uiState.isWallpaperActive,
                                onClick = launchWallpaperPicker
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(1.05f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StudioTabBar(
                                selectedTab = selectedTab,
                                onSelectTab = viewModel::selectTab
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                ActiveTabContent(
                                    selectedTab = selectedTab,
                                    selectedCategory = selectedCategory,
                                    uiState = uiState,
                                    viewModel = viewModel
                                )
                            }
                        }
                    }
                } else {
                    // One-handed mobile studio: Top Bar + ~42% Preview Card + 3-Tab Control Dock
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StudioTopBar(
                                isWallpaperActive = uiState.isWallpaperActive,
                                onRandomize = viewModel::randomize,
                                onOpenSettings = { viewModel.setShowSettingsSheet(true) }
                            )

                            LivePreviewCard(
                                config = uiState.config,
                                palette = uiState.resolvedPalette,
                                onExpandFullscreen = { viewModel.setFullscreenPreview(true) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(0.42f)
                            )

                            StudioTabBar(
                                selectedTab = selectedTab,
                                onSelectTab = viewModel::selectTab
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(0.58f)
                                    .verticalScroll(rememberScrollState())
                                    .padding(bottom = 14.dp)
                            ) {
                                ActiveTabContent(
                                    selectedTab = selectedTab,
                                    selectedCategory = selectedCategory,
                                    uiState = uiState,
                                    viewModel = viewModel
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isFullscreen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            FullScreenPreview(
                config = uiState.config,
                palette = uiState.resolvedPalette,
                isWallpaperActive = uiState.isWallpaperActive,
                onBack = { viewModel.setFullscreenPreview(false) },
                onSetWallpaper = launchWallpaperPicker
            )
        }

        if (showSettings) {
            SettingsBottomSheet(
                config = uiState.config,
                onDismiss = { viewModel.setShowSettingsSheet(false) },
                onSelectTargetFps = viewModel::setTargetFps,
                onToggleAutoPauseLowBattery = viewModel::setAutoPauseLowBattery,
                onSelectAppTheme = viewModel::setAppThemeMode,
                onResetAll = viewModel::resetAllSettings
            )
        }
    }
}

@Composable
private fun ActiveTabContent(
    selectedTab: StudioTab,
    selectedCategory: StyleCategory?,
    uiState: StudioUiState,
    viewModel: WallpaperViewModel
) {
    when (selectedTab) {
        StudioTab.STYLES -> StylesTabContent(
            selectedStyle = uiState.config.style,
            selectedCategory = selectedCategory,
            onSelectCategory = viewModel::selectCategory,
            onSelectStyle = viewModel::setVisualStyle
        )

        StudioTab.COLORS -> ColorsTabContent(
            config = uiState.config,
            onSelectPreset = viewModel::selectPreset,
            onToggleCustomGradient = viewModel::setUseCustomGradient,
            onSelectGradientType = viewModel::setGradientType,
            onSetGradientStopColor = viewModel::setGradientStopColor,
            onSetGradientThreeStops = viewModel::setGradientThreeStops,
            onSetGradientAngle = viewModel::setGradientAngle,
            onSelectSurfaceMode = viewModel::setBackgroundSurfaceMode
        )

        StudioTab.MOTION -> MotionTabContent(
            config = uiState.config,
            batteryPercent = uiState.batteryPercent,
            onSelectColorAnimationMode = viewModel::setColorAnimationMode,
            onColorSpeedChange = viewModel::setColorSpeed,
            onParallaxDepthChange = viewModel::setParallaxDepth,
            onMotionSpeedChange = viewModel::setMotionSpeed,
            onToggleTouchRipple = viewModel::setTouchRippleEnabled
        )
    }
}

@Composable
private fun StudioTopBar(
    isWallpaperActive: Boolean,
    onRandomize: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "ZX Flow",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            if (isWallpaperActive) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Live",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(
                onClick = onRandomize,
                modifier = Modifier.testTag("randomize_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = "Randomize style, palette, and color mode",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("settings_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Open settings",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun StudioTabBar(
    selectedTab: StudioTab,
    onSelectTab: (StudioTab) -> Unit
) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        StudioTab.entries.forEachIndexed { index, tab ->
            SegmentedButton(
                selected = selectedTab == tab,
                onClick = { onSelectTab(tab) },
                shape = SegmentedButtonDefaults.itemShape(
                    index = index,
                    count = StudioTab.entries.size
                ),
                modifier = Modifier.testTag("studio_tab_${tab.name.lowercase()}")
            ) {
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun StickyBottomSetWallpaperBar(
    isWallpaperActive: Boolean,
    onSetWallpaper: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            SetWallpaperPillButton(
                isWallpaperActive = isWallpaperActive,
                onClick = onSetWallpaper,
                modifier = Modifier.widthIn(max = 600.dp)
            )
        }
    }
}

@Composable
private fun SetWallpaperPillButton(
    isWallpaperActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("set_wallpaper_button"),
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 24.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        )
    ) {
        Icon(
            imageVector = Icons.Rounded.Wallpaper,
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = if (isWallpaperActive) "Wallpaper Active · Open Picker" else "Set as Wallpaper",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
    }
}

private fun launchLiveWallpaperSetter(context: Context): Boolean {
    val component = ComponentName(context, ZxFlowWallpaperService::class.java)
    val directIntent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
        putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, component)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return try {
        context.startActivity(directIntent)
        true
    } catch (_: ActivityNotFoundException) {
        val fallbackIntent = Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(fallbackIntent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}
