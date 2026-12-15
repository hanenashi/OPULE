package dev.hanenashi.opule.nativeapp

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import android.app.Activity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val darkColors = darkColorScheme(
    primary = Color(0xFFFF963E),
    onPrimary = Color(0xFF17110C),
    primaryContainer = Color(0xFF502E14),
    onPrimaryContainer = Color(0xFFFFD9BD),
    secondary = Color(0xFFC0B9B4),
    onSecondary = Color(0xFF171717),
    secondaryContainer = Color(0xFF303030),
    onSecondaryContainer = Color(0xFFE8E8E8),
    background = Color(0xFF101010),
    onBackground = Color(0xFFE8E8E8),
    surface = Color(0xFF101010),
    onSurface = Color(0xFFE8E8E8),
    surfaceContainerLow = Color(0xFF171717),
    surfaceContainer = Color(0xFF1D1D1D),
    surfaceContainerHigh = Color(0xFF272727),
    surfaceContainerHighest = Color(0xFF303030),
    surfaceVariant = Color(0xFF303030),
    onSurfaceVariant = Color(0xFFC0BAB6),
    outline = Color(0xFF8C8580),
    outlineVariant = Color(0xFF494542),
)

private val lightColors = lightColorScheme(
    primary = Color(0xFF9C4100),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDBC1),
    onPrimaryContainer = Color(0xFF371900),
    secondary = Color(0xFF6D5747),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF0E2D5),
    onSecondaryContainer = Color(0xFF33251A),
    background = Color(0xFFFFFBF7),
    onBackground = Color(0xFF211A15),
    surface = Color(0xFFFFFBF7),
    onSurface = Color(0xFF211A15),
    surfaceContainerLow = Color(0xFFF9F2EB),
    surfaceContainer = Color(0xFFF3EAE1),
    surfaceContainerHigh = Color(0xFFEEE3D9),
    surfaceContainerHighest = Color(0xFFE8DCD0),
    surfaceVariant = Color(0xFFF3E5D9),
    onSurfaceVariant = Color(0xFF53463D),
    outline = Color(0xFF817268),
    outlineVariant = Color(0xFFD0C2B7),
)

private val controlShape = RoundedCornerShape(6.dp)
private val shapes = Shapes(extraSmall = controlShape, small = controlShape, medium = RoundedCornerShape(8.dp))
private val typography = Typography().let {
    it.copy(titleLarge = it.titleLarge.copy(fontSize = 20.sp), bodyMedium = it.bodyMedium.copy(fontSize = 14.sp))
}

@Composable
internal fun OpuleTheme(appearance: Appearance, content: @Composable () -> Unit) {
    val dark = when (appearance) {
        Appearance.SYSTEM -> isSystemInDarkTheme()
        Appearance.DARK -> true
        Appearance.LIGHT -> false
    }
    val view = LocalView.current
    SideEffect {
        val activity = view.context as? Activity
        if (activity != null) {
            WindowCompat.getInsetsController(activity.window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }
    MaterialTheme(
        colorScheme = if (dark) darkColors else lightColors,
        typography = typography,
        shapes = shapes,
        content = content,
    )
}
