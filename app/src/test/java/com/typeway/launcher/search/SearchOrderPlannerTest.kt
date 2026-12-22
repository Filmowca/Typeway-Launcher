package com.typeway.launcher.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchOrderPlannerTest {

    @Test
    fun `top scored app is at index 0 with remaining apps stacking upward`() {
        val plan = SearchOrderPlanner.plan(
            SearchOrderInput(
                hasCalculator = false,
                appIds = listOf("app-1", "app-2", "app-3"),
            ),
        )
        assertEquals(
            listOf(
                SearchSlot.App("app-1", isTopMatch = true),
                SearchSlot.App("app-2", isTopMatch = false),
                SearchSlot.App("app-3", isTopMatch = false),
            ),
            plan,
        )
    }

    @Test
    fun `calculator result takes index 0 priority over apps and quick actions`() {
        val plan = SearchOrderPlanner.plan(
            SearchOrderInput(
                hasCalculator = true,
                appIds = listOf("app-1"),
                quickActionIds = listOf("WIFI"),
                contactIds = listOf("contact-1"),
                fileIds = listOf("file-1"),
                hasWebFallback = true,
            ),
        )
        assertEquals(SearchSlot.Calculator, plan[0])
        assertEquals(SearchSlot.App("app-1", isTopMatch = false), plan[1])
        assertEquals(SearchSlot.QuickAction("WIFI", isTopMatch = false), plan[2])
        assertEquals(SearchSlot.GroupHeader(SearchResultGroup.QUICK_ACTIONS), plan[3])
        assertEquals(SearchSlot.Contact("contact-1"), plan[4])
        assertEquals(SearchSlot.GroupHeader(SearchResultGroup.CONTACTS), plan[5])
        assertEquals(SearchSlot.File("file-1"), plan[6])
        assertEquals(SearchSlot.GroupHeader(SearchResultGroup.FILES), plan[7])
        assertEquals(SearchSlot.WebFallback, plan[8])
    }

    @Test
    fun `zero local matches puts web search fallback at index 0`() {
        val plan = SearchOrderPlanner.plan(
            SearchOrderInput(
                hasCalculator = false,
                appIds = emptyList(),
                hasWebFallback = true,
            ),
        )
        assertEquals(listOf(SearchSlot.WebFallback), plan)
    }

    @Test
    fun `with local matches web fallback sits above the results`() {
        val plan = SearchOrderPlanner.plan(
            SearchOrderInput(
                hasCalculator = false,
                appIds = listOf("app-1", "app-2"),
                hasWebFallback = true,
            ),
        )
        assertEquals(
            listOf(
                SearchSlot.App("app-1", isTopMatch = true),
                SearchSlot.App("app-2", isTopMatch = false),
                SearchSlot.WebFallback,
            ),
            plan,
        )
        // Index 0 is the #1 app; web fallback is emitted last (visually top in reverseLayout).
        assertEquals(SearchSlot.WebFallback, plan.last())
    }

    @Test
    fun `exact matching quick action takes index 0 over apps and keeps groups above`() {
        val plan = SearchOrderPlanner.plan(
            SearchOrderInput(
                hasCalculator = false,
                appIds = listOf("app-1", "app-2"),
                quickActionIds = listOf("FLASHLIGHT", "WIFI"),
                exactQuickActionId = "FLASHLIGHT",
                contactIds = listOf("c1"),
                fileIds = listOf("f1"),
                hasWebFallback = true,
            ),
        )
        assertEquals(SearchSlot.QuickAction("FLASHLIGHT", isTopMatch = true), plan[0])
        assertEquals(SearchSlot.App("app-1", isTopMatch = false), plan[1])
        assertEquals(SearchSlot.App("app-2", isTopMatch = false), plan[2])
        assertEquals(SearchSlot.QuickAction("WIFI", isTopMatch = false), plan[3])
        // Header emitted AFTER its items so it appears above them in reverseLayout.
        assertEquals(SearchSlot.GroupHeader(SearchResultGroup.QUICK_ACTIONS), plan[4])
        assertEquals(SearchSlot.Contact("c1"), plan[5])
        assertEquals(SearchSlot.GroupHeader(SearchResultGroup.CONTACTS), plan[6])
        assertEquals(SearchSlot.File("f1"), plan[7])
        assertEquals(SearchSlot.GroupHeader(SearchResultGroup.FILES), plan[8])
        assertEquals(SearchSlot.WebFallback, plan[9])
    }

    @Test
    fun `non-exact quick actions contacts and files stack above apps with headers after items`() {
        val plan = SearchOrderPlanner.plan(
            SearchOrderInput(
                hasCalculator = false,
                appIds = listOf("app-1"),
                quickActionIds = listOf("WIFI"),
                contactIds = listOf("c1", "c2"),
                fileIds = listOf("f1"),
            ),
        )
        assertEquals(SearchSlot.App("app-1", isTopMatch = true), plan[0])
        assertEquals(SearchSlot.QuickAction("WIFI", isTopMatch = false), plan[1])
        assertEquals(SearchSlot.GroupHeader(SearchResultGroup.QUICK_ACTIONS), plan[2])
        assertEquals(SearchSlot.Contact("c1"), plan[3])
        assertEquals(SearchSlot.Contact("c2"), plan[4])
        assertEquals(SearchSlot.GroupHeader(SearchResultGroup.CONTACTS), plan[5])
        assertEquals(SearchSlot.File("f1"), plan[6])
        assertEquals(SearchSlot.GroupHeader(SearchResultGroup.FILES), plan[7])

        val quickHeaderIndex = plan.indexOf(SearchSlot.GroupHeader(SearchResultGroup.QUICK_ACTIONS))
        val quickItemIndex = plan.indexOf(SearchSlot.QuickAction("WIFI", false))
        assertTrue(quickHeaderIndex > quickItemIndex)

        val contactsHeaderIndex = plan.indexOf(SearchSlot.GroupHeader(SearchResultGroup.CONTACTS))
        assertTrue(contactsHeaderIndex > plan.indexOf(SearchSlot.Contact("c2")))
        val filesHeaderIndex = plan.indexOf(SearchSlot.GroupHeader(SearchResultGroup.FILES))
        assertTrue(filesHeaderIndex > plan.indexOf(SearchSlot.File("f1")))
    }

    @Test
    fun `contacts and files become bottom slots when no apps match`() {
        val plan = SearchOrderPlanner.plan(
            SearchOrderInput(
                hasCalculator = false,
                appIds = emptyList(),
                contactIds = listOf("c1"),
                fileIds = listOf("f1"),
                hasWebFallback = true,
            ),
        )
        assertEquals(
            listOf(
                SearchSlot.Contact("c1"),
                SearchSlot.GroupHeader(SearchResultGroup.CONTACTS),
                SearchSlot.File("f1"),
                SearchSlot.GroupHeader(SearchResultGroup.FILES),
                SearchSlot.WebFallback,
            ),
            plan,
        )
    }

    @Test
    fun `exact quick action id missing from quick list is still ranked`() {
        val plan = SearchOrderPlanner.plan(
            SearchOrderInput(
                hasCalculator = false,
                appIds = listOf("app-1"),
                quickActionIds = emptyList(),
                exactQuickActionId = "FLASHLIGHT",
            ),
        )
        assertEquals(SearchSlot.QuickAction("FLASHLIGHT", isTopMatch = true), plan.first())
        assertEquals(SearchSlot.App("app-1", isTopMatch = false), plan[1])
    }
}
