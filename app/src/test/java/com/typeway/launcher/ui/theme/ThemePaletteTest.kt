package com.typeway.launcher.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.typeway.launcher.data.AppThemeMode
import com.typeway.launcher.data.ColorPaletteOption
import com.typeway.launcher.data.HomeTextColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemePaletteTest {

    @Test
    fun `all palettes resolve distinct light and dark schemes`() {
        for (option in ColorPaletteOption.entries) {
            val light = staticSchemeFor(option, darkTheme = false)
            val dark = staticSchemeFor(option, darkTheme = true)
            assertNotEquals("light primary for $option", light.primary, dark.primary)
            assertNotEquals("light background for $option", light.background, dark.background)
            // Light surfaces are brighter than dark surfaces.
            assertTrue("$option light bg should be bright", light.background.luminance() > dark.background.luminance())
            assertTrue("$option onPrimary contrasts primary", light.onPrimary != light.primary)
            assertTrue("$option onSurface contrasts surface", light.onSurface != light.surface)
        }
    }

    @Test
    fun `pastel palettes are visibly distinct from each other`() {
        val lightPrimaries = ColorPaletteOption.entries
            .filter { it != ColorPaletteOption.MATERIAL_YOU }
            .associateWith { staticSchemeFor(it, darkTheme = false).primary }
        assertEquals(7, lightPrimaries.values.toSet().size)
        assertEquals(Color(0xFF3F6B48), staticSchemeFor(ColorPaletteOption.SAGE, false).primary)
        assertEquals(Color(0xFF65558F), staticSchemeFor(ColorPaletteOption.LAVENDER, false).primary)
        assertEquals(Color(0xFF1F1F1F), staticSchemeFor(ColorPaletteOption.MONOCHROME, false).primary)
    }

    @Test
    fun `material you uses dynamic scheme when available otherwise static fallback`() {
        val fallback = staticSchemeFor(ColorPaletteOption.MATERIAL_YOU, darkTheme = false)
        val dynamic = staticSchemeFor(ColorPaletteOption.LAVENDER, darkTheme = false)
        val resolvedDynamic = resolveTypewayColorScheme(
            palette = ColorPaletteOption.MATERIAL_YOU,
            darkTheme = false,
            dynamicColorAvailable = true,
            dynamicScheme = dynamic,
        )
        assertEquals(dynamic, resolvedDynamic)

        val resolvedFallback = resolveTypewayColorScheme(
            palette = ColorPaletteOption.MATERIAL_YOU,
            darkTheme = false,
            dynamicColorAvailable = false,
            dynamicScheme = dynamic,
        )
        assertEquals(fallback, resolvedFallback)

        // Explicit pastel palettes ignore dynamic wallpaper colors.
        val sage = staticSchemeFor(ColorPaletteOption.SAGE, false)
        assertEquals(
            sage,
            resolveTypewayColorScheme(ColorPaletteOption.SAGE, false, dynamicColorAvailable = true, dynamicScheme = dynamic),
        )
    }

    @Test
    fun `amoled true black overrides dark surfaces only when dark mode is active`() {
        for (option in ColorPaletteOption.entries) {
            val dark = staticSchemeFor(option, darkTheme = true)
            val amoled = resolveTypewayColorScheme(
                palette = option,
                darkTheme = true,
                amoledBlack = true,
            )
            assertEquals("$option background", Color.Black, amoled.background)
            assertEquals("$option surface", Color.Black, amoled.surface)
            assertEquals("$option lowest", Color.Black, amoled.surfaceContainerLowest)
            assertTrue("$option low should be deepened", amoled.surfaceContainerLow.luminance() < 0.05f)
            assertTrue("$option container should be deepened", amoled.surfaceContainer.luminance() < 0.08f)
            assertTrue("$option primary kept", amoled.primary == dark.primary)

            val notAmoled = resolveTypewayColorScheme(option, darkTheme = true, amoledBlack = false)
            assertEquals(dark, notAmoled)

            val light = staticSchemeFor(option, darkTheme = false)
            val lightWithFlag = resolveTypewayColorScheme(option, darkTheme = false, amoledBlack = true)
            assertEquals("$option light mode unaffected", light, lightWithFlag)
            assertNotEquals(Color.Black, lightWithFlag.background)
        }
    }

    @Test
    fun `applyAmoledBlack is a no-op outside dark mode or when disabled`() {
        val dark = staticSchemeFor(ColorPaletteOption.SKY, true)
        assertEquals(dark, applyAmoledBlack(dark, darkTheme = false, amoledBlack = true))
        assertEquals(dark, applyAmoledBlack(dark, darkTheme = true, amoledBlack = false))
        assertNotEquals(dark, applyAmoledBlack(dark, darkTheme = true, amoledBlack = true))
    }

    @Test
    fun `app theme mode resolves system light and dark correctly`() {
        assertTrue(resolveIsDarkTheme(AppThemeMode.SYSTEM, systemDark = true))
        assertFalse(resolveIsDarkTheme(AppThemeMode.SYSTEM, systemDark = false))
        assertFalse(resolveIsDarkTheme(AppThemeMode.LIGHT, systemDark = true))
        assertFalse(resolveIsDarkTheme(AppThemeMode.LIGHT, systemDark = false))
        assertTrue(resolveIsDarkTheme(AppThemeMode.DARK, systemDark = false))
        assertTrue(resolveIsDarkTheme(AppThemeMode.DARK, systemDark = true))
        assertEquals(resolveIsDarkTheme(AppThemeMode.DARK, false), resolveThemeDark(AppThemeMode.DARK, false))
    }

    @Test
    fun `home overlay palette resolves light dark and auto by wallpaper luminance`() {
        assertEquals(LightHomeOverlayPalette, resolveHomeOverlayPalette(HomeTextColor.LIGHT, 0.95f))
        assertEquals(DarkHomeOverlayPalette, resolveHomeOverlayPalette(HomeTextColor.DARK, 0.05f))
        assertEquals(DarkHomeOverlayPalette, resolveHomeOverlayPalette(HomeTextColor.AUTO, 0.8f))
        assertEquals(LightHomeOverlayPalette, resolveHomeOverlayPalette(HomeTextColor.AUTO, 0.2f))
        assertEquals(LightHomeOverlayPalette, resolveHomeOverlayPalette(HomeTextColor.AUTO, null))
        assertNotEquals(LightHomeOverlayPalette.textColor, DarkHomeOverlayPalette.textColor)
    }
}
