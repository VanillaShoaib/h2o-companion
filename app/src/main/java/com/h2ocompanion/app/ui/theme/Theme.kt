package com.h2ocompanion.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.os.Build

private val LightColors = lightColorScheme(
    primary = AquaPrimary,
    onPrimary = AquaOnPrimary,
    primaryContainer = AquaPrimaryContainer,
    onPrimaryContainer = AquaOnPrimaryContainer,
    secondary = AquaSecondary,
    onSecondary = AquaOnSecondary,
    secondaryContainer = AquaSecondaryContainer,
    onSecondaryContainer = AquaOnSecondaryContainer,
    tertiary = AquaTertiary,
    onTertiary = AquaOnTertiary,
    tertiaryContainer = AquaTertiaryContainer,
    onTertiaryContainer = AquaOnTertiaryContainer,
    background = AquaBackground,
    onBackground = AquaOnBackground,
    surface = AquaSurface,
    onSurface = AquaOnSurface,
    surfaceVariant = AquaSurfaceVariant,
    onSurfaceVariant = AquaOnSurfaceVariant,
    outline = AquaOutline,
    outlineVariant = AquaOutlineVariant,
)

private val DarkColors = darkColorScheme(
    primary = AquaDarkPrimary,
    onPrimary = AquaDarkOnPrimary,
    primaryContainer = AquaDarkPrimaryContainer,
    onPrimaryContainer = AquaDarkOnPrimaryContainer,
    secondary = AquaDarkSecondary,
    onSecondary = AquaDarkOnSecondary,
    secondaryContainer = AquaDarkSecondaryContainer,
    onSecondaryContainer = AquaDarkOnSecondaryContainer,
    tertiary = AquaDarkTertiary,
    onTertiary = AquaDarkOnTertiary,
    tertiaryContainer = AquaDarkTertiaryContainer,
    onTertiaryContainer = AquaDarkOnTertiaryContainer,
    background = AquaDarkBackground,
    onBackground = AquaDarkOnBackground,
    surface = AquaDarkSurface,
    onSurface = AquaDarkOnSurface,
    surfaceVariant = AquaDarkSurfaceVariant,
    onSurfaceVariant = AquaDarkOnSurfaceVariant,
    outline = AquaDarkOutline,
    outlineVariant = AquaDarkOutlineVariant,
)

private val H2OTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 38.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.3).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 25.sp,
        lineHeight = 31.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 27.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.1.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.2.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
    ),
)

private val H2OShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun H2OTheme(
    darkTheme: Boolean = androidx.compose.foundation.isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colors = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && darkTheme ->
            dynamicDarkColorScheme(context)
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            dynamicLightColorScheme(context)
        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colors,
        typography = H2OTypography,
        shapes = H2OShapes,
        content = content,
    )
}
