package com.typeway.launcher.ui.settings

/** Two logical clusters displayed on the main Settings hub. */
enum class SettingsCluster {
    PERSONALIZATION,
    SYSTEM,
}

/** Focused Settings sub-screens reachable from the main hub. */
enum class SettingsCategory(val cluster: SettingsCluster) {
    APPEARANCE(SettingsCluster.PERSONALIZATION),
    HOME_AND_WIDGETS(SettingsCluster.PERSONALIZATION),
    SEARCH_AND_KEYBOARD(SettingsCluster.PERSONALIZATION),
    APP_LIST_AND_HIDDEN(SettingsCluster.PERSONALIZATION),
    GESTURES_AND_PERMISSIONS(SettingsCluster.SYSTEM),
    BACKUP_AND_UPDATES(SettingsCluster.SYSTEM),
    ABOUT(SettingsCluster.SYSTEM),
}

/**
 * Pure hub -> sub-screen navigation state. `current == null` means the main Settings hub is shown;
 * back from any sub-screen always returns to the hub (and back from the hub exits Settings).
 */
data class SettingsNavigationState(
    val current: SettingsCategory? = null,
) {
    val isHub: Boolean get() = current == null

    fun open(category: SettingsCategory): SettingsNavigationState = copy(current = category)

    fun back(): SettingsNavigationState = copy(current = null)
}

object SettingsNavigator {
    val allCategories: List<SettingsCategory> = SettingsCategory.entries

    fun categoriesFor(cluster: SettingsCluster): List<SettingsCategory> =
        SettingsCategory.entries.filter { it.cluster == cluster }

    fun open(current: SettingsCategory?, category: SettingsCategory): SettingsCategory = category

    fun back(current: SettingsCategory?): SettingsCategory? = if (current == null) null else null

    /** Maps an optional deep-link destination to a navigation state; null opens the hub. */
    fun stateForDeepLink(category: SettingsCategory?): SettingsNavigationState =
        SettingsNavigationState(current = category)
}

/** Pure, locale-agnostic formatting helpers for the hub's dynamic one-line summaries. */
object SettingsSummaryFormatter {
    const val SEPARATOR = " • "

    fun join(vararg parts: String?): String = parts
        .mapNotNull { it?.trim()?.takeIf { value -> value.isNotEmpty() } }
        .joinToString(SEPARATOR)

    fun appearance(paletteLabel: String, themeLabel: String, amoledBlack: Boolean): String =
        join(paletteLabel, if (amoledBlack) "$themeLabel (AMOLED)" else themeLabel)

    fun homeLayout(
        favoritesRowsLabel: String,
        widgetStackHeightLabel: String,
        placementLabel: String? = null,
    ): String = join(favoritesRowsLabel, widgetStackHeightLabel, placementLabel)

    fun searchAndKeyboard(webEngineLabel: String, activeSourcesLabel: String? = null): String =
        join(webEngineLabel, activeSourcesLabel)

    fun appList(topStripLabel: String, railSizeLabel: String): String =
        join(topStripLabel, railSizeLabel)

    fun gestures(homeButtonActionLabel: String, gesturesStatusLabel: String): String =
        join(homeButtonActionLabel, gesturesStatusLabel)

    fun backupAndUpdates(versionLabel: String): String = join(versionLabel)

    fun about(licenseLabel: String): String = join(licenseLabel)
}
