package com.likhon.totomusic.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.likhon.totomusic.R
import com.likhon.totomusic.data.Settings
import com.likhon.totomusic.data.FontStyleChoice
import com.likhon.totomusic.data.ThemeMode

/** VEXON MUSIC brand palette — ghost white / black / signature red. */
object TotoColors {
    val NearBlack = Color(0xFF0A0A0C)
    val Violet = Color(0xFFD0021A) // Vexon signature red (sampled from ghost icon)
    val Pink = Color(0xFFFF5A3C) // ember orange-red gradient partner
    val AuraPink = Color(0xFFFF8A7A)
    val DeepSurface = Color(0xFF141416)
    val RaisedSurface = Color(0xFF1E1E22)
    val SoftWhite = Color(0xFFF7F7F8) // ghost white
    val MutedOnDark = Color(0xFFC9C9D1)
    val DeepViolet = Color(0xFF7A0C14) // deep blood red
    val ElectricPurple = Color(0xFFFF2E3E) // bright vexon red
    val Divider = Color(0xFF2A2A2E)
}

@Composable
fun TotoTheme(
    settings: Settings,
    content: @Composable () -> Unit
) {
    val accent = if (settings.accentColor == 0xFF8B5CF6L) TotoColors.Violet else Color(settings.accentColor) // migrate old violet default to Vexon red
    val systemDark = isSystemInDarkTheme()

    val baseScheme = when (settings.themeMode) {
        ThemeMode.LIGHT -> lightColorScheme(
            primary = accent,
            onPrimary = Color.White,
            secondary = TotoColors.Pink,
            onSecondary = Color.White,
            tertiary = TotoColors.AuraPink,
            background = Color(0xFFFAFAFA),
            onBackground = Color(0xFF141416),
            surface = Color.White,
            onSurface = Color(0xFF141416),
            surfaceVariant = Color(0xFFF1F1F4),
            onSurfaceVariant = Color(0xFF3F3F46),
            outline = Color(0xFFE2E2E7)
        )

        ThemeMode.DARK -> darkColorScheme(
            primary = accent,
            onPrimary = Color.White,
            secondary = TotoColors.Pink,
            onSecondary = Color.White,
            tertiary = TotoColors.AuraPink,
            background = Color(0xFF0F0F11),
            onBackground = TotoColors.SoftWhite,
            surface = Color(0xFF171719),
            onSurface = TotoColors.SoftWhite,
            surfaceVariant = Color(0xFF232326),
            onSurfaceVariant = TotoColors.MutedOnDark,
            outline = Color(0xFF343438)
        )

        ThemeMode.TOTO -> darkColorScheme(
            primary = accent,
            onPrimary = Color.White,
            primaryContainer = Color(0xFF3D0A10),
            onPrimaryContainer = Color(0xFFFFE3E0),
            secondary = TotoColors.Pink,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFF3A1710),
            onSecondaryContainer = Color(0xFFFFE0D6),
            tertiary = TotoColors.AuraPink,
            background = TotoColors.NearBlack,
            onBackground = TotoColors.SoftWhite,
            surface = TotoColors.DeepSurface,
            onSurface = TotoColors.SoftWhite,
            surfaceVariant = TotoColors.RaisedSurface,
            onSurfaceVariant = TotoColors.MutedOnDark,
            outline = Color(0xFF33272A),
            outlineVariant = Color(0xFF262022)
        )

        ThemeMode.SYSTEM -> if (systemDark) {
            darkColorScheme(
                primary = accent,
                onPrimary = Color.White,
                secondary = TotoColors.Pink,
                onSecondary = Color.White,
                tertiary = TotoColors.AuraPink,
                background = Color(0xFF0F0F11),
                onBackground = TotoColors.SoftWhite,
                surface = Color(0xFF171719),
                onSurface = TotoColors.SoftWhite,
                surfaceVariant = Color(0xFF232326),
                onSurfaceVariant = TotoColors.MutedOnDark,
                outline = Color(0xFF343438)
            )
        } else {
            lightColorScheme(
                primary = accent,
                onPrimary = Color.White,
                secondary = TotoColors.Pink,
                onSecondary = Color.White,
                tertiary = TotoColors.AuraPink,
                background = Color(0xFFFAFAFA),
                onBackground = Color(0xFF141416),
                surface = Color.White,
                onSurface = Color(0xFF141416),
                surfaceVariant = Color(0xFFF1F1F4),
                onSurfaceVariant = Color(0xFF3F3F46),
                outline = Color(0xFFE2E2E7)
            )
        }
    }

    val isDark = settings.themeMode == ThemeMode.DARK || settings.themeMode == ThemeMode.TOTO ||
        (settings.themeMode == ThemeMode.SYSTEM && systemDark)
    val colorScheme = when {
        settings.pookieMode -> baseScheme.copy(
            primary = Color(0xFFE75480),
            onPrimary = Color.White,
            secondary = Color(0xFFFF8FAB),
            tertiary = Color(0xFFB388FF),
            background = if (isDark) Color(0xFF2A1622) else Color(0xFFFFF5F9),
            onBackground = if (isDark) Color(0xFFFFE3EE) else Color(0xFF4A1530),
            surface = if (isDark) Color(0xFF38202E) else Color.White,
            onSurface = if (isDark) Color(0xFFFFE3EE) else Color(0xFF4A1530),
            surfaceVariant = if (isDark) Color(0xFF4A2A3C) else Color(0xFFFFE3EE),
            onSurfaceVariant = if (isDark) Color(0xFFFFC2D6) else Color(0xFF7A3355),
            outline = if (isDark) Color(0xFF6B4257) else Color(0xFFFFC2D6)
        )
        settings.spiderMode -> baseScheme.copy(
            primary = Color(0xFFD0021A),
            onPrimary = Color.White,
            secondary = Color(0xFF2563EB),
            tertiary = Color(0xFF60A5FA),
            background = if (isDark) Color(0xFF08122E) else Color(0xFFF2F6FF),
            onBackground = if (isDark) Color(0xFFE3ECFF) else Color(0xFF0B1E4B),
            surface = if (isDark) Color(0xFF101E42) else Color.White,
            onSurface = if (isDark) Color(0xFFE3ECFF) else Color(0xFF0B1E4B),
            surfaceVariant = if (isDark) Color(0xFF1B2C57) else Color(0xFFDCE9FF),
            onSurfaceVariant = if (isDark) Color(0xFFB9CDF5) else Color(0xFF2C4470),
            outline = if (isDark) Color(0xFF33477A) else Color(0xFFB9CDF5)
        )
        else -> baseScheme
    }
    val typography = typographyFor(settings.fontStyle)
    MaterialTheme(colorScheme = colorScheme, typography = typography) {
        CompositionLocalProvider(
            LocalTextStyle provides typography.bodyMedium,
            content = content
        )
    }
}

