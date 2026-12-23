package com.typeway.launcher.ui.home

import androidx.compose.ui.unit.dp
import com.typeway.launcher.data.UserSettings
import com.typeway.launcher.media.NowPlayingState
import com.typeway.launcher.widget.WidgetSlot
import com.typeway.launcher.widget.WidgetStackPlacement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeStackModelsTest {

    private val playingState = NowPlayingState(
        title = "Song",
        artist = "Artist",
        sourcePackage = "com.spotify.music",
        isPlaying = true,
        positionMs = 10_000L,
        durationMs = 60_000L,
    )
    private val widgets = listOf(
        WidgetSlot(appWidgetId = 11),
        WidgetSlot(appWidgetId = 22),
    )

    @Test
    fun `planner puts media player first then widgets in configured order`() {
        val items = HomeStackPlanner.plan(
            nowPlaying = playingState,
            nowPlayingEnabled = true,
            widgetSlots = widgets,
        )
        assertEquals(3, items.size)
        val media = items[0] as StackItem.MediaPlayer
        assertEquals("Song", media.state.title)
        assertEquals("media_player", items[0].key)

        val firstWidget = items[1] as StackItem.AppWidget
        val secondWidget = items[2] as StackItem.AppWidget
        assertEquals(11, firstWidget.widgetId)
        assertEquals(22, secondWidget.widgetId)
        assertEquals("app_widget_11", firstWidget.key)
        assertEquals(widgets, listOf(firstWidget.slot, secondWidget.slot))
    }

    @Test
    fun `planner omits media page when disabled or nothing is playing`() {
        val disabled = HomeStackPlanner.plan(playingState, nowPlayingEnabled = false, widgetSlots = widgets)
        assertEquals(listOf("app_widget_11", "app_widget_22"), disabled.map { it.key })

        val noMedia = HomeStackPlanner.plan(null, nowPlayingEnabled = true, widgetSlots = widgets)
        assertEquals(listOf("app_widget_11", "app_widget_22"), noMedia.map { it.key })

        val blankTitle = playingState.copy(title = "   ")
        val hiddenBlank = HomeStackPlanner.plan(blankTitle, nowPlayingEnabled = true, widgetSlots = emptyList())
        assertTrue(hiddenBlank.isEmpty())
    }

    @Test
    fun `planner can show only the media player without widgets`() {
        val items = HomeStackPlanner.plan(playingState, nowPlayingEnabled = true, widgetSlots = emptyList())
        assertEquals(1, items.size)
        assertTrue(items.single() is StackItem.MediaPlayer)
    }

    @Test
    fun `panel layout stays hidden with zero items so it never reserves space`() {
        val hidden = computeHomeStackLayout(
            itemCount = 0,
            desiredHeight = 84.dp,
            availableHeight = 400.dp,
        )
        assertFalse(hidden.visible)
        assertEquals(0.dp, hidden.pagerHeight)
        assertEquals(0.dp, hidden.totalHeight)
    }

    @Test
    fun `single page panel uses desired height without indicator space`() {
        val layout = computeHomeStackLayout(
            itemCount = 1,
            desiredHeight = 84.dp,
            availableHeight = 400.dp,
        )
        assertTrue(layout.visible)
        assertEquals(84.dp, layout.pagerHeight)
        assertEquals(0.dp, layout.indicatorSpace)
        assertEquals(84.dp, layout.totalHeight)
    }

    @Test
    fun `multi page panel reserves indicator space and clamps to available height`() {
        val full = computeHomeStackLayout(
            itemCount = 2,
            desiredHeight = 124.dp,
            availableHeight = 400.dp,
            indicatorSpace = 11.dp,
        )
        assertTrue(full.visible)
        assertEquals(124.dp, full.pagerHeight)
        assertEquals(11.dp, full.indicatorSpace)
        assertEquals(135.dp, full.totalHeight)

        val clamped = computeHomeStackLayout(
            itemCount = 2,
            desiredHeight = 164.dp,
            availableHeight = 100.dp,
            indicatorSpace = 11.dp,
            minVisibleHeight = 64.dp,
        )
        assertTrue(clamped.visible)
        assertEquals(89.dp, clamped.pagerHeight)
        assertEquals(11.dp, clamped.indicatorSpace)
        assertEquals(100.dp, clamped.totalHeight)
    }

    @Test
    fun `panel hides instead of squashing below minimum visible height`() {
        val hidden = computeHomeStackLayout(
            itemCount = 2,
            desiredHeight = 164.dp,
            availableHeight = 60.dp,
            indicatorSpace = 11.dp,
            minVisibleHeight = 64.dp,
        )
        assertFalse(hidden.visible)
        assertEquals(0.dp, hidden.pagerHeight)
        assertEquals(0.dp, hidden.totalHeight)
    }

    @Test
    fun `each panel page resolves its own desired height with media at 104 dp`() {
        val customWidget = WidgetSlot(appWidgetId = 42, heightDp = 184)
        val legacyWidget = WidgetSlot(appWidgetId = 43, height = com.typeway.launcher.widget.WidgetHeight.TALL)
        val items = HomeStackPlanner.plan(
            nowPlaying = playingState,
            nowPlayingEnabled = true,
            widgetSlots = listOf(customWidget, legacyWidget),
        )
        assertEquals(listOf(104, 184, 124), resolveHomeStackPageHeights(items, fallbackWidgetHeightDp = 124))
        assertEquals(104, items[0].desiredHeightDp(124))
        assertEquals(184, items[1].desiredHeightDp(124))
        assertEquals(124, items[2].desiredHeightDp(124))
    }

    @Test
    fun `panel visibility requires the minimum height after reserving dots space`() {
        assertFalse(isHomeStackPanelVisible(itemCount = 0, availableHeight = 500.dp))
        assertTrue(isHomeStackPanelVisible(itemCount = 1, availableHeight = 64.dp, indicatorSpace = 11.dp))
        assertTrue(isHomeStackPanelVisible(itemCount = 2, availableHeight = 75.dp, indicatorSpace = 11.dp))
        assertFalse(isHomeStackPanelVisible(itemCount = 2, availableHeight = 74.dp, indicatorSpace = 11.dp))
        assertFalse(isHomeStackPanelVisible(itemCount = 2, availableHeight = 0.dp, indicatorSpace = 11.dp))
    }

    @Test
    fun `pager height clamps desired widget height to available budget minus dots`() {
        assertEquals(184.dp, clampHomeStackPagerHeight(184.dp, 200.dp, 11.dp))
        assertEquals(100.dp, clampHomeStackPagerHeight(184.dp, 111.dp, 11.dp))
        assertEquals(0.dp, clampHomeStackPagerHeight(184.dp, 5.dp, 11.dp))
        assertEquals(104.dp, clampHomeStackPagerHeight(104.dp, 300.dp, 0.dp))
    }

    @Test
    fun `defaults place the unified panel below favorites`() {
        assertEquals(
            WidgetStackPlacement.BELOW_FAVORITES,
            UserSettings().widgetStackPlacement,
        )
    }
}
