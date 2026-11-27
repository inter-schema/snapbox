package com.example.ui.theme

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val SnapBoxDarkColorScheme = darkColorScheme(
    primary = MelonCoral,
    onPrimary = InkEspresso,
    primaryContainer = ColorTokensDark.CoralContainer,
    onPrimaryContainer = WarmSeashell,
    secondary = SageMint,
    onSecondary = InkEspresso,
    secondaryContainer = ColorTokensDark.SageContainer,
    onSecondaryContainer = SageMint,
    tertiary = PeachApricot,
    onTertiary = InkEspresso,
    tertiaryContainer = ColorTokensDark.AmberContainer,
    onTertiaryContainer = PeachApricot,
    background = NightCharcoal,
    onBackground = NightOnSurface,
    surface = NightSurface,
    onSurface = NightOnSurface,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightOnSurfaceVariant,
    outline = NightOutline,
    outlineVariant = NightSurfaceVariant,
    error = ErrorSoftContainer,
    onError = InkEspresso,
    errorContainer = ErrorTerracotta,
    onErrorContainer = WarmSeashell
)

private object ColorTokensDark {
    val CoralContainer = androidx.compose.ui.graphics.Color(0xFF5A2C25)
    val SageContainer = androidx.compose.ui.graphics.Color(0xFF284239)
    val AmberContainer = androidx.compose.ui.graphics.Color(0xFF4F321A)
}

private val SnapBoxLightColorScheme = lightColorScheme(
    primary = CoralAccent,
    onPrimary = CoralOnAccent,
    primaryContainer = BlushPink,
    onPrimaryContainer = InkEspresso,
    secondary = SageDeep,
    onSecondary = WarmSeashell,
    secondaryContainer = SageMint,
    onSecondaryContainer = InkEspresso,
    tertiary = AmberDeep,
    onTertiary = WarmSeashell,
    tertiaryContainer = PeachApricot,
    onTertiaryContainer = InkEspresso,
    background = WarmSeashell,
    onBackground = InkEspresso,
    surface = WarmSeashell,
    onSurface = InkEspresso,
    surfaceVariant = MistyRose,
    onSurfaceVariant = InkMuted,
    surfaceContainerLow = ChampagneCream,
    surfaceContainer = WarmLinen,
    surfaceContainerHigh = SoftAlabaster,
    outline = RoseOutline,
    outlineVariant = SoftAlabaster,
    error = ErrorTerracotta,
    onError = CoralOnAccent,
    errorContainer = ErrorSoftContainer,
    onErrorContainer = InkEspresso
)

val SnapBoxShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SnapBoxTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Keep custom Coolors pastel palette by default so brand colors are preserved
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> SnapBoxDarkColorScheme
        else -> SnapBoxLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SnapBoxTypography,
        shapes = SnapBoxShapes,
        content = content
    )
}
