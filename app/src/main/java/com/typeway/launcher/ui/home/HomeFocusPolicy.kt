package com.typeway.launcher.ui.home

/**
 * Pure state policy guarding automatic search focus and keyboard-showing requests on Home.
 *
 * Whenever the A–Z all-apps drawer (or any other overlay) is open, background focus/keyboard
 * requests MUST be suppressed so the underlying search field never steals focus and brings the
 * IME back on top of the drawer.
 */
data class HomeFocusState(
    val isAllAppsOpen: Boolean = false,
    val isAnyOverlayOpen: Boolean = false,
) {
    val canFocusSearch: Boolean get() = !isAllAppsOpen && !isAnyOverlayOpen
    val canShowKeyboard: Boolean get() = canFocusSearch
}

object HomeFocusPolicy {

    fun afterOpeningAllApps(state: HomeFocusState): HomeFocusState =
        state.copy(isAllAppsOpen = true)

    fun afterClosingAllApps(state: HomeFocusState): HomeFocusState =
        state.copy(isAllAppsOpen = false)

    fun shouldRequestSearchFocus(state: HomeFocusState): Boolean = state.canFocusSearch

    fun shouldShowKeyboard(state: HomeFocusState): Boolean = state.canShowKeyboard

    fun shouldRestoreKeyboardAfterClosingAllApps(
        previous: HomeFocusState,
        next: HomeFocusState,
    ): Boolean = previous.isAllAppsOpen &&
        !next.isAllAppsOpen &&
        shouldShowKeyboard(next)
}
