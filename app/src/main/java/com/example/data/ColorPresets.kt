package com.example.data

enum class PresetToneGroup(val label: String) {
    COOL_TECH("Cool / Tech"),
    WARM_VIBRANT("Warm / Vibrant"),
    NATURE_PASTEL("Nature / Pastel"),
    DARK_AMOLED("Dark / AMOLED")
}

data class ColorPreset(
    val id: String,
    val name: String,
    val group: PresetToneGroup,
    val primaryArgb: Long,
    val secondaryArgb: Long,
    val tertiaryArgb: Long
)

object ColorPresets {
    // Cool / Tech
    val ElectricBlue = ColorPreset("electric_blue", "Electric Blue", PresetToneGroup.COOL_TECH, 0xFF00E5FF, 0xFF2962FF, 0xFF64FFDA)
    val CyberCyan = ColorPreset("cyber_cyan", "Cyber Cyan", PresetToneGroup.COOL_TECH, 0xFF18FFFF, 0xFF00B0FF, 0xFF7C4DFF)
    val DeepOcean = ColorPreset("deep_ocean", "Deep Ocean", PresetToneGroup.COOL_TECH, 0xFF0097A7, 0xFF1565C0, 0xFF4DD0E1)
    val NordicIce = ColorPreset("nordic_ice", "Nordic Ice", PresetToneGroup.COOL_TECH, 0xFFB3E5FC, 0xFF81D4FA, 0xFF5C6BC0)

    // Warm / Vibrant
    val SunsetCoral = ColorPreset("sunset_coral", "Sunset Coral", PresetToneGroup.WARM_VIBRANT, 0xFFFF6E40, 0xFFFF4081, 0xFFFFCA28)
    val PeachSunrise = ColorPreset("peach_sunrise", "Peach Sunrise", PresetToneGroup.WARM_VIBRANT, 0xFFFFAB91, 0xFFFF8A65, 0xFFFFD54F)
    val LavaEmber = ColorPreset("lava_ember", "Lava Ember", PresetToneGroup.WARM_VIBRANT, 0xFFFF3D00, 0xFFD50000, 0xFFFF9100)
    val SolarGold = ColorPreset("solar_gold", "Solar Gold", PresetToneGroup.WARM_VIBRANT, 0xFFFFD600, 0xFFFF9100, 0xFFFFAB40)

    // Nature / Pastel
    val EmeraldMint = ColorPreset("emerald_mint", "Emerald Mint", PresetToneGroup.NATURE_PASTEL, 0xFF00E676, 0xFF00BFA5, 0xFF40C4FF)
    val ForestMoss = ColorPreset("forest_moss", "Forest Moss", PresetToneGroup.NATURE_PASTEL, 0xFF66BB6A, 0xFF2E7D32, 0xFFA5D6A7)
    val LavenderMist = ColorPreset("lavender_mist", "Lavender Mist", PresetToneGroup.NATURE_PASTEL, 0xFFCE93D8, 0xFF9FA8DA, 0xFFF48FB1)
    val MatchaCream = ColorPreset("matcha_cream", "Matcha Cream", PresetToneGroup.NATURE_PASTEL, 0xFFC5E1A5, 0xFF81C784, 0xFFFFF59D)

    // Dark / AMOLED
    val MidnightViolet = ColorPreset("midnight_violet", "Midnight Violet", PresetToneGroup.DARK_AMOLED, 0xFFB388FF, 0xFF536DFE, 0xFFFF80AB)
    val CrimsonNight = ColorPreset("crimson_night", "Crimson Night", PresetToneGroup.DARK_AMOLED, 0xFFFF1744, 0xFF880E4F, 0xFFFF8A80)
    val ObsidianMono = ColorPreset("obsidian_mono", "Obsidian Mono", PresetToneGroup.DARK_AMOLED, 0xFFECEFF1, 0xFF78909C, 0xFFB0BEC5)
    val NeonTokyo = ColorPreset("neon_tokyo", "Neon Tokyo", PresetToneGroup.DARK_AMOLED, 0xFFFF007F, 0xFF00F0FF, 0xFF9D4EDD)

    val all: List<ColorPreset> = listOf(
        ElectricBlue, CyberCyan, DeepOcean, NordicIce,
        SunsetCoral, PeachSunrise, LavaEmber, SolarGold,
        EmeraldMint, ForestMoss, LavenderMist, MatchaCream,
        MidnightViolet, CrimsonNight, ObsidianMono, NeonTokyo
    )

    fun byGroup(group: PresetToneGroup): List<ColorPreset> = all.filter { it.group == group }

    fun findById(id: String?): ColorPreset =
        all.firstOrNull { it.id == id } ?: ElectricBlue
}
