package com.typeway.launcher.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.typeway.launcher.LauncherViewModel
import com.typeway.launcher.R
import com.typeway.launcher.data.AppThemeMode
import com.typeway.launcher.data.AtAGlanceAlignment
import com.typeway.launcher.data.ClockFontWeightOption
import com.typeway.launcher.data.ColorPaletteOption
import com.typeway.launcher.data.HomeTextColor
import com.typeway.launcher.data.UserSettings
import com.typeway.launcher.ui.theme.LocalAppDarkTheme
import com.typeway.launcher.ui.theme.paletteSwatchColor
import com.typeway.launcher.ui.theme.resolveIsDarkTheme

/** Appearance: App Theme (System/Light/Dark), color palettes, AMOLED black, Home typography & haptics. */
@Composable
fun AppearanceSettingsSection(
    viewModel: LauncherViewModel,
    settings: UserSettings,
    modifier: Modifier = Modifier,
) {
    val darkTheme = LocalAppDarkTheme.current
    val paletteOptions = ColorPaletteOption.entries

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SettingsCard {
            Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp)) {
                Text(
                    text = stringResource(R.string.settings_app_theme_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.settings_app_theme_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        SettingsChoiceChip(
                            label = stringResource(appThemeLabelRes(mode)),
                            selected = settings.appThemeMode == mode,
                            onClick = { viewModel.setAppThemeMode(mode) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            SettingsDivider()

            SettingsToggleRow(
                title = stringResource(R.string.settings_amoled_black_title),
                description = stringResource(R.string.settings_amoled_black_summary),
                checked = settings.amoledBlack,
                onCheckedChange = viewModel::setAmoledBlack,
            )

            SettingsDivider()

            Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp)) {
                Text(
                    text = stringResource(R.string.settings_color_palette_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.settings_color_palette_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                paletteOptions.chunked(4).forEach { rowOptions ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        rowOptions.forEach { option ->
                            PaletteSwatchItem(
                                option = option,
                                selected = settings.colorPalette == option,
                                darkTheme = darkTheme,
                                onClick = { viewModel.setColorPalette(option) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(4 - rowOptions.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        SettingsCard {
            Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp)) {
                Text(
                    text = stringResource(R.string.settings_home_text_color_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.settings_home_text_color_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HomeTextColor.entries.forEach { color ->
                        SettingsChoiceChip(
                            label = stringResource(homeTextColorLabelRes(color)),
                            selected = settings.homeTextColor == color,
                            onClick = { viewModel.setHomeTextColor(color) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            SettingsDivider()

            Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp)) {
                Text(
                    text = stringResource(R.string.settings_at_a_glance_alignment_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.settings_at_a_glance_alignment_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AtAGlanceAlignment.entries.forEach { alignment ->
                        SettingsChoiceChip(
                            label = stringResource(alignmentLabelRes(alignment)),
                            selected = settings.atAGlanceAlignment == alignment,
                            onClick = { viewModel.setAtAGlanceAlignment(alignment) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            SettingsDivider()

            Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp)) {
                Text(
                    text = stringResource(R.string.settings_clock_font_weight_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.settings_clock_font_weight_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                ClockFontWeightOption.entries.chunked(2).forEach { rowOptions ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowOptions.forEach { weight ->
                            SettingsChoiceChip(
                                label = stringResource(clockWeightLabelRes(weight)),
                                selected = settings.clockFontWeight == weight,
                                onClick = { viewModel.setClockFontWeight(weight) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.size(6.dp))
                }
            }

            SettingsDivider()

            SettingsToggleRow(
                title = stringResource(R.string.settings_haptics_title),
                description = stringResource(R.string.settings_haptics_summary),
                checked = settings.hapticsEnabled,
                onCheckedChange = viewModel::setHapticsEnabled,
            )
        }
    }
}

@Composable
private fun PaletteSwatchItem(
    option: ColorPaletteOption,
    selected: Boolean,
    darkTheme: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val swatch = paletteSwatchColor(option, darkTheme)
    val checkColor = if (swatch.luminance() > 0.55f) Color(0xFF1C1B1F) else Color.White
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(46.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = CircleShape,
                color = swatch,
                border = if (selected) {
                    BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface)
                } else {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                },
            ) {}
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = checkColor,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Spacer(modifier = Modifier.size(4.dp))
        Text(
            text = stringResource(colorPaletteLabelRes(option)),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun appThemeLabelRes(mode: AppThemeMode): Int = when (mode) {
    AppThemeMode.SYSTEM -> R.string.app_theme_system
    AppThemeMode.LIGHT -> R.string.app_theme_light
    AppThemeMode.DARK -> R.string.app_theme_dark
}

private fun colorPaletteLabelRes(option: ColorPaletteOption): Int = when (option) {
    ColorPaletteOption.MATERIAL_YOU -> R.string.palette_material_you
    ColorPaletteOption.SAGE -> R.string.palette_sage
    ColorPaletteOption.LAVENDER -> R.string.palette_lavender
    ColorPaletteOption.PEACH -> R.string.palette_peach
    ColorPaletteOption.SKY -> R.string.palette_sky
    ColorPaletteOption.SAND -> R.string.palette_sand
    ColorPaletteOption.BLUSH -> R.string.palette_blush
    ColorPaletteOption.MONOCHROME -> R.string.palette_monochrome
}

private fun homeTextColorLabelRes(color: HomeTextColor): Int = when (color) {
    HomeTextColor.AUTO -> R.string.home_text_color_auto
    HomeTextColor.LIGHT -> R.string.home_text_color_light
    HomeTextColor.DARK -> R.string.home_text_color_dark
}

private fun alignmentLabelRes(alignment: AtAGlanceAlignment): Int = when (alignment) {
    AtAGlanceAlignment.START -> R.string.at_a_glance_alignment_start
    AtAGlanceAlignment.CENTER -> R.string.at_a_glance_alignment_center
}

private fun clockWeightLabelRes(weight: ClockFontWeightOption): Int = when (weight) {
    ClockFontWeightOption.LIGHT -> R.string.clock_weight_light
    ClockFontWeightOption.REGULAR -> R.string.clock_weight_regular
    ClockFontWeightOption.MEDIUM -> R.string.clock_weight_medium
    ClockFontWeightOption.BOLD -> R.string.clock_weight_bold
}
