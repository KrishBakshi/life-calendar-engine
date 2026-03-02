package com.nasiwak.lifewallpaperengine.model

import java.time.LocalDate
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@Serializable
enum class WallpaperMode {
    YEAR_MONTHS,
    YEAR_QUARTERS,
    YEAR_DAYS,
    LIFE,
}

@Serializable
enum class DaysLayoutMode {
    CONTINUOUS,
    CALENDAR,
}

@Serializable
enum class WallpaperTarget {
    HOME,
    LOCK,
    BOTH,
}

@Serializable
enum class VerticalPlacement {
    TOP,
    CENTER,
    BOTTOM,
}

@Serializable
enum class CornerPlacement {
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
}

@Serializable
data class DeviceProfile(
    val brand: String,
    val model: String,
    val width: Int,
    val height: Int,
)

object LocalDateSerializer : KSerializer<LocalDate> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("LocalDate", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): LocalDate = LocalDate.parse(decoder.decodeString())

    override fun serialize(encoder: Encoder, value: LocalDate) {
        encoder.encodeString(value.toString())
    }
}

@Serializable
data class WallpaperPalette(
    val background: String = "#1A1A1A",
    val past: String = "#FFFFFF",
    val current: String = "#FF6B35",
    val future: String = "#404040",
    val text: String = "#888888",
)

@Serializable
data class HabitEntry(
    val name: String,
    val icon: String,
    val color: String,
)

@Serializable
data class WallpaperConfig(
    @Serializable(with = LocalDateSerializer::class)
    val birthDate: LocalDate = LocalDate.of(1990, 1, 1),
    val wallpaperMode: WallpaperMode = WallpaperMode.YEAR_MONTHS,
    val daysLayoutMode: DaysLayoutMode = DaysLayoutMode.CONTINUOUS,
    val isMondayFirst: Boolean = false,
    val deviceProfile: DeviceProfile = DeviceCatalog.default,
    val palette: WallpaperPalette = ThemePreset.DarkDefault.palette,
    val showStats: Boolean = true,
    val customText: String = "Memento Mori",
    val topPaddingRatio: Float = 0.25f,
    val bottomPaddingRatio: Float = 0.15f,
    val sidePaddingRatio: Float = 0.16f,
    val dotSpacingRatio: Float = 0.7f,
    val quoteEnabled: Boolean = true,
    val quotePlacement: VerticalPlacement = VerticalPlacement.BOTTOM,
    val moonPhaseEnabled: Boolean = false,
    val moonPhasePlacement: CornerPlacement = CornerPlacement.TOP_LEFT,
    val showMoonPhaseName: Boolean = true,
    val showMoonIllumination: Boolean = true,
    val habitsEnabled: Boolean = false,
    val habitPlacement: CornerPlacement = CornerPlacement.TOP_RIGHT,
    val showHabitLabels: Boolean = true,
    val habits: List<HabitEntry> = DefaultContent.defaultHabits,
    val scheduleEnabled: Boolean = true,
    val scheduleHour: Int = 0,
    val scheduleMinute: Int = 5,
    val target: WallpaperTarget = WallpaperTarget.LOCK,
)

data class ThemePreset(
    val label: String,
    val palette: WallpaperPalette,
) {
    companion object {
        val DarkDefault = ThemePreset(
            label = "Dark Default",
            palette = WallpaperPalette(
                background = "#1A1A1A",
                past = "#FFFFFF",
                current = "#FF6B35",
                future = "#404040",
                text = "#888888",
            ),
        )

        val Light = ThemePreset(
            label = "Light",
            palette = WallpaperPalette(
                background = "#FFFFFF",
                past = "#1A1A1A",
                current = "#2563EB",
                future = "#E5E7EB",
                text = "#6B7280",
            ),
        )

        val Nord = ThemePreset(
            label = "Nord",
            palette = WallpaperPalette(
                background = "#2E3440",
                past = "#ECEFF4",
                current = "#88C0D0",
                future = "#4C566A",
                text = "#D8DEE9",
            ),
        )

        val Solarized = ThemePreset(
            label = "Solarized Dark",
            palette = WallpaperPalette(
                background = "#002B36",
                past = "#FDF6E3",
                current = "#268BD2",
                future = "#073642",
                text = "#586E75",
            ),
        )

        val all = listOf(DarkDefault, Light, Nord, Solarized)
    }
}

