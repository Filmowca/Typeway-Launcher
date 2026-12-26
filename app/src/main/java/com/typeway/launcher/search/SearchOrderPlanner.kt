package com.typeway.launcher.search

/** Visual groups rendered in the bottom-up search results list. */
enum class SearchResultGroup {
    APP_SHORTCUTS,
    CALENDAR_EVENTS,
    QUICK_NOTES,
    QUICK_ACTIONS,
    CONTACTS,
    FILES,
}

/**
 * One entry of the bottom-up search results list.
 *
 * The list is rendered with `LazyColumn(reverseLayout = true)`, so index 0 sits at the very bottom
 * immediately above the search bar and keyboard; higher indices stack upwards. Group headers are
 * intentionally emitted after their group's items so they visually sit above the group in
 * reverseLayout.
 */
sealed interface SearchSlot {
    data object SearchBang : SearchSlot
    data object QuickNoteCreate : SearchSlot
    data object DirectCommand : SearchSlot
    data object Calculator : SearchSlot
    data class App(val id: String, val isTopMatch: Boolean) : SearchSlot
    data class AppShortcut(val id: String) : SearchSlot
    data class CalendarEvent(val id: String) : SearchSlot
    data class QuickNoteItem(val id: String) : SearchSlot
    data class QuickAction(val id: String, val isTopMatch: Boolean) : SearchSlot
    data class Contact(val id: String) : SearchSlot
    data class File(val id: String) : SearchSlot
    data class GroupHeader(val group: SearchResultGroup) : SearchSlot
    data object WebFallback : SearchSlot
}

data class SearchOrderInput(
    val hasCalculator: Boolean,
    val appIds: List<String>,
    val quickActionIds: List<String> = emptyList(),
    val exactQuickActionId: String? = null,
    val contactIds: List<String> = emptyList(),
    val fileIds: List<String> = emptyList(),
    val hasWebFallback: Boolean = false,
    val hasSearchBang: Boolean = false,
    val hasQuickNoteCreate: Boolean = false,
    val hasDirectCommand: Boolean = false,
    val shortcutIds: List<String> = emptyList(),
    val calendarEventIds: List<String> = emptyList(),
    val quickNoteIds: List<String> = emptyList(),
)

/**
 * Pure bottom-up ordering logic (Android-free, unit tested):
 * 1. Explicit bang / quick-note save / direct command / calculator result at index 0.
 * 2. Otherwise the #1 app (or exact-matching quick system action) at index 0.
 * 3. Remaining apps stack upwards.
 * 4. App shortcuts, calendar events, quick notes, quick actions, contacts and files stack above
 *    apps; each group's header is emitted after its items so it appears above the group in
 *    reverseLayout.
 * 5. Web search fallback sits above local results, or at index 0 when there are zero local matches.
 */
object SearchOrderPlanner {

    fun plan(input: SearchOrderInput): List<SearchSlot> {
        val slots = ArrayList<SearchSlot>()

        val quickIds = input.quickActionIds.filter { it.isNotBlank() }.toMutableList()
        val exactQuickId = input.exactQuickActionId?.takeIf { it.isNotBlank() }
        if (exactQuickId != null && exactQuickId !in quickIds) {
            quickIds.add(0, exactQuickId)
        }
        val appIds = input.appIds.filter { it.isNotBlank() }

        var remainingApps = appIds
        var remainingQuick = quickIds.toMutableList()

        if (input.hasSearchBang) {
            slots += SearchSlot.SearchBang
        } else if (input.hasQuickNoteCreate) {
            slots += SearchSlot.QuickNoteCreate
        } else if (input.hasDirectCommand) {
            slots += SearchSlot.DirectCommand
        } else if (input.hasCalculator) {
            slots += SearchSlot.Calculator
        } else if (exactQuickId != null) {
            slots += SearchSlot.QuickAction(id = exactQuickId, isTopMatch = true)
            remainingQuick.remove(exactQuickId)
        } else if (appIds.isNotEmpty()) {
            slots += SearchSlot.App(id = appIds.first(), isTopMatch = true)
            remainingApps = appIds.drop(1)
        } else if (quickIds.isNotEmpty()) {
            val firstQuick = quickIds.first()
            slots += SearchSlot.QuickAction(id = firstQuick, isTopMatch = true)
            remainingQuick = quickIds.drop(1).toMutableList()
        }

        // Remaining ranked apps (#2, #3, ...) stack upward.
        remainingApps.forEach { id -> slots += SearchSlot.App(id = id, isTopMatch = false) }

        // App shortcuts group.
        val shortcutIds = input.shortcutIds.filter { it.isNotBlank() }
        if (shortcutIds.isNotEmpty()) {
            shortcutIds.forEach { id -> slots += SearchSlot.AppShortcut(id) }
            slots += SearchSlot.GroupHeader(SearchResultGroup.APP_SHORTCUTS)
        }

        // Calendar events group.
        val calendarEventIds = input.calendarEventIds.filter { it.isNotBlank() }
        if (calendarEventIds.isNotEmpty()) {
            calendarEventIds.forEach { id -> slots += SearchSlot.CalendarEvent(id) }
            slots += SearchSlot.GroupHeader(SearchResultGroup.CALENDAR_EVENTS)
        }

        // Saved quick notes group.
        val quickNoteIds = input.quickNoteIds.filter { it.isNotBlank() }
        if (quickNoteIds.isNotEmpty()) {
            quickNoteIds.forEach { id -> slots += SearchSlot.QuickNoteItem(id) }
            slots += SearchSlot.GroupHeader(SearchResultGroup.QUICK_NOTES)
        }

        // Quick system actions group above apps (items first, header after -> header on top).
        if (remainingQuick.isNotEmpty()) {
            remainingQuick.forEach { id -> slots += SearchSlot.QuickAction(id = id, isTopMatch = false) }
            slots += SearchSlot.GroupHeader(SearchResultGroup.QUICK_ACTIONS)
        }

        // Contacts group.
        val contactIds = input.contactIds.filter { it.isNotBlank() }
        if (contactIds.isNotEmpty()) {
            contactIds.forEach { id -> slots += SearchSlot.Contact(id) }
            slots += SearchSlot.GroupHeader(SearchResultGroup.CONTACTS)
        }

        // Local files group.
        val fileIds = input.fileIds.filter { it.isNotBlank() }
        if (fileIds.isNotEmpty()) {
            fileIds.forEach { id -> slots += SearchSlot.File(id) }
            slots += SearchSlot.GroupHeader(SearchResultGroup.FILES)
        }

        val hasLocalMatches = slots.isNotEmpty()
        if (input.hasWebFallback && !input.hasSearchBang) {
            if (hasLocalMatches) {
                // Above all local results (highest index in reverseLayout = visually top).
                slots += SearchSlot.WebFallback
            } else {
                // Zero local matches: index 0 directly above the keyboard.
                slots.add(0, SearchSlot.WebFallback)
            }
        }

        return slots
    }
}