/** Hind Siliguri — optional font choice; renders song metadata in any script correctly. */
val TotoFontFamily = FontFamily(
    Font(R.font.hind_siliguri_light, FontWeight.Light),
    Font(R.font.hind_siliguri_regular, FontWeight.Normal),
    Font(R.font.hind_siliguri_medium, FontWeight.Medium),
    Font(R.font.hind_siliguri_semibold, FontWeight.SemiBold),
    Font(R.font.hind_siliguri_bold, FontWeight.Bold)
)

/** Outfit (OFL, bundled) — English display headings and numbers. */
val OutfitFontFamily = FontFamily(
    Font(R.font.outfit, FontWeight.Medium),
    Font(R.font.outfit, FontWeight.SemiBold),
    Font(R.font.outfit, FontWeight.Bold)
)

private val baseTypography = Typography()
val TotoTypography = Typography(
    displayLarge = baseTypography.displayLarge.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold),
    displayMedium = baseTypography.displayMedium.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold),
    displaySmall = baseTypography.displaySmall.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.SemiBold),
    headlineLarge = baseTypography.headlineLarge.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold),
    headlineMedium = baseTypography.headlineMedium.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.SemiBold),
    headlineSmall = baseTypography.headlineSmall.copy(fontFamily = TotoFontFamily, fontWeight = FontWeight.Bold),
    titleLarge = baseTypography.titleLarge.copy(fontFamily = TotoFontFamily, fontWeight = FontWeight.Bold),
    titleMedium = baseTypography.titleMedium.copy(fontFamily = TotoFontFamily, fontWeight = FontWeight.SemiBold),
    titleSmall = baseTypography.titleSmall.copy(fontFamily = TotoFontFamily, fontWeight = FontWeight.SemiBold),
    bodyLarge = baseTypography.bodyLarge.copy(fontFamily = TotoFontFamily, fontSize = 17.sp, lineHeight = 24.sp),
    bodyMedium = baseTypography.bodyMedium.copy(fontFamily = TotoFontFamily, fontSize = 15.sp, lineHeight = 21.sp),
    bodySmall = baseTypography.bodySmall.copy(fontFamily = TotoFontFamily, fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = baseTypography.labelLarge.copy(fontFamily = TotoFontFamily, fontWeight = FontWeight.SemiBold, letterSpacing = 0.5.sp),
    labelMedium = baseTypography.labelMedium.copy(fontFamily = TotoFontFamily),
    labelSmall = baseTypography.labelSmall.copy(fontFamily = TotoFontFamily)
)

