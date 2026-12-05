package com.example.wallpaper

import com.example.data.BackgroundSurfaceMode
import com.example.data.ColorAnimationMode
import com.example.data.ColorPresets
import com.example.data.GradientType
import com.example.data.WallpaperConfig
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

data class ResolvedPalette(
    val backgroundTop: Int,
    val backgroundBottom: Int,
    val primary: Int,
    val secondary: Int,
    val tertiary: Int,
    val highlight: Int,
    val surfaceMode: BackgroundSurfaceMode,
    val gradientType: GradientType,
    val gradientAngleDeg: Float,
    val colorAnimationMode: ColorAnimationMode,
    val useThreeStops: Boolean,
    val pulseGlowMultiplier: Float = 1.0f,
    val statusLabel: String
)

object DynamicPaletteResolver {

    private const val COLOR_BLACK = 0xFF000000.toInt()
    private const val COLOR_WHITE = 0xFFFFFFFF.toInt()

    fun currentHourFraction(): Float {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60f
    }

    fun resolve(
        config: WallpaperConfig,
        batteryPercent: Int,
        hourFraction: Float = currentHourFraction()
    ): ResolvedPalette {
        val clampedBattery = batteryPercent.coerceIn(0, 100)

        val (primary, secondary, tertiary, sourceLabel) = when {
            config.colorAnimationMode == ColorAnimationMode.DYNAMIC_REACTIVE -> {
                val b = batteryColors(clampedBattery)
                val t = timeOfDayColors(hourFraction)
                val timeWeight = if (clampedBattery <= 25) 0.16f else 0.36f
                Quad(
                    blendArgb(b.first, t.first, timeWeight),
                    blendArgb(b.second, t.second, timeWeight),
                    blendArgb(b.third, t.third, timeWeight),
                    "Battery $clampedBattery% · ${timePhaseShort(hourFraction)}"
                )
            }

            config.useCustomGradient -> {
                val gc = config.gradientConfig
                val third = if (gc.useThreeStops) gc.accentArgb.toInt() else gc.primaryArgb.toInt()
                Quad(
                    gc.primaryArgb.toInt(),
                    gc.secondaryArgb.toInt(),
                    third,
                    "${gc.type.label} ${gc.angleDegrees.roundToInt()}°"
                )
            }

            else -> {
                val preset = ColorPresets.findById(config.presetId)
                Quad(
                    preset.primaryArgb.toInt(),
                    preset.secondaryArgb.toInt(),
                    preset.tertiaryArgb.toInt(),
                    preset.name
                )
            }
        }

        val highlight = blendArgb(primary, COLOR_WHITE, 0.46f)
        val (bgTop, bgBottom) = computeBackground(config.backgroundSurfaceMode, primary, secondary)

        return ResolvedPalette(
            backgroundTop = bgTop,
            backgroundBottom = bgBottom,
            primary = primary,
            secondary = secondary,
            tertiary = tertiary,
            highlight = highlight,
            surfaceMode = config.backgroundSurfaceMode,
            gradientType = if (config.useCustomGradient) config.gradientConfig.type else GradientType.LINEAR,
            gradientAngleDeg = config.gradientConfig.angleDegrees,
            colorAnimationMode = config.colorAnimationMode,
            useThreeStops = if (config.useCustomGradient) config.gradientConfig.useThreeStops else true,
            pulseGlowMultiplier = 1.0f,
            statusLabel = sourceLabel
        )
    }

