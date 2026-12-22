package com.typeway.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ComponentKeysTest {

    @Test
    fun `primary profile keeps legacy component key for backward compatibility`() {
        val legacy = "com.google.android.youtube/com.google.android.youtube.Main"
        assertEquals(legacy, ComponentKeys.forComponent(legacy))
        assertEquals(legacy, ComponentKeys.forComponent(legacy, ComponentKeys.PRIMARY_USER_SERIAL_NUMBER))
        assertEquals(legacy, ComponentKeys.forComponent(legacy, 0L))

        val parsed = ComponentKeys.parse(legacy)
        assertEquals(legacy, parsed.componentKey)
        assertEquals(0L, parsed.userSerialNumber)
    }

    @Test
    fun `secondary profiles append user serial suffix and parse back`() {
        val base = "com.example.chat/com.example.chat.Main"
        val workKey = ComponentKeys.forComponent(base, 10L)
        assertEquals("$base#user:10", workKey)

        val parsed = ComponentKeys.parse(workKey)
        assertEquals(base, parsed.componentKey)
        assertEquals(10L, parsed.userSerialNumber)
        assertEquals(base, ComponentKeys.baseKey(workKey))
        assertEquals(10L, ComponentKeys.userSerialNumber(workKey))
    }

    @Test
    fun `malformed or zero suffix keys default safely to primary profile`() {
        val base = "com.example.app/com.example.app.Main"
        // Malformed suffixes stay opaque legacy keys with primary user serial (never crash).
        assertEquals(ParsedComponentKey("$base#user:abc", 0L), ComponentKeys.parse("$base#user:abc"))
        assertEquals(ParsedComponentKey("$base#user:", 0L), ComponentKeys.parse("$base#user:"))
        assertEquals(ParsedComponentKey("$base#user:-5", 0L), ComponentKeys.parse("$base#user:-5"))
        // Explicit primary serial normalises back to the legacy key.
        assertEquals(ParsedComponentKey(base, 0L), ComponentKeys.parse("$base#user:0"))
        assertEquals(ParsedComponentKey("#user:10", 0L), ComponentKeys.parse("#user:10"))
        assertEquals("", ComponentKeys.forComponent("   ", 10L))
    }

    @Test
    fun `favorite app json keeps legacy missing user serial as primary`() {
        val legacyJson = """{"componentKey":"pkg/.Main","packageName":"pkg","className":".Main"}"""
        val decoded = FavoritesCodec.decode(
            """{"schemaVersion":1,"items":[{"id":"app:pkg/.Main","type":"APP","order":0,"app":$legacyJson}]}""",
        )
        val app = decoded.items.single().app
        assertEquals("pkg/.Main", app?.componentKey)
        assertEquals(0L, app?.userSerialNumber)

        val workKey = ComponentKeys.forComponent("pkg/.Main", 11L)
        val workFavorite = FavoriteApp(
            componentKey = workKey,
            packageName = "pkg",
            className = ".Main",
            userSerialNumber = 11L,
        )
        val roundTrip = FavoritesCodec.decode(
            FavoritesCodec.encode(FavoritesConfig(items = listOf(FavoriteItem("app:$workKey", FavoriteItemType.APP, 0, app = workFavorite)))),
        )
        assertEquals(workFavorite, roundTrip.items.single().app)
        assertNull(roundTrip.items.single().folder)
    }
}
