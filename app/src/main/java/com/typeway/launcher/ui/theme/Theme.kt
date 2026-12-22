package com.typeway.launcher.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import com.typeway.launcher.data.AppThemeMode
import com.typeway.launcher.data.ColorPaletteOption

/** Resolved app dark theme (System/Light/Dark), provided at the root for widgets like SupportCard. */
val LocalAppDarkTheme = compositionLocalOf { false }

/** True when AMOLED True Black is active (dark theme + amoledBlack enabled). */
val LocalAmoledBlack = compositionLocalOf { false }

/** Resolves the effective dark/light mode from the user's App Theme setting. */
fun resolveIsDarkTheme(mode: AppThemeMode, systemDark: Boolean): Boolean = when (mode) {
    AppThemeMode.SYSTEM -> systemDark
    AppThemeMode.LIGHT -> false
    AppThemeMode.DARK -> true
}

/** Resolves the effective dark/light mode directly from a UserSettings-like theme mode. */
fun resolveThemeDark(mode: AppThemeMode, systemDark: Boolean): Boolean = resolveIsDarkTheme(mode, systemDark)

/**
 * Applies AMOLED true-black overrides in dark mode: background, surface and
 * surfaceContainerLowest become pure black while container tiers are deepened.
 */
fun applyAmoledBlack(scheme: ColorScheme, darkTheme: Boolean, amoledBlack: Boolean): ColorScheme {
    if (!darkTheme || !amoledBlack) return scheme
    return scheme.copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = Color(0xFF080808),
        surfaceContainer = Color(0xFF0E0E0E),
        surfaceContainerHigh = Color(0xFF151515),
        surfaceContainerHighest = Color(0xFF1C1C1C),
    )
}

/** Resolves the final ColorScheme for a palette + dark mode + optional dynamic colors + AMOLED. */
fun resolveTypewayColorScheme(
    palette: ColorPaletteOption,
    darkTheme: Boolean,
    dynamicColorAvailable: Boolean = false,
    dynamicScheme: ColorScheme? = null,
    amoledBlack: Boolean = false,
): ColorScheme {
    val base = when {
        palette == ColorPaletteOption.MATERIAL_YOU && dynamicColorAvailable && dynamicScheme != null -> dynamicScheme
        else -> staticSchemeFor(palette, darkTheme)
    }
    return applyAmoledBlack(base, darkTheme, amoledBlack)
}

private data class PaletteSeed(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val background: Color,
    val onBackground: Color,
    val surface: Color,
    val onSurface: Color,
    val surfaceVariant: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
)

private fun buildScheme(seed: PaletteSeed, dark: Boolean): ColorScheme {
    val base = if (dark) {
        darkColorScheme(
            primary = seed.primary,
            onPrimary = seed.onPrimary,
            primaryContainer = seed.primaryContainer,
            onPrimaryContainer = seed.onPrimaryContainer,
            secondary = seed.secondary,
            onSecondary = seed.onSecondary,
            secondaryContainer = seed.secondaryContainer,
            onSecondaryContainer = seed.onSecondaryContainer,
            tertiary = seed.tertiary,
            onTertiary = seed.onTertiary,
            tertiaryContainer = seed.tertiaryContainer,
            onTertiaryContainer = seed.onTertiaryContainer,
            background = seed.background,
            onBackground = seed.onBackground,
            surface = seed.surface,
            onSurface = seed.onSurface,
            surfaceVariant = seed.surfaceVariant,
            onSurfaceVariant = seed.onSurfaceVariant,
            outline = seed.outline,
        )
    } else {
        lightColorScheme(
            primary = seed.primary,
            onPrimary = seed.onPrimary,
            primaryContainer = seed.primaryContainer,
            onPrimaryContainer = seed.onPrimaryContainer,
            secondary = seed.secondary,
            onSecondary = seed.onSecondary,
            secondaryContainer = seed.secondaryContainer,
            onSecondaryContainer = seed.onSecondaryContainer,
            tertiary = seed.tertiary,
            onTertiary = seed.onTertiary,
            tertiaryContainer = seed.tertiaryContainer,
            onTertiaryContainer = seed.onTertiaryContainer,
            background = seed.background,
            onBackground = seed.onBackground,
            surface = seed.surface,
            onSurface = seed.onSurface,
            surfaceVariant = seed.surfaceVariant,
            onSurfaceVariant = seed.onSurfaceVariant,
            outline = seed.outline,
        )
    }
    val tint = seed.primaryContainer
    return base.copy(
        surfaceTint = seed.primary,
        inverseSurface = seed.onSurface,
        inverseOnSurface = seed.surface,
        inversePrimary = seed.primaryContainer,
        outlineVariant = lerp(seed.outline, seed.surface, 0.5f),
        surfaceContainerLowest = if (dark) lerp(seed.surface, Color.Black, 0.25f) else seed.surface,
        surfaceContainerLow = lerp(seed.surface, tint, if (dark) 0.14f else 0.35f),
        surfaceContainer = lerp(seed.surface, tint, if (dark) 0.22f else 0.55f),
        surfaceContainerHigh = lerp(seed.surface, tint, if (dark) 0.30f else 0.72f),
        surfaceContainerHighest = lerp(seed.surface, tint, if (dark) 0.38f else 0.9f),
    )
}