    /**
     * Applies per-frame color animation transforms (Color Flow hue/angle drift or Slow Pulse breathing).
     */
    fun animateForFrame(base: ResolvedPalette, colorTimeSec: Float): ResolvedPalette {
        return when (base.colorAnimationMode) {
            ColorAnimationMode.STATIC,
            ColorAnimationMode.DYNAMIC_REACTIVE -> base

            ColorAnimationMode.COLOR_FLOW -> {
                val hueShift = (colorTimeSec * 18f) % 360f
                val p = shiftHue(base.primary, hueShift)
                val s = shiftHue(base.secondary, hueShift * 0.85f)
                val t = shiftHue(base.tertiary, hueShift * 1.1f)
                val (bgTop, bgBottom) = computeBackground(base.surfaceMode, p, s)
                base.copy(
                    backgroundTop = bgTop,
                    backgroundBottom = bgBottom,
                    primary = p,
                    secondary = s,
                    tertiary = t,
                    highlight = blendArgb(p, COLOR_WHITE, 0.46f),
                    gradientAngleDeg = (base.gradientAngleDeg + colorTimeSec * 24f) % 360f
                )
            }

            ColorAnimationMode.SLOW_PULSE -> {
                // Smooth sine breathing between 0.78 and 1.18
                val breath = 0.5f + 0.5f * sin(colorTimeSec * 1.15f)
                val glowMul = 0.78f + breath * 0.40f
                val p = scaleBrightness(base.primary, 0.82f + breath * 0.28f)
                val s = scaleBrightness(base.secondary, 0.80f + breath * 0.28f)
                val t = scaleBrightness(base.tertiary, 0.84f + breath * 0.26f)
                val (bgTop, bgBottom) = computeBackground(base.surfaceMode, p, s)
                base.copy(
                    backgroundTop = bgTop,
                    backgroundBottom = bgBottom,
                    primary = p,
                    secondary = s,
                    tertiary = t,
                    highlight = blendArgb(p, COLOR_WHITE, 0.35f + breath * 0.22f),
                    pulseGlowMultiplier = glowMul
                )
            }
        }
    }

    private fun computeBackground(
        mode: BackgroundSurfaceMode,
        primary: Int,
        secondary: Int
    ): Pair<Int, Int> = when (mode) {
        BackgroundSurfaceMode.AMOLED -> COLOR_BLACK to COLOR_BLACK
        BackgroundSurfaceMode.DARK -> {
            blendArgb(rgb(9, 13, 24), secondary, 0.14f) to
                blendArgb(rgb(14, 20, 36), primary, 0.18f)
        }
        BackgroundSurfaceMode.TINTED -> {
            blendArgb(rgb(8, 10, 18), primary, 0.34f) to
                blendArgb(rgb(8, 10, 18), secondary, 0.38f)
        }
    }

    private fun batteryColors(battery: Int): Triple<Int, Int, Int> {
        val low = Triple(rgb(255, 82, 82), rgb(255, 145, 0), rgb(255, 196, 0))
        val warm = Triple(rgb(255, 179, 0), rgb(255, 110, 64), rgb(255, 213, 79))
        val cool = Triple(rgb(68, 138, 255), rgb(124, 77, 255), rgb(24, 255, 255))
        val high = Triple(rgb(0, 229, 255), rgb(41, 98, 255), rgb(0, 230, 118))

        return when {
            battery <= 20 -> blendTriples(low, warm, (battery / 20f) * 0.45f)
            battery <= 50 -> blendTriples(warm, cool, (battery - 20f) / 30f)
            battery <= 80 -> blendTriples(cool, high, (battery - 50f) / 30f)
            else -> blendTriples(high, Triple(rgb(0, 245, 255), rgb(61, 90, 254), rgb(100, 255, 218)), (battery - 80f) / 20f)
        }
    }

    private fun timeOfDayColors(hour: Float): Triple<Int, Int, Int> {
        val h = ((hour % 24f) + 24f) % 24f
        val dawn = Triple(rgb(255, 138, 101), rgb(171, 71, 188), rgb(79, 195, 247))
        val day = Triple(rgb(0, 229, 255), rgb(41, 121, 255), rgb(0, 230, 118))
        val dusk = Triple(rgb(255, 171, 64), rgb(255, 64, 129), rgb(124, 77, 255))
        val night = Triple(rgb(83, 109, 254), rgb(49, 27, 146), rgb(24, 255, 255))

        return when {
            h < 5f -> night
            h < 8f -> blendTriples(night, dawn, (h - 5f) / 3f)
            h < 11f -> blendTriples(dawn, day, (h - 8f) / 3f)
            h < 17f -> day
            h < 20f -> blendTriples(day, dusk, (h - 17f) / 3f)
            h < 22f -> blendTriples(dusk, night, (h - 20f) / 2f)
            else -> night
        }
    }