/** App-wide typography for the user's font-style choice (offline fonts only). */
fun typographyFor(choice: FontStyleChoice): Typography {
    val family = when (choice) {
        FontStyleChoice.HIND_SILIGURI -> TotoFontFamily
        FontStyleChoice.OUTFIT -> OutfitFontFamily
        FontStyleChoice.SYSTEM -> FontFamily.Default
        FontStyleChoice.SERIF -> FontFamily.Serif
        FontStyleChoice.MONOSPACE -> FontFamily.Monospace
    }
    if (choice == FontStyleChoice.HIND_SILIGURI) return TotoTypography
    val b = Typography()
    return Typography(
        displayLarge = b.displayLarge.copy(fontFamily = family, fontWeight = FontWeight.Bold),
        displayMedium = b.displayMedium.copy(fontFamily = family, fontWeight = FontWeight.Bold),
        displaySmall = b.displaySmall.copy(fontFamily = family, fontWeight = FontWeight.SemiBold),
        headlineLarge = b.headlineLarge.copy(fontFamily = family, fontWeight = FontWeight.Bold),
        headlineMedium = b.headlineMedium.copy(fontFamily = family, fontWeight = FontWeight.SemiBold),
        headlineSmall = b.headlineSmall.copy(fontFamily = family, fontWeight = FontWeight.Bold),
        titleLarge = b.titleLarge.copy(fontFamily = family, fontWeight = FontWeight.Bold),
        titleMedium = b.titleMedium.copy(fontFamily = family, fontWeight = FontWeight.SemiBold),
        titleSmall = b.titleSmall.copy(fontFamily = family, fontWeight = FontWeight.SemiBold),
        bodyLarge = b.bodyLarge.copy(fontFamily = family, fontSize = 17.sp, lineHeight = 24.sp),
        bodyMedium = b.bodyMedium.copy(fontFamily = family, fontSize = 15.sp, lineHeight = 21.sp),
        bodySmall = b.bodySmall.copy(fontFamily = family, fontSize = 13.sp, lineHeight = 18.sp),
        labelLarge = b.labelLarge.copy(fontFamily = family, fontWeight = FontWeight.SemiBold),
        labelMedium = b.labelMedium.copy(fontFamily = family),
        labelSmall = b.labelSmall.copy(fontFamily = family)
    )
}
