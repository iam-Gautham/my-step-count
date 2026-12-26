package com.stride.stepcounter.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Immutable
data class StrideExtendedColors(
    val success: Color,
    val successContainer: Color,
    val accentSoft: Color,
    val subtleBorder: Color,
    val cardElevated: Color
)

val LocalStrideColors = staticCompositionLocalOf {
    StrideExtendedColors(
        success = SuccessEmerald,
        successContainer = SuccessEmeraldSoftDark,
        accentSoft = PulseCoralSoftDark,
        subtleBorder = DarkOutline,
        cardElevated = DarkSurfaceElevated
    )
}

private val StrideDarkColorScheme = darkColorScheme(
    primary = PulseCoral,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = PulseCoralSoftDark,
    onPrimaryContainer = PulseCoral,
    secondary = DarkOnBackground,
    onSecondary = DarkBackground,
    secondaryContainer = DarkSurfaceElevated,
    onSecondaryContainer = DarkOnBackground,
    tertiary = SuccessEmerald,
    onTertiary = Color(0xFF061B0F),
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnBackground,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkOnSurfaceMuted,
    outline = DarkOutline,
    outlineVariant = Color(0xFF1F1F26),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF2B0000)
)

private val StrideLightColorScheme = lightColorScheme(
    primary = PulseCoralDeep,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = PulseCoralSoftLight,
    onPrimaryContainer = PulseCoralDeep,
    secondary = LightOnBackground,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = LightSurfaceElevated,
    onSecondaryContainer = LightOnBackground,
    tertiary = SuccessEmeraldDeep,
    onTertiary = Color(0xFFFFFFFF),
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnBackground,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = LightOnSurfaceMuted,
    outline = LightOutline,
    outlineVariant = Color(0xFFEBEBE3),
    error = Color(0xFFCC3333),
    onError = Color(0xFFFFFFFF)
)

private val StrideShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp)
)

@Composable
fun StrideTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> StrideDarkColorScheme
        else -> StrideLightColorScheme
    }

    val extendedColors = if (darkTheme) {
        StrideExtendedColors(
            success = SuccessEmerald,
            successContainer = SuccessEmeraldSoftDark,
            accentSoft = colorScheme.primary.copy(alpha = 0.16f),
            subtleBorder = colorScheme.outline,
            cardElevated = DarkSurfaceElevated
        )
    } else {
        StrideExtendedColors(
            success = SuccessEmeraldDeep,
            successContainer = SuccessEmeraldSoftLight,
            accentSoft = colorScheme.primary.copy(alpha = 0.10f),
            subtleBorder = colorScheme.outline,
            cardElevated = LightSurfaceElevated
        )
    }

    CompositionLocalProvider(LocalStrideColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = StrideTypography,
            shapes = StrideShapes,
            content = content
        )
    }
}

object StrideThemeExtras {
    val colors: StrideExtendedColors
        @Composable get() = LocalStrideColors.current
}
