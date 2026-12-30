package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import com.example.data.model.FontScaleMode
import com.example.data.model.ThemeMode

private val LightColors = lightColorScheme(
    primary = EmeraldDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5EDE6),
    onPrimaryContainer = Color(0xFF07332A),
    secondary = GoldDeep,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFBEAC0),
    onSecondaryContainer = Color(0xFF3E2900),
    tertiary = CrimsonRoyal,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF9DADE),
    onTertiaryContainer = Color(0xFF47090F),
    background = LightBg,
    onBackground = LightOnBg,
    surface = LightSurface,
    onSurface = LightOnBg,
    surfaceVariant = LightSurfaceAlt,
    onSurfaceVariant = LightOnMuted,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightSurfaceAlt,
    surfaceContainerHigh = LightSurfaceHigh,
    outline = LightOutline,
    outlineVariant = Color(0xFFE7DFD0),
    error = CrimsonRoyal,
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = GoldBright,
    onPrimary = Color(0xFF281A00),
    primaryContainer = Color(0xFF43310D),
    onPrimaryContainer = Color(0xFFFBE4A6),
    secondary = EmeraldBright,
    onSecondary = Color(0xFF003329),
    secondaryContainer = Color(0xFF123E35),
    onSecondaryContainer = Color(0xFFA7F0DF),
    tertiary = CrimsonSoft,
    onTertiary = Color(0xFF49060E),
    tertiaryContainer = Color(0xFF56181F),
    onTertiaryContainer = Color(0xFFFFD8DC),
    background = DarkBg,
    onBackground = DarkOnBg,
    surface = DarkSurface,
    onSurface = DarkOnBg,
    surfaceVariant = DarkSurfaceAlt,
    onSurfaceVariant = DarkOnMuted,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceAlt,
    surfaceContainerHigh = DarkSurfaceHigh,
    outline = DarkOutline,
    outlineVariant = Color(0xFF212A3A),
    error = CrimsonSoft,
    onError = Color(0xFF49060E)
)

private val SepiaColors = lightColorScheme(
    primary = SepiaPrimary,
    onPrimary = Color(0xFFFFFAF0),
    primaryContainer = Color(0xFFECD5AD),
    onPrimaryContainer = Color(0xFF331D00),
    secondary = SepiaSecondary,
    onSecondary = Color(0xFFF7FBF8),
    secondaryContainer = Color(0xFFD2E2D7),
    onSecondaryContainer = Color(0xFF0D2E1E),
    tertiary = Color(0xFF8C2D2B),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF1CFCB),
    onTertiaryContainer = Color(0xFF430E0C),
    background = SepiaBg,
    onBackground = SepiaOnBg,
    surface = SepiaSurface,
    onSurface = SepiaOnBg,
    surfaceVariant = SepiaSurfaceAlt,
    onSurfaceVariant = SepiaOnMuted,
    surfaceContainerLow = SepiaSurface,
    surfaceContainer = SepiaSurfaceAlt,
    surfaceContainerHigh = SepiaSurfaceHigh,
    outline = SepiaOutline,
    outlineVariant = Color(0xFFDFD0B5),
    error = Color(0xFF8C2D2B),
    onError = Color.White
)

private val AmoledColors = darkColorScheme(
    primary = GoldBright,
    onPrimary = Color(0xFF281A00),
    primaryContainer = Color(0xFF2E2208),
    onPrimaryContainer = Color(0xFFFBE4A6),
    secondary = EmeraldBright,
    onSecondary = Color(0xFF002B22),
    secondaryContainer = Color(0xFF0B2E27),
    onSecondaryContainer = Color(0xFFA7F0DF),
    tertiary = CrimsonSoft,
    onTertiary = Color(0xFF49060E),
    tertiaryContainer = Color(0xFF3E1016),
    onTertiaryContainer = Color(0xFFFFD8DC),
    background = AmoledBg,
    onBackground = AmoledOnBg,
    surface = AmoledSurface,
    onSurface = AmoledOnBg,
    surfaceVariant = AmoledSurfaceAlt,
    onSurfaceVariant = AmoledOnMuted,
    surfaceContainerLow = AmoledBg,
    surfaceContainer = AmoledSurfaceAlt,
    surfaceContainerHigh = AmoledSurfaceHigh,
    outline = AmoledOutline,
    outlineVariant = Color(0xFF1A202B),
    error = CrimsonSoft,
    onError = Color(0xFF49060E)
)

