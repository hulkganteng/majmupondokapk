package id.majmu.pondok.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp

private val PaperLight = Color(0xFFFBF7EF)
private val InkLight = Color(0xFF1E1B16)
private val GreenPrimary = Color(0xFF0F4C3A)
private val GreenContainer = Color(0xFFD7E8DF)
private val Brass = Color(0xFF8A6A2F)
private val BrassContainer = Color(0xFFF0E3C6)

private val LightScheme = lightColorScheme(
    primary = GreenPrimary,
    onPrimary = Color(0xFFF7FBF8),
    primaryContainer = GreenContainer,
    onPrimaryContainer = Color(0xFF06281E),
    secondary = Brass,
    onSecondary = Color(0xFFFFFBF2),
    secondaryContainer = BrassContainer,
    onSecondaryContainer = Color(0xFF2C2007),
    background = PaperLight,
    onBackground = InkLight,
    surface = PaperLight,
    onSurface = InkLight,
    surfaceVariant = Color(0xFFEDE6D8),
    onSurfaceVariant = Color(0xFF4A4438),
    outline = Color(0xFF7C7566),
    error = Color(0xFF8C1D18),
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF9FD4BD),
    onPrimary = Color(0xFF00382A),
    primaryContainer = Color(0xFF14523F),
    onPrimaryContainer = Color(0xFFD7E8DF),
    secondary = Color(0xFFDCC48E),
    onSecondary = Color(0xFF3D2F0A),
    secondaryContainer = Color(0xFF554314),
    onSecondaryContainer = Color(0xFFF0E3C6),
    background = Color(0xFF15130F),
    onBackground = Color(0xFFEBE4D6),
    surface = Color(0xFF15130F),
    onSurface = Color(0xFFEBE4D6),
    surfaceVariant = Color(0xFF3A352B),
    onSurfaceVariant = Color(0xFFD3CBBA),
    outline = Color(0xFF9A9384),
    error = Color(0xFFFFB4AB),
)

private val BaseTypography = Typography()

@Composable
fun MajmuTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        typography = BaseTypography.copy(
            bodyLarge = BaseTypography.bodyLarge.copy(lineHeight = 24.sp),
            bodyMedium = BaseTypography.bodyMedium.copy(lineHeight = 22.sp),
        ),
        content = content,
    )
}

/**
 * Gaya teks Arab. Line height dilonggarkan dan includeFontPadding dimatikan
 * agar harakat serta tanda ayat tidak terpotong pada ukuran teks besar.
 */
@Composable
fun arabicTextStyle(sizeSp: Float): TextStyle = TextStyle(
    fontFamily = FontFamily.Default,
    fontSize = sizeSp.sp,
    lineHeight = (sizeSp * 1.95f).sp,
    letterSpacing = 0.sp,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.None,
    ),
)
