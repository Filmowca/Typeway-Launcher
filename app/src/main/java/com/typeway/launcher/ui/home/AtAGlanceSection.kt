package com.typeway.launcher.ui.home

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.typeway.launcher.R
import com.typeway.launcher.calendar.CalendarEventLogic
import com.typeway.launcher.calendar.UpcomingEvent
import com.typeway.launcher.data.AtAGlanceAlignment
import com.typeway.launcher.data.ClockFontWeightOption
import com.typeway.launcher.data.UserSettings
import com.typeway.launcher.media.NowPlayingFormat
import com.typeway.launcher.media.NowPlayingState
import com.typeway.launcher.ui.theme.LocalHomeOverlayPalette
import com.typeway.launcher.ui.weather.icon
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
import java.util.Locale
import kotlin.math.roundToInt


/**
 * Seamless, frameless At a Glance header floating over the wallpaper:
 * large clock, then "Date • [icon] Temperature" with independently tappable segments, then the
 * next 1–2 calendar events as lightweight text. No opaque card container.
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
    nowPlaying: NowPlayingState?,
    onNowPlayingOpen: () -> Unit,
    onNowPlayingPrevious: () -> Unit,
    onNowPlayingToggle: () -> Unit,
    onNowPlayingNext: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val context = LocalContext.current
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }
    val locale = Locale.getDefault()
    val timeFormatter = remember(is24Hour, locale) {
        DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm a", locale)
    }
    val datePattern = remember(locale) {
        DateFormat.getBestDateTimePattern(locale, "EEE d MMM")
    }
    val dateFormatter = remember(datePattern, locale) {
        runCatching { DateTimeFormatter.ofPattern(datePattern, locale) }
            .getOrElse { DateTimeFormatter.ofPattern("EEE d MMM", locale) }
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

    val showWeatherSegment = settings.weatherMode == WeatherMode.OPEN_METEO ||
        settings.weatherMode == WeatherMode.MET_NORWAY
    val showCalendar = settings.calendarEnabled && calendarPermissionGranted
    val nowMillis = System.currentTimeMillis()
    val palette = LocalHomeOverlayPalette.current
    val centered = settings.atAGlanceAlignment == AtAGlanceAlignment.CENTER
    val clockWeight = when (settings.clockFontWeight) {
        ClockFontWeightOption.LIGHT -> FontWeight.Light
        ClockFontWeightOption.REGULAR -> FontWeight.Normal
        ClockFontWeightOption.MEDIUM -> FontWeight.Medium
        ClockFontWeightOption.BOLD -> FontWeight.Bold
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 0.dp else 2.dp),
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        Text(
            text = now.format(timeFormatter),
            style = MaterialTheme.typography.displayLarge.copy(
                fontWeight = clockWeight,
                fontSize = if (compact) 56.sp else 60.sp,
                lineHeight = if (compact) 58.sp else 64.sp,
                letterSpacing = (-1.5).sp,
                color = palette.textColor,
                shadow = palette.shadow,
            ),
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onClockClick)
                .padding(horizontal = 2.dp),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (centered) Arrangement.Center else Arrangement.Start,
        ) {
            Text(
                text = now.format(dateFormatter),
                style = MaterialTheme.typography.titleMedium.copy(
                    color = palette.textColor,
                    fontWeight = FontWeight.Medium,
                    shadow = palette.shadow,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onCalendarClick(null) }
                    .padding(horizontal = 2.dp, vertical = 2.dp),
            )

            if (showWeatherSegment) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "•",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = palette.textColor.copy(alpha = 0.85f),
                        shadow = palette.shadow,
                    ),
                )
                Spacer(modifier = Modifier.width(8.dp))
                WeatherInlineSegment(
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
                    modifier = if (centered) Modifier else Modifier.weight(1f, fill = false),
                )
            }
        }

        val currentNowPlaying = nowPlaying
        AnimatedVisibility(
            visible = currentNowPlaying != null,
            enter = fadeIn(tween(180)) + expandVertically(tween(200)),
            exit = fadeOut(tween(120)) + shrinkVertically(tween(160)),
        ) {
            if (currentNowPlaying != null) {
                NowPlayingInlineRow(
                    state = currentNowPlaying,
                    centered = centered,
                    onOpen = onNowPlayingOpen,
                    onPrevious = onNowPlayingPrevious,
                    onTogglePlayPause = onNowPlayingToggle,
                    onNext = onNowPlayingNext,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }

        if (showCalendar) {
            CalendarInlineEvents(
                events = calendarEvents,
                nowMillis = nowMillis,
                today = now.toLocalDate(),
                timeFormatter = timeFormatter,
                centered = centered,
                onEventClick = { event -> onCalendarClick(event.beginMillis) },
            )
        }
    }
}

@Composable
private fun NowPlayingInlineRow(
    state: NowPlayingState,
    centered: Boolean,
    onOpen: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalHomeOverlayPalette.current
    val line = NowPlayingFormat.formatLine(state.title, state.artist)
    if (centered) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color.Black.copy(alpha = 0.18f))
                .clickable(onClick = onOpen)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = line,
                style = MaterialTheme.typography.titleSmall.copy(
                    color = palette.textColor,
                    fontWeight = FontWeight.Medium,
                    shadow = palette.shadow,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                NowPlayingControlButton(
                    icon = Icons.Filled.SkipPrevious,
                    contentDescription = stringResource(R.string.now_playing_previous),
                    onClick = onPrevious,
                )
                NowPlayingControlButton(
                    icon = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = stringResource(
                        if (state.isPlaying) R.string.now_playing_pause else R.string.now_playing_play,
                    ),
                    onClick = onTogglePlayPause,
                )
                NowPlayingControlButton(
                    icon = Icons.Filled.SkipNext,
                    contentDescription = stringResource(R.string.now_playing_next),
                    onClick = onNext,
                )
            }
        }
        return
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.Black.copy(alpha = 0.18f))
            .clickable(onClick = onOpen)
            .padding(start = 12.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = line,
            style = MaterialTheme.typography.titleSmall.copy(
                color = palette.textColor,
                fontWeight = FontWeight.Medium,
                shadow = palette.shadow,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(4.dp))
        NowPlayingControlButton(
            icon = Icons.Filled.SkipPrevious,
            contentDescription = stringResource(R.string.now_playing_previous),
            onClick = onPrevious,
        )
        NowPlayingControlButton(
            icon = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            contentDescription = stringResource(
                if (state.isPlaying) R.string.now_playing_pause else R.string.now_playing_play,
            ),
            onClick = onTogglePlayPause,
        )
        NowPlayingControlButton(
            icon = Icons.Filled.SkipNext,
            contentDescription = stringResource(R.string.now_playing_next),
            onClick = onNext,
        )
    }
}

@Composable
private fun NowPlayingControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val palette = LocalHomeOverlayPalette.current
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(34.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = palette.textColor,
            modifier = Modifier.size(21.dp),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WeatherInlineSegment(
    weather: WeatherSnapshot?,
    loading: Boolean,
    weatherError: WeatherError?,
    onClick: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val palette = LocalHomeOverlayPalette.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onRefresh()
                },
            )
            .padding(horizontal = 2.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            weather != null -> {
                Icon(
                    imageVector = weather.condition.icon(weather.isDay),
                    contentDescription = null,
                    tint = palette.textColor,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(
                        R.string.weather_temperature,
                        weather.temperatureC.roundToInt(),
                    ),
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = palette.textColor,
                        fontWeight = FontWeight.SemiBold,
                        shadow = palette.shadow,
                    ),
                    maxLines = 1,
                )
                if (weatherError != null) {
                    Spacer(modifier = Modifier.width(5.dp))
                    Icon(
                        imageVector = Icons.Filled.CloudOff,
                        contentDescription = stringResource(R.string.weather_error_offline_cached),
                        tint = palette.textColor.copy(alpha = 0.85f),
                        modifier = Modifier.size(15.dp),
                    )
                }
            }

            loading -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = palette.textColor,
                    strokeWidth = 2.dp,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.weather_loading_short),
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = palette.textColor,
                        shadow = palette.shadow,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            else -> {
                Icon(
                    imageVector = Icons.Filled.CloudOff,
                    contentDescription = null,
                    tint = palette.textColor.copy(alpha = 0.9f),
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                val messageRes = when (weatherError ?: WeatherError.OFFLINE) {
                    WeatherError.NOT_CONFIGURED -> R.string.weather_short_not_configured
                    WeatherError.PERMISSION_REQUIRED -> R.string.weather_short_permission
                    WeatherError.LOCATION_UNAVAILABLE,
                    WeatherError.OFFLINE,
                    WeatherError.PROVIDER_ERROR,
                    -> R.string.weather_short_unavailable
                }
                Text(
                    text = stringResource(messageRes),
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = palette.textColor,
                        shadow = palette.shadow,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CalendarInlineEvents(
    events: List<UpcomingEvent>,
    nowMillis: Long,
    today: LocalDate,
    timeFormatter: DateTimeFormatter,
    centered: Boolean,
    onEventClick: (UpcomingEvent) -> Unit,
) {
    val palette = LocalHomeOverlayPalette.current
    val visibleEvents = remember(events, nowMillis) { events.take(2) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp),
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        if (visibleEvents.isEmpty()) {
            Text(
                text = stringResource(R.string.calendar_no_events),
                style = MaterialTheme.typography.bodySmall.copy(
                    color = palette.textColor.copy(alpha = 0.85f),
                    shadow = palette.shadow,
                ),
                textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp),
            )
        } else {
            visibleEvents.forEach { event ->
                CalendarInlineEventRow(
                    event = event,
                    nowMillis = nowMillis,
                    today = today,
                    timeFormatter = timeFormatter,
                    centered = centered,
                    onClick = { onEventClick(event) },
                )
            }
        }
    }
}

@Composable
private fun CalendarInlineEventRow(
    event: UpcomingEvent,
    nowMillis: Long,
    today: LocalDate,
    timeFormatter: DateTimeFormatter,
    centered: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalHomeOverlayPalette.current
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

    if (centered) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 2.dp, vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = palette.textColor,
                    fontWeight = FontWeight.Medium,
                    shadow = palette.shadow,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Text(
                text = timeLabel,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = if (ongoing) palette.textColor else palette.textColor.copy(alpha = 0.82f),
                    fontWeight = if (ongoing) FontWeight.SemiBold else FontWeight.Normal,
                    shadow = palette.shadow,
                ),
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.Center,
            )
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 2.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = palette.textColor,
                    fontWeight = FontWeight.Medium,
                    shadow = palette.shadow,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = timeLabel,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = if (ongoing) palette.textColor else palette.textColor.copy(alpha = 0.82f),
                    fontWeight = if (ongoing) FontWeight.SemiBold else FontWeight.Normal,
                    shadow = palette.shadow,
                ),
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}
