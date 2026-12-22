package com.typeway.launcher.search

import kotlinx.serialization.Serializable
import java.util.Locale

/** Strictly opt-in local file search mode. OFF requests no permissions at all. */
@Serializable
enum class FilesSearchMode {
    OFF,
    SELECTED_FOLDERS,
    ALL_FILES,
}

/** Coarse file type used for crisp Material icons. */
enum class FileType {
    PDF,
    DOCUMENT,
    IMAGE,
    AUDIO,
    VIDEO,
    ARCHIVE,
    GENERIC,
}

/**
 * One indexed file. For SAF files [uri] is a tree/document content URI and [isSafUri] is true.
 * For direct files [uri] is an absolute filesystem path (served through FileProvider when opened).
 */
data class FileEntry(
    val uri: String,
    val isSafUri: Boolean,
    val name: String,
    val parentName: String,
    val sizeBytes: Long,
    val mimeType: String?,
    val fileType: FileType,
)

data class FileMatch(
    val file: FileEntry,
    val score: Int,
)

/** Pure file-name classifier used for icons and MIME fallback. */
object FileClassifier {

    private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif", "svg", "tif", "tiff")
    private val AUDIO_EXTENSIONS = setOf("mp3", "wav", "flac", "aac", "ogg", "m4a", "wma", "opus", "mid", "midi")
    private val VIDEO_EXTENSIONS = setOf("mp4", "mkv", "avi", "mov", "webm", "3gp", "m4v", "wmv", "flv")
    private val ARCHIVE_EXTENSIONS = setOf("zip", "rar", "7z", "tar", "gz", "bz2", "xz", "tgz", "iso")
    private val DOCUMENT_EXTENSIONS = setOf(
        "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "md", "rtf",
        "odt", "ods", "odp", "csv", "json", "xml", "log", "yaml", "yml",
    )

    fun classify(fileName: String, mimeType: String?): FileType {
        val mime = mimeType?.lowercase(Locale.ROOT).orEmpty()
        val extension = extensionOf(fileName)
        return when {
            mime == "application/pdf" || extension == "pdf" -> FileType.PDF
            mime.startsWith("image/") || extension in IMAGE_EXTENSIONS -> FileType.IMAGE
            mime.startsWith("audio/") || extension in AUDIO_EXTENSIONS -> FileType.AUDIO
            mime.startsWith("video/") || extension in VIDEO_EXTENSIONS -> FileType.VIDEO
            mime in setOf(
                "application/zip",
                "application/x-rar-compressed",
                "application/vnd.rar",
                "application/x-7z-compressed",
                "application/gzip",
                "application/x-tar",
            ) || extension in ARCHIVE_EXTENSIONS -> FileType.ARCHIVE
            mime.startsWith("text/") ||
                mime.startsWith("application/msword") ||
                mime.contains("wordprocessingml") ||
                mime.contains("spreadsheetml") ||
                mime.contains("presentationml") ||
                extension in DOCUMENT_EXTENSIONS -> FileType.DOCUMENT
            else -> FileType.GENERIC
        }
    }

    private fun extensionOf(fileName: String): String =
        fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
}

/** Human-readable binary file size (1024-based) with deterministic decimal formatting. */
fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    if (bytes < 1024L) return "$bytes B"
    val units = arrayOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unitIndex = -1
    while (value >= 1024.0 && unitIndex < units.lastIndex) {
        value /= 1024.0
        unitIndex++
    }
    val text = if (value >= 100.0) {
        String.format(Locale.US, "%.0f", value)
    } else {
        String.format(Locale.US, "%.1f", value).removeSuffix(".0")
    }
    return "$text ${units[unitIndex]}"
}

/**
 * Pure filename matcher using SearchNormalizer + FuzzyMatcher. Matches Polish diacritics,
 * prefixes, word prefixes, acronyms, substrings, typos and subsequences; returns up to [limit]
 * results only for trimmed queries of 2+ characters.
 */
object FileSearchLogic {

