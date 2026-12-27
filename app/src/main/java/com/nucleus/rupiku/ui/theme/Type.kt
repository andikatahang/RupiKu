package com.nucleus.rupiku.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.nucleus.rupiku.R

val PlusJakartaSans = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans_extrabold, FontWeight.ExtraBold),
)

object RupiKuText {
    private fun style(size: Int, weight: FontWeight = FontWeight.Normal, lineHeight: Float = 1.4f) = TextStyle(
        fontFamily = PlusJakartaSans,
        fontSize = size.sp,
        fontWeight = weight,
        lineHeight = (size * lineHeight).sp,
        fontFeatureSettings = "tnum",
    )

    val Display42 = style(36, FontWeight.ExtraBold, 1.2f).copy(fontSize = 42.sp)
    val Display36 = style(36, FontWeight.Bold, 1.2f)
    val Display28 = style(28, FontWeight.Bold, 1.2f)
    val Title24 = style(24, FontWeight.Bold, 1.25f)
    val Title20 = style(20, FontWeight.Bold, 1.3f)
    val Title18 = style(18, FontWeight.Bold, 1.3f)
    val Title16 = style(16, FontWeight.Bold)
    val Title14 = Title16.copy(fontSize = 14.sp)
    val Button16 = style(16, FontWeight.SemiBold)
    val Key18 = Button16.copy(fontSize = 18.sp)
    val Body15 = style(15)
    val Label14 = style(14)
    val LabelStrong14 = style(14, FontWeight.SemiBold)
    val Caption13 = style(13, lineHeight = 1.5f)
    val Small12 = style(12)
    val Micro11 = Small12.copy(fontSize = 11.sp)
    val Micro10 = Small12.copy(fontSize = 10.sp)
}

val RupiKuTypography = Typography(
    displayLarge = RupiKuText.Display36,
    displayMedium = RupiKuText.Display28,
    displaySmall = RupiKuText.Title24,
    headlineLarge = RupiKuText.Display28,
    headlineMedium = RupiKuText.Title24,
    headlineSmall = RupiKuText.Title20,
    titleLarge = RupiKuText.Title24,
    titleMedium = RupiKuText.Title20,
    titleSmall = RupiKuText.Title18,
    bodyLarge = RupiKuText.Body15,
    bodyMedium = RupiKuText.Label14,
    bodySmall = RupiKuText.Caption13,
    labelLarge = RupiKuText.Button16,
    labelMedium = RupiKuText.Label14,
    labelSmall = RupiKuText.Small12,
)