private val MaterialLightFallback = buildScheme(
    PaletteSeed(
        primary = Color(0xFF5B4BC4), onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFE6DEFF), onPrimaryContainer = Color(0xFF1B0F5C),
        secondary = Color(0xFF625B71), onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE8DEF8), onSecondaryContainer = Color(0xFF1D192B),
        tertiary = Color(0xFF7D5260), onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFFD8E4), onTertiaryContainer = Color(0xFF31111D),
        background = Color(0xFFFFFBFE), onBackground = Color(0xFF1C1B1F),
        surface = Color(0xFFFFFBFE), onSurface = Color(0xFF1C1B1F),
        surfaceVariant = Color(0xFFE7E0EC), onSurfaceVariant = Color(0xFF49454F),
        outline = Color(0xFF79747E),
    ),
    dark = false,
)

private val MaterialDarkFallback = buildScheme(
    PaletteSeed(
        primary = Color(0xFFC7BFFF), onPrimary = Color(0xFF2A1B7A),
        primaryContainer = Color(0xFF4233A6), onPrimaryContainer = Color(0xFFE6DEFF),
        secondary = Color(0xFFCCC2DC), onSecondary = Color(0xFF332D41),
        secondaryContainer = Color(0xFF4A4458), onSecondaryContainer = Color(0xFFE8DEF8),
        tertiary = Color(0xFFEFB8C8), onTertiary = Color(0xFF4A2532),
        tertiaryContainer = Color(0xFF633B48), onTertiaryContainer = Color(0xFFFFD8E4),
        background = Color(0xFF141218), onBackground = Color(0xFFE6E1E5),
        surface = Color(0xFF141218), onSurface = Color(0xFFE6E1E5),
        surfaceVariant = Color(0xFF49454F), onSurfaceVariant = Color(0xFFCAC4D0),
        outline = Color(0xFF938F99),
    ),
    dark = true,
)

private val SageLight = buildScheme(
    PaletteSeed(
        primary = Color(0xFF3F6B48), onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFC9EACB), onPrimaryContainer = Color(0xFF0E2A14),
        secondary = Color(0xFF52634F), onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFD5E8D0), onSecondaryContainer = Color(0xFF101F0E),
        tertiary = Color(0xFF3D6473), onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFC1E9F8), onTertiaryContainer = Color(0xFF001F29),
        background = Color(0xFFF7FBF4), onBackground = Color(0xFF191D17),
        surface = Color(0xFFF7FBF4), onSurface = Color(0xFF191D17),
        surfaceVariant = Color(0xFFDEE5D9), onSurfaceVariant = Color(0xFF424940),
        outline = Color(0xFF72796F),
    ),
    dark = false,
)
private val SageDark = buildScheme(
    PaletteSeed(
        primary = Color(0xFFA5CFA5), onPrimary = Color(0xFF0A3914),
        primaryContainer = Color(0xFF2B5134), onPrimaryContainer = Color(0xFFC1ECC1),
        secondary = Color(0xFFBACBB5), onSecondary = Color(0xFF253423),
        secondaryContainer = Color(0xFF3B4B39), onSecondaryContainer = Color(0xFFD5E8D0),
        tertiary = Color(0xFFA5CDDD), onTertiary = Color(0xFF063542),
        tertiaryContainer = Color(0xFF244B58), onTertiaryContainer = Color(0xFFC1E9F8),
        background = Color(0xFF10140F), onBackground = Color(0xFFE1E4DB),
        surface = Color(0xFF10140F), onSurface = Color(0xFFE1E4DB),
        surfaceVariant = Color(0xFF424940), onSurfaceVariant = Color(0xFFC2C9BD),
        outline = Color(0xFF8C9388),
    ),
    dark = true,
)

