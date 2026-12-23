package com.typeway.launcher.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AToZIndexMapperTest {

    @Test
    fun `rail letters contain full alphabet plus hash only when needed`() {
        assertEquals(26, AToZIndexMapper.railLetters(false).size)
        assertEquals("A", AToZIndexMapper.railLetters(false).first())
        assertEquals("Z", AToZIndexMapper.railLetters(false).last())
        assertEquals(27, AToZIndexMapper.railLetters(true).size)
        assertEquals("#", AToZIndexMapper.railLetters(true).last())
    }

    @Test
    fun `section letter normalizes Polish diacritics and maps digits and symbols to hash`() {
        assertEquals("Z", AToZIndexMapper.sectionLetter("Żabka"))
        assertEquals("L", AToZIndexMapper.sectionLetter("Łódź"))
        assertEquals("A", AToZIndexMapper.sectionLetter("ąkacja"))
        assertEquals("S", AToZIndexMapper.sectionLetter("Śląsk"))
        assertEquals("E", AToZIndexMapper.sectionLetter("Éclair"))
        assertEquals("A", AToZIndexMapper.sectionLetter("  ala"))
        assertEquals("#", AToZIndexMapper.sectionLetter("123 apps"))
        assertEquals("#", AToZIndexMapper.sectionLetter("!!! Wow"))
        assertEquals("#", AToZIndexMapper.sectionLetter(""))
        assertEquals("#", AToZIndexMapper.sectionLetter("   "))
    }

    @Test
    fun `fraction maps linearly across the rail letters`() {
        val letters = AToZIndexMapper.alphabet
        assertEquals("A", AToZIndexMapper.letterAtFraction(0f, letters))
        assertEquals("A", AToZIndexMapper.letterAtFraction(0.5f / 26f, letters))
        assertEquals("B", AToZIndexMapper.letterAtFraction(1f / 26f, letters))
        assertEquals("N", AToZIndexMapper.letterAtFraction(0.5f, letters))
        assertEquals("Z", AToZIndexMapper.letterAtFraction(1f, letters))
        // Out-of-range and NaN inputs clamp safely.
        assertEquals("A", AToZIndexMapper.letterAtFraction(-3f, letters))
        assertEquals("Z", AToZIndexMapper.letterAtFraction(9f, letters))
        assertEquals("A", AToZIndexMapper.letterAtFraction(Float.NaN, letters))
    }

    @Test
    fun `fraction includes hash when other section exists`() {
        val letters = AToZIndexMapper.railLetters(true)
        assertEquals("Z", AToZIndexMapper.letterAtFraction(25.5f / 27f, letters))
        assertEquals("#", AToZIndexMapper.letterAtFraction(26.5f / 27f, letters))
        assertEquals("#", AToZIndexMapper.letterAtFraction(1f, letters))
    }

    @Test
    fun `y coordinate maps to letters using rail height`() {
        val letters = AToZIndexMapper.alphabet
        assertEquals("A", AToZIndexMapper.letterAtY(0f, 2600f, letters))
        assertEquals("A", AToZIndexMapper.letterAtY(49f, 2600f, letters))
        assertEquals("B", AToZIndexMapper.letterAtY(100f, 2600f, letters))
        assertEquals("Z", AToZIndexMapper.letterAtY(2600f, 2600f, letters))
        assertEquals("A", AToZIndexMapper.letterAtY(50f, 0f, letters))
    }

    @Test
    fun `nearest section fallback snaps to available section headers`() {
        val sections = listOf("A", "C", "D", "M", "Z")
        assertEquals("A", AToZIndexMapper.nearestSectionLetter("A", sections))
        assertEquals("C", AToZIndexMapper.nearestSectionLetter("C", sections))
        // Missing B is equally near A and C; the following section is preferred.
        assertEquals("C", AToZIndexMapper.nearestSectionLetter("B", sections))
        // Missing F snaps to nearest D rather than M.
        assertEquals("D", AToZIndexMapper.nearestSectionLetter("F", sections))
        assertEquals("M", AToZIndexMapper.nearestSectionLetter("N", sections))
        assertEquals("Z", AToZIndexMapper.nearestSectionLetter("Y", sections))
        // A request outside the alphabet snaps to the closest available section.
        assertEquals("Z", AToZIndexMapper.nearestSectionLetter("#", listOf("A", "Z")))
        assertNull(AToZIndexMapper.nearestSectionLetter("A", emptyList()))
    }

    @Test
    fun `bottom section anchor is appended below Z and maps to bottom target`() {
        val withBottom = AToZIndexMapper.railLetters(includeOther = false, includeBottomSection = true)
        assertEquals(AToZIndexMapper.alphabet + AToZIndexMapper.BOTTOM_SECTION, withBottom)
        assertEquals("★", withBottom.last())
        assertEquals("Z", withBottom[withBottom.lastIndex - 1])

        val withOtherAndBottom = AToZIndexMapper.railLetters(includeOther = true, includeBottomSection = true)
        assertEquals(AToZIndexMapper.BOTTOM_SECTION, withOtherAndBottom.last())
        assertEquals("#", withOtherAndBottom[withOtherAndBottom.lastIndex - 1])

        val available = listOf("A", "Z", AToZIndexMapper.BOTTOM_SECTION)
        assertEquals(
            AToZIndexMapper.BOTTOM_SECTION,
            AToZIndexMapper.nearestSectionLetter("★", available, withBottom),
        )
        assertEquals(
            "Z",
            AToZIndexMapper.nearestSectionLetter("Y", available, withBottom),
        )
        assertEquals(
            AToZIndexMapper.BOTTOM_SECTION,
            AToZIndexMapper.letterAtFraction(1f, withBottom),
        )
    }

    @Test
    fun `rail letters always include a hash slot for nearest lookup`() {
        val letters = AToZIndexMapper.railLetters(false)
        assertTrue("#" !in letters)
        assertEquals("A", AToZIndexMapper.nearestSectionLetter("#", listOf("A"), letters))
    }
}
