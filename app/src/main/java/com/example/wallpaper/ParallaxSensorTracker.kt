package com.example.wallpaper

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.atan2
import kotlin.math.sqrt

/**
 * Tracks device tilt using TYPE_ROTATION_VECTOR (with accelerometer fallback)
 * and provides smooth Lerp-filtered normalized parallax coordinates (-1f..1f).
 */
class ParallaxSensorTracker(context: Context) : SensorEventListener {

    private val sensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    private val rotationSensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)

    private val accelSensor: Sensor? =
        if (rotationSensor == null) sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) else null

    private val rotationMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)

    private var hasBaseline = false
    private var baselinePitch = 0f
    private var baselineRoll = 0f

    private var targetX = 0f
    private var targetY = 0f
    private var currentX = 0f
    private var currentY = 0f

    private var isRegistered = false

    val hasHardwareSensor: Boolean
        get() = rotationSensor != null || accelSensor != null

    fun register() {
        if (isRegistered) return
        val sm = sensorManager ?: return
        val sensor = rotationSensor ?: accelSensor ?: return
        hasBaseline = false
        sm.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
        isRegistered = true
    }

    fun unregister() {
        if (!isRegistered) return
        sensorManager?.unregisterListener(this)
        isRegistered = false
    }

    fun recenter() {
        hasBaseline = false
    }

    /**
     * Advances low-pass linear interpolation toward latest sensor target.
     * Call once per frame on the render thread.
     */
    fun step(smoothingAlpha: Float = 0.12f): Pair<Float, Float> {
        val alpha = smoothingAlpha.coerceIn(0.02f, 0.5f)
        currentX += (targetX - currentX) * alpha
        currentY += (targetY - currentY) * alpha
        return currentX to currentY
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR,
            Sensor.TYPE_GAME_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                SensorManager.getOrientation(rotationMatrix, orientationAngles)
                val pitch = orientationAngles[1] // radians (-pi/2..pi/2)
                val roll = orientationAngles[2]  // radians (-pi..pi)
                updateAngles(roll, pitch)
            }

            Sensor.TYPE_ACCELEROMETER -> {
                val ax = event.values[0]
                val ay = event.values[1]
                val az = event.values[2]
                val roll = atan2(-ax, sqrt(ay * ay + az * az))
                val pitch = atan2(ay, sqrt(ax * ax + az * az))
                updateAngles(roll, pitch)
            }
        }
    }

    private fun updateAngles(rollRad: Float, pitchRad: Float) {
        if (!hasBaseline) {
            baselineRoll = rollRad
            baselinePitch = pitchRad
            hasBaseline = true
        } else {
            // Very gentle adaptive baseline drift so natural posture changes re-center smoothly
            val driftRate = 0.008f
            baselineRoll += (rollRad - baselineRoll) * driftRate
            baselinePitch += (pitchRad - baselinePitch) * driftRate
        }

        val maxTiltRad = 0.45f // ~26 degrees full deflection
        val deltaX = ((rollRad - baselineRoll) / maxTiltRad).coerceIn(-1f, 1f)
        val deltaY = ((pitchRad - baselinePitch) / maxTiltRad).coerceIn(-1f, 1f)

        // Low-pass filter on incoming target to reject micro-jitter
        val sensorFilter = 0.25f
        targetX += (deltaX - targetX) * sensorFilter
        targetY += (deltaY - targetY) * sensorFilter
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
