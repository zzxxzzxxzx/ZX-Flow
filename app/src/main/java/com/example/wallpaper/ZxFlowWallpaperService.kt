package com.example.wallpaper

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Canvas
import android.os.BatteryManager
import android.os.PowerManager
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.view.Choreographer
import android.view.MotionEvent
import android.view.SurfaceHolder
import com.example.data.WallpaperConfig
import com.example.data.WallpaperPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class ZxFlowWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = ZxFlowEngine()

    inner class ZxFlowEngine : Engine(), Choreographer.FrameCallback {

        private val repository by lazy { WallpaperPreferencesRepository(applicationContext) }
        private val sensorTracker by lazy { ParallaxSensorTracker(applicationContext) }
        private val powerManager by lazy { getSystemService(Context.POWER_SERVICE) as? PowerManager }
        private val touchController = TouchInteractionController()
        private val renderer = WallpaperRenderer()

        private var engineScope: CoroutineScope? = null
        private var prefsJob: Job? = null

        private var config = WallpaperConfig()
        private var batteryPercent = 85
        private var xScrollOffset = 0f

        private var surfaceWidth = 0
        private var surfaceHeight = 0
        private var isVisible = false
        private var isFrameLoopRunning = false
        private var isBatteryReceiverRegistered = false

        private val startUptimeMs = SystemClock.uptimeMillis()
        private var lastStepMs = startUptimeMs
        private var lastDrawnMs = 0L
        private var accumulatedMotionTimeSec = 0f
        private var accumulatedColorTimeSec = 0f

        private var cachedBasePalette = DynamicPaletteResolver.resolve(config, batteryPercent)
        private var lastPaletteCheckMs = 0L

        private val batteryReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent == null) return
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                if (level >= 0 && scale > 0) {
                    batteryPercent = ((level * 100f) / scale).toInt().coerceIn(0, 100)
                    refreshPalette()
                    syncLoopForBatteryState()
                }
            }
        }

        private val isPausedForLowBattery: Boolean
            get() = config.autoPauseLowBattery && batteryPercent < 15

        private val effectiveFrameIntervalMs: Long
            get() {
                val saverActive = powerManager?.isPowerSaveMode == true
                return if (config.targetFps <= 30 || saverActive) 33L else 0L
            }

        override fun onCreate(surfaceHolder: SurfaceHolder?) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(true)

            val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
            engineScope = scope
            batteryPercent = readCurrentBatteryPercent()
            refreshPalette()

            prefsJob = scope.launch {
                repository.configFlow.collect { updated ->
                    config = updated
                    refreshPalette()
                    syncLoopForBatteryState()
                    if (isVisible) {
                        drawFrame()
                    }
                }
            }
        }

        override fun onSurfaceChanged(
            holder: SurfaceHolder?,
            format: Int,
            width: Int,
            height: Int
        ) {
            super.onSurfaceChanged(holder, format, width, height)
            surfaceWidth = width
            surfaceHeight = height
            drawFrame()
        }

        override fun onOffsetsChanged(
            xOffset: Float,
            yOffset: Float,
            xOffsetStep: Float,
            yOffsetStep: Float,
            xPixelOffset: Int,
            yPixelOffset: Int
        ) {
            super.onOffsetsChanged(
                xOffset,
                yOffset,
                xOffsetStep,
                yOffsetStep,
                xPixelOffset,
                yPixelOffset
            )
            xScrollOffset = (xOffset - 0.5f) * 2f
        }

        override fun onTouchEvent(event: MotionEvent?) {
            super.onTouchEvent(event)
            if (event == null || !isVisible || !config.touchRippleEnabled || isPausedForLowBattery) return
            touchController.onMotionEvent(event, currentWallTimeSec())
        }

        override fun onVisibilityChanged(visible: Boolean) {
            super.onVisibilityChanged(visible)
            isVisible = visible
            if (visible) {
                lastStepMs = SystemClock.uptimeMillis()
                batteryPercent = readCurrentBatteryPercent()
                refreshPalette()
                registerBatteryReceiver()
                if (isPausedForLowBattery) {
                    sensorTracker.unregister()
                    stopFrameLoop()
                    drawFrame()
                } else {
                    sensorTracker.register()
                    startFrameLoop()
                }
            } else {
                // Strict battery optimization: immediately halt render loop & unregister sensors
                stopFrameLoop()
                sensorTracker.unregister()
                unregisterBatteryReceiver()
            }
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder?) {
            super.onSurfaceDestroyed(holder)
            isVisible = false
            stopFrameLoop()
            sensorTracker.unregister()
            unregisterBatteryReceiver()
        }

        override fun onDestroy() {
            super.onDestroy()
            isVisible = false
            stopFrameLoop()
            sensorTracker.unregister()
            unregisterBatteryReceiver()
            prefsJob?.cancel()
            engineScope?.cancel()
            engineScope = null
        }

        override fun doFrame(frameTimeNanos: Long) {
            if (!isVisible || !isFrameLoopRunning) return

            val nowMs = SystemClock.uptimeMillis()
            val minInterval = effectiveFrameIntervalMs
            if (minInterval > 0L && (nowMs - lastDrawnMs) < minInterval) {
                Choreographer.getInstance().postFrameCallback(this)
                return
            }

            val dtSec = ((nowMs - lastStepMs).coerceIn(0L, 100L)) / 1000f
            lastStepMs = nowMs
            lastDrawnMs = nowMs

            accumulatedMotionTimeSec += dtSec * config.motionSpeed
            accumulatedColorTimeSec += dtSec * config.colorSpeed

            if (nowMs - lastPaletteCheckMs > 15_000L) {
                refreshPalette()
                lastPaletteCheckMs = nowMs
            }

            drawFrame()
            if (isVisible && isFrameLoopRunning) {
                Choreographer.getInstance().postFrameCallback(this)
            }
        }

        private fun syncLoopForBatteryState() {
            if (!isVisible) return
            if (isPausedForLowBattery) {
                stopFrameLoop()
                sensorTracker.unregister()
                drawFrame()
            } else {
                lastStepMs = SystemClock.uptimeMillis()
                sensorTracker.register()
                startFrameLoop()
            }
        }

        private fun startFrameLoop() {
            if (isFrameLoopRunning) return
            isFrameLoopRunning = true
            Choreographer.getInstance().postFrameCallback(this)
        }

        private fun stopFrameLoop() {
            if (!isFrameLoopRunning) return
            isFrameLoopRunning = false
            Choreographer.getInstance().removeFrameCallback(this)
        }

        private fun drawFrame() {
            val holder = surfaceHolder ?: return
            if (!holder.surface.isValid || surfaceWidth <= 0 || surfaceHeight <= 0) return

            val (tiltX, tiltY) = if (isPausedForLowBattery) 0f to 0f else sensorTracker.step(0.11f)
            val wallSec = currentWallTimeSec()
            val touchSnapshot = if (config.touchRippleEnabled && !isPausedForLowBattery) {
                touchController.snapshot(wallSec)
            } else {
                null
            }

            var canvas: Canvas? = null
            try {
                canvas = holder.lockHardwareCanvas() ?: holder.lockCanvas()
                if (canvas != null) {
                    renderer.draw(
                        canvas = canvas,
                        width = surfaceWidth,
                        height = surfaceHeight,
                        style = config.style,
                        basePalette = cachedBasePalette,
                        tiltX = tiltX,
                        tiltY = tiltY,
                        parallaxDepth = config.parallaxDepth,
                        motionTimeSec = accumulatedMotionTimeSec,
                        colorTimeSec = accumulatedColorTimeSec,
                        wallTimeSec = wallSec,
                        homeScrollOffset = xScrollOffset,
                        touchSnapshot = touchSnapshot
                    )
                }
            } finally {
                if (canvas != null) {
                    try {
                        holder.unlockCanvasAndPost(canvas)
                    } catch (_: IllegalStateException) {
                        // Surface may have been torn down mid-frame
                    }
                }
            }
        }

        private fun currentWallTimeSec(): Float =
            (SystemClock.uptimeMillis() - startUptimeMs) / 1000f

        private fun refreshPalette() {
            cachedBasePalette = DynamicPaletteResolver.resolve(config, batteryPercent)
        }

        private fun readCurrentBatteryPercent(): Int {
            val bm = getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            val pct = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
            return if (pct in 0..100) pct else 85
        }

        private fun registerBatteryReceiver() {
            if (isBatteryReceiverRegistered) return
            registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            isBatteryReceiverRegistered = true
        }

        private fun unregisterBatteryReceiver() {
            if (!isBatteryReceiverRegistered) return
            try {
                unregisterReceiver(batteryReceiver)
            } catch (_: IllegalArgumentException) {
                // Already unregistered
            }
            isBatteryReceiverRegistered = false
        }
    }
}
