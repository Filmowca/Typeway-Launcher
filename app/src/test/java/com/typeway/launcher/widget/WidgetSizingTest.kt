package com.typeway.launcher.widget

import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WidgetSizingTest {

    @Test
    fun `height presets expose curated dp values and nearest selection`() {
        assertEquals(92, WidgetSizePreset.COMPACT.heightDp)
        assertEquals(136, WidgetSizePreset.MEDIUM.heightDp)
        assertEquals(184, WidgetSizePreset.LARGE.heightDp)
        assertEquals(236, WidgetSizePreset.EXTRA_LARGE.heightDp)
        assertEquals(WidgetSizePreset.COMPACT, WidgetSizePreset.nearestTo(92))
        assertEquals(WidgetSizePreset.MEDIUM, WidgetSizePreset.nearestTo(140))
        assertEquals(WidgetSizePreset.LARGE, WidgetSizePreset.nearestTo(180))
        assertEquals(WidgetSizePreset.EXTRA_LARGE, WidgetSizePreset.nearestTo(260))
        assertEquals(WidgetSizePreset.COMPACT, WidgetSizePreset.nearestTo(40))
        // Deterministic tie picks the smaller preset.
        assertEquals(WidgetSizePreset.COMPACT, WidgetSizePreset.nearestTo(114))
    }

    @Test
    fun `clamp enforces widget height bounds 76 to 260 dp`() {
        assertEquals(76, clampWidgetHeightDp(-20))
        assertEquals(76, clampWidgetHeightDp(10))
        assertEquals(150, clampWidgetHeightDp(150))
        assertEquals(260, clampWidgetHeightDp(400))
    }

    @Test
    fun `resolve uses per-widget height and falls back to legacy global height`() {
        val own = WidgetSlot(appWidgetId = 1, heightDp = 152)
        assertEquals(152, resolveWidgetHeightDp(own, fallbackGlobalHeightDp = 84))

        val ownOutOfRange = WidgetSlot(appWidgetId = 2, heightDp = 999)
        assertEquals(260, resolveWidgetHeightDp(ownOutOfRange, fallbackGlobalHeightDp = 84))

        val legacy = WidgetSlot(appWidgetId = 3, height = WidgetHeight.TALL, heightDp = null)
        assertEquals(124, resolveWidgetHeightDp(legacy, fallbackGlobalHeightDp = 124))

        val legacyOutOfRange = WidgetSlot(appWidgetId = 4, heightDp = 5)
        assertEquals(76, resolveWidgetHeightDp(legacyOutOfRange, fallbackGlobalHeightDp = 84))
    }

    @Test
    fun `smart default prefers targetCellHeight and clamps to 92 through 220 dp`() {
        assertEquals(136, computeSmartDefaultWidgetHeightDp(targetCellHeight = 2, minHeightDp = 110))
        assertEquals(220, computeSmartDefaultWidgetHeightDp(targetCellHeight = 4, minHeightDp = 110))
        assertEquals(92, computeSmartDefaultWidgetHeightDp(targetCellHeight = 1, minHeightDp = 300))
        assertEquals(150, computeSmartDefaultWidgetHeightDp(targetCellHeight = 0, minHeightDp = 150))
        assertEquals(92, computeSmartDefaultWidgetHeightDp(targetCellHeight = 0, minHeightDp = 40))
        assertEquals(220, computeSmartDefaultWidgetHeightDp(targetCellHeight = 0, minHeightDp = 320))
        assertEquals(92, computeSmartDefaultWidgetHeightDp(targetCellHeight = 0, minHeightDp = 0))
    }

    @Test
    fun `legacy widget slot JSON without heightDp decodes using global height fallback`() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val legacy = """[{"appWidgetId":42,"height":"TALL"}]"""
        val slots = json.decodeFromString(ListSerializer(WidgetSlot.serializer()), legacy)
        assertEquals(1, slots.size)
        val slot = slots.single()
        assertEquals(42, slot.appWidgetId)
        assertEquals(WidgetHeight.TALL, slot.height)
        assertNull(slot.heightDp)
        assertEquals(164, resolveWidgetHeightDp(slot, fallbackGlobalHeightDp = 164))

        val roundTrip = json.encodeToString(ListSerializer(WidgetSlot.serializer()), slots)
        val decoded = json.decodeFromString(ListSerializer(WidgetSlot.serializer()), roundTrip)
        assertEquals(slots, decoded)
    }

    @Test
    fun `new widget slot round-trips individual heightDp`() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val slots = listOf(WidgetSlot(appWidgetId = 7, heightDp = 183))
        val encoded = json.encodeToString(ListSerializer(WidgetSlot.serializer()), slots)
        val decoded = json.decodeFromString(ListSerializer(WidgetSlot.serializer()), encoded)
        assertEquals(slots, decoded)
        assertEquals(183, resolveWidgetHeightDp(decoded.single(), fallbackGlobalHeightDp = 84))
    }
}
