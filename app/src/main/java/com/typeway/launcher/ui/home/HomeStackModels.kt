package com.typeway.launcher.ui.home

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.typeway.launcher.media.NowPlayingFormat
import com.typeway.launcher.media.NowPlayingState
import com.typeway.launcher.widget.WidgetSlot

/** Space reserved below the unified Home panel for the minimal pager indicator dots. */
val WIDGET_STACK_INDICATOR_SPACE: Dp = 11.dp

/** Minimum visible page height before the unified panel is hidden instead of squashed. */
val MIN_HOME_STACK_VISIBLE_HEIGHT: Dp = 64.dp

/**
 * One page of the unified horizontal Home panel. Now Playing (when enabled and displaying media)
 * and native AppWidgetHost widgets share the same left-right pager so nothing stacks vertically.
 */
sealed interface StackItem {
    val key: String

    data class MediaPlayer(val state: NowPlayingState) : StackItem {
        override val key: String get() = MEDIA_PLAYER_KEY
    }

    data class AppWidget(
        val widgetId: Int,
        val slot: WidgetSlot,
    ) : StackItem {
        override val key: String get() = "app_widget_$widgetId"
    }

    companion object {
        const val MEDIA_PLAYER_KEY = "media_player"
    }
}

/** Pure planner for the unified left-right Home panel pages. */
object HomeStackPlanner {
    fun plan(
        nowPlaying: NowPlayingState?,
        nowPlayingEnabled: Boolean,
        widgetSlots: List<WidgetSlot>,
    ): List<StackItem> = buildList {
        if (nowPlayingEnabled && NowPlayingFormat.isDisplayable(nowPlaying) && nowPlaying != null) {
            add(StackItem.MediaPlayer(nowPlaying))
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
