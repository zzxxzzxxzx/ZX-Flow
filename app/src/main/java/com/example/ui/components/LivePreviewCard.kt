package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.TouchApp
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.WallpaperConfig
import com.example.wallpaper.ParallaxSensorTracker
import com.example.wallpaper.ResolvedPalette
import com.example.wallpaper.TouchInteractionController
import com.example.wallpaper.WallpaperRenderer

@Composable
fun LivePreviewCard(
    config: WallpaperConfig,
    palette: ResolvedPalette,
    onExpandFullscreen: () -> Unit,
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
    val targetFps by rememberUpdatedState(config.targetFps)

    var isDragging by remember { mutableStateOf(false) }
    var dragTargetX by remember { mutableFloatStateOf(0f) }
    var dragTargetY by remember { mutableFloatStateOf(0f) }
    var smoothX by remember { mutableFloatStateOf(0f) }
    var smoothY by remember { mutableFloatStateOf(0f) }
    var motionTimeSec by remember { mutableFloatStateOf(0f) }
    var colorTimeSec by remember { mutableFloatStateOf(0f) }
    var wallTimeSec by remember { mutableFloatStateOf(0f) }
    var frameTick by remember { mutableLongStateOf(0L) }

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
        var lastDrawNano = lastNano
        val startNano = lastNano
        while (true) {
            withFrameNanos { nowNano ->
                val minIntervalNs = if (targetFps <= 30) 32_000_000L else 0L
                if (minIntervalNs == 0L || (nowNano - lastDrawNano) >= minIntervalNs) {
                    val dtSec = ((nowNano - lastNano).coerceIn(0L, 100_000_000L)) / 1_000_000_000f
                    lastNano = nowNano
                    lastDrawNano = nowNano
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
    }

    val shape = RoundedCornerShape(26.dp)
    Surface(
        modifier = modifier
            .clip(shape)
            .testTag("live_preview_card"),
        shape = shape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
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
                                if (touchEnabled) {
                                    touchController.onPointerUp(wallTimeSec)
                                }
                                break
                            }
                            val delta = change.position - prevPos
                            prevPos = change.position
                            val scale = 2.5f / size.width.coerceAtLeast(1).toFloat()
                            dragTargetX = (dragTargetX + delta.x * scale).coerceIn(-1f, 1f)
                            dragTargetY = (dragTargetY + delta.y * scale).coerceIn(-1f, 1f)
                            if (touchEnabled) {
                                touchController.onPointerMove(
                                    change.position.x,
                                    change.position.y,
                                    wallTimeSec
                                )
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

            // Top HUD status pill & actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier.size(8.dp),
                            shape = CircleShape,
                            color = Color(palette.primary)
                        ) {}
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${config.style.shortName} • ${config.colorAnimationMode.shortLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (sensorTracker.hasHardwareSensor) {
                        SmallFloatingActionButton(
                            onClick = { sensorTracker.recenter() },
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            shape = CircleShape,
                            modifier = Modifier.testTag("recenter_gyro_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MyLocation,
                                contentDescription = "Recenter tilt",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    SmallFloatingActionButton(
                        onClick = onExpandFullscreen,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        shape = CircleShape,
                        modifier = Modifier.testTag("expand_fullscreen_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fullscreen,
                            contentDescription = "Expand to full-screen preview",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Bottom interaction hint pill
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isDragging) Icons.Rounded.TouchApp else Icons.Rounded.Sensors,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isDragging) "Interactive ripple & tilt" else "Drag or tilt to preview",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
