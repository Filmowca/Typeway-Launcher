package com.typeway.launcher.ui.home

import com.typeway.launcher.data.AToZTopStripMode
import com.typeway.launcher.search.SearchNormalizer

/** One alphabetical A..Z (or `#`) section in the All Apps drawer. */
data class AToZAlphabeticalSection<T>(
    val letter: String,
    val apps: List<T>,
)

/** Bottom-of-list section rendered strictly below the "Z" section. */
data class AToZBottomSection<T>(
    val mode: AToZTopStripMode,
    val apps: List<T>,
)

/**
 * Pure layout plan for the A–Z drawer: alphabetical sections first, then the optional Recently
 * Installed / Most Used bottom section below "Z", plus rail letters and item scroll indices.
 */
data class AToZDrawerPlan<T>(
    val alphabeticalSections: List<AToZAlphabeticalSection<T>>,
    val bottomSection: AToZBottomSection<T>?,
    val railLetters: List<String>,
    val sectionLetters: List<String>,
    val letterItemIndex: Map<String, Int>,
    val alphabeticalItemCount: Int,
) {
    val availableSectionSet: Set<String> get() = sectionLetters.toSet()
}

object AToZDrawerPlanner {
    const val BOTTOM_SECTION_MAX_APPS = 8

    fun <T> plan(
        apps: List<T>,
        labelOf: (T) -> String,
        idOf: (T) -> String,
        bottomApps: List<T>,
        bottomMode: AToZTopStripMode,
    ): AToZDrawerPlan<T> {
        val sorted = apps.sortedWith(
            compareBy<T> { SearchNormalizer.normalize(labelOf(it)) }
                .thenBy { idOf(it) },
        )
        val sections = sorted
            .groupBy { app -> AToZIndexMapper.sectionLetter(labelOf(app)) }
            .toList()
            .sortedWith(
                compareBy<Pair<String, List<T>>>(
                    { if (it.first == AToZIndexMapper.OTHER_SECTION) 1 else 0 },
                    { it.first },
                ),
            )
            .map { (letter, sectionApps) -> AToZAlphabeticalSection(letter, sectionApps) }

        val resolvedBottomApps = if (bottomMode == AToZTopStripMode.OFF) {
            emptyList()
        } else {
            bottomApps.take(BOTTOM_SECTION_MAX_APPS)
        }
        val bottomSection = if (bottomMode != AToZTopStripMode.OFF && resolvedBottomApps.isNotEmpty()) {
            AToZBottomSection(mode = bottomMode, apps = resolvedBottomApps)
        } else {
            null
        }

        val index = LinkedHashMap<String, Int>()
        var cursor = 0
        for (section in sections) {
            index[section.letter] = cursor
            cursor += 1 + section.apps.size
        }
        val alphabeticalItemCount = cursor
        if (bottomSection != null) {
            // Divider occupies alphabeticalItemCount; the bottom header starts right after it.
            index[AToZIndexMapper.BOTTOM_SECTION] = alphabeticalItemCount + 1
        }

        val sectionLetters = buildList {
            addAll(sections.map { it.letter })
            if (bottomSection != null) add(AToZIndexMapper.BOTTOM_SECTION)
        }
        val railLetters = AToZIndexMapper.railLetters(
            includeOther = AToZIndexMapper.OTHER_SECTION in sectionLetters,
            includeBottomSection = bottomSection != null,
        )
        return AToZDrawerPlan(
            alphabeticalSections = sections,
            bottomSection = bottomSection,
            railLetters = railLetters,
            sectionLetters = sectionLetters,
            letterItemIndex = index,
            alphabeticalItemCount = alphabeticalItemCount,
        )
    }
}
