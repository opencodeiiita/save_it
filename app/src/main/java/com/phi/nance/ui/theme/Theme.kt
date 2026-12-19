package com.phi.nance.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// ════════════════════════════════════════════════════════════════════════════
//  DARK SCHEME — Deep, premium, HypeLauncher-inspired
// ════════════════════════════════════════════════════════════════════════════

private val DarkColorScheme = darkColorScheme(
    primary                = PhiBlue400,
    onPrimary              = PhiSlate950,
    primaryContainer       = PhiBlue900,
    onPrimaryContainer     = PhiBlue100,
    secondary              = PhiTeal300,
    onSecondary            = PhiSlate950,
    secondaryContainer     = PhiTeal900,
    onSecondaryContainer   = PhiTeal100,
    tertiary               = PhiAmber300,
    onTertiary             = PhiSlate950,
    tertiaryContainer      = PhiAmber900,
    onTertiaryContainer    = PhiAmber100,
    error                  = PhiCoral400,
    onError                = PhiSlate50,
    errorContainer         = PhiCoral900,
    onErrorContainer       = PhiCoral100,
    background             = PhiSlate950,
    onBackground           = PhiSlate100,
    surface                = PhiSlate900,
    onSurface              = PhiSlate100,
    surfaceVariant         = PhiSlate800,
    onSurfaceVariant       = PhiSlate400,
    outline                = PhiSlate700,
    outlineVariant         = PhiSlate800,
    surfaceContainerLowest = PhiSlate950,
    surfaceContainerLow    = PhiSlate900,
    surfaceContainer       = PhiSlate800,
    surfaceContainerHigh   = PhiSlate700,
    surfaceContainerHighest = PhiSlate700,
    inverseSurface         = PhiSlate100,
    inverseOnSurface       = PhiSlate950,
    inversePrimary         = PhiBlue600,
    scrim                  = Color(0xBF000000)
)

// ════════════════════════════════════════════════════════════════════════════
//  LIGHT SCHEME — Clean, airy, professional
// ════════════════════════════════════════════════════════════════════════════

private val LightColorScheme = lightColorScheme(
    primary                = PhiBlue600,
    onPrimary              = Color.White,
    primaryContainer       = PhiBlue100,
    onPrimaryContainer     = PhiBlue900,
    secondary              = PhiTeal600,
    onSecondary            = Color.White,
    secondaryContainer     = PhiTeal100,
    onSecondaryContainer   = PhiTeal900,
    tertiary               = PhiAmber600,
    onTertiary             = Color.White,
    tertiaryContainer      = PhiAmber100,
    onTertiaryContainer    = PhiAmber900,
    error                  = PhiCoral600,
    onError                = Color.White,
    errorContainer         = PhiCoral100,
    onErrorContainer       = PhiCoral900,
    background             = PhiSlate50,
    onBackground           = PhiSlate900,
    surface                = Color.White,
    onSurface              = PhiSlate900,
    surfaceVariant         = PhiSlate100,
    onSurfaceVariant       = PhiSlate600,
    outline                = PhiSlate300,
    outlineVariant         = PhiSlate200,
    surfaceContainerLow    = PhiSlate50,
    surfaceContainer       = PhiSlate100,
    surfaceContainerHigh   = PhiSlate200,
    surfaceContainerHighest = PhiSlate300,
    inverseSurface         = PhiSlate900,
    inverseOnSurface       = PhiSlate50,
    inversePrimary         = PhiBlue400
)

// ════════════════════════════════════════════════════════════════════════════
//  THEME ENTRY POINT
// ════════════════════════════════════════════════════════════════════════════

@Composable
fun PhiNanceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else      -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography  = Typography,
        shapes      = PhiShapes,
        content     = content
    )
}

// ════════════════════════════════════════════════════════════════════════════
//  SHAPE THEMING
// ════════════════════════════════════════════════════════════════════════════

val PhiShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small      = RoundedCornerShape(8.dp),
    medium     = RoundedCornerShape(16.dp),
    large      = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)