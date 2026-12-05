package com.example.wallpaper

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import androidx.core.graphics.ColorUtils
import com.example.data.ColorAnimationMode
import com.example.data.GradientType
import kotlin.math.cos
import kotlin.math.sin

/**
 * Reusable zero-allocation drawing primitives shared across all 15 style renderers.
 */
internal class RenderScratch {
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    val ripplePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    val pathA = Path()
    val pathB = Path()
    val rectF = RectF()
    val matrix = Matrix()

    fun clearShaders() {
        bgPaint.shader = null
        glowPaint.shader = null
        fillPaint.shader = null
        strokePaint.shader = null
        linePaint.shader = null
    }

    fun pickColor(palette: ResolvedPalette, slot: Int): Int = when (slot % 3) {
        0 -> palette.primary
        1 -> palette.secondary
        else -> palette.tertiary
    }

    fun scaledAlpha(baseAlpha: Int, palette: ResolvedPalette): Int =
        (baseAlpha * palette.pulseGlowMultiplier).toInt().coerceIn(0, 255)

    fun buildGradientShader(
        cx: Float,
        cy: Float,
        halfW: Float,
        halfH: Float,
        radius: Float,
        colors: IntArray,
        type: GradientType,
        angleDeg: Float,
        timeSec: Float,
        animatedFlow: Boolean
    ): Shader {
        return when (type) {
            GradientType.LINEAR -> {
                val rad = Math.toRadians(angleDeg.toDouble())
                val dx = cos(rad).toFloat() * halfW
                val dy = sin(rad).toFloat() * halfH
                LinearGradient(
                    cx - dx, cy - dy,
                    cx + dx, cy + dy,
                    colors,
                    null,
                    Shader.TileMode.CLAMP
                )
            }

            GradientType.RADIAL -> {
                val drift = if (animatedFlow) radius * 0.14f else 0f
                val gx = cx + cos(timeSec * 0.8f) * drift
                val gy = cy + sin(timeSec * 0.7f) * drift
                RadialGradient(
                    gx, gy,
                    radius.coerceAtLeast(1f),
                    colors,
                    null,
                    Shader.TileMode.CLAMP
                )
            }

            GradientType.SWEEP -> {
                val sweep = SweepGradient(cx, cy, colors, null)
                matrix.reset()
                matrix.setRotate(angleDeg, cx, cy)
                sweep.setLocalMatrix(matrix)
                sweep
            }
        }
    }

    fun drawTouchRipples(
        canvas: Canvas,
        minDim: Float,
        palette: ResolvedPalette,
        wallTimeSec: Float,
        ripples: List<TouchRipple>
    ) {
        for (ripple in ripples) {
            val age = wallTimeSec - ripple.startTimeSec
            if (age !in 0f..TouchInteractionController.RIPPLE_DURATION_SEC) continue
            val progress = (age / TouchInteractionController.RIPPLE_DURATION_SEC).coerceIn(0f, 1f)
            val eased = 1f - (1f - progress) * (1f - progress)
            val radius = minDim * (0.04f + eased * 0.36f)
            val alpha = ((1f - progress) * 200f).toInt().coerceIn(0, 200)

            ripplePaint.strokeWidth = ((1f - progress) * 4.5f + 1.2f) * (minDim / 420f).coerceAtLeast(1f)
            ripplePaint.color = ColorUtils.setAlphaComponent(palette.highlight, alpha)
            canvas.drawCircle(ripple.x, ripple.y, radius, ripplePaint)

            if (progress < 0.7f) {
                val innerAlpha = ((0.7f - progress) * 145f).toInt().coerceIn(0, 145)
                ripplePaint.strokeWidth = 2f
                ripplePaint.color = ColorUtils.setAlphaComponent(palette.primary, innerAlpha)
                canvas.drawCircle(ripple.x, ripple.y, radius * 0.62f, ripplePaint)
            }
        }
    }

    fun isFlowAnimated(palette: ResolvedPalette): Boolean =
        palette.colorAnimationMode == ColorAnimationMode.COLOR_FLOW
}

internal data class FrameParams(
    val w: Float,
    val h: Float,
    val minDim: Float,
    val palette: ResolvedPalette,
    val tiltX: Float,
    val tiltY: Float,
    val maxShift: Float,
    val time: Float,
    val touch: TouchSnapshot?
)
