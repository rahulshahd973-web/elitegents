package com.elitegents.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.elitegents.app.core.model.FontStyleOption
import com.elitegents.app.core.model.ThemeModeOption
import com.elitegents.app.core.model.ThemePalette

val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(30.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

fun expressiveTypography(style: FontStyleOption): Typography {
    val family = when (style) {
        FontStyleOption.EXPRESSIVE_SANS -> FontFamily.SansSerif
        FontStyleOption.MODERN_ROUNDED -> FontFamily.Serif
        FontStyleOption.TECHNICAL_MONO -> FontFamily.Monospace
    }
    return Typography(
        displaySmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 32.sp,
            lineHeight = 38.sp,
            letterSpacing = (-0.5).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            lineHeight = 30.sp
        ),
        titleLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            lineHeight = 26.sp
        ),
        titleMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = 22.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 22.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 19.sp
        ),
        labelLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            letterSpacing = 0.2.sp
        )
    )
}

private fun paletteColors(palette: ThemePalette, dark: Boolean) = when (palette) {
    ThemePalette.VIOLET_PULSE -> if (dark) darkColorScheme(
        primary = Color(0xFF9F8CFF),
        onPrimary = Color(0xFF1A0E4D),
        primaryContainer = Color(0xFF34227A),
        onPrimaryContainer = Color(0xFFEAE5FF),
        secondary = Color(0xFF4DE2D4),
        onSecondary = Color(0xFF003733),
        tertiary = Color(0xFFFF8F8F),
        background = Color(0xFF0E0D17),
        surface = Color(0xFF151324),
        surfaceVariant = Color(0xFF232038),
        error = Color(0xFFFF6B6B)
    ) else lightColorScheme(
        primary = Color(0xFF5B3DF5),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE6E0FF),
        onPrimaryContainer = Color(0xFF1E0F66),
        secondary = Color(0xFF008A7E),
        onSecondary = Color.White,
        tertiary = Color(0xFFD9435A),
        background = Color(0xFFF6F5FC),
        surface = Color.White,
        surfaceVariant = Color(0xFFECE9F7),
        error = Color(0xFFCE2C2C)
    )

    ThemePalette.CYBER_TEAL -> if (dark) darkColorScheme(
        primary = Color(0xFF3CE6D5),
        onPrimary = Color(0xFF003732),
        primaryContainer = Color(0xFF00514A),
        onPrimaryContainer = Color(0xFF96FFF3),
        secondary = Color(0xFF9BB4FF),
        background = Color(0xFF081415),
        surface = Color(0xFF0F2022),
        surfaceVariant = Color(0xFF1B3033),
        error = Color(0xFFFF6B6B)
    ) else lightColorScheme(
        primary = Color(0xFF00877A),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFC4F6EE),
        onPrimaryContainer = Color(0xFF003630),
        secondary = Color(0xFF4562C2),
        background = Color(0xFFF2FAF9),
        surface = Color.White,
        surfaceVariant = Color(0xFFE0F0EE),
        error = Color(0xFFCE2C2C)
    )

    ThemePalette.CORAL_NOVA -> if (dark) darkColorScheme(
        primary = Color(0xFFFF857A),
        onPrimary = Color(0xFF4C110C),
        primaryContainer = Color(0xFF70211A),
        onPrimaryContainer = Color(0xFFFFDBD7),
        secondary = Color(0xFFFFC861),
        background = Color(0xFF170D0E),
        surface = Color(0xFF231416),
        surfaceVariant = Color(0xFF332023),
        error = Color(0xFFFF5E5E)
    ) else lightColorScheme(
        primary = Color(0xFFD9443B),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFFDFDC),
        onPrimaryContainer = Color(0xFF56110D),
        secondary = Color(0xFFC47B00),
        background = Color(0xFFFFF6F5),
        surface = Color.White,
        surfaceVariant = Color(0xFFF8E7E5),
        error = Color(0xFFBA1A1A)
    )

    ThemePalette.AMBER_SPARK -> if (dark) darkColorScheme(
        primary = Color(0xFFFFC54D),
        onPrimary = Color(0xFF3D2800),
        primaryContainer = Color(0xFF5B3D00),
        onPrimaryContainer = Color(0xFFFFE6B3),
        secondary = Color(0xFF7BD3FF),
        background = Color(0xFF14110A),
        surface = Color(0xFF1F1A10),
        surfaceVariant = Color(0xFF2F281A),
        error = Color(0xFFFF6B6B)
    ) else lightColorScheme(
        primary = Color(0xFFB87500),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFFE9BD),
        onPrimaryContainer = Color(0xFF3D2600),
        secondary = Color(0xFF0077A8),
        background = Color(0xFFFFFBF2),
        surface = Color.White,
        surfaceVariant = Color(0xFFF5ECD8),
        error = Color(0xFFCE2C2C)
    )

    ThemePalette.DYNAMIC -> paletteColors(ThemePalette.VIOLET_PULSE, dark)
}

@Composable
fun ElitegentsTheme(
    palette: ThemePalette,
    fontStyle: FontStyleOption,
    themeMode: ThemeModeOption,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeModeOption.SYSTEM -> isSystemInDarkTheme()
        ThemeModeOption.LIGHT -> false
        ThemeModeOption.DARK -> true
    }
    val context = LocalContext.current
    val colorScheme = if (palette == ThemePalette.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        paletteColors(palette, darkTheme)
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = expressiveTypography(fontStyle),
        shapes = ExpressiveShapes,
        content = content
    )
}
