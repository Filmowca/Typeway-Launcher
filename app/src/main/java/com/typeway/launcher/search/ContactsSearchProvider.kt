package com.typeway.launcher.search

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Strictly opt-in, on-device contacts provider. Queries ContactsContract.CommonDataKinds.Phone on
 * Dispatchers.IO, deduplicates by contact ID (preferring super-primary/primary numbers) and keeps
 * a light in-memory cache until permission is revoked or refreshed.
 */
class ContactsSearchProvider(context: Context) {

    private val appContext = context.applicationContext

    @Volatile
    private var cache: List<ContactEntry> = emptyList()

    @Volatile
    private var cacheLoaded: Boolean = false

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED

    fun clearCache() {
        cache = emptyList()
        cacheLoaded = false
    }

    suspend fun loadContacts(force: Boolean = false): List<ContactEntry> = withContext(Dispatchers.IO) {
        if (!hasPermission()) {
            clearCache()
            return@withContext emptyList()
        }
        if (!force && cacheLoaded) return@withContext cache
        val loaded = queryContacts()
        cache = loaded
        cacheLoaded = true
        loaded
    }

    private fun queryContacts(): List<ContactEntry> {
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.PHOTO_URI,
            "is_super_primary",
            "is_primary",
        )

        val bestByContact = LinkedHashMap<Long, Pair<Int, ContactEntry>>()

        runCatching {
            appContext.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                null,
            )?.use { cursor ->
                val idIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val lookupIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY)
                val nameIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numberIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val photoIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_URI)
                val superPrimaryIndex = cursor.getColumnIndex("is_super_primary")
                val primaryIndex = cursor.getColumnIndex("is_primary")
                if (idIndex < 0 || numberIndex < 0) return@use

                while (cursor.moveToNext()) {
                    val contactId = cursor.getLong(idIndex)
                    val number = cursor.getString(numberIndex)?.trim().orEmpty()
                    if (number.isEmpty()) continue

                    val displayName = if (nameIndex >= 0) cursor.getString(nameIndex)?.trim().orEmpty() else ""
                    val lookupKey = if (lookupIndex >= 0) cursor.getString(lookupIndex) else null
                    val photoUri = if (photoIndex >= 0) {
                        cursor.getString(photoIndex)?.trim()?.takeIf { it.isNotEmpty() }
                    } else {
                        null
                    }
                    val priority =
                        (if (superPrimaryIndex >= 0 && !cursor.isNull(superPrimaryIndex)) cursor.getInt(superPrimaryIndex) else 0) * 2 +
                            (if (primaryIndex >= 0 && !cursor.isNull(primaryIndex)) cursor.getInt(primaryIndex) else 0)

                    val existing = bestByContact[contactId]
                    if (existing == null || priority > existing.first) {
                        val lookupUri = runCatching {
                            lookupKey?.takeIf { it.isNotBlank() }?.let { key ->
                                ContactsContract.Contacts.getLookupUri(contactId, key).toString()
                            }
                        }.getOrNull()
                        val label = displayName.ifBlank { number }
                        bestByContact[contactId] = priority to ContactEntry(
                            contactId = contactId,
                            displayName = label,
                            phoneNumber = number,
                            photoUri = photoUri,
                            lookupUri = lookupUri,
                        )
                    }
                }
            }
        }

        return bestByContact.values
            .map { it.second }
            .sortedWith(
                compareBy<ContactEntry> { it.displayName.lowercase(Locale.getDefault()) }
                    .thenBy { it.contactId },
            )
    }
}
