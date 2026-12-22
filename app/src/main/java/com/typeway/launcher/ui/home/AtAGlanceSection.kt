package com.typeway.launcher.ui.home

import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.typeway.launcher.R
import com.typeway.launcher.calendar.CalendarEventLogic
import com.typeway.launcher.calendar.UpcomingEvent
import com.typeway.launcher.data.UserSettings
import com.typeway.launcher.ui.weather.descriptionRes
import com.typeway.launcher.ui.weather.icon
import com.typeway.launcher.ui.weather.messageRes
import com.typeway.launcher.weather.WeatherCondition
import com.typeway.launcher.weather.WeatherError
import com.typeway.launcher.weather.WeatherMode
import com.typeway.launcher.weather.WeatherSnapshot
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Material You At a Glance: tappable clock, localized date, next local calendar events and the
 * optional weather pill. Calendar events only appear when opted in and permission is granted.
 */
@Composable
fun AtAGlanceSection(
    settings: UserSettings,
    calendarPermissionGranted: Boolean,
    calendarEvents: List<UpcomingEvent>,
    weather: WeatherSnapshot?,
    weatherLoading: Boolean,
    weatherError: WeatherError?,
    onClockClick: () -> Unit,
    onCalendarClick: (Long?) -> Unit,
    onWeatherClick: () -> Unit,
    onWeatherRefresh: () -> Unit,
    onWeatherSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }
    val locale = Locale.getDefault()
    val timeFormatter = remember(is24Hour, locale) {
        DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm a", locale)
    }
    val dateFormatter = remember(locale) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale)
    }

    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            val current = LocalDateTime.now()
            now = current
            val millisIntoMinute = current.second * 1_000L + current.nano / 1_000_000L
            delay((60_000L - millisIntoMinute).coerceAtLeast(1_000L))
        }
    }

    val showWeatherPill = settings.weatherMode == WeatherMode.OPEN_METEO ||
        settings.weatherMode == WeatherMode.MET_NORWAY
    val showCalendar = settings.calendarEnabled && calendarPermissionGranted
    val nowMillis = System.currentTimeMillis()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = now.format(timeFormatter),
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontWeight = FontWeight.Light,
                        letterSpacing = (-1).sp,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onClockClick)
                        .padding(horizontal = 2.dp),
                )
                Text(
                    text = now.format(dateFormatter),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onCalendarClick(null) }
                        .padding(horizontal = 2.dp, vertical = 2.dp),
                )
            }

            if (showWeatherPill) {
                Spacer(modifier = Modifier.width(8.dp))
                WeatherPill(
                    weather = weather,
                    loading = weatherLoading,
                    weatherError = weatherError,
                    onClick = {
                        when {
                            weather != null -> onWeatherClick()
                            weatherError == WeatherError.NOT_CONFIGURED ||
                                weatherError == WeatherError.PERMISSION_REQUIRED -> onWeatherSettingsClick()
                            else -> onWeatherRefresh()
                        }
                    },
                    onRefresh = onWeatherRefresh,
                )
            }
        }

        if (showCalendar) {
            CalendarEventsBlock(
                events = calendarEvents,
                nowMillis = nowMillis,
                today = now.toLocalDate(),
                timeFormatter = timeFormatter,
                onEventClick = { event -> onCalendarClick(event.beginMillis) },
            )
        }
    }
}

@Composable
private fun WeatherPill(
    weather: WeatherSnapshot?,
    loading: Boolean,
    weatherError: WeatherError?,
    onClick: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Row(
            modifier = Modifier
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { onClick() },
                        onLongPress = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onRefresh()
                        },
                    )
                }
                .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when {
                weather != null -> {
                    Icon(
                        imageVector = weather.condition.icon(weather.isDay),
                        contentDescription = null,
                        modifier = Modifier.size(30.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.padding(end = 4.dp)) {
                        Text(
                            text = stringResource(
                                R.string.weather_temperature,
                                weather.temperatureC.roundToInt(),
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(weather.condition.descriptionRes()),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.82f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (loading) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .size(18.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = stringResource(R.string.weather_refresh),
                                modifier = Modifier.size(18.dp),
                                tint = if (weatherError != null) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.72f)
                                },
                            )
                        }
                    }
                }

                loading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.weather_loading),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(end = 10.dp),
                    )
                }

                else -> {
                    Icon(
                        imageVector = WeatherCondition.UNKNOWN.icon(isDay = true),
                        contentDescription = null,
                        modifier = Modifier.size(26.dp),
                        tint = MaterialTheme.colorScheme.error,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource((weatherError ?: WeatherError.PROVIDER_ERROR).messageRes()),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 2,
                        modifier = Modifier
                            .width(150.dp)
                            .padding(end = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.CalendarEventsBlock(
    events: List<UpcomingEvent>,
    nowMillis: Long,
    today: LocalDate,
    timeFormatter: DateTimeFormatter,
    onEventClick: (UpcomingEvent) -> Unit,
) {
    val visibleEvents = remember(events, nowMillis) { events.take(2) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            if (visibleEvents.isEmpty()) {
                Text(
                    text = stringResource(R.string.calendar_no_events),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 2.dp),
                )
            } else {
                visibleEvents.forEachIndexed { index, event ->
                    if (index > 0) Spacer(modifier = Modifier.height(6.dp))
                    CalendarEventRow(
                        event = event,
                        nowMillis = nowMillis,
                        today = today,
                        timeFormatter = timeFormatter,
                        onClick = { onEventClick(event) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarEventRow(
    event: UpcomingEvent,
    nowMillis: Long,
    today: LocalDate,
    timeFormatter: DateTimeFormatter,
    onClick: () -> Unit,
) {
    val zone = remember { ZoneId.systemDefault() }
    val ongoing = CalendarEventLogic.isOngoing(event, nowMillis)
    val startTime = Instant.ofEpochMilli(event.beginMillis).atZone(zone).format(timeFormatter)
    val endTime = Instant.ofEpochMilli(event.endMillis).atZone(zone).format(timeFormatter)
    val eventDate = Instant.ofEpochMilli(event.beginMillis).atZone(zone).toLocalDate()

    val timeLabel = when {
        ongoing -> stringResource(R.string.calendar_event_now_until, endTime)
        event.allDay -> stringResource(R.string.calendar_event_all_day)
        eventDate == today.plusDays(1) -> stringResource(R.string.calendar_event_tomorrow_at, startTime)
        else -> startTime
    }
    val title = event.title.ifBlank { stringResource(R.string.calendar_event_untitled) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.CalendarMonth,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = timeLabel,
                style = MaterialTheme.typography.labelMedium,
                color = if (ongoing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