    private fun blendTriples(
        a: Triple<Int, Int, Int>,
        b: Triple<Int, Int, Int>,
        ratio: Float
    ): Triple<Int, Int, Int> {
        val f = ratio.coerceIn(0f, 1f)
        return Triple(
            blendArgb(a.first, b.first, f),
            blendArgb(a.second, b.second, f),
            blendArgb(a.third, b.third, f)
        )
    }

    private fun timePhaseShort(hour: Float): String {
        val h = ((hour % 24f) + 24f) % 24f
        return when {
            h < 5f || h >= 21f -> "Night"
            h < 9f -> "Dawn"
            h < 17f -> "Day"
            else -> "Dusk"
        }
    }

    fun rgb(r: Int, g: Int, b: Int): Int =
        (0xFF shl 24) or ((r and 0xFF) shl 16) or ((g and 0xFF) shl 8) or (b and 0xFF)

    fun blendArgb(color1: Int, color2: Int, ratio: Float): Int {
        val t = ratio.coerceIn(0f, 1f)
        val inv = 1f - t
        val a = (((color1 ushr 24) and 0xFF) * inv + ((color2 ushr 24) and 0xFF) * t).roundToInt()
        val r = (((color1 ushr 16) and 0xFF) * inv + ((color2 ushr 16) and 0xFF) * t).roundToInt()
        val g = (((color1 ushr 8) and 0xFF) * inv + ((color2 ushr 8) and 0xFF) * t).roundToInt()
        val b = ((color1 and 0xFF) * inv + (color2 and 0xFF) * t).roundToInt()
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }

    fun shiftHue(argb: Int, deltaDeg: Float): Int {
        val a = (argb ushr 24) and 0xFF
        val r = ((argb ushr 16) and 0xFF) / 255f
        val g = ((argb ushr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f

        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        val delta = maxC - minC

        if (delta < 0.001f) return argb

        var h = when (maxC) {
            r -> 60f * (((g - b) / delta) % 6f)
            g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }
        if (h < 0f) h += 360f

        val s = if (maxC == 0f) 0f else delta / maxC
        val v = maxC
        val newH = ((h + deltaDeg) % 360f + 360f) % 360f
        return hsvToArgb(a, newH, s, v)
    }

    fun scaleBrightness(argb: Int, factor: Float): Int {
        val a = (argb ushr 24) and 0xFF
        val r = (((argb ushr 16) and 0xFF) * factor).roundToInt().coerceIn(0, 255)
        val g = (((argb ushr 8) and 0xFF) * factor).roundToInt().coerceIn(0, 255)
        val b = ((argb and 0xFF) * factor).roundToInt().coerceIn(0, 255)
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun hsvToArgb(alpha: Int, hue: Float, sat: Float, value: Float): Int {
        val c = value * sat
        val x = c * (1f - abs((hue / 60f) % 2f - 1f))
        val m = value - c
        val (rf, gf, bf) = when {
            hue < 60f -> Triple(c, x, 0f)
            hue < 120f -> Triple(x, c, 0f)
            hue < 180f -> Triple(0f, c, x)
            hue < 240f -> Triple(0f, x, c)
            hue < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        val r = ((rf + m) * 255f).roundToInt().coerceIn(0, 255)
        val g = ((gf + m) * 255f).roundToInt().coerceIn(0, 255)
        val b = ((bf + m) * 255f).roundToInt().coerceIn(0, 255)
        return (alpha shl 24) or (r shl 16) or (g shl 8) or b
    }

    private data class Quad<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D
    )
}