    const val MIN_QUERY_LENGTH = 2
    private const val SCORE_EXACT = 1000
    private const val SCORE_PREFIX = 900
    private const val SCORE_WORD_PREFIX = 820
    private const val SCORE_ACRONYM = 800
    private const val SCORE_SUBSTRING = 650

    fun matchFiles(
        query: String,
        files: List<FileEntry>,
        limit: Int = 5,
    ): List<FileMatch> {
        val raw = query.trim()
        if (raw.length < MIN_QUERY_LENGTH || files.isEmpty() || limit <= 0) return emptyList()
        val normalizedQuery = SearchNormalizer.normalize(raw)
        if (normalizedQuery.isEmpty()) return emptyList()
        val compactQuery = normalizedQuery.filterNot { it.isWhitespace() }
        val fuzzyQuery = compactQuery.filter { it.isLetterOrDigit() }
        val queryTokens = normalizedQuery.split(' ').filter { it.isNotEmpty() }

        return files.asSequence()
            .mapNotNull { file ->
                val score = scoreFileName(file.name, normalizedQuery, compactQuery, fuzzyQuery, queryTokens)
                if (score > 0) FileMatch(file, score) else null
            }
            .sortedWith(
                compareByDescending<FileMatch> { it.score }
                    .thenBy { it.file.name.length }
                    .thenBy { SearchNormalizer.normalize(it.file.name) }
                    .thenBy { it.file.name }
                    .thenBy { it.file.uri },
            )
            .take(limit)
            .toList()
    }

    private fun scoreFileName(
        fileName: String,
        normalizedQuery: String,
        compactQuery: String,
        fuzzyQuery: String,
        queryTokens: List<String>,
    ): Int {
        val normalized = SearchNormalizer.normalize(fileName)
        if (normalized.isEmpty()) return 0
        val compact = normalized.filterNot { it.isWhitespace() }
        val tokens = SearchNormalizer.tokenize(fileName)
        val acronym = buildString(tokens.size) {
            for (token in tokens) if (token.isNotEmpty()) append(token[0])
        }

        val base = when {
            normalized == normalizedQuery || compact == compactQuery -> SCORE_EXACT
            normalized.startsWith(normalizedQuery) || compact.startsWith(compactQuery) -> SCORE_PREFIX
            tokensMatchPrefixes(tokens, queryTokens) -> SCORE_WORD_PREFIX
            acronym.isNotEmpty() && acronym == compactQuery -> SCORE_ACRONYM
            normalized.contains(normalizedQuery) || compact.contains(compactQuery) -> SCORE_SUBSTRING
            else -> 0
        }
        if (base > 0) return base
        if (fuzzyQuery.length < 3) return 0

        val fuzzyName = normalized.filter { it.isLetterOrDigit() }
        if (fuzzyName.isEmpty()) return 0
        var best = 0
        FuzzyMatcher.typoScore(fuzzyQuery, fuzzyName)?.let { best = maxOf(best, it) }
        FuzzyMatcher.subsequenceScore(fuzzyQuery, fuzzyName)?.let { best = maxOf(best, it) }
        if (queryTokens.size == 1) {
            for (token in tokens) {
                val fuzzyToken = token.filter { it.isLetterOrDigit() }
                if (fuzzyToken.isEmpty()) continue
                FuzzyMatcher.typoScore(fuzzyQuery, fuzzyToken)?.let { best = maxOf(best, it) }
                FuzzyMatcher.subsequenceScore(fuzzyQuery, fuzzyToken)?.let { best = maxOf(best, it) }
            }
        }
        return best
    }

    private fun tokensMatchPrefixes(tokens: List<String>, queryTokens: List<String>): Boolean {
        if (tokens.isEmpty() || queryTokens.isEmpty()) return false
        if (queryTokens.size == 1) {
            return tokens.any { it.startsWith(queryTokens[0]) }
        }
        val used = BooleanArray(tokens.size)
        for (queryToken in queryTokens) {
            var matched = false
            for (index in tokens.indices) {
                if (!used[index] && tokens[index].startsWith(queryToken)) {
                    used[index] = true
                    matched = true
                    break
                }
            }
            if (!matched) return false
        }
        return true
    }
}
