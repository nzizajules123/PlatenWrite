package com.platen.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.platen.app.R

object PlatenColors {
    // Desk mahogany palette
    val MahoganyDark = Color(0xFF1A0D07)
    val MahoganyBase = Color(0xFF2B160C)
    val MahoganyMid = Color(0xFF3E2213)
    val MahoganyHighlight = Color(0xFF54301B)

    // Textured rag paper
    val PaperBase = Color(0xFFEBE0C5)
    val PaperLight = Color(0xFFF3EAD4)
    val PaperEdge = Color(0xFFD3C19C)
    val PaperShadow = Color(0xFF9C8966)

    // Ink colors
    val InkBlack = Color(0xFF1F1C18)
    val InkRed = Color(0xFF9E211B)
    val StampRed = Color(0xFFA6261E)
    val WaxCrimson = Color(0xFF8C1414)
    val WaxHighlight = Color(0xFFC9302C)
    val WaxDeep = Color(0xFF4D0808)

    // Typewriter enamel & chrome
    val EnamelBlack = Color(0xFF141312)
    val EnamelSheen = Color(0xFF2C2A28)
    val EnamelDeep = Color(0xFF090909)
    val SteelLight = Color(0xFFB8B4AC)
    val SteelMid = Color(0xFF6B6862)
    val SteelDark = Color(0xFF2B2A28)

    // Aged brass accents
    val BrassBright = Color(0xFFE8CA72)
    val BrassMid = Color(0xFFB58C38)
    val BrassDark = Color(0xFF684D19)
    val BrassDeep = Color(0xFF3D2C0C)

    // Key face & legend
    val KeyFaceCenter = Color(0xFF1D1B1A)
    val KeyFaceOuter = Color(0xFF0E0D0C)
    val KeyLegend = Color(0xFFF0E6CF)
    val KeySubLegend = Color(0xFFBFA97A)

    // Lamp warm glow
    val LampAmber = Color(0xFFFFD68A)
}

val SpecialEliteFamily = FontFamily(
    Font(R.font.special_elite, FontWeight.Normal)
)

val CourierPrimeFamily = FontFamily(
    Font(R.font.courier_prime, FontWeight.Normal),
    Font(R.font.courier_prime_bold, FontWeight.Bold),
)

private val PlatenColorScheme = darkColorScheme(
    primary = PlatenColors.BrassBright,
    onPrimary = PlatenColors.EnamelDeep,
    secondary = PlatenColors.BrassMid,
    onSecondary = PlatenColors.EnamelDeep,
    background = PlatenColors.MahoganyBase,
    onBackground = PlatenColors.PaperLight,
    surface = PlatenColors.EnamelBlack,
    onSurface = PlatenColors.KeyLegend,
    surfaceVariant = PlatenColors.EnamelSheen,
    onSurfaceVariant = PlatenColors.KeySubLegend,
    error = PlatenColors.StampRed,
)

private val PlatenTypography = Typography(
    titleLarge = TextStyle(
        fontFamily = CourierPrimeFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        letterSpacing = 1.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = CourierPrimeFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        letterSpacing = 0.8.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = SpecialEliteFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = CourierPrimeFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = CourierPrimeFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        letterSpacing = 0.8.sp,
    ),
)

@Composable
fun PlatenTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PlatenColorScheme,
        typography = PlatenTypography,
        content = content,
    )
}
