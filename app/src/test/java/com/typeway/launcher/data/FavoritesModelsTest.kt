package com.typeway.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FavoritesModelsTest {

    private val youtube = FavoriteApp("com.google.android.youtube/.Main", "com.google.android.youtube", ".Main")
    private val maps = FavoriteApp("com.google.android.apps.maps/.MapsActivity", "com.google.android.apps.maps", ".MapsActivity")
    private val notes = FavoriteApp("com.example.notes/.NotesActivity", "com.example.notes", ".NotesActivity")

    @Test
    fun `config round-trips through json with app and folder items`() {
        val config = FavoritesConfig()
            .let { FavoritesOps.pinApp(it, youtube) }
            .let { FavoritesOps.pinApp(it, maps) }
            .let { FavoritesOps.createFolder(it, "folder-1", "Daily", listOf(notes.componentKey, maps.componentKey)) }

        val encoded = FavoritesCodec.encode(config)
        assertTrue(encoded.contains("\"schemaVersion\":1"))
        assertTrue(encoded.contains("\"type\":\"FOLDER\""))

        val decoded = FavoritesCodec.decode(encoded)
        assertEquals(config, decoded)
        assertEquals(3, decoded.sortedItems.size)
        assertEquals(FavoriteItemType.APP, decoded.sortedItems[0].type)
        assertEquals(FavoriteItemType.FOLDER, decoded.sortedItems[2].type)
        assertEquals(listOf(notes.componentKey, maps.componentKey), decoded.sortedItems[2].folder?.appKeys)
    }

    @Test
    fun `corrupt or missing json falls back to empty config`() {
        assertEquals(FavoritesConfig(), FavoritesCodec.decode(null))
        assertEquals(FavoritesConfig(), FavoritesCodec.decode(""))
        assertEquals(FavoritesConfig(), FavoritesCodec.decode("{not-json"))
        assertEquals(FavoritesConfig(), FavoritesCodec.decode("{\"unexpected\":true}"))
    }

    @Test
    fun `unknown json fields are ignored for forward compatibility`() {
        val raw = """
            {
              "schemaVersion": 1,
              "futureField": "ignored",
              "items": [
                {
                  "id": "app:key",
                  "type": "APP",
                  "order": 0,
                  "app": {"componentKey":"key","packageName":"pkg","className":"cls"},
                  "extra": 42
                }
              ]
            }
        """.trimIndent()
        val decoded = FavoritesCodec.decode(raw)
        assertEquals(1, decoded.items.size)
        assertEquals("key", decoded.items[0].app?.componentKey)
    }

    @Test
    fun `pinning apps appends in order and is idempotent`() {
        val once = FavoritesOps.pinApp(FavoritesConfig(), youtube)
        val twice = FavoritesOps.pinApp(once, maps)
        val duplicate = FavoritesOps.pinApp(twice, youtube)

        assertEquals(twice, duplicate)
        assertEquals(2, duplicate.sortedItems.size)
        assertEquals(listOf(0, 1), duplicate.sortedItems.map { it.order })
        assertTrue(FavoritesOps.isPinned(duplicate, youtube.componentKey))
        assertTrue(FavoritesOps.isPinned(duplicate, maps.componentKey))
        assertFalse(FavoritesOps.isPinned(duplicate, notes.componentKey))
        assertEquals(FavoritesOps.appItemId(youtube.componentKey), duplicate.sortedItems[0].id)
    }

    @Test
    fun `removing a favorite app removes only the pinned app item`() {
        val config = FavoritesConfig()
            .let { FavoritesOps.pinApp(it, youtube) }
            .let { FavoritesOps.pinApp(it, maps) }
            .let { FavoritesOps.createFolder(it, "f1", "Work", listOf(youtube.componentKey)) }

        val removed = FavoritesOps.removeApp(config, youtube.componentKey)
        assertFalse(FavoritesOps.isPinned(removed, youtube.componentKey))
        assertTrue(FavoritesOps.isPinned(removed, maps.componentKey))
        assertEquals(1, FavoritesOps.findFolder(removed, "f1")?.appKeys?.size)
        assertEquals(listOf(0, 1), removed.sortedItems.map { it.order })
        assertEquals(maps.componentKey, removed.sortedItems[0].app?.componentKey)

        // Removing a missing app is a no-op.
        assertEquals(removed, FavoritesOps.removeApp(removed, youtube.componentKey))
    }

    @Test
    fun `moving items left and right reorders and clamps boundaries`() {
        val config = FavoritesConfig()
            .let { FavoritesOps.pinApp(it, youtube) }
            .let { FavoritesOps.pinApp(it, maps) }
            .let { FavoritesOps.pinApp(it, notes) }
            .let { FavoritesOps.createFolder(it, "f1", "Fun", listOf(youtube.componentKey)) }

        val folderId = FavoritesOps.folderItemId("f1")
        val mapsId = FavoritesOps.appItemId(maps.componentKey)
        val notesId = FavoritesOps.appItemId(notes.componentKey)

        assertEquals(listOf(youtube.componentKey, maps.componentKey, notes.componentKey), config.sortedItems.take(3).map { it.app?.componentKey })

        // Move folder one position left (from index 3 to 2).
        val movedLeft = FavoritesOps.moveItem(config, folderId, -1)
        assertEquals(listOf("f1"), movedLeft.sortedItems.slice(2..2).mapNotNull { it.folder?.id })

        // Move maps to the very front by repeatedly moving left; extra moves are clamped.
        val movedFront = FavoritesOps.moveItem(FavoritesOps.moveItem(movedLeft, mapsId, -1), mapsId, -5)
        assertEquals(mapsId, movedFront.sortedItems.first().id)
        assertEquals(listOf(0, 1, 2, 3), movedFront.sortedItems.map { it.order })

        // Move maps all the way right; clamped at last index.
        val movedEnd = FavoritesOps.moveItem(movedFront, mapsId, 99)
        assertEquals(mapsId, movedEnd.sortedItems.last().id)

        // Zero delta or unknown item is a no-op.
        assertEquals(config, FavoritesOps.moveItem(config, notesId, 0))
        assertEquals(config, FavoritesOps.moveItem(config, "missing", 1))
    }

    @Test
    fun `folder create rename and duplicate id handling`() {
        val created = FavoritesOps.createFolder(
            FavoritesConfig(),
            "f1",
            "  Daily  ",
            listOf(youtube.componentKey, youtube.componentKey, maps.componentKey),
        )
        val folder = FavoritesOps.findFolder(created, "f1")
        assertNotNull(folder)
        assertEquals("Daily", folder?.name)
        assertEquals(listOf(youtube.componentKey, maps.componentKey), folder?.appKeys)

        // Blank names and duplicate ids are ignored.
        assertEquals(created, FavoritesOps.createFolder(created, "f2", "   "))
        assertEquals(created, FavoritesOps.createFolder(created, "f1", "Other"))

        val renamed = FavoritesOps.renameFolder(created, "f1", "  Games & Maps ")
        assertEquals("Games & Maps", FavoritesOps.findFolder(renamed, "f1")?.name)
        assertEquals(created, FavoritesOps.renameFolder(created, "f1", ""))
        assertEquals(created, FavoritesOps.renameFolder(created, "missing", "Nope"))
    }

    @Test
    fun `adding removing and toggling folder apps keeps membership unique`() {
        val initial = FavoritesOps.createFolder(FavoritesConfig(), "f1", "Tools")
        val added = FavoritesOps.addAppToFolder(initial, "f1", youtube.componentKey)
        assertEquals(listOf(youtube.componentKey), FavoritesOps.findFolder(added, "f1")?.appKeys)

        // Adding the same app twice does not duplicate it.
        val addedAgain = FavoritesOps.addAppToFolder(added, "f1", youtube.componentKey)
        assertEquals(added, addedAgain)

        val addedMore = FavoritesOps.addAppToFolder(added, "f1", maps.componentKey)
        assertEquals(listOf(youtube.componentKey, maps.componentKey), FavoritesOps.findFolder(addedMore, "f1")?.appKeys)

        val toggledOff = FavoritesOps.toggleAppInFolder(addedMore, "f1", youtube.componentKey)
        assertEquals(listOf(maps.componentKey), FavoritesOps.findFolder(toggledOff, "f1")?.appKeys)

        val toggledOn = FavoritesOps.toggleAppInFolder(toggledOff, "f1", notes.componentKey)
        assertEquals(listOf(maps.componentKey, notes.componentKey), FavoritesOps.findFolder(toggledOn, "f1")?.appKeys)

        val removed = FavoritesOps.removeAppFromFolder(toggledOn, "f1", maps.componentKey)
        assertEquals(listOf(notes.componentKey), FavoritesOps.findFolder(removed, "f1")?.appKeys)

        val set = FavoritesOps.setFolderApps(removed, "f1", listOf(notes.componentKey, youtube.componentKey, notes.componentKey))
        assertEquals(listOf(notes.componentKey, youtube.componentKey), FavoritesOps.findFolder(set, "f1")?.appKeys)

        assertEquals(initial, FavoritesOps.addAppToFolder(initial, "missing", youtube.componentKey))
    }

    @Test
    fun `removing a folder item keeps pinned apps and folder membership helpers work`() {
        val config = FavoritesConfig()
            .let { FavoritesOps.pinApp(it, youtube) }
            .let { FavoritesOps.pinApp(it, maps) }
            .let { FavoritesOps.createFolder(it, "f1", "Favs", listOf(youtube.componentKey)) }
            .let { FavoritesOps.createFolder(it, "f2", "More", listOf(youtube.componentKey, maps.componentKey)) }

        assertEquals(setOf("f1", "f2"), FavoritesOps.foldersContaining(config, youtube.componentKey))
        assertEquals(listOf("f1", "f2"), FavoritesOps.folders(config).map { it.id })

        val removedFolder = FavoritesOps.removeItem(config, FavoritesOps.folderItemId("f1"))
        assertNull(FavoritesOps.findFolder(removedFolder, "f1"))
        assertNotNull(FavoritesOps.findFolder(removedFolder, "f2"))
        assertTrue(FavoritesOps.isPinned(removedFolder, youtube.componentKey))
        assertEquals(3, removedFolder.sortedItems.size)
        assertEquals(listOf(0, 1, 2), removedFolder.sortedItems.map { it.order })
    }

    @Test
    fun `items with sparse order values are sorted and reindexed on mutation`() {
        val sparse = FavoritesConfig(
            items = listOf(
                FavoriteItem(
                    id = FavoritesOps.appItemId(notes.componentKey),
                    type = FavoriteItemType.APP,
                    order = 10,
                    app = notes,
                ),
                FavoriteItem(
                    id = FavoritesOps.appItemId(youtube.componentKey),
                    type = FavoriteItemType.APP,
                    order = 2,
                    app = youtube,
                ),
            ),
        )
        assertEquals(listOf(youtube.componentKey, notes.componentKey), sparse.sortedItems.map { it.app?.componentKey })

        val pinned = FavoritesOps.pinApp(sparse, maps)
        assertEquals(listOf(youtube.componentKey, notes.componentKey, maps.componentKey), pinned.sortedItems.map { it.app?.componentKey })
        assertEquals(listOf(0, 1, 2), pinned.sortedItems.map { it.order })
    }
}
