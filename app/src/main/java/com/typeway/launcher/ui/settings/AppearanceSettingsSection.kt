package com.typeway.launcher.ui.settings

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.typeway.launcher.LauncherViewModel
import com.typeway.launcher.R
import com.typeway.launcher.data.AppThemeMode
import com.typeway.launcher.data.AtAGlanceAlignment
import com.typeway.launcher.data.ClockFontWeightOption
import com.typeway.launcher.data.ColorPaletteOption
import com.typeway.launcher.data.HomeTextColor
import com.typeway.launcher.data.IconShapeOption
import com.typeway.launcher.data.UserSettings
import com.typeway.launcher.ui.theme.LocalAppDarkTheme
import com.typeway.launcher.ui.theme.paletteSwatchColor

/** Appearance: App Theme, AMOLED black, color palettes, Home typography & layout. */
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
        SettingsGroupCard {
            SettingsChoiceSetting(
                title = stringResource(R.string.settings_app_theme_title),
                description = stringResource(R.string.settings_app_theme_summary),
                options = AppThemeMode.entries,
                selected = settings.appThemeMode,
                onSelect = viewModel::setAppThemeMode,
                columns = 3,
                label = { stringResource(appThemeLabelRes(it)) },
            )

            SettingsDivider()

            SettingsToggleRow(
                title = stringResource(R.string.settings_amoled_black_title),
                description = stringResource(R.string.settings_amoled_black_summary),
                checked = settings.amoledBlack,
                onCheckedChange = viewModel::setAmoledBlack,
            )

            SettingsDivider()

            SettingsToggleRow(
                title = stringResource(R.string.settings_frosted_glass_title),
                description = stringResource(R.string.settings_frosted_glass_summary),
                checked = settings.frostedGlassEnabled,
                onCheckedChange = viewModel::setFrostedGlassEnabled,
            )

            SettingsDivider()

            SettingsToggleRow(
                title = stringResource(R.string.settings_text_only_mode_title),
                description = stringResource(R.string.settings_text_only_mode_summary),
                checked = settings.textOnlyMode,
                onCheckedChange = viewModel::setTextOnlyMode,
            )

            SettingsDivider()

            Column(modifier = Modifier.padding(vertical = 12.dp, horizontal = 2.dp)) {
                Text(
                    text = stringResource(R.string.settings_color_palette_title),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.settings_color_palette_summary),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Spacer(modifier = Modifier.size(10.dp))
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

        SettingsGroupCard {
            SettingsChoiceSetting(
                title = stringResource(R.string.settings_home_text_color_title),
                description = stringResource(R.string.settings_home_text_color_summary),
                options = HomeTextColor.entries,
                selected = settings.homeTextColor,
                onSelect = viewModel::setHomeTextColor,
                columns = 3,
                label = { stringResource(homeTextColorLabelRes(it)) },
            )

            SettingsDivider()

            SettingsChoiceSetting(
                title = stringResource(R.string.settings_at_a_glance_alignment_title),
                description = stringResource(R.string.settings_at_a_glance_alignment_summary),
                options = AtAGlanceAlignment.entries,
                selected = settings.atAGlanceAlignment,
                onSelect = viewModel::setAtAGlanceAlignment,
                columns = 2,
                label = { stringResource(alignmentLabelRes(it)) },
            )

            SettingsDivider()

            SettingsChoiceSetting(
                title = stringResource(R.string.settings_clock_font_weight_title),
                description = stringResource(R.string.settings_clock_font_weight_summary),
                options = ClockFontWeightOption.entries,
                selected = settings.clockFontWeight,
                onSelect = viewModel::setClockFontWeight,
                columns = 2,
                label = { stringResource(clockWeightLabelRes(it)) },
            )
        }
    }
}

/** Icon pack picker + Material You themed icons toggle (Appearance & Colors sub-screen). */
@Composable
fun IconPackAndThemedIconsCard(
    viewModel: LauncherViewModel,
    settings: UserSettings,
    modifier: Modifier = Modifier,
) {
    val iconPacks by viewModel.iconPacks.collectAsStateWithLifecycle()
    val iconPacksLoading by viewModel.iconPacksLoading.collectAsStateWithLifecycle()
    var showIconPackPicker by remember { mutableStateOf(false) }

    val selectedIconPackSummary = when {
        settings.iconPackPackage == null -> stringResource(R.string.icon_pack_system_default)
        else -> iconPacks.firstOrNull { it.packageName == settings.iconPackPackage }?.label
            ?: settings.iconPackPackage
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SettingsGroupCard {
            SettingsValueRow(
                icon = Icons.Filled.Palette,
                title = stringResource(R.string.icon_pack_title),
                subtitle = stringResource(R.string.icon_pack_summary, selectedIconPackSummary),
                onClick = {
                    viewModel.refreshIconPacks()
                    showIconPackPicker = true
                },
            )
            SettingsDivider(inset = 56.dp)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                SettingsToggleRow(
                    title = stringResource(R.string.settings_themed_icons_title),
                    description = stringResource(R.string.settings_themed_icons_summary),
                    checked = settings.themedIconsEnabled,
                    onCheckedChange = viewModel::setThemedIconsEnabled,
                )
            } else {
                Column(modifier = Modifier.padding(vertical = 12.dp, horizontal = 2.dp)) {
                    Text(
                        text = stringResource(R.string.settings_themed_icons_title),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.settings_themed_icons_requires_android13),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
            SettingsDivider()
            SettingsChoiceSetting(
                title = stringResource(R.string.settings_icon_shape_title),
                description = stringResource(R.string.settings_icon_shape_summary),
                options = IconShapeOption.entries,
                selected = settings.iconShape,
                onSelect = viewModel::setIconShape,
                columns = 3,
                label = { stringResource(iconShapeLabelRes(it)) },
            )
            SettingsDivider()
            SettingsToggleRow(
                title = stringResource(R.string.settings_app_status_badges_title),
                description = stringResource(R.string.settings_app_status_badges_summary),
                checked = settings.showAppStatusBadgesEnabled,
                onCheckedChange = viewModel::setShowAppStatusBadgesEnabled,
            )
        }
    }

    if (showIconPackPicker) {
        IconPackPickerSheet(
            packs = iconPacks,
            loading = iconPacksLoading,
            selectedPackage = settings.iconPackPackage,
            onSelect = { packageName ->
                viewModel.setIconPackPackage(packageName)
                showIconPackPicker = false
            },
            onDismiss = { showIconPackPicker = false },
        )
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

private fun iconShapeLabelRes(shape: IconShapeOption): Int = when (shape) {
    IconShapeOption.SQUIRCLE -> R.string.icon_shape_squircle
    IconShapeOption.ROUNDED_SQUARE -> R.string.icon_shape_rounded_square
    IconShapeOption.CIRCLE -> R.string.icon_shape_circle
    IconShapeOption.TEARDROP -> R.string.icon_shape_teardrop
    IconShapeOption.HEXAGON -> R.string.icon_shape_hexagon
}
