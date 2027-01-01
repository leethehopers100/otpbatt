package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class AppTemplatePalette(
    val heroStart: Color,
    val heroMid: Color,
    val heroEnd: Color,
    val heroBadge: Color,
    val accentHexStart: String,
    val accentHexEnd: String
)

enum class AppTemplate(
    val label: String,
    val subtitle: String,
    val palette: AppTemplatePalette
) {
    NEURAL_CYAN(
        label = "Neural Cyan",
        subtitle = "Obsidian & electric cyan",
        palette = AppTemplatePalette(
            heroStart = Color(0xFF030816),
            heroMid = Color(0xFF082F49),
            heroEnd = Color(0xFF00B8D4),
            heroBadge = Color(0xFF00E5FF),
            accentHexStart = "#050B16",
            accentHexEnd = "#0284C7"
        )
    ),
    QUANTUM_AURORA(
        label = "Quantum Aurora",
        subtitle = "Midnight violet & cyan",
        palette = AppTemplatePalette(
            heroStart = Color(0xFF0A061A),
            heroMid = Color(0xFF3B1F7A),
            heroEnd = Color(0xFF06B6D4),
            heroBadge = Color(0xFF67E8F9),
            accentHexStart = "#0A061A",
            accentHexEnd = "#7C3AED"
        )
    ),
    CYBER_EMERALD(
        label = "Cyber Emerald",
        subtitle = "Titanium & emerald grid",
        palette = AppTemplatePalette(
            heroStart = Color(0xFF04100D),
            heroMid = Color(0xFF0B3A2C),
            heroEnd = Color(0xFF059669),
            heroBadge = Color(0xFF10F5A0),
            accentHexStart = "#04100D",
            accentHexEnd = "#059669"
        )
    );

    companion object {
        fun fromRaw(raw: String?): AppTemplate =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NEURAL_CYAN
    }
}

enum class DashboardLayoutStyle(
    val label: String,
    val subtitle: String
) {
    CLASSIC_BAR(
        label = "Classic Stack",
        subtitle = "Stacked bar & pills"
    ),
    NEURAL_DONUT(
        label = "AI Donut Ring",
        subtitle = "Donut chart & ring gauge"
    ),
    SIGNAL_COLUMNS(
        label = "Bar Columns",
        subtitle = "Vertical equalizer bars"
    ),
    HUD_METRICS(
        label = "Command HUD",
        subtitle = "Meter bars & bento HUD"
    );

    companion object {
        fun fromRaw(raw: String?): DashboardLayoutStyle =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NEURAL_DONUT
    }
}

enum class NavBarStyle(
    val label: String,
    val subtitle: String
) {
    CLASSIC(
        label = "Standard",
        subtitle = "Classic docked bar"
    ),
    FLOATING_PILL(
        label = "Floating Dock",
        subtitle = "Rounded glass pill"
    ),
    NEON_LINE(
        label = "Laser Line",
        subtitle = "Top glow indicator"
    );

    companion object {
        fun fromRaw(raw: String?): NavBarStyle =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FLOATING_PILL
    }
}

enum class ReceiptPaperSize(val label: String, val subtitle: String, val widthPt: Int, val heightPt: Int) {
    COMPACT("Compact", "Thermal / Mobile card", 420, 680),
    A4("A4", "Full invoice sheet", 595, 842);

    companion object {
        fun fromRaw(raw: String?): ReceiptPaperSize =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: COMPACT
    }
}

enum class ReceiptTemplate(
    val label: String,
    val subtitle: String
) {
    CLASSIC_GRADIENT("Power Bar", "Bold header & clean totals"),
    MINIMAL_CLEAN("Minimal", "Crisp white with accent bar"),
    DARK_EXECUTIVE("Executive", "Dark slate & gold highlight"),
    THERMAL_POS("Thermal", "Workshop POS receipt look");

    companion object {
        fun fromRaw(raw: String?): ReceiptTemplate =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CLASSIC_GRADIENT
    }
}

val LocalAppTemplatePalette = staticCompositionLocalOf { AppTemplate.NEURAL_CYAN.palette }

