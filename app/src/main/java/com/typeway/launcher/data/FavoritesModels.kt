package com.typeway.launcher.data

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

const val FAVORITES_SCHEMA_VERSION = 1

@Serializable
enum class FavoriteItemType {
    APP,
    FOLDER,
}

/** A pinned app identified by its launcher component (and optional secondary-profile serial). */
@Immutable
@Serializable
data class FavoriteApp(
    val componentKey: String,
    val packageName: String,
    val className: String,
    /** Secondary-profile serial number; omitted in older backups decodes to primary user (0). */
    val userSerialNumber: Long = ComponentKeys.PRIMARY_USER_SERIAL_NUMBER,
)

/** A user-created folder containing launcher app component keys. */
@Immutable
@Serializable
data class FavoriteFolder(
    val id: String,
    val name: String,
    val appKeys: List<String> = emptyList(),
)

/**
 * One pinned home item. [order] is the explicit sort position; [app] is set for
 * [FavoriteItemType.APP] items and [folder] for [FavoriteItemType.FOLDER] items.
 */
@Immutable
@Serializable
data class FavoriteItem(
    val id: String,
    val type: FavoriteItemType,
    val order: Int,
    val app: FavoriteApp? = null,
    val folder: FavoriteFolder? = null,
)

@Immutable
@Serializable
data class FavoritesConfig(
    val schemaVersion: Int = FAVORITES_SCHEMA_VERSION,
    val items: List<FavoriteItem> = emptyList(),
) {
    /** Items in explicit display order. */
    val sortedItems: List<FavoriteItem>
        get() = items.sortedWith(compareBy<FavoriteItem> { it.order }.thenBy { it.id })
}

/** JSON codec for the local DataStore-backed favorites document. */
object FavoritesCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(config: FavoritesConfig): String = json.encodeToString(FavoritesConfig.serializer(), config)

    /** Never throws: missing or corrupt JSON falls back to an empty configuration. */
    fun decode(raw: String?): FavoritesConfig {
        if (raw.isNullOrBlank()) return FavoritesConfig()
        return runCatching {
            json.decodeFromString(FavoritesConfig.serializer(), raw)
        }.getOrElse { FavoritesConfig() }
    }
}

/**
 * Pure, deterministic favorites/folders operations. Kept free of Android dependencies so they can
 * be covered by JVM unit tests.
 */
object FavoritesOps {

    fun appItemId(componentKey: String): String = "app:$componentKey"

    fun folderItemId(folderId: String): String = "folder:$folderId"

    fun isPinned(config: FavoritesConfig, componentKey: String): Boolean =
        config.items.any { it.type == FavoriteItemType.APP && it.app?.componentKey == componentKey }

    /** Component keys of every folder containing [componentKey]. */
    fun foldersContaining(config: FavoritesConfig, componentKey: String): Set<String> =
        config.items.asSequence()
            .filter { it.type == FavoriteItemType.FOLDER }
            .mapNotNull { it.folder }
            .filter { componentKey in it.appKeys }
            .map { it.id }
            .toSet()

    fun pinApp(config: FavoritesConfig, app: FavoriteApp): FavoritesConfig {
        if (isPinned(config, app.componentKey)) return config
        val sorted = config.sortedItems
        val item = FavoriteItem(
            id = appItemId(app.componentKey),
            type = FavoriteItemType.APP,
            order = sorted.size,
            app = app,
        )
        return config.copy(items = reindex(sorted + item))
    }

    fun removeItem(config: FavoritesConfig, itemId: String): FavoritesConfig {
        val remaining = config.sortedItems.filterNot { it.id == itemId }
        if (remaining.size == config.items.size) return config
        return config.copy(items = reindex(remaining))
    }

    fun removeApp(config: FavoritesConfig, componentKey: String): FavoritesConfig =
        removeItem(config, appItemId(componentKey))

