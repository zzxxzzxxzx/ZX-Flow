package com.example.wallpaper

import android.view.MotionEvent
import kotlin.math.hypot

data class TouchRipple(
    val x: Float,
    val y: Float,
    val startTimeSec: Float
)

data class TouchSnapshot(
    val pointerX: Float,
    val pointerY: Float,
    val pointerStrength: Float,
    val ripples: List<TouchRipple>
)

/**
 * Tracks active pointer repulsion/attraction and expanding tap ripples
 * for both WallpaperService.Engine.onTouchEvent and the in-app Compose preview.
 */
class TouchInteractionController {

    private val activeRipples = ArrayList<TouchRipple>(8)
    private var pointerX = 0f
    private var pointerY = 0f
    private var isDown = false
    private var lastTouchTimeSec = -10f
    private var lastRippleX = 0f
    private var lastRippleY = 0f
    private var lastRippleTimeSec = -10f

    @Synchronized
    fun onMotionEvent(event: MotionEvent, timeSec: Float) {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN,
            MotionEvent.ACTION_POINTER_DOWN -> {
                pointerX = event.x
                pointerY = event.y
                isDown = true
                lastTouchTimeSec = timeSec
                spawnRipple(event.x, event.y, timeSec)
            }

            MotionEvent.ACTION_MOVE -> {
                pointerX = event.x
                pointerY = event.y
                isDown = true
                lastTouchTimeSec = timeSec
                val dist = hypot(event.x - lastRippleX, event.y - lastRippleY)
                if (dist > 85f && (timeSec - lastRippleTimeSec) > 0.16f) {
                    spawnRipple(event.x, event.y, timeSec)
                }
            }

            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL -> {
                pointerX = event.x
                pointerY = event.y
                isDown = false
                lastTouchTimeSec = timeSec
            }
        }
    }

    @Synchronized
    fun onPointerDown(x: Float, y: Float, timeSec: Float) {
        pointerX = x
        pointerY = y
        isDown = true
        lastTouchTimeSec = timeSec
        spawnRipple(x, y, timeSec)
    }

    @Synchronized
    fun onPointerMove(x: Float, y: Float, timeSec: Float) {
        pointerX = x
        pointerY = y
        isDown = true
        lastTouchTimeSec = timeSec
        val dist = hypot(x - lastRippleX, y - lastRippleY)
        if (dist > 65f && (timeSec - lastRippleTimeSec) > 0.16f) {
            spawnRipple(x, y, timeSec)
        }
    }

    @Synchronized
    fun onPointerUp(timeSec: Float) {
        isDown = false
        lastTouchTimeSec = timeSec
    }

    @Synchronized
    fun snapshot(timeSec: Float): TouchSnapshot {
        activeRipples.removeAll { (timeSec - it.startTimeSec) > RIPPLE_DURATION_SEC }
        val strength = if (isDown) {
            1f
        } else {
            val elapsed = timeSec - lastTouchTimeSec
            if (elapsed in 0f..DECAY_DURATION_SEC) {
                1f - (elapsed / DECAY_DURATION_SEC)
            } else {
                0f
            }
        }
        return TouchSnapshot(
            pointerX = pointerX,
            pointerY = pointerY,
            pointerStrength = strength,
            ripples = activeRipples.toList()
        )
    }

    private fun spawnRipple(x: Float, y: Float, timeSec: Float) {
        if (activeRipples.size >= MAX_RIPPLES) {
            activeRipples.removeAt(0)
        }
        activeRipples.add(TouchRipple(x, y, timeSec))
        lastRippleX = x
        lastRippleY = y
        lastRippleTimeSec = timeSec
    }

    companion object {
        const val RIPPLE_DURATION_SEC = 1.15f
        private const val DECAY_DURATION_SEC = 0.55f
        private const val MAX_RIPPLES = 6
    }
}
