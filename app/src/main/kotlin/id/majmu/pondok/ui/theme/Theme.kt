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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp

private val PaperLight = Color(0xFFFAF7F0)
private val PaperElevatedLight = Color(0xFFFFFFFF)
private val PaperRecessedLight = Color(0xFFF2ECE0)
private val InkLight = Color(0xFF1C1A16)
private val InkMutedLight = Color(0xFF5A5448)
private val GreenPrimary = Color(0xFF14533D)
private val GreenContainer = Color(0xFFE3EFE9)
private val Brass = Color(0xFF8C6B2E)
private val BrassContainer = Color(0xFFF3E9D2)

private val LightScheme = lightColorScheme(
    primary = GreenPrimary,
    onPrimary = Color(0xFFF7FBF8),
    primaryContainer = GreenContainer,
    onPrimaryContainer = Color(0xFF0A2E21),
    secondary = Brass,
    onSecondary = Color(0xFFFFFBF2),
    secondaryContainer = BrassContainer,
    onSecondaryContainer = Color(0xFF332509),
    background = PaperLight,
    onBackground = InkLight,
    surface = PaperLight,
    onSurface = InkLight,
    surfaceContainerLowest = PaperElevatedLight,
    surfaceContainerLow = Color(0xFFF6F1E7),
    surfaceContainer = PaperRecessedLight,
    surfaceVariant = Color(0xFFECE5D7),
    onSurfaceVariant = InkMutedLight,
    outline = Color(0xFF8B8373),
    outlineVariant = Color(0xFFDDD5C5),
    error = Color(0xFF991B1B),
    errorContainer = Color(0xFFFCECEC),
    onErrorContainer = Color(0xFF5C1111),
)

private val PaperDark = Color(0xFF141310)
private val PaperElevatedDark = Color(0xFF1C1A16)
private val PaperRecessedDark = Color(0xFF23201B)
private val InkDark = Color(0xFFECE6DA)
private val InkMutedDark = Color(0xFFAFA798)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF8FCBAE),
    onPrimary = Color(0xFF073324),
    primaryContainer = Color(0xFF1A4334),
    onPrimaryContainer = Color(0xFFD7EDE2),
    secondary = Color(0xFFD8BE86),
    onSecondary = Color(0xFF3A2C0A),
    secondaryContainer = Color(0xFF473815),
    onSecondaryContainer = Color(0xFFF2E6C8),
    background = PaperDark,
    onBackground = InkDark,
    surface = PaperDark,
    onSurface = InkDark,
    surfaceContainerLowest = Color(0xFF11100D),
    surfaceContainerLow = PaperElevatedDark,
    surfaceContainer = PaperRecessedDark,
    surfaceVariant = Color(0xFF2B2720),
    onSurfaceVariant = InkMutedDark,
    outline = Color(0xFF7D7668),
    outlineVariant = Color(0xFF332E26),
    error = Color(0xFFFCA5A5),
    errorContainer = Color(0xFF451A1A),
    onErrorContainer = Color(0xFFFEE2E2),
)

private val BaseTypography = Typography()

private val MajmuTypography = BaseTypography.copy(
    headlineMedium = BaseTypography.headlineMedium.copy(
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.4).sp,
    ),
    titleLarge = BaseTypography.titleLarge.copy(
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = BaseTypography.titleMedium.copy(
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.sp,
    ),
    titleSmall = BaseTypography.titleSmall.copy(
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.sp,
    ),
    bodyLarge = BaseTypography.bodyLarge.copy(
        lineHeight = 25.sp,
    ),
    bodyMedium = BaseTypography.bodyMedium.copy(
        lineHeight = 22.sp,
    ),
    bodySmall = BaseTypography.bodySmall.copy(
        lineHeight = 18.sp,
    ),
    labelLarge = BaseTypography.labelLarge.copy(
        fontWeight = FontWeight.Medium,
    ),
    labelMedium = BaseTypography.labelMedium.copy(
        fontWeight = FontWeight.Medium,
    ),
)

@Composable
fun MajmuTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        typography = MajmuTypography,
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
