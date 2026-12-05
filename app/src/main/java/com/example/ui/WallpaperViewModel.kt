package com.example.ui

import android.app.Application
import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppThemeMode
import com.example.data.BackgroundSurfaceMode
import com.example.data.ColorAnimationMode
import com.example.data.ColorPreset
import com.example.data.ColorPresets
import com.example.data.GradientType
import com.example.data.StyleCategory
import com.example.data.WallpaperConfig
import com.example.data.WallpaperPreferencesRepository
import com.example.data.WallpaperStyle
import com.example.wallpaper.DynamicPaletteResolver
import com.example.wallpaper.ResolvedPalette
import com.example.wallpaper.ZxFlowWallpaperService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class StudioTab(val label: String) {
    STYLES("Styles"),
    COLORS("Colors"),
    MOTION("Motion")
}

data class StudioUiState(
    val config: WallpaperConfig = WallpaperConfig(),
    val batteryPercent: Int = 85,
    val resolvedPalette: ResolvedPalette = DynamicPaletteResolver.resolve(WallpaperConfig(), 85),
    val isWallpaperActive: Boolean = false
)

class WallpaperViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = WallpaperPreferencesRepository(application.applicationContext)

    private val _batteryPercent = MutableStateFlow(readBatteryPercent(application))
    private val _isWallpaperActive = MutableStateFlow(checkWallpaperActive(application))

    private val _isFullscreenPreview = MutableStateFlow(false)
    val isFullscreenPreview: StateFlow<Boolean> = _isFullscreenPreview.asStateFlow()

    private val _showSettingsSheet = MutableStateFlow(false)
    val showSettingsSheet: StateFlow<Boolean> = _showSettingsSheet.asStateFlow()

    private val _selectedTab = MutableStateFlow(StudioTab.STYLES)
    val selectedTab: StateFlow<StudioTab> = _selectedTab.asStateFlow()

    private val _selectedCategory = MutableStateFlow<StyleCategory?>(null)
    val selectedCategory: StateFlow<StyleCategory?> = _selectedCategory.asStateFlow()

    val uiState: StateFlow<StudioUiState> = combine(
        repository.configFlow,
        _batteryPercent,
        _isWallpaperActive
    ) { config, battery, active ->
        StudioUiState(
            config = config,
            batteryPercent = battery,
            resolvedPalette = DynamicPaletteResolver.resolve(config, battery),
            isWallpaperActive = active
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StudioUiState(
            batteryPercent = _batteryPercent.value,
            isWallpaperActive = _isWallpaperActive.value
        )
    )

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent == null) return
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            if (level >= 0 && scale > 0) {
                _batteryPercent.value = ((level * 100f) / scale).toInt().coerceIn(0, 100)
            }
        }
    }

    init {
        application.registerReceiver(
            batteryReceiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
    }

    fun refreshActiveWallpaperStatus() {
        val app = getApplication<Application>()
        _isWallpaperActive.value = checkWallpaperActive(app)
        _batteryPercent.value = readBatteryPercent(app)
    }

    fun selectTab(tab: StudioTab) {
        _selectedTab.value = tab
    }

    fun selectCategory(category: StyleCategory?) {
        _selectedCategory.value = category
    }

    fun setFullscreenPreview(fullscreen: Boolean) {
        _isFullscreenPreview.value = fullscreen
    }

    fun setShowSettingsSheet(show: Boolean) {
        _showSettingsSheet.value = show
    }

    fun setVisualStyle(style: WallpaperStyle) {
        viewModelScope.launch { repository.setVisualStyle(style) }
    }

    fun selectPreset(preset: ColorPreset) {
        viewModelScope.launch { repository.selectPreset(preset) }
    }

    fun setUseCustomGradient(enabled: Boolean) {
        viewModelScope.launch { repository.setUseCustomGradient(enabled) }
    }

    fun setGradientType(type: GradientType) {
        viewModelScope.launch { repository.setGradientType(type) }
    }

    fun setGradientStopColor(stopIndex: Int, argb: Long) {
        viewModelScope.launch { repository.setGradientStopColor(stopIndex, argb) }
    }

    fun setGradientThreeStops(enabled: Boolean) {
        viewModelScope.launch { repository.setGradientThreeStops(enabled) }
    }

    fun setGradientAngle(angleDegrees: Float) {
        viewModelScope.launch { repository.setGradientAngle(angleDegrees) }
    }

    fun setBackgroundSurfaceMode(mode: BackgroundSurfaceMode) {
        viewModelScope.launch { repository.setBackgroundSurfaceMode(mode) }
    }

    fun setColorAnimationMode(mode: ColorAnimationMode) {
        viewModelScope.launch { repository.setColorAnimationMode(mode) }
    }

    fun setColorSpeed(speed: Float) {
        viewModelScope.launch { repository.setColorSpeed(speed) }
    }

    fun setParallaxDepth(depth: Float) {
        viewModelScope.launch { repository.setParallaxDepth(depth) }
    }

    fun setMotionSpeed(speed: Float) {
        viewModelScope.launch { repository.setMotionSpeed(speed) }
    }

    fun setTouchRippleEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setTouchRippleEnabled(enabled) }
    }

    fun setTargetFps(fps: Int) {
        viewModelScope.launch { repository.setTargetFps(fps) }
    }

    fun setAutoPauseLowBattery(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoPauseLowBattery(enabled) }
    }

    fun setAppThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { repository.setAppThemeMode(mode) }
    }

    fun randomize() {
        val current = uiState.value.config
        val styleChoices = WallpaperStyle.entries.filter { it != current.style }
        val nextStyle = styleChoices[Random.nextInt(styleChoices.size)]
        val nextPreset = ColorPresets.all[Random.nextInt(ColorPresets.all.size)]
        val nextColorMode = ColorAnimationMode.entries[Random.nextInt(ColorAnimationMode.entries.size)]
        val nextSurface = BackgroundSurfaceMode.entries[Random.nextInt(BackgroundSurfaceMode.entries.size)]
        viewModelScope.launch {
            repository.applyRandom(nextStyle, nextPreset, nextColorMode, nextSurface)
        }
    }

    fun resetAllSettings() {
        viewModelScope.launch { repository.resetAll() }
    }

    override fun onCleared() {
        super.onCleared()
        try {
            getApplication<Application>().unregisterReceiver(batteryReceiver)
        } catch (_: IllegalArgumentException) {
            // Receiver already unregistered
        }
    }

    companion object {
        private fun readBatteryPercent(context: Context): Int {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            val pct = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
            return if (pct in 0..100) pct else 85
        }

        private fun checkWallpaperActive(context: Context): Boolean {
            return try {
                val wm = WallpaperManager.getInstance(context)
                val info = wm.wallpaperInfo ?: return false
                val target = ComponentName(context, ZxFlowWallpaperService::class.java)
                info.component == target
            } catch (_: Exception) {
                false
            }
        }
    }
}