object DefaultContent {
    val quotes = listOf(
        "The only way to do great work is to love what you do. - Steve Jobs",
        "Life is what happens when you're busy making other plans. - John Lennon",
        "The future belongs to those who believe in the beauty of their dreams. - Eleanor Roosevelt",
        "It is during our darkest moments that we must focus to see the light. - Aristotle",
        "The way to get started is to quit talking and begin doing. - Walt Disney",
        "Don't let yesterday take up too much of today. - Will Rogers",
        "You learn more from failure than from success. - Unknown",
        "It's not whether you get knocked down, it's whether you get up. - Vince Lombardi",
        "If you are working on something that you really care about, you don't have to be pushed. - Steve Jobs",
        "People who are crazy enough to think they can change the world are the ones who do. - Rob Siltanen",
    )

    val defaultHabits = listOf(
        HabitEntry(name = "Exercise", icon = "\uD83D\uDCAA", color = "#4CAF50"),
        HabitEntry(name = "Read", icon = "\uD83D\uDCDA", color = "#2196F3"),
        HabitEntry(name = "Meditate", icon = "\uD83E\uDDD8", color = "#9C27B0"),
    )
}

object DeviceCatalog {
    val androidDevices = listOf(
        DeviceProfile("Samsung", "Galaxy S24 Ultra", 1440, 3120),
        DeviceProfile("Samsung", "Galaxy S24+", 1440, 3120),
        DeviceProfile("Samsung", "Galaxy S24", 1080, 2340),
        DeviceProfile("Samsung", "Galaxy S23 Ultra", 1440, 3088),
        DeviceProfile("Samsung", "Galaxy S23+", 1080, 2340),
        DeviceProfile("Samsung", "Galaxy S23", 1080, 2340),
        DeviceProfile("Samsung", "Galaxy S22 Ultra", 1440, 3088),
        DeviceProfile("Samsung", "Galaxy S22+", 1080, 2340),
        DeviceProfile("Samsung", "Galaxy S22", 1080, 2340),
        DeviceProfile("Samsung", "Galaxy S21 Ultra", 1440, 3200),
        DeviceProfile("Samsung", "Galaxy S21+", 1080, 2400),
        DeviceProfile("Samsung", "Galaxy S21", 1080, 2400),
        DeviceProfile("Samsung", "Galaxy S20 Ultra", 1440, 3200),
        DeviceProfile("Google", "Pixel 9 Pro XL", 1344, 2992),
        DeviceProfile("Google", "Pixel 9 Pro", 1280, 2856),
        DeviceProfile("Google", "Pixel 9", 1080, 2424),
        DeviceProfile("Google", "Pixel 8 Pro", 1344, 2992),
        DeviceProfile("Google", "Pixel 8", 1080, 2400),
        DeviceProfile("Google", "Pixel 7 Pro", 1440, 3120),
        DeviceProfile("Google", "Pixel 7", 1080, 2400),
        DeviceProfile("Google", "Pixel 6 Pro", 1440, 3120),
        DeviceProfile("Google", "Pixel 6", 1080, 2400),
        DeviceProfile("OnePlus", "OnePlus 12", 1440, 3168),
        DeviceProfile("OnePlus", "OnePlus 11", 1440, 3216),
        DeviceProfile("OnePlus", "OnePlus 10 Pro", 1440, 3216),
        DeviceProfile("OnePlus", "OnePlus 9 Pro", 1440, 3216),
        DeviceProfile("Xiaomi", "Xiaomi 14 Pro", 1440, 3200),
        DeviceProfile("Xiaomi", "Xiaomi 14", 1200, 2670),
        DeviceProfile("Xiaomi", "Xiaomi 13 Pro", 1440, 3200),
        DeviceProfile("Xiaomi", "Xiaomi 13", 1080, 2400),
        DeviceProfile("Xiaomi", "Xiaomi 12 Pro", 1440, 3200),
    )

    val brands = androidDevices.map { it.brand }.distinct()

    val default = androidDevices.first { it.brand == "Google" && it.model == "Pixel 8 Pro" }

    fun byBrand(brand: String): List<DeviceProfile> = androidDevices.filter { it.brand == brand }
}
