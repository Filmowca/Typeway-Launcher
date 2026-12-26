package com.typeway.launcher.ui.home

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.typeway.launcher.data.QuickNote
import com.typeway.launcher.media.NowPlayingFormat
import com.typeway.launcher.media.NowPlayingState
import com.typeway.launcher.widget.WidgetSlot
import com.typeway.launcher.widget.resolveWidgetHeightDp

/** Space reserved below the unified Home panel for the minimal pager indicator dots. */
val WIDGET_STACK_INDICATOR_SPACE: Dp = 11.dp

/** Minimum visible page height before the unified panel is hidden instead of squashed. */
val MIN_HOME_STACK_VISIBLE_HEIGHT: Dp = 64.dp

/** Dedicated crisp height for the Material You Now Playing media page (never stretches oddly). */
const val MEDIA_PLAYER_PAGE_HEIGHT_DP = 104

/** Dedicated crisp height for the optional Quick Notes card inside the unified Home panel. */
const val QUICK_NOTES_PAGE_HEIGHT_DP = 112

/**
 * One page of the unified horizontal Home panel. Now Playing (when enabled and displaying media),
 * optional local Quick Notes (when saved notes exist and enabled), and native AppWidgetHost
 * widgets share the same left-right pager so nothing stacks vertically.
 */
sealed interface StackItem {
    val key: String

    data class MediaPlayer(val state: NowPlayingState) : StackItem {
        override val key: String get() = MEDIA_PLAYER_KEY
    }

    data class QuickNotes(val notes: List<QuickNote>) : StackItem {
        override val key: String get() = QUICK_NOTES_KEY
    }

    data class AppWidget(
        val widgetId: Int,
        val slot: WidgetSlot,
    ) : StackItem {
        override val key: String get() = "app_widget_$widgetId"
    }

    companion object {
        const val MEDIA_PLAYER_KEY = "media_player"
        const val QUICK_NOTES_KEY = "quick_notes"
    }
}

/**
 * Desired settled height for one panel page in dp: the media card keeps its dedicated height
 * (~104 dp), quick notes keeps ~112 dp, while each widget uses its own configured height.
 */
fun StackItem.desiredHeightDp(fallbackWidgetHeightDp: Int): Int = when (this) {
    is StackItem.MediaPlayer -> MEDIA_PLAYER_PAGE_HEIGHT_DP
    is StackItem.QuickNotes -> QUICK_NOTES_PAGE_HEIGHT_DP
    is StackItem.AppWidget -> resolveWidgetHeightDp(slot, fallbackWidgetHeightDp)
}

fun resolveHomeStackPageHeights(
    items: List<StackItem>,
    fallbackWidgetHeightDp: Int,
): List<Int> = items.map { item -> item.desiredHeightDp(fallbackWidgetHeightDp) }

/** True when at least one page fits at the minimum usable panel height inside the budget. */
fun isHomeStackPanelVisible(
    itemCount: Int,
    availableHeight: Dp,
    indicatorSpace: Dp = WIDGET_STACK_INDICATOR_SPACE,
    minVisibleHeight: Dp = MIN_HOME_STACK_VISIBLE_HEIGHT,
): Boolean {
    if (itemCount <= 0) return false
    val dotsSpace = if (itemCount >= 2) indicatorSpace.coerceAtLeast(0.dp) else 0.dp
    return (availableHeight - dotsSpace) >= minVisibleHeight
}

/** Clamps a page's desired pager height to the vertical budget (dots excluded from pager height). */
fun clampHomeStackPagerHeight(
    desiredHeight: Dp,
    availableHeight: Dp,
    indicatorSpace: Dp,
): Dp {
    val maxPagerHeight = (availableHeight - indicatorSpace.coerceAtLeast(0.dp)).coerceAtLeast(0.dp)
    return desiredHeight.coerceAtLeast(0.dp).coerceAtMost(maxPagerHeight)
}

/** Pure planner for the unified left-right Home panel pages. */
object HomeStackPlanner {
    fun plan(
        nowPlaying: NowPlayingState?,
        nowPlayingEnabled: Boolean,
        widgetSlots: List<WidgetSlot>,
        quickNotes: List<QuickNote> = emptyList(),
        showQuickNotesCard: Boolean = false,
    ): List<StackItem> = buildList {
        if (nowPlayingEnabled && NowPlayingFormat.isDisplayable(nowPlaying) && nowPlaying != null) {
            add(StackItem.MediaPlayer(nowPlaying))
        }
        if (showQuickNotesCard && quickNotes.isNotEmpty()) {
            add(StackItem.QuickNotes(quickNotes.take(3)))
        }
        widgetSlots.forEach { slot ->
            add(StackItem.AppWidget(widgetId = slot.appWidgetId, slot = slot))
        }
    }
}

/** Resolved geometry for the unified Home panel (hidden -> all zeroes, so it pushes nothing). */
data class HomeStackLayout(
    val visible: Boolean,
    val pagerHeight: Dp,
    val indicatorSpace: Dp,
    val totalHeight: Dp,
)

/**
 * Height-aware panel sizing: keeps the user's chosen height when space allows, clamps down to the
 * available budget on tight screens, and hides entirely when less than [minVisibleHeight] remains.
 */
fun computeHomeStackLayout(
    itemCount: Int,
    desiredHeight: Dp,
    availableHeight: Dp,
    indicatorSpace: Dp = WIDGET_STACK_INDICATOR_SPACE,
    minVisibleHeight: Dp = MIN_HOME_STACK_VISIBLE_HEIGHT,
): HomeStackLayout {
    if (itemCount <= 0) return HomeStackLayout(false, 0.dp, 0.dp, 0.dp)
    val dotsSpace = if (itemCount >= 2) indicatorSpace.coerceAtLeast(0.dp) else 0.dp
    val maxPagerHeight = (availableHeight - dotsSpace).coerceAtLeast(0.dp)
    val pagerHeight = minOf(desiredHeight.coerceAtLeast(0.dp), maxPagerHeight)
    if (pagerHeight <= 0.dp || pagerHeight < minVisibleHeight) {
        return HomeStackLayout(false, 0.dp, 0.dp, 0.dp)
    }
    return HomeStackLayout(
        visible = true,
        pagerHeight = pagerHeight,
        indicatorSpace = dotsSpace,
        totalHeight = pagerHeight + dotsSpace,
    )
}
