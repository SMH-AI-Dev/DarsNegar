package ir.darsnegar.ai.core

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.fontResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import ir.darsnegar.ai.R

val Vazir = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
)

// Brand palette
val Navy = Color(0xFF0C1530)
val NavySoft = Color(0xFF15213F)
val NavyCard = Color(0xFF1B2948)
val Teal = Color(0xFF23C7B4)
val TealDeep = Color(0xFF0E8E82)
val Amber = Color(0xFFF4B95C)
val Coral = Color(0xFFFF7A6E)
val Cloud = Color(0xFFF5F7FB)
val Ink = Color(0xFF17223B)
val Muted = Color(0xFF8994AC)

enum class ThemeMode { SYSTEM, LIGHT, DARK }

private val DarkScheme = darkColorScheme(
    primary = Teal,
    onPrimary = Color(0xFF04211E),
    primaryContainer = Color(0xFF0D3B37),
    onPrimaryContainer = Color(0xFFB9F6EF),
    secondary = Amber,
    onSecondary = Color(0xFF2A1C00),
    secondaryContainer = Color(0xFF3D2C0C),
    onSecondaryContainer = Color(0xFFFFE4B7),
    tertiary = Coral,
    background = Navy,
    onBackground = Color(0xFFF2F5FC),
    surface = NavySoft,
    onSurface = Color(0xFFF2F5FC),
    surfaceVariant = NavyCard,
    onSurfaceVariant = Color(0xFFC4CBE0),
    outline = Color(0xFF485575),
    outlineVariant = Color(0xFF2B3758),
    error = Color(0xFFFFB4AB),
)

private val LightScheme = lightColorScheme(
    primary = TealDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCF7F1),
    onPrimaryContainer = Color(0xFF003732),
    secondary = Color(0xFF8A5A00),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE4B7),
    onSecondaryContainer = Color(0xFF2A1C00),
    tertiary = Color(0xFFB8433A),
    background = Cloud,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFE9EDF6),
    onSurfaceVariant = Color(0xFF4E5A75),
    outline = Color(0xFF9AA5BF),
    outlineVariant = Color(0xFFDCE2EF),
    error = Color(0xFFB3261E),
)

private fun buildTypography(): Typography {
    val base = Typography()
    fun style(baseStyle: TextStyle, weight: FontWeight? = null, size: Int? = null) =
        baseStyle.copy(
            fontFamily = Vazir,
            fontWeight = weight ?: baseStyle.fontWeight,
            fontSize = size?.sp ?: baseStyle.fontSize,
        )
    return Typography(
        displayLarge = style(base.displayLarge, FontWeight.Bold),
        displayMedium = style(base.displayMedium, FontWeight.Bold),
        displaySmall = style(base.displaySmall, FontWeight.Bold),
        headlineLarge = style(base.headlineLarge, FontWeight.Bold),
        headlineMedium = style(base.headlineMedium, FontWeight.Bold),
        headlineSmall = style(base.headlineSmall, FontWeight.Bold),
        titleLarge = style(base.titleLarge, FontWeight.Bold),
        titleMedium = style(base.titleMedium, FontWeight.Bold),
        titleSmall = style(base.titleSmall, FontWeight.Bold),
        bodyLarge = style(base.bodyLarge),
        bodyMedium = style(base.bodyMedium),
        bodySmall = style(base.bodySmall),
        labelLarge = style(base.labelLarge, FontWeight.Bold),
        labelMedium = style(base.labelMedium),
        labelSmall = style(base.labelSmall),
    )
}

@Composable
fun DarsNegarTheme(
    mode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val scheme = if (dark) DarkScheme else LightScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = scheme.background.toArgb()
            window.navigationBarColor = scheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = buildTypography(),
        content = content,
    )
}
