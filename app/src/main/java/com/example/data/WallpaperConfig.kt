package com.example.data

enum class StyleCategory(val id: String, val label: String) {
    ORGANIC_FLOW("flow", "Flow"),
    GEOMETRIC_M3("geometric", "Geometric"),
    PARTICLES_DEPTH("particles", "Particles"),
    OPTICAL_ENERGY("energy", "Energy")
}

enum class WallpaperStyle(
    val id: String,
    val displayName: String,
    val shortName: String,
    val subtitle: String,
    val category: StyleCategory
) {
    // Organic & Flow
    AURORA_FLOW(
        id = "aurora_flow",
        displayName = "Aurora Flow",
        shortName = "Aurora Flow",
        subtitle = "Soft flowing aurora color ribbons",
        category = StyleCategory.ORGANIC_FLOW
    ),
    LAYERED_SINE_WAVES(
        id = "layered_sine_waves",
        displayName = "Layered Sine Waves",
        shortName = "Sine Waves",
        subtitle = "Stacked wave ribbons at independent depths",
        category = StyleCategory.ORGANIC_FLOW
    ),
    LIQUID_BLOBS(
        id = "liquid_blobs",
        displayName = "Liquid Blobs",
        shortName = "Liquid Blobs",
        subtitle = "Smooth organic drifting color blobs",
        category = StyleCategory.ORGANIC_FLOW
    ),
    SILK_MESH(
        id = "silk_mesh",
        displayName = "Silk Mesh",
        shortName = "Silk Mesh",
        subtitle = "Diffused silky light curtains reacting to tilt",
        category = StyleCategory.ORGANIC_FLOW
    ),

    // Geometric & Material 3
    FLOATING_MATERIAL_SHAPES(
        id = "floating_material_shapes",
        displayName = "Floating Material Shapes",
        shortName = "Material Shapes",
        subtitle = "Rounded M3 pills, circles & polygons",
        category = StyleCategory.GEOMETRIC_M3
    ),
    CONCENTRIC_ORBITS(
        id = "concentric_orbits",
        displayName = "Concentric Orbits",
        shortName = "Orbits",
        subtitle = "Rotating orbital rings & luminous nodes",
        category = StyleCategory.GEOMETRIC_M3
    ),
    INTERACTIVE_DOT_MATRIX(
        id = "interactive_dot_matrix",
        displayName = "Interactive Dot Matrix",
        shortName = "Dot Matrix",
        subtitle = "Geometric grid scaling with tilt & touch",
        category = StyleCategory.GEOMETRIC_M3
    ),
    HEXAGON_GRID(
        id = "hexagon_grid",
        displayName = "Hexagon Grid",
        shortName = "Hexagon Grid",
        subtitle = "Honeycomb cells with tilt-reactive shading",
        category = StyleCategory.GEOMETRIC_M3
    ),
    ISOMETRIC_TILES(
        id = "isometric_tiles",
        displayName = "Isometric Tiles",
        shortName = "Isometric Tiles",
        subtitle = "3D faceted cubes with shifting light",
        category = StyleCategory.GEOMETRIC_M3
    ),

    // Particles & Depth
    GLOWING_STARFIELD(
        id = "glowing_starfield",
        displayName = "Glowing Starfield",
        shortName = "Starfield",
        subtitle = "Multi-depth twinkling stars & stardust",
        category = StyleCategory.PARTICLES_DEPTH
    ),
    FIREFLY_DRIFT(
        id = "firefly_drift",
        displayName = "Firefly Drift",
        shortName = "Firefly Drift",
        subtitle = "Warm drifting fireflies with soft trails",
        category = StyleCategory.PARTICLES_DEPTH
    ),
    MINIMAL_RAIN(
        id = "minimal_rain",
        displayName = "Minimal Rain",
        shortName = "Minimal Rain",
        subtitle = "Sleek falling light streaks in 3D depth",
        category = StyleCategory.PARTICLES_DEPTH
    ),

    // Optical & Energy
    NEON_PULSE_RINGS(
        id = "neon_pulse_rings",
        displayName = "Neon Pulse Rings",
        shortName = "Pulse Rings",
        subtitle = "Concentric energy rings radiating outward",
        category = StyleCategory.OPTICAL_ENERGY
    ),
    PRISM_BEAMS(
        id = "prism_beams",
        displayName = "Prism Beams",
        shortName = "Prism Beams",
        subtitle = "Angled refracted light shafts shifting with tilt",
        category = StyleCategory.OPTICAL_ENERGY
    ),
    TOPOGRAPHIC_CONTOUR(
        id = "topographic_contour",
        displayName = "Topographic Contour",
        shortName = "Topographic",
        subtitle = "Flowing elevation contour lines with parallax",
        category = StyleCategory.OPTICAL_ENERGY
    );

    companion object {
        fun fromId(id: String?): WallpaperStyle =
            entries.firstOrNull { it.id == id } ?: AURORA_FLOW
    }
}