private val LavenderLight = buildScheme(
    PaletteSeed(
        primary = Color(0xFF65558F), onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFE9DDFF), onPrimaryContainer = Color(0xFF20123F),
        secondary = Color(0xFF625B71), onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE8DEF8), onSecondaryContainer = Color(0xFF1D192B),
        tertiary = Color(0xFF7D5260), onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFFD8E4), onTertiaryContainer = Color(0xFF31111D),
        background = Color(0xFFFDF7FF), onBackground = Color(0xFF1D1B20),
        surface = Color(0xFFFDF7FF), onSurface = Color(0xFF1D1B20),
        surfaceVariant = Color(0xFFE7E0EB), onSurfaceVariant = Color(0xFF49454E),
        outline = Color(0xFF7A757F),
    ),
    dark = false,
)
private val LavenderDark = buildScheme(
    PaletteSeed(
        primary = Color(0xFFCFBCFF), onPrimary = Color(0xFF36265D),
        primaryContainer = Color(0xFF4D3D75), onPrimaryContainer = Color(0xFFE9DDFF),
        secondary = Color(0xFFCCC2DC), onSecondary = Color(0xFF332D41),
        secondaryContainer = Color(0xFF4A4458), onSecondaryContainer = Color(0xFFE8DEF8),
        tertiary = Color(0xFFEFB8C8), onTertiary = Color(0xFF4A2532),
        tertiaryContainer = Color(0xFF633B48), onTertiaryContainer = Color(0xFFFFD8E4),
        background = Color(0xFF141218), onBackground = Color(0xFFE6E1E6),
        surface = Color(0xFF141218), onSurface = Color(0xFFE6E1E6),
        surfaceVariant = Color(0xFF49454E), onSurfaceVariant = Color(0xFFCAC4CF),
        outline = Color(0xFF948F99),
    ),
    dark = true,
)

private val PeachLight = buildScheme(
    PaletteSeed(
        primary = Color(0xFF9A4522), onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFDBCF), onPrimaryContainer = Color(0xFF381000),
        secondary = Color(0xFF77574C), onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFFFE0D4), onSecondaryContainer = Color(0xFF2C160F),
        tertiary = Color(0xFF6C5D2F), onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFF5E1A8), onTertiaryContainer = Color(0xFF231B00),
        background = Color(0xFFFFF8F5), onBackground = Color(0xFF221A17),
        surface = Color(0xFFFFF8F5), onSurface = Color(0xFF221A17),
        surfaceVariant = Color(0xFFF4DED6), onSurfaceVariant = Color(0xFF52443E),
        outline = Color(0xFF85736C),
    ),
    dark = false,
)
private val PeachDark = buildScheme(
    PaletteSeed(
        primary = Color(0xFFFFB59A), onPrimary = Color(0xFF5B1D00),
        primaryContainer = Color(0xFF7D3D22), onPrimaryContainer = Color(0xFFFFDBCF),
        secondary = Color(0xFFE7BDB0), onSecondary = Color(0xFF442A20),
        secondaryContainer = Color(0xFF5D4035), onSecondaryContainer = Color(0xFFFFDBCF),
        tertiary = Color(0xFFD8C58D), onTertiary = Color(0xFF3A2F05),
        tertiaryContainer = Color(0xFF53461B), onTertiaryContainer = Color(0xFFF5E1A8),
        background = Color(0xFF1A110E), onBackground = Color(0xFFF1DFD9),
        surface = Color(0xFF1A110E), onSurface = Color(0xFFF1DFD9),
        surfaceVariant = Color(0xFF52443E), onSurfaceVariant = Color(0xFFD8C2BA),
        outline = Color(0xFFA08D85),
    ),
    dark = true,
)