fun AppTemplate.lightColorScheme(): ColorScheme = when (this) {
    AppTemplate.NEURAL_CYAN -> lightColorScheme(
        primary = Color(0xFF0284C7),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFCFFAFE),
        onPrimaryContainer = Color(0xFF083344),
        secondary = Color(0xFF0E7490),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE0F2FE),
        onSecondaryContainer = Color(0xFF0C4A6E),
        tertiary = Color(0xFF4F46E5),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFE0E7FF),
        onTertiaryContainer = Color(0xFF1E1B4B),
        background = Color(0xFFF2F7FC),
        onBackground = Color(0xFF051126),
        surface = Color.White,
        onSurface = Color(0xFF051126),
        surfaceVariant = Color(0xFFE3EEF8),
        onSurfaceVariant = Color(0xFF3E546E),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF7FAFE),
        surfaceContainer = Color(0xFFECF3FA),
        surfaceContainerHigh = Color(0xFFDFEAf5),
        surfaceContainerHighest = Color(0xFFD2E1F0),
        outline = Color(0xFFB5CBE0),
        outlineVariant = Color(0xFFD3E1EF),
        error = ScrapCrimson600,
        onError = Color.White,
        errorContainer = ScrapCrimson100,
        onErrorContainer = Color(0xFF881337)
    )

    AppTemplate.QUANTUM_AURORA -> lightColorScheme(
        primary = Color(0xFF7C3AED),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFEDE9FE),
        onPrimaryContainer = Color(0xFF2E1065),
        secondary = Color(0xFF0891B2),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFCFFAFE),
        onSecondaryContainer = Color(0xFF164E63),
        tertiary = Color(0xFFC026D3),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFAE8FF),
        onTertiaryContainer = Color(0xFF4A044E),
        background = Color(0xFFF5F3FF),
        onBackground = Color(0xFF140A2E),
        surface = Color.White,
        onSurface = Color(0xFF140A2E),
        surfaceVariant = Color(0xFFEBE6FA),
        onSurfaceVariant = Color(0xFF4C4073),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFFAF8FF),
        surfaceContainer = Color(0xFFF0ECFD),
        surfaceContainerHigh = Color(0xFFE5DDFB),
        surfaceContainerHighest = Color(0xFFDAD0F8),
        outline = Color(0xFFC4B5F0),
        outlineVariant = Color(0xFFDDD4F7),
        error = ScrapCrimson600,
        onError = Color.White,
        errorContainer = ScrapCrimson100,
        onErrorContainer = Color(0xFF881337)
    )

    AppTemplate.CYBER_EMERALD -> lightColorScheme(
        primary = Color(0xFF059669),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFD1FAE5),
        onPrimaryContainer = Color(0xFF064E3B),
        secondary = Color(0xFF0F766E),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFCCFBF1),
        onSecondaryContainer = Color(0xFF134E4A),
        tertiary = Color(0xFF0284C7),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFE0F2FE),
        onTertiaryContainer = Color(0xFF0C4A6E),
        background = Color(0xFFF0F8F5),
        onBackground = Color(0xFF061A14),
        surface = Color.White,
        onSurface = Color(0xFF061A14),
        surfaceVariant = Color(0xFFDFEFE9),
        onSurfaceVariant = Color(0xFF39594E),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF6FBF9),
        surfaceContainer = Color(0xFFEBF5F1),
        surfaceContainerHigh = Color(0xFFDBECE5),
        surfaceContainerHighest = Color(0xFFCCE3DA),
        outline = Color(0xFFAFD0C3),
        outlineVariant = Color(0xFFD0E6DD),
        error = ScrapCrimson600,
        onError = Color.White,
        errorContainer = ScrapCrimson100,
        onErrorContainer = Color(0xFF881337)
    )
}