enum class ColorAnimationMode(
    val id: String,
    val label: String,
    val shortLabel: String
) {
    STATIC("static", "Static", "Static"),
    COLOR_FLOW("color_flow", "Color Flow", "Color Flow"),
    SLOW_PULSE("slow_pulse", "Slow Pulse", "Slow Pulse"),
    DYNAMIC_REACTIVE("dynamic_reactive", "Battery & Time", "Dynamic");

    companion object {
        fun fromId(id: String?): ColorAnimationMode =
            entries.firstOrNull { it.id == id } ?: COLOR_FLOW
    }
}

enum class GradientType(
    val id: String,
    val label: String
) {
    LINEAR("linear", "Linear"),
    RADIAL("radial", "Radial"),
    SWEEP("sweep", "Sweep");

    companion object {
        fun fromId(id: String?): GradientType =
            entries.firstOrNull { it.id == id } ?: LINEAR
    }
}

enum class BackgroundSurfaceMode(
    val id: String,
    val label: String
) {
    DARK("dark", "Dark"),
    AMOLED("amoled", "AMOLED"),
    TINTED("tinted", "Tinted");

    companion object {
        fun fromId(id: String?): BackgroundSurfaceMode =
            entries.firstOrNull { it.id == id } ?: AMOLED
    }
}

enum class AppThemeMode(
    val id: String,
    val label: String
) {
    SYSTEM("system", "System"),
    DARK("dark", "Dark"),
    AMOLED("amoled", "AMOLED Black");

    companion object {
        fun fromId(id: String?): AppThemeMode =
            entries.firstOrNull { it.id == id } ?: AMOLED
    }
}

data class GradientConfig(
    val type: GradientType = GradientType.LINEAR,
    val primaryArgb: Long = 0xFF00E5FF,
    val secondaryArgb: Long = 0xFF536DFE,
    val accentArgb: Long = 0xFFFF6E40,
    val useThreeStops: Boolean = true,
    val angleDegrees: Float = 45f
)

data class WallpaperConfig(
    val style: WallpaperStyle = WallpaperStyle.AURORA_FLOW,
    val presetId: String = ColorPresets.ElectricBlue.id,
    val useCustomGradient: Boolean = false,
    val gradientConfig: GradientConfig = GradientConfig(),
    val backgroundSurfaceMode: BackgroundSurfaceMode = BackgroundSurfaceMode.AMOLED,
    val colorAnimationMode: ColorAnimationMode = ColorAnimationMode.COLOR_FLOW,
    val colorSpeed: Float = 1.0f,
    val parallaxDepth: Float = 1.0f,
    val motionSpeed: Float = 1.0f,
    val touchRippleEnabled: Boolean = true,
    val targetFps: Int = 60,
    val autoPauseLowBattery: Boolean = true,
    val appThemeMode: AppThemeMode = AppThemeMode.AMOLED
)
