package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class OrbixVisualTokens(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val gameObject: Color,
    val onGameObject: Color,
    val mutedInk: Color,
    val hairline: Color,
    val glowColor: Color,
    val shadowColor: Color,
    val collisionAccent: Color
)

val LocalOrbixTokens = staticCompositionLocalOf {
    OrbixVisualTokens(
        isDark = false,
        background = OrbixLightBackground,
        surface = OrbixLightSurface,
        surfaceVariant = OrbixLightSurfaceVariant,
        gameObject = OrbixLightInk,
        onGameObject = OrbixLightOnInk,
        mutedInk = OrbixLightMutedInk,
        hairline = OrbixLightHairline,
        glowColor = Color.Transparent,
        shadowColor = Color(0x14000000),
        collisionAccent = OrbixCollisionRed
    )
}

private val LightColorScheme = lightColorScheme(
    primary = OrbixLightInk,
    onPrimary = OrbixLightOnInk,
    secondary = OrbixLightMutedInk,
    onSecondary = OrbixLightOnInk,
    background = OrbixLightBackground,
    onBackground = OrbixLightInk,
    surface = OrbixLightSurface,
    onSurface = OrbixLightInk,
    surfaceVariant = OrbixLightSurfaceVariant,
    onSurfaceVariant = OrbixLightMutedInk,
    outline = OrbixLightHairline,
    error = OrbixCollisionRed,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = OrbixDarkInk,
    onPrimary = OrbixDarkOnInk,
    secondary = OrbixDarkMutedInk,
    onSecondary = OrbixDarkOnInk,
    background = OrbixDarkBackground,
    onBackground = OrbixDarkInk,
    surface = OrbixDarkSurface,
    onSurface = OrbixDarkInk,
    surfaceVariant = OrbixDarkSurfaceVariant,
    onSurfaceVariant = OrbixDarkMutedInk,
    outline = OrbixDarkHairline,
    error = OrbixCollisionRedDark,
    onError = Color.Black
)

@Composable
fun OrbixTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val animSpec = tween<Color>(durationMillis = 280)

    val bg by animateColorAsState(
        targetValue = if (darkTheme) OrbixDarkBackground else OrbixLightBackground,
        animationSpec = animSpec,
        label = "bgColor"
    )
    val surface by animateColorAsState(
        targetValue = if (darkTheme) OrbixDarkSurface else OrbixLightSurface,
        animationSpec = animSpec,
        label = "surfaceColor"
    )
    val surfaceVariant by animateColorAsState(
        targetValue = if (darkTheme) OrbixDarkSurfaceVariant else OrbixLightSurfaceVariant,
        animationSpec = animSpec,
        label = "surfaceVariantColor"
    )
    val ink by animateColorAsState(
        targetValue = if (darkTheme) OrbixDarkInk else OrbixLightInk,
        animationSpec = animSpec,
        label = "inkColor"
    )
    val onInk by animateColorAsState(
        targetValue = if (darkTheme) OrbixDarkOnInk else OrbixLightOnInk,
        animationSpec = animSpec,
        label = "onInkColor"
    )
    val mutedInk by animateColorAsState(
        targetValue = if (darkTheme) OrbixDarkMutedInk else OrbixLightMutedInk,
        animationSpec = animSpec,
        label = "mutedInkColor"
    )
    val hairline by animateColorAsState(
        targetValue = if (darkTheme) OrbixDarkHairline else OrbixLightHairline,
        animationSpec = animSpec,
        label = "hairlineColor"
    )

    val tokens = OrbixVisualTokens(
        isDark = darkTheme,
        background = bg,
        surface = surface,
        surfaceVariant = surfaceVariant,
        gameObject = ink,
        onGameObject = onInk,
        mutedInk = mutedInk,
        hairline = hairline,
        glowColor = if (darkTheme) Color.White.copy(alpha = 0.22f) else Color.Transparent,
        shadowColor = if (darkTheme) Color.Transparent else Color(0x16000000),
        collisionAccent = if (darkTheme) OrbixCollisionRedDark else OrbixCollisionRed
    )

    val colorScheme = if (darkTheme) {
        DarkColorScheme.copy(
            background = bg,
            surface = surface,
            surfaceVariant = surfaceVariant,
            primary = ink,
            onPrimary = onInk,
            onBackground = ink,
            onSurface = ink,
            onSurfaceVariant = mutedInk,
            outline = hairline
        )
    } else {
        LightColorScheme.copy(
            background = bg,
            surface = surface,
            surfaceVariant = surfaceVariant,
            primary = ink,
            onPrimary = onInk,
            onBackground = ink,
            onSurface = ink,
            onSurfaceVariant = mutedInk,
            outline = hairline
        )
    }

    CompositionLocalProvider(LocalOrbixTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = OrbixTypography,
            content = content
        )
    }
}