private val SkyLight = buildScheme(
    PaletteSeed(
        primary = Color(0xFF2E6178), onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFC4E8FA), onPrimaryContainer = Color(0xFF001E2B),
        secondary = Color(0xFF4E616B), onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFD1E6F1), onSecondaryContainer = Color(0xFF0A1F28),
        tertiary = Color(0xFF5E5C7E), onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFE3E0FF), onTertiaryContainer = Color(0xFF1B1A37),
        background = Color(0xFFF6FAFD), onBackground = Color(0xFF171C1F),
        surface = Color(0xFFF6FAFD), onSurface = Color(0xFF171C1F),
        surfaceVariant = Color(0xFFDCE4E8), onSurfaceVariant = Color(0xFF40484C),
        outline = Color(0xFF70787C),
    ),
    dark = false,
)
private val SkyDark = buildScheme(
    PaletteSeed(
        primary = Color(0xFF93D2F0), onPrimary = Color(0xFF003547),
        primaryContainer = Color(0xFF144C61), onPrimaryContainer = Color(0xFFC4E8FA),
        secondary = Color(0xFFB5CAD5), onSecondary = Color(0xFF20333C),
        secondaryContainer = Color(0xFF364A53), onSecondaryContainer = Color(0xFFD1E6F1),
        tertiary = Color(0xFFC7C4EA), onTertiary = Color(0xFF302F4C),
        tertiaryContainer = Color(0xFF474663), onTertiaryContainer = Color(0xFFE3E0FF),
        background = Color(0xFF0F1417), onBackground = Color(0xFFDFE3E6),
        surface = Color(0xFF0F1417), onSurface = Color(0xFFDFE3E6),
        surfaceVariant = Color(0xFF40484C), onSurfaceVariant = Color(0xFFC0C8CC),
        outline = Color(0xFF8A9296),
    ),
    dark = true,
)

private val SandLight = buildScheme(
    PaletteSeed(
        primary = Color(0xFF6E5B2F), onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFF6E7BA), onPrimaryContainer = Color(0xFF231B00),
        secondary = Color(0xFF665E4E), onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFEDE2D0), onSecondaryContainer = Color(0xFF201B10),
        tertiary = Color(0xFF4F6351), onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFD2E8D4), onTertiaryContainer = Color(0xFF0D1F12),
        background = Color(0xFFFDF9F0), onBackground = Color(0xFF1E1B16),
        surface = Color(0xFFFDF9F0), onSurface = Color(0xFF1E1B16),
        surfaceVariant = Color(0xFFEAE1D3), onSurfaceVariant = Color(0xFF4B463D),
        outline = Color(0xFF7D776B),
    ),
    dark = false,
)
private val SandDark = buildScheme(
    PaletteSeed(
        primary = Color(0xFFE0C77E), onPrimary = Color(0xFF3A2F00),
        primaryContainer = Color(0xFF564616), onPrimaryContainer = Color(0xFFF6E7BA),
        secondary = Color(0xFFD1C6B4), onSecondary = Color(0xFF363024),
        secondaryContainer = Color(0xFF4D473A), onSecondaryContainer = Color(0xFFEDE2D0),
        tertiary = Color(0xFFB7CCB9), onTertiary = Color(0xFF223526),
        tertiaryContainer = Color(0xFF384B3B), onTertiaryContainer = Color(0xFFD2E8D4),
        background = Color(0xFF15130F), onBackground = Color(0xFFE8E2D8),
        surface = Color(0xFF15130F), onSurface = Color(0xFFE8E2D8),
        surfaceVariant = Color(0xFF4B463D), onSurfaceVariant = Color(0xFFD0C7B8),
        outline = Color(0xFF999184),
    ),
    dark = true,
)

private val BlushLight = buildScheme(
    PaletteSeed(
        primary = Color(0xFF8C4A5B), onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFD9E0), onPrimaryContainer = Color(0xFF3A0717),
        secondary = Color(0xFF73575C), onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFFDDCE1), onSecondaryContainer = Color(0xFF2B1519),
        tertiary = Color(0xFF7A5732), onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFFDDB6), onTertiaryContainer = Color(0xFF2B1700),
        background = Color(0xFFFFF8F8), onBackground = Color(0xFF22191B),
        surface = Color(0xFFFFF8F8), onSurface = Color(0xFF22191B),
        surfaceVariant = Color(0xFFF4DDE0), onSurfaceVariant = Color(0xFF524346),
        outline = Color(0xFF857377),
    ),
    dark = false,
)
private val BlushDark = buildScheme(
    PaletteSeed(
        primary = Color(0xFFFFB1C2), onPrimary = Color(0xFF561D2D),
        primaryContainer = Color(0xFF733545), onPrimaryContainer = Color(0xFFFFD9E0),
        secondary = Color(0xFFE3BDC2), onSecondary = Color(0xFF42292E),
        secondaryContainer = Color(0xFF5A3F44), onSecondaryContainer = Color(0xFFFDDCE1),
        tertiary = Color(0xFFE9BF94), onTertiary = Color(0xFF432B0C),
        tertiaryContainer = Color(0xFF5C4120), onTertiaryContainer = Color(0xFFFFDDB6),
        background = Color(0xFF1A1113), onBackground = Color(0xFFF0DEE0),
        surface = Color(0xFF1A1113), onSurface = Color(0xFFF0DEE0),
        surfaceVariant = Color(0xFF524346), onSurfaceVariant = Color(0xFFD6C2C4),
        outline = Color(0xFFA08C8F),
    ),
    dark = true,
)

