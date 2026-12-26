package com.typeway.launcher.search

import androidx.compose.runtime.Immutable
import com.typeway.launcher.calendar.UpcomingEvent
import com.typeway.launcher.data.AppShortcut

/** Searchable static/dynamic app shortcut linked back to its parent app. */
@Immutable
data class SearchableAppShortcut(
    val key: String,
    val appId: String,
    val appLabel: String,
    val shortcut: AppShortcut,
)

/** Pure JVM-testable matcher for app shortcuts in Universal Search. */
object ShortcutSearchLogic {

    fun match(
        shortcuts: List<SearchableAppShortcut>,
        query: String,
        limit: Int = 4,
    ): List<SearchableAppShortcut> {
        if (shortcuts.isEmpty() || limit <= 0) return emptyList()
        val normQuery = SearchNormalizer.normalize(query)
        if (normQuery.length < 2) return emptyList()
        val tokens = normQuery.split(' ').filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return emptyList()

        return shortcuts.asSequence()
            .mapNotNull { item ->
                val shortNorm = SearchNormalizer.normalize(item.shortcut.shortLabel)
                val longNorm = item.shortcut.longLabel?.let(SearchNormalizer::normalize).orEmpty()
                val appNorm = SearchNormalizer.normalize(item.appLabel)
                val combined = "$shortNorm $longNorm $appNorm"

                val score = when {
                    shortNorm == normQuery -> 1000
                    shortNorm.startsWith(normQuery) -> 900
                    longNorm.startsWith(normQuery) -> 850
                    shortNorm.contains(normQuery) -> 800
                    tokens.all { it in combined } -> 700
                    else -> 0
                }
                if (score > 0) item to score else null
            }
            .sortedWith(
                compareByDescending<Pair<SearchableAppShortcut, Int>> { it.second }
                    .thenBy { it.first.shortcut.shortLabel.lowercase() }
                    .thenBy { it.first.appLabel.lowercase() },
            )
            .take(limit)
            .map { it.first }
            .toList()
    }
}

/** Pure JVM-testable matcher for local calendar events in Universal Search. */
object CalendarSearchLogic {

    fun match(
        events: List<UpcomingEvent>,
        query: String,
        limit: Int = 4,
    ): List<UpcomingEvent> {
        if (events.isEmpty() || limit <= 0) return emptyList()
        val normQuery = SearchNormalizer.normalize(query)
        if (normQuery.length < 2) return emptyList()
        val tokens = normQuery.split(' ').filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return emptyList()

        return events.asSequence()
            .mapNotNull { event ->
                val titleNorm = SearchNormalizer.normalize(event.title)
                val locationNorm = event.location?.let(SearchNormalizer::normalize).orEmpty()
                val combined = "$titleNorm $locationNorm"
                val score = when {
                    titleNorm == normQuery -> 1000
                    titleNorm.startsWith(normQuery) -> 900
                    titleNorm.contains(normQuery) -> 800
                    locationNorm.contains(normQuery) -> 750
                    tokens.all { it in combined } -> 700
                    else -> 0
                }
                if (score > 0) event to score else null
            }
            .sortedWith(
                compareByDescending<Pair<UpcomingEvent, Int>> { it.second }
                    .thenBy { it.first.beginMillis },
            )
            .take(limit)
            .map { it.first }
            .toList()
    }
}
