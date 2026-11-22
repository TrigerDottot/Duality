package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.domain.model.MotivationMode

private val HeroLightColorScheme = lightColorScheme(
    primary = HeroChampagneGold,
    onPrimary = Color.White,
    primaryContainer = HeroGoldContainer,
    onPrimaryContainer = HeroInk,
    secondary = HeroSage,
    onSecondary = Color.White,
    background = HeroAlabaster,
    onBackground = HeroInk,
    surface = HeroPaper,
    onSurface = HeroInk,
    surfaceVariant = HeroWarmStone,
    onSurfaceVariant = HeroMutedInk,
    outline = Color(0xFFD6CEBE),
    error = VillainLightCrimson,
    onError = Color.White
)

private val HeroDarkColorScheme = darkColorScheme(
    primary = HeroNightGold,
    onPrimary = HeroInk,
    primaryContainer = Color(0xFF3D3118),
    onPrimaryContainer = HeroNightIvory,
    secondary = Color(0xFF6BA693),
    onSecondary = HeroInk,
    background = HeroNightBg,
    onBackground = HeroNightIvory,
    surface = HeroNightSurface,
    onSurface = HeroNightIvory,
    surfaceVariant = HeroNightSurfaceElevated,
    onSurfaceVariant = Color(0xFFA8A399),
    outline = Color(0xFF343844),
    error = VillainCrimson,
    onError = Color.White
)

private val VillainDarkColorScheme = darkColorScheme(
    primary = VillainCrimson,
    onPrimary = Color.White,
    primaryContainer = VillainCrimsonDark,
    onPrimaryContainer = VillainFrost,
    secondary = VillainAmber,
    onSecondary = VillainVoid,
    background = VillainVoid,
    onBackground = VillainFrost,
    surface = VillainObsidian,
    onSurface = VillainFrost,
    surfaceVariant = VillainGunmetal,
    onSurfaceVariant = VillainSteel,
    outline = Color(0xFF282E3D),
    error = Color(0xFFFF6B6B),
    onError = VillainVoid
)

private val VillainLightColorScheme = lightColorScheme(
    primary = VillainLightCrimson,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFADBD8),
    onPrimaryContainer = VillainLightInk,
    secondary = Color(0xFF475569),
    onSecondary = Color.White,
    background = VillainLightBg,
    onBackground = VillainLightInk,
    surface = VillainLightSurface,
    onSurface = VillainLightInk,
    surfaceVariant = Color(0xFFE4E5E9),
    onSurfaceVariant = Color(0xFF525866),
    outline = Color(0xFFD0D3DC),
    error = VillainLightCrimson,
    onError = Color.White
)

val DualityShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun DualityTheme(
    mode: MotivationMode = MotivationMode.HERO,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = when (mode) {
        MotivationMode.HERO -> if (darkTheme) HeroDarkColorScheme else HeroLightColorScheme
        MotivationMode.VILLAIN -> if (darkTheme) VillainDarkColorScheme else VillainLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = DualityTypography,
        shapes = DualityShapes,
        content = content
    )
}