    /**
     * Moves [itemId] by [delta] positions (negative = toward the start/left, positive = toward
     * the end/right). Positions are clamped; reindexes everything to 0..n-1.
     */
    fun moveItem(config: FavoritesConfig, itemId: String, delta: Int): FavoritesConfig {
        if (delta == 0) return config
        val sorted = config.sortedItems.toMutableList()
        val index = sorted.indexOfFirst { it.id == itemId }
        if (index == -1) return config
        val target = (index + delta).coerceIn(0, sorted.lastIndex)
        if (target == index) return config
        val moved = sorted.removeAt(index)
        sorted.add(target, moved)
        return config.copy(items = sorted.mapIndexed { position, item -> item.copy(order = position) })
    }

    fun createFolder(
        config: FavoritesConfig,
        folderId: String,
        name: String,
        initialAppKeys: List<String> = emptyList(),
    ): FavoritesConfig {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return config
        val itemId = folderItemId(folderId)
        if (config.items.any { it.id == itemId }) return config
        val sorted = config.sortedItems
        val folder = FavoriteFolder(
            id = folderId,
            name = cleanName,
            appKeys = initialAppKeys.distinct(),
        )
        val item = FavoriteItem(
            id = itemId,
            type = FavoriteItemType.FOLDER,
            order = sorted.size,
            folder = folder,
        )
        return config.copy(items = reindex(sorted + item))
    }

    fun renameFolder(config: FavoritesConfig, folderId: String, newName: String): FavoritesConfig {
        val cleanName = newName.trim()
        if (cleanName.isEmpty()) return config
        return updateFolder(config, folderId) { folder -> folder.copy(name = cleanName) }
    }

    fun addAppToFolder(config: FavoritesConfig, folderId: String, componentKey: String): FavoritesConfig =
        updateFolder(config, folderId) { folder ->
            if (componentKey in folder.appKeys) folder else folder.copy(appKeys = folder.appKeys + componentKey)
        }

    fun removeAppFromFolder(config: FavoritesConfig, folderId: String, componentKey: String): FavoritesConfig =
        updateFolder(config, folderId) { folder ->
            folder.copy(appKeys = folder.appKeys.filterNot { it == componentKey })
        }

    fun toggleAppInFolder(config: FavoritesConfig, folderId: String, componentKey: String): FavoritesConfig =
        updateFolder(config, folderId) { folder ->
            if (componentKey in folder.appKeys) {
                folder.copy(appKeys = folder.appKeys.filterNot { it == componentKey })
            } else {
                folder.copy(appKeys = folder.appKeys + componentKey)
            }
        }

    fun setFolderApps(config: FavoritesConfig, folderId: String, appKeys: List<String>): FavoritesConfig =
        updateFolder(config, folderId) { folder -> folder.copy(appKeys = appKeys.distinct()) }

    fun findFolder(config: FavoritesConfig, folderId: String): FavoriteFolder? =
        config.items.firstOrNull { it.type == FavoriteItemType.FOLDER && it.folder?.id == folderId }?.folder

    fun folders(config: FavoritesConfig): List<FavoriteFolder> =
        config.sortedItems.mapNotNull { item ->
            if (item.type == FavoriteItemType.FOLDER) item.folder else null
        }

    fun findItem(config: FavoritesConfig, itemId: String): FavoriteItem? =
        config.items.firstOrNull { it.id == itemId }

    private fun updateFolder(
        config: FavoritesConfig,
        folderId: String,
        transform: (FavoriteFolder) -> FavoriteFolder,
    ): FavoritesConfig {
        var changed = false
        val updated = config.items.map { item ->
            val folder = item.folder
            if (item.type == FavoriteItemType.FOLDER && folder != null && folder.id == folderId) {
                val newFolder = transform(folder)
                if (newFolder != folder) changed = true
                item.copy(folder = newFolder)
            } else {
                item
            }
        }
        return if (changed) config.copy(items = updated) else config
    }

    private fun reindex(sortedItems: List<FavoriteItem>): List<FavoriteItem> =
        sortedItems.mapIndexed { index, item -> item.copy(order = index) }
}
