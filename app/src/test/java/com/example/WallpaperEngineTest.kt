package com.example

import com.example.data.BackgroundSurfaceMode
import com.example.data.ColorAnimationMode
import com.example.data.ColorPresets
import com.example.data.GradientConfig
import com.example.data.GradientType
import com.example.data.PresetToneGroup
import com.example.data.StyleCategory
import com.example.data.WallpaperConfig
import com.example.data.WallpaperStyle
import com.example.wallpaper.DynamicPaletteResolver
import com.example.wallpaper.TouchInteractionController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperEngineTest {

    @Test
    fun `all fifteen styles across four categories round-trip cleanly`() {
        assertEquals(15, WallpaperStyle.entries.size)
        assertEquals(4, WallpaperStyle.entries.count { it.category == StyleCategory.ORGANIC_FLOW })
        assertEquals(5, WallpaperStyle.entries.count { it.category == StyleCategory.GEOMETRIC_M3 })
        assertEquals(3, WallpaperStyle.entries.count { it.category == StyleCategory.PARTICLES_DEPTH })
        assertEquals(3, WallpaperStyle.entries.count { it.category == StyleCategory.OPTICAL_ENERGY })

        WallpaperStyle.entries.forEach { style ->
            assertEquals(style, WallpaperStyle.fromId(style.id))
        }
    }

    @Test
    fun `all sixteen presets grouped evenly into four tone families`() {
        assertEquals(16, ColorPresets.all.size)
        PresetToneGroup.entries.forEach { group ->
            assertEquals(4, ColorPresets.byGroup(group).size)
        }
    }

    @Test
    fun `dynamic reactive mode shifts colors by battery level`() {
        val config = WallpaperConfig(colorAnimationMode = ColorAnimationMode.DYNAMIC_REACTIVE)
        val low = DynamicPaletteResolver.resolve(config, batteryPercent = 10, hourFraction = 12f)
        val high = DynamicPaletteResolver.resolve(config, batteryPercent = 95, hourFraction = 12f)

        assertNotEquals(low.primary, high.primary)
        val lowRed = (low.primary shr 16) and 0xFF
        val lowBlue = low.primary and 0xFF
        assertTrue(lowRed > lowBlue)

        val highRed = (high.primary shr 16) and 0xFF
        val highBlue = high.primary and 0xFF
        assertTrue(highBlue > highRed)
    }

    @Test
    fun `color flow shifts hue and gradient angle over time`() {
        val base = DynamicPaletteResolver.resolve(
            WallpaperConfig(
                useCustomGradient = true,
                gradientConfig = GradientConfig(type = GradientType.SWEEP, angleDegrees = 30f),
                colorAnimationMode = ColorAnimationMode.COLOR_FLOW
            ),
            batteryPercent = 80
        )
        val frame0 = DynamicPaletteResolver.animateForFrame(base, colorTimeSec = 0f)
        val frameLater = DynamicPaletteResolver.animateForFrame(base, colorTimeSec = 4.0f)

        assertNotEquals(frame0.primary, frameLater.primary)
        assertNotEquals(frame0.gradientAngleDeg, frameLater.gradientAngleDeg, 0.1f)
    }

    @Test
    fun `slow pulse modulates brightness smoothly without changing static baseline`() {
        val base = DynamicPaletteResolver.resolve(
            WallpaperConfig(
                presetId = ColorPresets.NeonTokyo.id,
                colorAnimationMode = ColorAnimationMode.SLOW_PULSE
            ),
            batteryPercent = 80
        )
        val minBreath = DynamicPaletteResolver.animateForFrame(base, colorTimeSec = 4.1f)
        val maxBreath = DynamicPaletteResolver.animateForFrame(base, colorTimeSec = 1.36f)
        assertNotEquals(minBreath.pulseGlowMultiplier, maxBreath.pulseGlowMultiplier, 0.05f)
    }

    @Test
    fun `amoled surface mode renders pure black background`() {
        val amoled = DynamicPaletteResolver.resolve(
            WallpaperConfig(backgroundSurfaceMode = BackgroundSurfaceMode.AMOLED),
            batteryPercent = 80
        )
        val blackArgb = 0xFF000000.toInt()
        assertEquals(blackArgb, amoled.backgroundTop)
        assertEquals(blackArgb, amoled.backgroundBottom)
    }

    @Test
    fun `touch controller spawns and expires ripples`() {
        val controller = TouchInteractionController()
        controller.onPointerDown(100f, 200f, timeSec = 0.5f)
        assertEquals(1, controller.snapshot(0.6f).ripples.size)

        controller.onPointerUp(0.7f)
        assertTrue(controller.snapshot(2.5f).ripples.isEmpty())
    }
}
