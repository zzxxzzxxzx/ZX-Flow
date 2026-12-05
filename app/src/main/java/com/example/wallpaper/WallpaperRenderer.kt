package com.example.wallpaper

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.core.graphics.ColorUtils
import com.example.data.BackgroundSurfaceMode
import com.example.data.WallpaperStyle
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Unified 15-style Canvas renderer shared between ZxFlowWallpaperService and
 * the in-app Jetpack Compose live preview for 1:1 visual parity.
 */
class WallpaperRenderer {

    private val scratch = RenderScratch()
    private val particleAndEnergy = ParticleAndEnergyRenderers()

    fun draw(
        canvas: Canvas,
        width: Int,
        height: Int,
        style: WallpaperStyle,
        basePalette: ResolvedPalette,
        tiltX: Float,
        tiltY: Float,
        parallaxDepth: Float,
        motionTimeSec: Float,
        colorTimeSec: Float,
        wallTimeSec: Float = motionTimeSec,
        homeScrollOffset: Float = 0f,
        touchSnapshot: TouchSnapshot? = null
    ) {
        if (width <= 0 || height <= 0) return

        val w = width.toFloat()
        val h = height.toFloat()
        val minDim = min(w, h)
        val palette = DynamicPaletteResolver.animateForFrame(basePalette, colorTimeSec)

        // 1. Background Surface Layer (Dark / AMOLED / Tinted Gradient)
        drawBackgroundSurface(canvas, w, h, palette, colorTimeSec)

        // Atmospheric spotlight reacting inversely to tilt (disabled in pure AMOLED)
        val maxShift = minDim * 0.13f * parallaxDepth
        val combinedTiltX = (tiltX + homeScrollOffset * 0.65f).coerceIn(-1.4f, 1.4f)
        if (palette.surfaceMode != BackgroundSurfaceMode.AMOLED) {
            val spotX = w * 0.5f - combinedTiltX * maxShift * 0.45f
            val spotY = h * 0.36f - tiltY * maxShift * 0.45f
            val spotRadius = minDim * 0.88f
            scratch.glowPaint.shader = RadialGradient(
                spotX, spotY, spotRadius,
                intArrayOf(
                    ColorUtils.setAlphaComponent(palette.secondary, scratch.scaledAlpha(46, palette)),
                    ColorUtils.setAlphaComponent(palette.primary, scratch.scaledAlpha(18, palette)),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(spotX, spotY, spotRadius, scratch.glowPaint)
            scratch.glowPaint.shader = null
        }

        val frame = FrameParams(
            w = w,
            h = h,
            minDim = minDim,
            palette = palette,
            tiltX = combinedTiltX,
            tiltY = tiltY,
            maxShift = maxShift,
            time = motionTimeSec,
            touch = touchSnapshot
        )

        // 2. Dispatch active style (all 15 styles)
        when (style) {
            WallpaperStyle.AURORA_FLOW -> OrganicAndGeometricRenderers.drawAuroraFlow(canvas, scratch, frame)
            WallpaperStyle.LAYERED_SINE_WAVES -> OrganicAndGeometricRenderers.drawLayeredSineWaves(canvas, scratch, frame)
            WallpaperStyle.LIQUID_BLOBS -> OrganicAndGeometricRenderers.drawLiquidBlobs(canvas, scratch, frame)
            WallpaperStyle.SILK_MESH -> OrganicAndGeometricRenderers.drawSilkMesh(canvas, scratch, frame)
            WallpaperStyle.FLOATING_MATERIAL_SHAPES -> OrganicAndGeometricRenderers.drawFloatingShapes(canvas, scratch, frame)
            WallpaperStyle.CONCENTRIC_ORBITS -> OrganicAndGeometricRenderers.drawConcentricOrbits(canvas, scratch, frame)
            WallpaperStyle.INTERACTIVE_DOT_MATRIX -> OrganicAndGeometricRenderers.drawDotMatrix(canvas, scratch, frame)
            WallpaperStyle.HEXAGON_GRID -> OrganicAndGeometricRenderers.drawHexagonGrid(canvas, scratch, frame)
            WallpaperStyle.ISOMETRIC_TILES -> OrganicAndGeometricRenderers.drawIsometricTiles(canvas, scratch, frame)
            WallpaperStyle.GLOWING_STARFIELD -> particleAndEnergy.drawGlowingStarfield(canvas, scratch, frame)
            WallpaperStyle.FIREFLY_DRIFT -> particleAndEnergy.drawFireflyDrift(canvas, scratch, frame)
            WallpaperStyle.MINIMAL_RAIN -> particleAndEnergy.drawMinimalRain(canvas, scratch, frame)
            WallpaperStyle.NEON_PULSE_RINGS -> particleAndEnergy.drawNeonPulseRings(canvas, scratch, frame)
            WallpaperStyle.PRISM_BEAMS -> particleAndEnergy.drawPrismBeams(canvas, scratch, frame)
            WallpaperStyle.TOPOGRAPHIC_CONTOUR -> particleAndEnergy.drawTopographicContour(canvas, scratch, frame)
        }

        // 3. Touch Ripple Waves
        if (touchSnapshot != null && touchSnapshot.ripples.isNotEmpty()) {
            scratch.drawTouchRipples(canvas, minDim, palette, wallTimeSec, touchSnapshot.ripples)
        }
    }

    private fun drawBackgroundSurface(
        canvas: Canvas,
        w: Float,
        h: Float,
        palette: ResolvedPalette,
        colorTimeSec: Float
    ) {
        when (palette.surfaceMode) {
            BackgroundSurfaceMode.AMOLED -> {
                scratch.bgPaint.shader = null
                scratch.bgPaint.color = Color.BLACK
                canvas.drawRect(0f, 0f, w, h, scratch.bgPaint)
            }

            BackgroundSurfaceMode.DARK -> {
                val rad = Math.toRadians(palette.gradientAngleDeg.toDouble())
                val dx = cos(rad).toFloat() * w * 0.5f
                val dy = sin(rad).toFloat() * h * 0.5f
                scratch.bgPaint.shader = LinearGradient(
                    w * 0.5f - dx, h * 0.5f - dy,
                    w * 0.5f + dx, h * 0.5f + dy,
                    palette.backgroundTop,
                    palette.backgroundBottom,
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, scratch.bgPaint)
            }

            BackgroundSurfaceMode.TINTED -> {
                val dark1 = ColorUtils.blendARGB(Color.rgb(8, 10, 18), palette.primary, 0.34f)
                val dark2 = ColorUtils.blendARGB(Color.rgb(8, 10, 18), palette.secondary, 0.36f)
                val dark3 = ColorUtils.blendARGB(Color.rgb(8, 10, 18), palette.tertiary, 0.32f)
                val stops = if (palette.useThreeStops) {
                    intArrayOf(dark1, dark2, dark3, dark1)
                } else {
                    intArrayOf(dark1, dark2, dark1)
                }
                scratch.bgPaint.shader = scratch.buildGradientShader(
                    cx = w * 0.5f,
                    cy = h * 0.5f,
                    halfW = w * 0.65f,
                    halfH = h * 0.65f,
                    radius = max(w, h) * 0.78f,
                    colors = stops,
                    type = palette.gradientType,
                    angleDeg = palette.gradientAngleDeg,
                    timeSec = colorTimeSec,
                    animatedFlow = scratch.isFlowAnimated(palette)
                )
                canvas.drawRect(0f, 0f, w, h, scratch.bgPaint)
            }
        }
        scratch.bgPaint.shader = null
    }
}
