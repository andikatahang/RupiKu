package com.nucleus.rupiku.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

enum class AppThemeMode(val key: String, val label: String) {
    SYSTEM("system", "Sistem"),
    LIGHT("light", "Terang"),
    DARK("dark", "Gelap");

    companion object {
        fun fromKey(key: String?): AppThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

object RupiKuThemeState {
    var mode by mutableStateOf(AppThemeMode.SYSTEM)
    var systemInDark by mutableStateOf(false)

    val isDark: Boolean
        get() = when (mode) {
            AppThemeMode.SYSTEM -> systemInDark
            AppThemeMode.LIGHT -> false
            AppThemeMode.DARK -> true
        }
}

object RupiKuColors {
    val isDark: Boolean get() = RupiKuThemeState.isDark

    private fun pick(light: Long, dark: Long): Color =
        if (RupiKuThemeState.isDark) Color(dark) else Color(light)

    // Static tokens (tetap sama pada light dan dark mode)
    val InkStatic = Color(0xFF181818)
    val WhiteStatic = Color(0xFFFFFFFF)
    val Yellow = Color(0xFFF9C23C)
    val BlueLight = Color(0xFF0177E6)
    val BlueDark = Color(0xFF19183B)
    val GlowDeep = Color(0xFF004191)
    val GlowLight = Color(0xFFBBEFFF)
    val NavBarBorderBottom = Color(0x520177E6)
    val NavIconGlassActive = Color(0x380177E6)
    val PocketChip = Color(0x1AFFFFFF)
    val GoogleBlue = Color(0xFF4285F4)
    val Scrim = Color(0x800A0A0C)
    val StatusDot = Color(0xFF8FD3A8)
    val ViewfinderTop = Color(0xFF1F2430)
    val ViewfinderBottom = Color(0xFF10131A)

    // Palet diagram, bersama BlueLight dan Yellow
    val ChartSky = Color(0xFF38BDF8)
    val ChartGreen = Color(0xFF22C57E)
    val ChartCoral = Color(0xFFFF6B7A)
    val ChartAmber = Color(0xFFFF9F43)

    // Adaptive tokens
    val Ink: Color get() = pick(0xFF181818, 0xFFF5F5F3)
    val White: Color get() = pick(0xFFFFFFFF, 0xFF1E1E1E)
    val Canvas: Color get() = pick(0xFFFFFFFF, 0xFF181818)
    val Secondary: Color get() = pick(0xFF66665F, 0xFFA6A69F)
    val Placeholder: Color get() = pick(0xFF8A8A84, 0xFF7C7C76)
    val Line: Color get() = pick(0xFFECECE8, 0xFF2F2F2D)
    val TileBorder: Color get() = pick(0xFFE3E3DF, 0xFF363634)
    val RadioRing: Color get() = pick(0xFFC9C9C4, 0xFF5A5A55)
    val RowDivider: Color get() = pick(0xFFEFEFEB, 0xFF2A2A28)
    val Note: Color get() = pick(0xFFF4F4F2, 0xFF272725)
    val Segment: Color get() = pick(0xFFEFEFEC, 0xFF2A2A28)
    val IconBg: Color get() = pick(0xFFF2F2EF, 0xFF2A2A28)
    val Disabled: Color get() = pick(0xFFD6D6D2, 0xFF41413E)
    val NavInactive: Color get() = pick(0xFF5E5E66, 0xFFA3A3AB)
    val NavBar: Color get() = pick(0xDCF3F6FC, 0xDC1F2126)
    val NavBarTop: Color get() = pick(0xE3F9FBFF, 0xE3262931)
    val NavBarBottom: Color get() = pick(0xCCECF2FA, 0xCC191B20)
    val NavBarBorderTop: Color get() = pick(0xEEFFFFFF, 0x29FFFFFF)
    val NavPillTop: Color get() = pick(0xE0FFFFFF, 0x33FFFFFF)
    val NavPillBottom: Color get() = pick(0x75BBEFFF, 0x400177E6)
    val NavPillBorder: Color get() = pick(0xF0FFFFFF, 0x38FFFFFF)
    val NavIconGlassInactive: Color get() = pick(0x102B2B2B, 0x14FFFFFF)
    val Safe: Color get() = pick(0xFF1B6B40, 0xFF5BC98B)
    val Warning: Color get() = pick(0xFF9A5B00, 0xFFF2B04A)
    val Error: Color get() = pick(0xFFB3261E, 0xFFFF6F66)
    val HeaderText: Color get() = pick(0xFF2B2B2B, 0xFFFFFFFF)
    val GlassText: Color get() = pick(0xB32B2B2B, 0xB3FFFFFF)
    val GlassBorder: Color get() = pick(0x1F2B2B2B, 0x2EFFFFFF)
    val GlassFill: Color get() = pick(0x0D2B2B2B, 0x14FFFFFF)
    val GlassRing: Color get() = pick(0x122B2B2B, 0x1AFFFFFF)
    val GlassTrack: Color get() = pick(0x1F2B2B2B, 0x29FFFFFF)
    val GlassDivider: Color get() = pick(0x1A2B2B2B, 0x1FFFFFFF)
    val GlassSafe: Color get() = pick(0xFF1B6B40, 0xFF8FD3A8)
    val GlassWarning: Color get() = pick(0xFF9A5B00, 0xFFF9C23C)
    val GlassOver: Color get() = pick(0xFFB3261E, 0xFFFF8A80)
    /** Tombol kaca di header biru. */
    val GlassButton: Color get() = WhiteStatic.copy(alpha = if (isDark) 0.10f else 0.46f)
    val GlassButtonBorder: Color get() = WhiteStatic.copy(alpha = if (isDark) 0.22f else 0.78f)
    val GlassButtonContent: Color get() = if (isDark) WhiteStatic else BlueDark
    val DashedBorder: Color get() = pick(0xFFB9B9B2, 0xFF4D4D49)
    val EmptyCard: Color get() = pick(0xFFFAFAF8, 0xFF222220)
    val GoogleBadgeBg: Color get() = pick(0xFFF1F3F4, 0xFF2A2B2D)
    val ErrorSurface: Color get() = pick(0xFFFFFDFD, 0xFF3D201E)
    val AppreciationText: Color get() = pick(0xFF4A4A46, 0xFFCFCFC8)
    val SafeTint: Color get() = pick(0xFFE8F3EC, 0xFF1C3326)
    val ErrorTint: Color get() = pick(0xFFFCEDEC, 0xFF3D201E)
    val ChatCanvas: Color get() = pick(0xFFF4F6FA, 0xFF16171A)
    val ChatSimBg: Color get() = pick(0xFFF3F7FD, 0xFF1B212B)
    val ChatInputBg: Color get() = pick(0xFFF2F4F8, 0xFF26282D)
    val ChatDivider: Color get() = pick(0xFFD8DAE0, 0xFF34363C)
    val BrandText: Color get() = pick(0xFF19183B, 0xFFD9D8F2)
    val ToggleKnobOff: Color get() = pick(0xFFFFFFFF, 0xFFD6D6D2)
    val DragHover: Color get() = pick(0xFFE4E5E9, 0xFF34363C)
    val SkeletonBase: Color get() = pick(0xFFEBEBE6, 0xFF2A2A28)
    val SkeletonHighlight: Color get() = pick(0xFFF7F7F4, 0xFF353533)

    // Warna kartu aset adaptif (Light: palet asli; Dark: Opsi 2 Soft Desaturated agar nyaman di mata)
    val AssetCardNavy: Color get() = pick(0xFF19183B, 0xFF222148)
    val AssetCardBlue: Color get() = pick(0xFF0177E6, 0xFF1C5B9E)
    val AssetCardYellow: Color get() = pick(0xFFF9C23C, 0xFFC79B3B)
    val AssetCardDarkBorder: Color get() = pick(0x00000000, 0x12FFFFFF)
}
