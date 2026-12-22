package com.typeway.launcher.ui.home

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeFocusPolicyTest {

    @Test
    fun `closed home allows search focus and keyboard requests`() {
        val state = HomeFocusState()
        assertTrue(HomeFocusPolicy.shouldRequestSearchFocus(state))
        assertTrue(HomeFocusPolicy.shouldShowKeyboard(state))
    }

    @Test
    fun `opening all apps suppresses every automatic focus and keyboard request`() {
        val open = HomeFocusPolicy.afterOpeningAllApps(HomeFocusState())
        assertTrue(open.isAllAppsOpen)
        assertFalse(open.canFocusSearch)
        assertFalse(open.canShowKeyboard)
        assertFalse(HomeFocusPolicy.shouldRequestSearchFocus(open))
        assertFalse(HomeFocusPolicy.shouldShowKeyboard(open))
    }

    @Test
    fun `closing all apps re-enables focus only when no other overlay is open`() {
        val open = HomeFocusPolicy.afterOpeningAllApps(HomeFocusState())
        val closed = HomeFocusPolicy.afterClosingAllApps(open)
        assertTrue(HomeFocusPolicy.shouldRequestSearchFocus(closed))
        assertTrue(HomeFocusPolicy.shouldShowKeyboard(closed))

        val withOtherOverlay = HomeFocusState(isAllAppsOpen = false, isAnyOverlayOpen = true)
        assertFalse(HomeFocusPolicy.shouldRequestSearchFocus(withOtherOverlay))
        assertFalse(HomeFocusPolicy.shouldShowKeyboard(withOtherOverlay))
    }

    @Test
    fun `restore keyboard after closing the drawer fires only on open to closed transition`() {
        val closed = HomeFocusState()
        val open = HomeFocusPolicy.afterOpeningAllApps(closed)

        assertFalse(
            HomeFocusPolicy.shouldRestoreKeyboardAfterClosingAllApps(closed, closed),
        )
        assertFalse(
            HomeFocusPolicy.shouldRestoreKeyboardAfterClosingAllApps(closed, open),
        )
        assertFalse(
            HomeFocusPolicy.shouldRestoreKeyboardAfterClosingAllApps(open, open),
        )
        assertTrue(
            HomeFocusPolicy.shouldRestoreKeyboardAfterClosingAllApps(
                open,
                HomeFocusPolicy.afterClosingAllApps(open),
            ),
        )
    }

    @Test
    fun `other overlays while drawer is closed still suppress automatic focus`() {
        val overlay = HomeFocusState(isAllAppsOpen = false, isAnyOverlayOpen = true)
        assertFalse(HomeFocusPolicy.shouldRequestSearchFocus(overlay))
        assertFalse(HomeFocusPolicy.shouldShowKeyboard(overlay))
        assertFalse(
            HomeFocusPolicy.shouldRestoreKeyboardAfterClosingAllApps(
                HomeFocusPolicy.afterOpeningAllApps(HomeFocusState()),
                overlay,
            ),
        )
    }
}
