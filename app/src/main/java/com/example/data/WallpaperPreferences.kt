package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private const val DATASTORE_NAME = "zx_flow_preferences"

val Context.wallpaperDataStore: DataStore<Preferences> by preferencesDataStore(name = DATASTORE_NAME)

class WallpaperPreferencesRepository(private val context: Context) {

    private object Keys {
        val VISUAL_STYLE = stringPreferencesKey("visual_style")
        val PRESET_ID = stringPreferencesKey("preset_id")
        val USE_CUSTOM_GRADIENT = booleanPreferencesKey("use_custom_gradient")

        val GRADIENT_TYPE = stringPreferencesKey("gradient_type")
        val GRADIENT_PRIMARY = longPreferencesKey("gradient_primary_argb")
        val GRADIENT_SECONDARY = longPreferencesKey("gradient_secondary_argb")
        val GRADIENT_ACCENT = longPreferencesKey("gradient_accent_argb")
        val GRADIENT_THREE_STOPS = booleanPreferencesKey("gradient_three_stops")
        val GRADIENT_ANGLE = floatPreferencesKey("gradient_angle_deg")

        val SURFACE_MODE = stringPreferencesKey("background_surface_mode")
        val COLOR_ANIMATION_MODE = stringPreferencesKey("color_animation_mode")
        val COLOR_SPEED = floatPreferencesKey("color_speed")
        val PARALLAX_DEPTH = floatPreferencesKey("parallax_depth")
        val MOTION_SPEED = floatPreferencesKey("motion_speed")
        val TOUCH_RIPPLE = booleanPreferencesKey("touch_ripple_enabled")

        val TARGET_FPS = intPreferencesKey("target_fps")
        val AUTO_PAUSE_LOW_BATTERY = booleanPreferencesKey("auto_pause_low_battery")
        val APP_THEME_MODE = stringPreferencesKey("app_theme_mode")
    }

    val configFlow: Flow<WallpaperConfig> = context.wallpaperDataStore.data.map { prefs ->
        WallpaperConfig(
            style = WallpaperStyle.fromId(prefs[Keys.VISUAL_STYLE]),
            presetId = ColorPresets.findById(prefs[Keys.PRESET_ID]).id,
            useCustomGradient = prefs[Keys.USE_CUSTOM_GRADIENT] ?: false,
            gradientConfig = GradientConfig(
                type = GradientType.fromId(prefs[Keys.GRADIENT_TYPE]),
                primaryArgb = prefs[Keys.GRADIENT_PRIMARY] ?: 0xFF00E5FF,
                secondaryArgb = prefs[Keys.GRADIENT_SECONDARY] ?: 0xFF536DFE,
                accentArgb = prefs[Keys.GRADIENT_ACCENT] ?: 0xFFFF6E40,
                useThreeStops = prefs[Keys.GRADIENT_THREE_STOPS] ?: true,
                angleDegrees = (prefs[Keys.GRADIENT_ANGLE] ?: 45f).coerceIn(0f, 360f)
            ),
            backgroundSurfaceMode = BackgroundSurfaceMode.fromId(prefs[Keys.SURFACE_MODE]),
            colorAnimationMode = ColorAnimationMode.fromId(prefs[Keys.COLOR_ANIMATION_MODE]),
            colorSpeed = (prefs[Keys.COLOR_SPEED] ?: 1.0f).coerceIn(0.2f, 2.5f),
            parallaxDepth = (prefs[Keys.PARALLAX_DEPTH] ?: 1.0f).coerceIn(0f, 2.0f),
            motionSpeed = (prefs[Keys.MOTION_SPEED] ?: 1.0f).coerceIn(0.2f, 2.5f),
            touchRippleEnabled = prefs[Keys.TOUCH_RIPPLE] ?: true,
            targetFps = if (prefs[Keys.TARGET_FPS] == 30) 30 else 60,
            autoPauseLowBattery = prefs[Keys.AUTO_PAUSE_LOW_BATTERY] ?: true,
            appThemeMode = AppThemeMode.fromId(prefs[Keys.APP_THEME_MODE])
        )
    }

    suspend fun setVisualStyle(style: WallpaperStyle) {
        context.wallpaperDataStore.edit { it[Keys.VISUAL_STYLE] = style.id }
    }