private val MonochromeLight = buildScheme(
    PaletteSeed(
        primary = Color(0xFF1F1F1F), onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFE4E4E4), onPrimaryContainer = Color(0xFF191919),
        secondary = Color(0xFF4A4A4A), onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE2E2E2), onSecondaryContainer = Color(0xFF1B1B1B),
        tertiary = Color(0xFF3D3D3D), onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFDCDCDC), onTertiaryContainer = Color(0xFF1A1A1A),
        background = Color(0xFFFFFFFF), onBackground = Color(0xFF1A1A1A),
        surface = Color(0xFFFFFFFF), onSurface = Color(0xFF1A1A1A),
        surfaceVariant = Color(0xFFE5E5E5), onSurfaceVariant = Color(0xFF4A4A4A),
        outline = Color(0xFF7A7A7A),
    ),
    dark = false,
)
private val MonochromeDark = buildScheme(
    PaletteSeed(
        primary = Color(0xFFE8E8E8), onPrimary = Color(0xFF1A1A1A),
        primaryContainer = Color(0xFF3A3A3A), onPrimaryContainer = Color(0xFFF2F2F2),
        secondary = Color(0xFFC4C4C4), onSecondary = Color(0xFF2A2A2A),
        secondaryContainer = Color(0xFF4A4A4A), onSecondaryContainer = Color(0xFFEDEDED),
        tertiary = Color(0xFFD6D6D6), onTertiary = Color(0xFF2A2A2A),
        tertiaryContainer = Color(0xFF454545), onTertiaryContainer = Color(0xFFF0F0F0),
        background = Color(0xFF121212), onBackground = Color(0xFFEAEAEA),
        surface = Color(0xFF121212), onSurface = Color(0xFFEAEAEA),
        surfaceVariant = Color(0xFF494949), onSurfaceVariant = Color(0xFFC8C8C8),
        outline = Color(0xFF909090),
    ),
    dark = true,
)

/** Static light/dark Material 3 scheme for a palette option. */
fun staticSchemeFor(palette: ColorPaletteOption, darkTheme: Boolean): ColorScheme = when (palette) {
    ColorPaletteOption.MATERIAL_YOU -> if (darkTheme) MaterialDarkFallback else MaterialLightFallback
    ColorPaletteOption.SAGE -> if (darkTheme) SageDark else SageLight
    ColorPaletteOption.LAVENDER -> if (darkTheme) LavenderDark else LavenderLight
    ColorPaletteOption.PEACH -> if (darkTheme) PeachDark else PeachLight
    ColorPaletteOption.SKY -> if (darkTheme) SkyDark else SkyLight
    ColorPaletteOption.SAND -> if (darkTheme) SandDark else SandLight
    ColorPaletteOption.BLUSH -> if (darkTheme) BlushDark else BlushLight
    ColorPaletteOption.MONOCHROME -> if (darkTheme) MonochromeDark else MonochromeLight
}

/** Primary swatch color for palette previews in Settings. */
fun paletteSwatchColor(palette: ColorPaletteOption, darkTheme: Boolean): Color =
    staticSchemeFor(palette, darkTheme).primary

/**
 * Typeway Material 3 theme: Material You dynamic colors on Android 12+ for MATERIAL_YOU, six
 * handcrafted pastel palettes, monochrome, and optional AMOLED true black in dark mode.
 */
@Composable
fun TypewayTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    palette: ColorPaletteOption = ColorPaletteOption.MATERIAL_YOU,
    amoledBlack: Boolean = false,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val dynamicAvailable = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val dynamicScheme = if (palette == ColorPaletteOption.MATERIAL_YOU && dynamicAvailable) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        null
    }
    val colorScheme = resolveTypewayColorScheme(
        palette = palette,
        darkTheme = darkTheme,
        dynamicColorAvailable = dynamicAvailable,
        dynamicScheme = dynamicScheme,
        amoledBlack = amoledBlack,
    )
    MaterialTheme(
        colorScheme = colorScheme,
        typography = TypewayTypography,
        content = content,
    )
}
