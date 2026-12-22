package com.typeway.launcher.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ContactsSearchTest {

    private val contacts = listOf(
        ContactEntry(1, "Żabka Dostawa", "+48 600 123 456", lookupUri = "content://contacts/1"),
        ContactEntry(2, "Łukasz Nowak", "600 999 888", lookupUri = "content://contacts/2"),
        ContactEntry(3, "Anna Kowalska", "+48 512 345 678", lookupUri = "content://contacts/3"),
        ContactEntry(4, "Jan Kowalski", "22 123 45 67", lookupUri = "content://contacts/4"),
        ContactEntry(5, "Żaneta Żółć", "700 100 200", lookupUri = "content://contacts/5"),
        ContactEntry(6, "Piotr Wiśniewski", "800 300 400", lookupUri = "content://contacts/6"),
    )

    // --- Phone sanitization ----------------------------------------------------------------

    @Test
    fun `phone sanitization handles formatting plus signs and edge cases`() {
        assertEquals("48600123456", ContactPhoneUtils.digitsOnly("+48 600-123-456"))
        assertEquals("+48600123456", ContactPhoneUtils.dialableNumber("+48 600-123-456"))
        assertEquals("+48600123456", ContactPhoneUtils.dialableNumber("  +48 (600) 123 456  "))
        assertEquals("221234567", ContactPhoneUtils.dialableNumber("(22) 123-45-67"))
        assertEquals("48600123456", ContactPhoneUtils.dialableNumber("0048 600 123 456").trimStart('0'))
        assertEquals("", ContactPhoneUtils.dialableNumber(""))
        assertEquals("", ContactPhoneUtils.dialableNumber("+"))
        assertEquals("", ContactPhoneUtils.dialableNumber("abc"))
    }

    @Test
    fun `phone sanitization produces safe tel sms and whatsapp targets`() {
        assertEquals("tel:+48600123456", ContactPhoneUtils.telUri("+48 600 123 456"))
        assertEquals("smsto:+48600123456", ContactPhoneUtils.smsUri("+48 600 123 456"))
        assertEquals("smsto:221234567", ContactPhoneUtils.smsUri("(22) 123-45-67"))
        assertEquals(
            "https://api.whatsapp.com/send?phone=48600123456",
            ContactPhoneUtils.whatsappUrl("+48 600-123-456"),
        )
        assertEquals(
            "https://api.whatsapp.com/send?phone=600999888",
            ContactPhoneUtils.whatsappUrl("600 999 888"),
        )
        assertNull(ContactPhoneUtils.telUri("   "))
        assertNull(ContactPhoneUtils.smsUri("no digits"))
        assertNull(ContactPhoneUtils.whatsappUrl("   "))
    }

    // --- Contact matching ------------------------------------------------------------------

    @Test
    fun `contact names match with Polish diacritics normalization`() {
        assertEquals(listOf(1L), ids("zabka"))
        assertEquals(listOf(1L), ids("żabka"))
        assertEquals(listOf(1L), ids("ŻABKA"))
        assertEquals(listOf(2L), ids("lukasz"))
        assertEquals(listOf(2L), ids("Łukasz"))
        assertEquals(listOf(5L), ids("zaneta"))
        assertEquals(listOf(5L), ids("żółć"))
    }

    @Test
    fun `partial names word prefixes and acronyms match`() {
        // Word-prefix match (Łukasz Nowak) outranks an ordered-subsequence fuzzy match.
        assertEquals(2L, ids("nowak").first())
        assertEquals(listOf(1L), ids("dostawa"))
        // Anna Kowalska acronym outranks the plain substring match inside "Nowak".
        assertEquals(3L, ids("ak").first())
        // Equal word-prefix scores tie-break by shorter label: "Jan Kowalski" before "Anna Kowalska".
        assertEquals(listOf(4L, 3L), ids("kowals"))
        assertEquals(listOf(3L), ids("anna kowals"))
        assertEquals(listOf(4L), ids("jan kowals"))
        assertEquals(listOf(3L), ids("anna kowalska"))
        assertEquals(listOf(4L), ids("jan kowalski"))
    }

    @Test
    fun `typo tolerant fuzzy matching finds misspelled contact names`() {
        assertTrue(2L in ids("lukash"))
        assertTrue(2L in ids("nowka"))
        assertTrue(1L in ids("zabak"))
        assertTrue(3L in ids("kowlaska"))
        assertEquals(listOf(2L), ids("lukash").filter { it == 2L })
    }

    @Test
    fun `phone digits match contacts regardless of formatting`() {
        assertEquals(1L, ids("600123").first())
        assertEquals(1L, ids("+48 600 123 456").first())
        assertEquals(1L, ids("48600").first())
        assertEquals(2L, ids("600 999").first())
        assertEquals(2L, ids("600").first())
        assertEquals(3L, ids("512345").first())
        assertTrue(4L in ids("22123"))
    }

    @Test
    fun `short and blank queries return no contacts`() {
        assertTrue(match("").isEmpty())
        assertTrue(match("   ").isEmpty())
        assertTrue(match("z").isEmpty())
        assertTrue(match(" ż ").isEmpty())
        assertTrue(match("6").isEmpty())
    }

    @Test
    fun `results are limited and deterministic`() {
        val limited = ContactSearchLogic.matchContacts("kowals", contacts, limit = 1)
        assertEquals(1, limited.size)
        // Tie on score is broken deterministically by shorter label: "Jan Kowalski" before "Anna Kowalska".
        assertEquals(4L, limited.first().contact.contactId)

        val forward = ids("kowals")
        val reversed = ContactSearchLogic.matchContacts("kowals", contacts.reversed(), limit = 4)
            .map { it.contact.contactId }
        assertEquals(forward, reversed)

        // Phone prefix ranks above a middle-of-number substring.
        val sixHundred = ids("600")
        assertEquals(listOf(2L, 1L), sixHundred)
    }

    private fun match(query: String, limit: Int = 4): List<ContactMatch> =
        ContactSearchLogic.matchContacts(query, contacts, limit)

    private fun ids(query: String, limit: Int = 4): List<Long> =
        match(query, limit).map { it.contact.contactId }
}
