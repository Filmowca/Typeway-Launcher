package com.typeway.launcher.data

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.typeway.launcher.search.SearchNormalizer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.IOException
import java.util.UUID

/** Single local scratchpad note saved from `+ <text>` in Universal Search or the Home panel. */
@Immutable
@Serializable
data class QuickNote(
    val id: String,
    val text: String,
    val createdAtEpochMs: Long = 0L,
)

@Serializable
data class QuickNotesData(
    val schemaVersion: Int = 1,
    val notes: List<QuickNote> = emptyList(),
)

object QuickNotesCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(data: QuickNotesData): String =
        json.encodeToString(QuickNotesData.serializer(), data)

    fun decode(raw: String?): QuickNotesData {
        if (raw.isNullOrBlank()) return QuickNotesData()
        return runCatching { json.decodeFromString(QuickNotesData.serializer(), raw) }
            .getOrElse { QuickNotesData() }
    }
}

/** Pure JVM-testable scratchpad note operations and `+ <note>` command parsing. */
object QuickNotesOps {
    const val MAX_NOTES = 200
    const val MAX_NOTE_LENGTH = 500

    /**
     * Parses a `+ <note>` or `+<word...>` save command. Returns the trimmed note text, or null if
     * [query] is not a quick-note creation command. Rejects `+` followed by a digit so arithmetic
     * (`+5+3`) and international phone numbers (`+48 600 123 456`) are never hijacked.
     */
    fun parseCreateCommand(query: String): String? {
        val trimmed = query.trimStart()
        if (!trimmed.startsWith("+")) return null
        val afterPlus = trimmed.substring(1)
        if (afterPlus.isEmpty()) return null
        val first = afterPlus.first()
        if (!first.isWhitespace() && !first.isLetter()) return null
        val content = afterPlus.trim().take(MAX_NOTE_LENGTH)
        return content.takeIf { it.isNotEmpty() }
    }

    fun addNote(
        data: QuickNotesData,
        text: String,
        nowMs: Long,
        id: String = UUID.randomUUID().toString(),
    ): QuickNotesData {
        val clean = text.trim().take(MAX_NOTE_LENGTH)
        if (clean.isEmpty()) return data
        val note = QuickNote(id = id, text = clean, createdAtEpochMs = nowMs)
        val updated = (listOf(note) + data.notes.filterNot { it.id == id }).take(MAX_NOTES)
        return data.copy(notes = updated)
    }

    fun removeNote(data: QuickNotesData, noteId: String): QuickNotesData {
        val updated = data.notes.filterNot { it.id == noteId }
        return if (updated.size == data.notes.size) data else data.copy(notes = updated)
    }

    private val LIST_ALL_KEYWORDS = setOf("note", "notes", "notatka", "notatki", "scratchpad")

    fun search(notes: List<QuickNote>, query: String, limit: Int = 5): List<QuickNote> {
        if (notes.isEmpty()) return emptyList()
        val norm = SearchNormalizer.normalize(query)
        if (norm.isEmpty()) return emptyList()
        if (norm in LIST_ALL_KEYWORDS) {
            return notes.sortedByDescending { it.createdAtEpochMs }.take(limit)
        }
        val tokens = norm.split(' ').filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return emptyList()
        return notes
            .filter { note ->
                val textNorm = SearchNormalizer.normalize(note.text)
                tokens.all { token -> token in textNorm }
            }
            .sortedByDescending { it.createdAtEpochMs }
            .take(limit)
    }
}

private val Context.typewayQuickNotesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "typeway_quick_notes",
)

/** Local-only DataStore repository for quick scratchpad notes. */
class QuickNotesRepository(context: Context) {

    private val dataStore = context.applicationContext.typewayQuickNotesDataStore

    val notes: Flow<List<QuickNote>> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs -> QuickNotesCodec.decode(prefs[Keys.NOTES_JSON]).notes }

    suspend fun add(text: String, nowMs: Long = System.currentTimeMillis()) {
        dataStore.edit { prefs ->
            val current = QuickNotesCodec.decode(prefs[Keys.NOTES_JSON])
            val updated = QuickNotesOps.addNote(current, text, nowMs)
            if (updated != current) {
                prefs[Keys.NOTES_JSON] = QuickNotesCodec.encode(updated)
            }
        }
    }

    suspend fun remove(noteId: String) {
        dataStore.edit { prefs ->
            val current = QuickNotesCodec.decode(prefs[Keys.NOTES_JSON])
            val updated = QuickNotesOps.removeNote(current, noteId)
            if (updated != current) {
                prefs[Keys.NOTES_JSON] = QuickNotesCodec.encode(updated)
            }
        }
    }

    suspend fun replaceAll(notes: List<QuickNote>) {
        dataStore.edit { prefs ->
            val clean = notes
                .filter { it.id.isNotBlank() && it.text.isNotBlank() }
                .take(QuickNotesOps.MAX_NOTES)
            prefs[Keys.NOTES_JSON] = QuickNotesCodec.encode(QuickNotesData(notes = clean))
        }
    }

    private object Keys {
        val NOTES_JSON = stringPreferencesKey("quick_notes_json")
    }
}