fun AppTemplate.darkColorScheme(): ColorScheme = when (this) {
    AppTemplate.NEURAL_CYAN -> darkColorScheme(
        primary = Color(0xFF00E5FF),
        onPrimary = Color(0xFF02202B),
        primaryContainer = Color(0xFF0A4A63),
        onPrimaryContainer = Color(0xFFCFFAFE),
        secondary = Color(0xFF38BDF8),
        onSecondary = Color(0xFF05243A),
        secondaryContainer = Color(0xFF0E3452),
        onSecondaryContainer = Color(0xFFE0F2FE),
        tertiary = Color(0xFF818CF8),
        onTertiary = Color(0xFF1E1B4B),
        tertiaryContainer = Color(0xFF2B2F6C),
        onTertiaryContainer = Color(0xFFE0E7FF),
        background = Color(0xFF050B16),
        onBackground = Color(0xFFEAF4FF),
        surface = Color(0xFF0B1526),
        onSurface = Color(0xFFEAF4FF),
        surfaceVariant = Color(0xFF13223A),
        onSurfaceVariant = Color(0xFF9FB8D6),
        surfaceContainerLowest = Color(0xFF030710),
        surfaceContainerLow = Color(0xFF081120),
        surfaceContainer = Color(0xFF0D192E),
        surfaceContainerHigh = Color(0xFF142540),
        surfaceContainerHighest = Color(0xFF1B3152),
        outline = Color(0xFF274569),
        outlineVariant = Color(0xFF18314F),
        error = Color(0xFFFB7185),
        onError = Color(0xFF4C0519),
        errorContainer = Color(0xFF881337),
        onErrorContainer = ScrapCrimson100
    )

    AppTemplate.QUANTUM_AURORA -> darkColorScheme(
        primary = Color(0xFFA855F7),
        onPrimary = Color(0xFF1D043B),
        primaryContainer = Color(0xFF4C1D95),
        onPrimaryContainer = Color(0xFFF3E8FF),
        secondary = Color(0xFF22D3EE),
        onSecondary = Color(0xFF042B36),
        secondaryContainer = Color(0xFF155E75),
        onSecondaryContainer = Color(0xFFCFFAFE),
        tertiary = Color(0xFFE879F9),
        onTertiary = Color(0xFF3B0764),
        tertiaryContainer = Color(0xFF701A75),
        onTertiaryContainer = Color(0xFFFAE8FF),
        background = Color(0xFF0A061A),
        onBackground = Color(0xFFF5F3FF),
        surface = Color(0xFF140E2B),
        onSurface = Color(0xFFF5F3FF),
        surfaceVariant = Color(0xFF1F1642),
        onSurfaceVariant = Color(0xFFC4B5FD),
        surfaceContainerLowest = Color(0xFF060312),
        surfaceContainerLow = Color(0xFF0F0A23),
        surfaceContainer = Color(0xFF161030),
        surfaceContainerHigh = Color(0xFF22184A),
        surfaceContainerHighest = Color(0xFF2D215E),
        outline = Color(0xFF463580),
        outlineVariant = Color(0xFF2B1F54),
        error = Color(0xFFFB7185),
        onError = Color(0xFF4C0519),
        errorContainer = Color(0xFF881337),
        onErrorContainer = ScrapCrimson100
    )

    AppTemplate.CYBER_EMERALD -> darkColorScheme(
        primary = Color(0xFF10F5A0),
        onPrimary = Color(0xFF022619),
        primaryContainer = Color(0xFF065F46),
        onPrimaryContainer = Color(0xFFD1FAE5),
        secondary = Color(0xFF34D399),
        onSecondary = Color(0xFF022C22),
        secondaryContainer = Color(0xFF0E4738),
        onSecondaryContainer = Color(0xFFA7F3D0),
        tertiary = Color(0xFF2DD4BF),
        onTertiary = Color(0xFF042F2E),
        tertiaryContainer = Color(0xFF115E59),
        onTertiaryContainer = Color(0xFFCCFBF1),
        background = Color(0xFF04100D),
        onBackground = Color(0xFFECFDF5),
        surface = Color(0xFF0A1D18),
        onSurface = Color(0xFFECFDF5),
        surfaceVariant = Color(0xFF122C25),
        onSurfaceVariant = Color(0xFF9CD4C0),
        surfaceContainerLowest = Color(0xFF020907),
        surfaceContainerLow = Color(0xFF071612),
        surfaceContainer = Color(0xFF0B1F1A),
        surfaceContainerHigh = Color(0xFF14332A),
        surfaceContainerHighest = Color(0xFF1C4539),
        outline = Color(0xFF235748),
        outlineVariant = Color(0xFF14362C),
        error = Color(0xFFFB7185),
        onError = Color(0xFF4C0519),
        errorContainer = Color(0xFF881337),
        onErrorContainer = ScrapCrimson100
    )
}
