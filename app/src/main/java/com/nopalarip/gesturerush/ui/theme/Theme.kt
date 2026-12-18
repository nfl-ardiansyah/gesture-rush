package com.nopalarip.gesturerush.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val PlayfulLightColors = lightColorScheme(
    primary = ElectricViolet,
    onPrimary = Color.White,
    primaryContainer = VioletContainer,
    onPrimaryContainer = DeepNavyInk,
    secondary = SunnyAmber,
    onSecondary = Color.White,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = AmberInk,
    tertiary = MintEmerald,
    onTertiary = Color.White,
    tertiaryContainer = MintContainer,
    onTertiaryContainer = MintInk,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorContainer,
    onErrorContainer = OnErrorContainer,
    background = CreamCanvas,
    surface = CreamCanvas,
    surfaceVariant = WarmWhiteSurface,
    outline = CreamBorder,
    outlineVariant = CreamBorder,
    onBackground = DeepNavyInk,
    onSurface = DeepNavyInk,
    onSurfaceVariant = WarmSlateInk
)

@Composable
fun TebakGayaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = PlayfulLightColors,
        typography = TebakGayaTypography,
        content = content
    )
}
