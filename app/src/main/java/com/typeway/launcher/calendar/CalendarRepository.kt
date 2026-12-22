package com.typeway.launcher.calendar

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Strictly local CalendarContract access. Every query checks READ_CALENDAR first and runs on
 * Dispatchers.IO; missing permission or provider errors yield empty results instead of crashing.
 */
class CalendarRepository(context: Context) {

    private val appContext = context.applicationContext
    private val contentResolver = appContext.contentResolver

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    suspend fun loadCalendars(): List<LocalCalendarInfo> = withContext(Dispatchers.IO) {
        if (!hasPermission()) return@withContext emptyList()

        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Calendars.CALENDAR_COLOR,
        )
        val calendars = mutableListOf<LocalCalendarInfo>()

        runCatching {
            contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                null,
                null,
                "${CalendarContract.Calendars.CALENDAR_DISPLAY_NAME} ASC",
            )?.use { cursor ->
                val idIndex = cursor.getColumnIndexOrThrow(CalendarContract.Calendars._ID)
                val nameIndex = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME)
                val accountIndex = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_NAME)
                val colorIndex = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_COLOR)

                while (cursor.moveToNext()) {
                    val account = cursor.getString(accountIndex).orEmpty()
                    val displayName = cursor.getString(nameIndex)?.trim().orEmpty().ifBlank { account }
                    if (displayName.isBlank()) continue

                    calendars += LocalCalendarInfo(
                        id = cursor.getLong(idIndex),
                        displayName = displayName,
                        accountName = account,
                        color = if (cursor.isNull(colorIndex)) null else cursor.getInt(colorIndex),
                    )
                }
            }
        }

        calendars.distinctBy { it.id }.sortedWith(
            compareBy<LocalCalendarInfo> { it.displayName.lowercase(Locale.getDefault()) }
                .thenBy { it.accountName.lowercase(Locale.getDefault()) }
                .thenBy { it.id },
        )
    }

    suspend fun loadUpcomingEvents(
        selectedCalendarIds: Set<Long>,
        nowMillis: Long = System.currentTimeMillis(),
    ): List<UpcomingEvent> = withContext(Dispatchers.IO) {
        if (!hasPermission() || selectedCalendarIds.isEmpty()) return@withContext emptyList()

        val queryBuilder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(queryBuilder, nowMillis - CalendarEventLogic.LOOKBACK_MS)
        ContentUris.appendId(queryBuilder, nowMillis + CalendarEventLogic.UPCOMING_WINDOW_MS)
        val uri = queryBuilder.build()

        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.CALENDAR_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.EVENT_LOCATION,
        )
        val loaded = mutableListOf<UpcomingEvent>()

        runCatching {
            contentResolver.query(
                uri,
                projection,
                "${CalendarContract.Instances.VISIBLE} = 1",
                null,
                null,
            )?.use { cursor ->
                val eventIdIndex = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_ID)
                val calendarIdIndex = cursor.getColumnIndexOrThrow(CalendarContract.Instances.CALENDAR_ID)
                val titleIndex = cursor.getColumnIndexOrThrow(CalendarContract.Instances.TITLE)
                val beginIndex = cursor.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
                val endIndex = cursor.getColumnIndexOrThrow(CalendarContract.Instances.END)
                val allDayIndex = cursor.getColumnIndexOrThrow(CalendarContract.Instances.ALL_DAY)
                val locationIndex = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_LOCATION)

                while (cursor.moveToNext()) {
                    loaded += UpcomingEvent(
                        eventId = cursor.getLong(eventIdIndex),
                        calendarId = cursor.getLong(calendarIdIndex),
                        title = cursor.getString(titleIndex)?.trim().orEmpty(),
                        beginMillis = cursor.getLong(beginIndex),
                        endMillis = cursor.getLong(endIndex),
                        allDay = cursor.getInt(allDayIndex) != 0,
                        location = cursor.getString(locationIndex)?.trim()?.takeIf { it.isNotEmpty() },
                    )
                }
            }
        }

        CalendarEventLogic.selectUpcoming(loaded, selectedCalendarIds, nowMillis)
    }
}
