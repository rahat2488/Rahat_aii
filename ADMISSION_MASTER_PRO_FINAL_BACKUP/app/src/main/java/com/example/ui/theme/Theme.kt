package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import com.example.data.model.FontScaleMode
import com.example.data.model.ThemeMode

private val LightColors = lightColorScheme(
    primary = MidnightNavy,
    onPrimary = CleanWhite,
    primaryContainer = androidx.compose.ui.graphics.Color(0xFFE1E8F5),
    onPrimaryContainer = MidnightNavy,
    secondary = GoldDeep,
    onSecondary = CleanWhite,
    secondaryContainer = androidx.compose.ui.graphics.Color(0xFFF7ECD2),
    onSecondaryContainer = androidx.compose.ui.graphics.Color(0xFF3E2900),
    tertiary = BurgundyRoyal,
    onTertiary = CleanWhite,
    tertiaryContainer = androidx.compose.ui.graphics.Color(0xFFF7DEE4),
    onTertiaryContainer = androidx.compose.ui.graphics.Color(0xFF420A17),
    background = LightBg,
    onBackground = LightOnBg,
    surface = LightSurface,
    onSurface = LightOnBg,
    surfaceVariant = LightSurfaceAlt,
    onSurfaceVariant = LightOnMuted,
    surfaceContainerLow = androidx.compose.ui.graphics.Color(0xFFFAFBFD),
    surfaceContainer = LightSurfaceAlt,
    surfaceContainerHigh = LightSurfaceHigh,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = BurgundyRoyal,
    onError = CleanWhite
)

private val DarkColors = darkColorScheme(
    primary = ChampagneGold,
    onPrimary = androidx.compose.ui.graphics.Color(0xFF1F1604),
    primaryContainer = androidx.compose.ui.graphics.Color(0xFF322713),
    onPrimaryContainer = androidx.compose.ui.graphics.Color(0xFFF8E7BE),
    secondary = MidnightNavyBright,
    onSecondary = androidx.compose.ui.graphics.Color(0xFF091428),
    secondaryContainer = androidx.compose.ui.graphics.Color(0xFF172744),
    onSecondaryContainer = androidx.compose.ui.graphics.Color(0xFFD5E2F8),
    tertiary = BurgundySoft,
    onTertiary = androidx.compose.ui.graphics.Color(0xFF3E0715),
    tertiaryContainer = androidx.compose.ui.graphics.Color(0xFF491523),
    onTertiaryContainer = androidx.compose.ui.graphics.Color(0xFFFFDAE2),
    background = DarkBg,
    onBackground = DarkOnBg,
    surface = DarkSurface,
    onSurface = DarkOnBg,
    surfaceVariant = DarkSurfaceAlt,
    onSurfaceVariant = DarkOnMuted,
    surfaceContainerLow = androidx.compose.ui.graphics.Color(0xFF0C111C),
    surfaceContainer = DarkSurfaceAlt,
    surfaceContainerHigh = DarkSurfaceHigh,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = BurgundySoft,
    onError = androidx.compose.ui.graphics.Color(0xFF3E0715)
)

private val SepiaColors = lightColorScheme(
    primary = SepiaPrimary,
    onPrimary = androidx.compose.ui.graphics.Color(0xFFFFFAF0),
    primaryContainer = androidx.compose.ui.graphics.Color(0xFFECD6B0),
    onPrimaryContainer = androidx.compose.ui.graphics.Color(0xFF331D00),
    secondary = SepiaSecondary,
    onSecondary = CleanWhite,
    secondaryContainer = androidx.compose.ui.graphics.Color(0xFFF2D6DC),
    onSecondaryContainer = androidx.compose.ui.graphics.Color(0xFF420A17),
    tertiary = EmeraldDeep,
    onTertiary = CleanWhite,
    tertiaryContainer = androidx.compose.ui.graphics.Color(0xFFD2E5DF),
    onTertiaryContainer = androidx.compose.ui.graphics.Color(0xFF0A3229),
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
    outlineVariant = androidx.compose.ui.graphics.Color(0xFFE0D1B6),
    error = BurgundyRoyal,
    onError = CleanWhite
)

private val AmoledColors = darkColorScheme(
    primary = ChampagneGold,
    onPrimary = androidx.compose.ui.graphics.Color(0xFF1F1604),
    primaryContainer = androidx.compose.ui.graphics.Color(0xFF2B210E),
    onPrimaryContainer = androidx.compose.ui.graphics.Color(0xFFF8E7BE),
    secondary = MidnightNavyBright,
    onSecondary = androidx.compose.ui.graphics.Color(0xFF091428),
    secondaryContainer = androidx.compose.ui.graphics.Color(0xFF101C32),
    onSecondaryContainer = androidx.compose.ui.graphics.Color(0xFFD5E2F8),
    tertiary = BurgundySoft,
    onTertiary = androidx.compose.ui.graphics.Color(0xFF3E0715),
    tertiaryContainer = androidx.compose.ui.graphics.Color(0xFF3A101B),
    onTertiaryContainer = androidx.compose.ui.graphics.Color(0xFFFFDAE2),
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
    outlineVariant = androidx.compose.ui.graphics.Color(0xFF161D2C),
    error = BurgundySoft,
    onError = androidx.compose.ui.graphics.Color(0xFF3E0715)
)

private val RahatShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private fun TextUnit.scaledBy(factor: Float): TextUnit =
    if (isSpecified) this * factor else this

private fun scaledTypography(base: Typography, scale: Float): Typography {
    if (scale == 1f) return base
    return base.copy(
        displayLarge = base.displayLarge.copy(
            fontSize = base.displayLarge.fontSize.scaledBy(scale),
            lineHeight = base.displayLarge.lineHeight.scaledBy(scale)
        ),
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