private val RahatShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private fun TextUnit.scaledBy(factor: Float): TextUnit =
    if (isSpecified) this * factor else this

private fun scaledTypography(base: Typography, scale: Float): Typography {
    if (scale == 1f) return base
    return base.copy(
        displaySmall = base.displaySmall.copy(
            fontSize = base.displaySmall.fontSize.scaledBy(scale),
            lineHeight = base.displaySmall.lineHeight.scaledBy(scale)
        ),
        headlineMedium = base.headlineMedium.copy(
            fontSize = base.headlineMedium.fontSize.scaledBy(scale),
            lineHeight = base.headlineMedium.lineHeight.scaledBy(scale)
        ),
        headlineSmall = base.headlineSmall.copy(
            fontSize = base.headlineSmall.fontSize.scaledBy(scale),
            lineHeight = base.headlineSmall.lineHeight.scaledBy(scale)
        ),
        titleLarge = base.titleLarge.copy(
            fontSize = base.titleLarge.fontSize.scaledBy(scale),
            lineHeight = base.titleLarge.lineHeight.scaledBy(scale)
        ),
        titleMedium = base.titleMedium.copy(
            fontSize = base.titleMedium.fontSize.scaledBy(scale),
            lineHeight = base.titleMedium.lineHeight.scaledBy(scale)
        ),
        titleSmall = base.titleSmall.copy(
            fontSize = base.titleSmall.fontSize.scaledBy(scale),
            lineHeight = base.titleSmall.lineHeight.scaledBy(scale)
        ),
        bodyLarge = base.bodyLarge.copy(
            fontSize = base.bodyLarge.fontSize.scaledBy(scale),
            lineHeight = base.bodyLarge.lineHeight.scaledBy(scale)
        ),
        bodyMedium = base.bodyMedium.copy(
            fontSize = base.bodyMedium.fontSize.scaledBy(scale),
            lineHeight = base.bodyMedium.lineHeight.scaledBy(scale)
        ),
        bodySmall = base.bodySmall.copy(
            fontSize = base.bodySmall.fontSize.scaledBy(scale),
            lineHeight = base.bodySmall.lineHeight.scaledBy(scale)
        ),
        labelLarge = base.labelLarge.copy(
            fontSize = base.labelLarge.fontSize.scaledBy(scale),
            lineHeight = base.labelLarge.lineHeight.scaledBy(scale)
        ),
        labelMedium = base.labelMedium.copy(
            fontSize = base.labelMedium.fontSize.scaledBy(scale),
            lineHeight = base.labelMedium.lineHeight.scaledBy(scale)
        ),
        labelSmall = base.labelSmall.copy(
            fontSize = base.labelSmall.fontSize.scaledBy(scale),
            lineHeight = base.labelSmall.lineHeight.scaledBy(scale)
        )
    )
}

@Composable
fun RahatTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    fontScaleMode: FontScaleMode = FontScaleMode.NORMAL,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeMode) {
        ThemeMode.LIGHT -> LightColors
        ThemeMode.DARK -> DarkColors
        ThemeMode.AMOLED -> AmoledColors
        ThemeMode.SEPIA -> SepiaColors
    }
    val typography = remember(fontScaleMode) {
        scaledTypography(RahatTypography, fontScaleMode.multiplier)
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = RahatShapes,
        content = content
    )
}
