package com.typeway.launcher.search

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.webkit.MimeTypeMap
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/**
 * Privacy-respecting local file indexer:
 * - OFF: no permission, no indexing.
 * - SELECTED_FOLDERS: SAF tree URIs (persisted read permission), zero broad storage permission.
 * - ALL_FILES: MANAGE_EXTERNAL_STORAGE (API 30+) or READ_EXTERNAL_STORAGE (API 26-29); scans user
 *   folders on Dispatchers.IO, skipping hidden dot-folders/files and Android/.
 *
 * The index lives only in memory, capped at 4 levels / 3,000 files, and is refreshed lazily.
 */
class FilesSearchProvider(context: Context) {

    private val appContext = context.applicationContext

    private var cacheKey: String? = null
    private var cache: List<FileEntry> = emptyList()

    fun hasAllFilesAccess(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { Environment.isExternalStorageManager() }.getOrDefault(false)
        } else {
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.READ_EXTERNAL_STORAGE) ==
                PackageManager.PERMISSION_GRANTED
        }
    }

    fun hasPersistedReadPermission(uriString: String): Boolean = runCatching {
        val uri = Uri.parse(uriString)
        appContext.contentResolver.persistedUriPermissions.any { permission ->
            permission.uri == uri && permission.isReadPermission
        }
    }.getOrDefault(false)

    fun takePersistableReadPermission(uri: Uri) {
        runCatching {
            appContext.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
    }

    fun releasePersistedReadPermission(uriString: String) {
        runCatching {
            appContext.contentResolver.releasePersistableUriPermission(
                Uri.parse(uriString),
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
    }

    fun clearCache() {
        cacheKey = null
        cache = emptyList()
    }

    suspend fun loadIndex(
        mode: FilesSearchMode,
        folderUris: Set<String>,
        force: Boolean = false,
    ): List<FileEntry> = withContext(Dispatchers.IO) {
        when (mode) {
            FilesSearchMode.OFF -> {
                clearCache()
                return@withContext emptyList()
            }

            FilesSearchMode.SELECTED_FOLDERS -> {
                val sortedUris = folderUris.sorted()
                if (sortedUris.isEmpty()) {
                    clearCache()
                    return@withContext emptyList()
                }
                val key = "saf:${sortedUris.joinToString("|")}"
                if (!force && cacheKey == key) return@withContext cache

                val files = ArrayList<FileEntry>()
                for (uriString in sortedUris) {
                    if (files.size >= MAX_FILES) break
                    val treeUri = runCatching { Uri.parse(uriString) }.getOrNull() ?: continue
                    if (!hasPersistedReadPermission(uriString)) continue
                    runCatching { scanSafTree(treeUri, files) }
                }
                cacheKey = key
                cache = files
                files
            }

            FilesSearchMode.ALL_FILES -> {
                if (!hasAllFilesAccess()) {
                    clearCache()
                    return@withContext emptyList()
                }
                if (!force && cacheKey == DIRECT_CACHE_KEY) return@withContext cache
                val files = ArrayList<FileEntry>()
                runCatching { scanDirectFiles(files) }
                cacheKey = DIRECT_CACHE_KEY
                cache = files
                files
            }
        }
    }

    // --- SAF scanning ----------------------------------------------------------------------

    private fun scanSafTree(treeUri: Uri, out: MutableList<FileEntry>) {
        val resolver = appContext.contentResolver
        val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull() ?: return
        val rootName = querySafDocumentName(treeUri, rootDocId)
            ?: treeUri.lastPathSegment?.substringAfterLast(':').orEmpty()

        // Pair(docId, display name) with depth tracked separately as Triple(docId, depth, name).
        val queue = ArrayDeque<Triple<String, Int, String>>()
        queue.add(Triple(rootDocId, 1, rootName))
        val visitedDirectories = HashSet<String>()
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
        )

        while (queue.isNotEmpty() && out.size < MAX_FILES) {
            val (directoryId, depth, directoryName) = queue.removeFirst()
            if (depth > MAX_DEPTH || !visitedDirectories.add(directoryId)) continue

            val childrenUri = runCatching {
                DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, directoryId)
            }.getOrNull() ?: continue

            runCatching {
                resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idIndex = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameIndex = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeIndex = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val sizeIndex = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                    if (idIndex < 0 || nameIndex < 0) return@use

                    while (cursor.moveToNext() && out.size < MAX_FILES) {
                        val documentId = cursor.getString(idIndex) ?: continue
                        val name = cursor.getString(nameIndex)?.trim().orEmpty()
                        if (name.isEmpty() || name.startsWith(".")) continue

                        val rawMime = if (mimeIndex >= 0) cursor.getString(mimeIndex) else null
                        if (rawMime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            if (depth < MAX_DEPTH) {
                                queue.add(Triple(documentId, depth + 1, name))
                            }
                            continue
                        }

                        val size = if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) cursor.getLong(sizeIndex) else 0L
                        val mime = rawMime?.takeIf { it.isNotBlank() && it != "application/octet-stream" }
                            ?: guessMimeType(name)
                        val documentUri = runCatching {
                            DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId)
                        }.getOrNull() ?: continue

                        out.add(
                            FileEntry(
                                uri = documentUri.toString(),
                                isSafUri = true,
                                name = name,
                                parentName = directoryName,
                                sizeBytes = size.coerceAtLeast(0L),
                                mimeType = mime,
                                fileType = FileClassifier.classify(name, mime ?: rawMime),
                            ),
                        )
                    }
                }
            }
        }
    }

    private fun querySafDocumentName(treeUri: Uri, documentId: String): String? {
        val resolver = appContext.contentResolver
        val docUri = runCatching {
            DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId)
        }.getOrNull() ?: return null
        return runCatching {
            resolver.query(
                docUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0)?.trim()?.takeIf { it.isNotEmpty() } else null
            }
        }.getOrNull()
    }

    // --- Direct storage scanning -----------------------------------------------------------

    private fun scanDirectFiles(out: MutableList<FileEntry>) {
        val root = runCatching { Environment.getExternalStorageDirectory() }.getOrNull() ?: return
        val queue = ArrayDeque<Pair<File, Int>>()
        queue.add(root to 1)

        while (queue.isNotEmpty() && out.size < MAX_FILES) {
            val (directory, depth) = queue.removeFirst()
            if (depth > MAX_DEPTH) continue
            val children = runCatching { directory.listFiles() }.getOrNull() ?: continue
            val sortedChildren = children.sortedBy { it.name.lowercase(Locale.getDefault()) }

            for (child in sortedChildren) {
                if (out.size >= MAX_FILES) break
                val name = child.name
                if (name.startsWith(".")) continue
                if (child.isDirectory) {
                    // Excludes Android/data (and other app-private Android folders) plus hidden dirs.
                    if (name.equals("Android", ignoreCase = true)) continue
                    if (depth < MAX_DEPTH) queue.add(child to (depth + 1))
                } else if (child.isFile) {
                    val size = runCatching { child.length() }.getOrDefault(0L)
                    val mime = guessMimeType(name)
                    out.add(
                        FileEntry(
                            uri = child.absolutePath,
                            isSafUri = false,
                            name = name,
                            parentName = directory.name,
                            sizeBytes = size.coerceAtLeast(0L),
                            mimeType = mime,
                            fileType = FileClassifier.classify(name, mime),
                        ),
                    )
                }
            }
        }
    }

    companion object {
        const val MAX_DEPTH = 4
        const val MAX_FILES = 3000
        private const val DIRECT_CACHE_KEY = "direct"

        /** Opens a SAF document URI or a FileProvider URI (direct path) with a detected MIME type. */
        fun openFile(context: Context, file: FileEntry): Boolean {
            val appContext = context.applicationContext
            val uri = runCatching {
                if (file.isSafUri) {
                    Uri.parse(file.uri)
                } else {
                    FileProvider.getUriForFile(
                        appContext,
                        "${appContext.packageName}.fileprovider",
                        File(file.uri),
                    )
                }
            }.getOrNull() ?: return false

            val mime = file.mimeType?.takeIf { it.isNotBlank() }
                ?: runCatching { appContext.contentResolver.getType(uri) }.getOrNull()?.takeIf { it.isNotBlank() }
                ?: guessMimeType(file.name)
                ?: "*/*"

            val intent = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, mime)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            return runCatching { appContext.startActivity(intent) }.isSuccess
        }

        fun guessMimeType(fileName: String): String? {
            val extension = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
            if (extension.isEmpty()) return null
            return runCatching { MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension) }.getOrNull()
        }
    }
}
