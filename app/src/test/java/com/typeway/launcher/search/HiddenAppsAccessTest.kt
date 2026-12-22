package com.typeway.launcher.search

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HiddenAppsAccessTest {

    @Test
    fun `secret phrase matching requires the exact trimmed phrase`() {
        assertTrue(HiddenAppsAccess.matchesSecretPhrase("#tajne", "#tajne"))
        assertTrue(HiddenAppsAccess.matchesSecretPhrase("  #tajne  ", "#tajne"))
        assertTrue(HiddenAppsAccess.matchesSecretPhrase("#TAJNE", "#tajne"))
        assertTrue(HiddenAppsAccess.matchesSecretPhrase("open sesame", "open sesame"))

        assertFalse(HiddenAppsAccess.matchesSecretPhrase("#tajne2", "#tajne"))
        assertFalse(HiddenAppsAccess.matchesSecretPhrase("#tajn", "#tajne"))
        assertFalse(HiddenAppsAccess.matchesSecretPhrase("tajne", "#tajne"))
        assertFalse(HiddenAppsAccess.matchesSecretPhrase("", "#tajne"))
    }

    @Test
    fun `blank secret phrase disables quick access`() {
        assertFalse(HiddenAppsAccess.matchesSecretPhrase("#tajne", ""))
        assertFalse(HiddenAppsAccess.matchesSecretPhrase("#tajne", "   "))
        assertFalse(HiddenAppsAccess.matchesSecretPhrase("", ""))
        assertFalse(HiddenAppsAccess.isEnabled(""))
        assertFalse(HiddenAppsAccess.isEnabled("   "))
        assertTrue(HiddenAppsAccess.isEnabled("#tajne"))
        assertTrue(HiddenAppsAccess.isEnabled("  secret  "))
    }
}
