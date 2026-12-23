package com.typeway.launcher.ui.home

import com.typeway.launcher.data.AToZTopStripMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AToZDrawerPlannerTest {

    private data class FakeApp(val id: String, val label: String)

    private val apps = listOf(
        FakeApp("z", "Zeta"),
        FakeApp("a", "Alpha"),
        FakeApp("zab", "Żabka"),
        FakeApp("num", "123 App"),
        FakeApp("b", "Beta"),
    )
    private val recent = listOf(
        FakeApp("r1", "Recent One"),
        FakeApp("r2", "Recent Two"),
    )

    @Test
    fun `alphabetical sections come first and bottom section is placed strictly after Z`() {
        val plan = AToZDrawerPlanner.plan(
            apps = apps,
            labelOf = { it.label },
            idOf = { it.id },
            bottomApps = recent,
            bottomMode = AToZTopStripMode.RECENTLY_INSTALLED,
        )
        assertEquals(listOf("A", "B", "Z", "#"), plan.alphabeticalSections.map { it.letter })
        assertEquals(listOf("Alpha"), plan.alphabeticalSections[0].apps.map { it.label })
        assertEquals(listOf("Beta"), plan.alphabeticalSections[1].apps.map { it.label })
        assertEquals(listOf("Żabka", "Zeta"), plan.alphabeticalSections[2].apps.map { it.label })
        assertEquals(listOf("123 App"), plan.alphabeticalSections[3].apps.map { it.label })

        val bottom = plan.bottomSection
        assertTrue(bottom != null)
        assertEquals(AToZTopStripMode.RECENTLY_INSTALLED, bottom!!.mode)
        assertEquals(recent.map { it.id }, bottom.apps.map { it.id })
        assertEquals(listOf("A", "B", "Z", "#", AToZIndexMapper.BOTTOM_SECTION), plan.sectionLetters)
        assertEquals(AToZIndexMapper.BOTTOM_SECTION, plan.railLetters.last())
        assertTrue(AToZIndexMapper.OTHER_SECTION in plan.railLetters)

        val bottomIndex = plan.letterItemIndex.getValue(AToZIndexMapper.BOTTOM_SECTION)
        assertEquals(plan.alphabeticalItemCount + 1, bottomIndex)
        val lastAlphabeticalHeaderIndex = plan.letterItemIndex.getValue("#")
        assertTrue(bottomIndex > lastAlphabeticalHeaderIndex)
        assertEquals(plan.alphabeticalItemCount, bottomIndex - 1)
        assertEquals("#", plan.alphabeticalSections.last().letter)
        assertFalse(plan.alphabeticalSections.any { it.letter == AToZIndexMapper.BOTTOM_SECTION })
    }

    @Test
    fun `recently installed and most used use the same bottom placement and header mode`() {
        val mostUsed = AToZDrawerPlanner.plan(
            apps = apps,
            labelOf = { it.label },
            idOf = { it.id },
            bottomApps = recent,
            bottomMode = AToZTopStripMode.MOST_USED,
        )
        assertEquals(AToZTopStripMode.MOST_USED, mostUsed.bottomSection?.mode)
        assertEquals(AToZIndexMapper.BOTTOM_SECTION, mostUsed.railLetters.last())

        val recentPlan = AToZDrawerPlanner.plan(
            apps = apps,
            labelOf = { it.label },
            idOf = { it.id },
            bottomApps = recent,
            bottomMode = AToZTopStripMode.RECENTLY_INSTALLED,
        )
        assertEquals(recentPlan.sectionLetters, mostUsed.sectionLetters)
        assertEquals(recentPlan.letterItemIndex, mostUsed.letterItemIndex)
    }

    @Test
    fun `off or empty bottom apps remove the bottom section and rail anchor`() {
        val off = AToZDrawerPlanner.plan(
            apps = apps,
            labelOf = { it.label },
            idOf = { it.id },
            bottomApps = recent,
            bottomMode = AToZTopStripMode.OFF,
        )
        assertNull(off.bottomSection)
        assertFalse(AToZIndexMapper.BOTTOM_SECTION in off.sectionLetters)
        assertFalse(AToZIndexMapper.BOTTOM_SECTION in off.railLetters)
        assertFalse(AToZIndexMapper.BOTTOM_SECTION in off.letterItemIndex)
        // Alphabetical indices remain unchanged and no bottom anchor is present.
        assertEquals(9, off.alphabeticalItemCount)
        assertEquals(mapOf("A" to 0, "B" to 2, "Z" to 4, "#" to 7), off.letterItemIndex)

        val empty = AToZDrawerPlanner.plan(
            apps = apps,
            labelOf = { it.label },
            idOf = { it.id },
            bottomApps = emptyList(),
            bottomMode = AToZTopStripMode.RECENTLY_INSTALLED,
        )
        assertNull(empty.bottomSection)
        assertFalse(AToZIndexMapper.BOTTOM_SECTION in empty.railLetters)
    }

    @Test
    fun `bottom section keeps at most eight apps`() {
        val many = (1..12).map { FakeApp("r$it", "Recent $it") }
        val plan = AToZDrawerPlanner.plan(
            apps = apps,
            labelOf = { it.label },
            idOf = { it.id },
            bottomApps = many,
            bottomMode = AToZTopStripMode.RECENTLY_INSTALLED,
        )
        assertEquals(8, plan.bottomSection?.apps?.size)
        assertEquals("r1", plan.bottomSection?.apps?.first()?.id)
        assertEquals("r8", plan.bottomSection?.apps?.last()?.id)
    }
}