    suspend fun selectPreset(preset: ColorPreset) {
        context.wallpaperDataStore.edit {
            it[Keys.PRESET_ID] = preset.id
            it[Keys.USE_CUSTOM_GRADIENT] = false
        }
    }

    suspend fun setUseCustomGradient(enabled: Boolean) {
        context.wallpaperDataStore.edit { it[Keys.USE_CUSTOM_GRADIENT] = enabled }
    }

    suspend fun setGradientType(type: GradientType) {
        context.wallpaperDataStore.edit {
            it[Keys.GRADIENT_TYPE] = type.id
            it[Keys.USE_CUSTOM_GRADIENT] = true
        }
    }

    suspend fun setGradientStopColor(stopIndex: Int, argb: Long) {
        context.wallpaperDataStore.edit { prefs ->
            when (stopIndex) {
                0 -> prefs[Keys.GRADIENT_PRIMARY] = argb
                1 -> prefs[Keys.GRADIENT_SECONDARY] = argb
                else -> prefs[Keys.GRADIENT_ACCENT] = argb
            }
            prefs[Keys.USE_CUSTOM_GRADIENT] = true
        }
    }

    suspend fun setGradientThreeStops(enabled: Boolean) {
        context.wallpaperDataStore.edit {
            it[Keys.GRADIENT_THREE_STOPS] = enabled
            it[Keys.USE_CUSTOM_GRADIENT] = true
        }
    }

    suspend fun setGradientAngle(angleDegrees: Float) {
        context.wallpaperDataStore.edit {
            it[Keys.GRADIENT_ANGLE] = angleDegrees.coerceIn(0f, 360f)
            it[Keys.USE_CUSTOM_GRADIENT] = true
        }
    }

    suspend fun setBackgroundSurfaceMode(mode: BackgroundSurfaceMode) {
        context.wallpaperDataStore.edit { it[Keys.SURFACE_MODE] = mode.id }
    }

    suspend fun setColorAnimationMode(mode: ColorAnimationMode) {
        context.wallpaperDataStore.edit { it[Keys.COLOR_ANIMATION_MODE] = mode.id }
    }

    suspend fun setColorSpeed(speed: Float) {
        context.wallpaperDataStore.edit { it[Keys.COLOR_SPEED] = speed.coerceIn(0.2f, 2.5f) }
    }

    suspend fun setParallaxDepth(depth: Float) {
        context.wallpaperDataStore.edit { it[Keys.PARALLAX_DEPTH] = depth.coerceIn(0f, 2.0f) }
    }

    suspend fun setMotionSpeed(speed: Float) {
        context.wallpaperDataStore.edit { it[Keys.MOTION_SPEED] = speed.coerceIn(0.2f, 2.5f) }
    }

    suspend fun setTouchRippleEnabled(enabled: Boolean) {
        context.wallpaperDataStore.edit { it[Keys.TOUCH_RIPPLE] = enabled }
    }

    suspend fun setTargetFps(fps: Int) {
        context.wallpaperDataStore.edit { it[Keys.TARGET_FPS] = if (fps <= 30) 30 else 60 }
    }

    suspend fun setAutoPauseLowBattery(enabled: Boolean) {
        context.wallpaperDataStore.edit { it[Keys.AUTO_PAUSE_LOW_BATTERY] = enabled }
    }

    suspend fun setAppThemeMode(mode: AppThemeMode) {
        context.wallpaperDataStore.edit { it[Keys.APP_THEME_MODE] = mode.id }
    }

    suspend fun applyRandom(
        style: WallpaperStyle,
        preset: ColorPreset,
        colorMode: ColorAnimationMode,
        surfaceMode: BackgroundSurfaceMode
    ) {
        context.wallpaperDataStore.edit {
            it[Keys.VISUAL_STYLE] = style.id
            it[Keys.PRESET_ID] = preset.id
            it[Keys.USE_CUSTOM_GRADIENT] = false
            it[Keys.COLOR_ANIMATION_MODE] = colorMode.id
            it[Keys.SURFACE_MODE] = surfaceMode.id
        }
    }

    suspend fun resetAll() {
        context.wallpaperDataStore.edit { it.clear() }
    }
}
