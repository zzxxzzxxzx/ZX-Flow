package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.WallpaperConfig
import com.example.wallpaper.ParallaxSensorTracker
import com.example.wallpaper.ResolvedPalette
import com.example.wallpaper.TouchInteractionController
import com.example.wallpaper.WallpaperRenderer

@Composable
fun FullScreenPreview(
    config: WallpaperConfig,
    palette: ResolvedPalette,
    isWallpaperActive: Boolean,
    onBack: () -> Unit,
    onSetWallpaper: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val renderer = remember { WallpaperRenderer() }
    val sensorTracker = remember(context) { ParallaxSensorTracker(context) }
    val touchController = remember { TouchInteractionController() }

    val motionSpeed by rememberUpdatedState(config.motionSpeed)
    val colorSpeed by rememberUpdatedState(config.colorSpeed)
    val touchEnabled by rememberUpdatedState(config.touchRippleEnabled)

    var showMockHomeOverlay by remember { mutableStateOf(true) }
    var isDragging by remember { mutableStateOf(false) }
    var dragTargetX by remember { mutableFloatStateOf(0f) }
    var dragTargetY by remember { mutableFloatStateOf(0f) }
    var smoothX by remember { mutableFloatStateOf(0f) }
    var smoothY by remember { mutableFloatStateOf(0f) }
    var motionTimeSec by remember { mutableFloatStateOf(0f) }
    var colorTimeSec by remember { mutableFloatStateOf(0f) }
    var wallTimeSec by remember { mutableFloatStateOf(0f) }
    var frameTick by remember { mutableLongStateOf(0L) }

    BackHandler(onBack = onBack)

    DisposableEffect(lifecycleOwner, sensorTracker) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> sensorTracker.register()
                Lifecycle.Event.ON_PAUSE -> sensorTracker.unregister()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            sensorTracker.register()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            sensorTracker.unregister()
        }
    }

    LaunchedEffect(Unit) {
        var lastNano = System.nanoTime()
        val startNano = lastNano
        while (true) {
            withFrameNanos { nowNano ->
                val dtSec = ((nowNano - lastNano).coerceIn(0L, 100_000_000L)) / 1_000_000_000f
                lastNano = nowNano
                wallTimeSec = (nowNano - startNano) / 1_000_000_000f
                motionTimeSec += dtSec * motionSpeed
                colorTimeSec += dtSec * colorSpeed

                val (sensorX, sensorY) = sensorTracker.step(0.12f)
                if (isDragging) {
                    smoothX += (dragTargetX - smoothX) * 0.24f
                    smoothY += (dragTargetY - smoothY) * 0.24f
                } else {
                    dragTargetX += (sensorX - dragTargetX) * 0.08f
                    dragTargetY += (sensorY - dragTargetY) * 0.08f
                    smoothX += (sensorX - smoothX) * 0.12f
                    smoothY += (sensorY - smoothY) * 0.12f
                }
                frameTick = nowNano
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isDragging = true
                    if (touchEnabled) {
                        touchController.onPointerDown(down.position.x, down.position.y, wallTimeSec)
                    }
                    var prevPos = down.position
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull()
                        if (change == null || !change.pressed) {
                            isDragging = false
                            if (touchEnabled) touchController.onPointerUp(wallTimeSec)
                            break
                        }
                        val delta = change.position - prevPos
                        prevPos = change.position
                        val scale = 2.5f / size.width.coerceAtLeast(1).toFloat()
                        dragTargetX = (dragTargetX + delta.x * scale).coerceIn(-1f, 1f)
                        dragTargetY = (dragTargetY + delta.y * scale).coerceIn(-1f, 1f)
                        if (touchEnabled) {
                            touchController.onPointerMove(change.position.x, change.position.y, wallTimeSec)
                        }
                        change.consume()
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            @Suppress("UNUSED_EXPRESSION")
            frameTick
            val touchSnap = if (touchEnabled) touchController.snapshot(wallTimeSec) else null
            drawIntoCanvas { canvas ->
                renderer.draw(
                    canvas = canvas.nativeCanvas,
                    width = size.width.toInt(),
                    height = size.height.toInt(),
                    style = config.style,
                    basePalette = palette,
                    tiltX = smoothX,
                    tiltY = smoothY,
                    parallaxDepth = config.parallaxDepth,
                    motionTimeSec = motionTimeSec,
                    colorTimeSec = colorTimeSec,
                    wallTimeSec = wallTimeSec,
                    touchSnapshot = touchSnap
                )
            }
        }

        // Toggleable Mock Home Screen Overlay for contrast & readability testing
        AnimatedVisibility(
            visible = showMockHomeOverlay,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            MockHomeScreenOverlay()
        }

        // Top Bar: Back + Mock Home Overlay Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SmallFloatingActionButton(
                onClick = onBack,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = CircleShape,
                modifier = Modifier.testTag("fullscreen_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to studio"
                )
            }

            FilterChip(
                selected = showMockHomeOverlay,
                onClick = { showMockHomeOverlay = !showMockHomeOverlay },
                label = { Text("Mock Home") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier.testTag("toggle_mock_home_chip")
            )
        }

        // Bottom Set Wallpaper CTA
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 18.dp)
        ) {
            Button(
                onClick = onSetWallpaper,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("fullscreen_set_wallpaper_button"),
                shape = CircleShape,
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
                    text = if (isWallpaperActive) "Active · Reapply Wallpaper" else "Set as Wallpaper",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun MockHomeScreenOverlay() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 72.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Clock Widget
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "09:41",
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 64.sp, lineHeight = 68.sp),
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = "Fri, Dec 4 · 22°C",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.88f)
            )
        }

        // App Grid + Dock
        Column(
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.padding(bottom = 64.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MockAppIcon("Photos", Icons.Rounded.Photo, Color(0xFF448AFF))
                MockAppIcon("Calendar", Icons.Rounded.CalendarToday, Color(0xFF00BFA5))
                MockAppIcon("Music", Icons.Rounded.MusicNote, Color(0xFFFF4081))
                MockAppIcon("Settings", Icons.Rounded.Settings, Color(0xFF78909C))
            }

            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color(0xFF141824).copy(alpha = 0.85f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MockAppIcon("Phone", Icons.Rounded.Phone, Color(0xFF00E676), showLabel = false)
                    MockAppIcon("Messages", Icons.Rounded.ChatBubble, Color(0xFF00B0FF), showLabel = false)
                    MockAppIcon("Browser", Icons.Rounded.Explore, Color(0xFFFFB300), showLabel = false)
                    MockAppIcon("Camera", Icons.Rounded.CameraAlt, Color(0xFFFF6E40), showLabel = false)
                }
            }
        }
    }
}

@Composable
private fun MockAppIcon(
    label: String,
    icon: ImageVector,
    tint: Color,
    showLabel: Boolean = true
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            modifier = Modifier.size(54.dp),
            shape = RoundedCornerShape(16.dp),
            color = tint
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.Black,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
        if (showLabel) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White
            )
        }
    }
}
