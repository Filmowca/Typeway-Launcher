package com.typeway.launcher.ui.home

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.VideoFile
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.typeway.launcher.R
import com.typeway.launcher.calendar.UpcomingEvent
import com.typeway.launcher.data.QuickNote
import com.typeway.launcher.search.ContactEntry
import com.typeway.launcher.search.DirectCommand
import com.typeway.launcher.search.FileEntry
import com.typeway.launcher.search.FileType
import com.typeway.launcher.search.ResolvedSearchBang
import com.typeway.launcher.search.SearchableAppShortcut
import com.typeway.launcher.search.formatFileSize
import com.typeway.launcher.ui.theme.LocalHomeOverlayPalette
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun SearchGroupLabel(text: String, modifier: Modifier = Modifier) {
    val palette = LocalHomeOverlayPalette.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(
            color = palette.textColor,
            fontWeight = FontWeight.SemiBold,
            shadow = palette.shadow,
        ),
        modifier = modifier.padding(horizontal = 4.dp, vertical = 2.dp),
    )
}

/** Compact translucent Material You contact results with inline Call / SMS / WhatsApp actions. */
@Composable
fun ContactsResultGroup(
    contacts: List<ContactEntry>,
    whatsappAvailable: Boolean,
    onOpenContact: (ContactEntry) -> Unit,
    onCall: (ContactEntry) -> Unit,
    onSms: (ContactEntry) -> Unit,
    onWhatsApp: (ContactEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (contacts.isEmpty()) return
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        SearchGroupLabel(text = stringResource(R.string.search_group_contacts))
        Spacer(modifier = Modifier.size(4.dp))
        contacts.forEachIndexed { index, contact ->
            if (index > 0) Spacer(modifier = Modifier.size(6.dp))
            ContactSearchResultRow(
                contact = contact,
                whatsappAvailable = whatsappAvailable,
                onOpenContact = { onOpenContact(contact) },
                onCall = { onCall(contact) },
                onSms = { onSms(contact) },
                onWhatsApp = { onWhatsApp(contact) },
            )
        }
    }
}

@Composable
fun ContactSearchResultRow(
    contact: ContactEntry,
    whatsappAvailable: Boolean,
    onOpenContact: () -> Unit,
    onCall: () -> Unit,
    onSms: () -> Unit,
    onWhatsApp: () -> Unit,
) {
    Surface(
        onClick = onOpenContact,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.92f),
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ContactAvatar(contact = contact, size = 40.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = contact.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = contact.phoneNumber,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = onCall,
                modifier = Modifier.size(38.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Call,
                    contentDescription = stringResource(R.string.contact_action_call),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(
                onClick = onSms,
                modifier = Modifier.size(38.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Sms,
                    contentDescription = stringResource(R.string.contact_action_sms),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            if (whatsappAvailable) {
                IconButton(
                    onClick = onWhatsApp,
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Chat,
                        contentDescription = stringResource(R.string.contact_action_whatsapp),
                        tint = WhatsAppGreen,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

private val WhatsAppGreen = Color(0xFF25D366)

@Composable
private fun ContactAvatar(contact: ContactEntry, size: Dp) {
    val context = LocalContext.current
    var photo by remember(contact.contactId, contact.photoUri) {
        mutableStateOf<ImageBitmap?>(null)
    }
    LaunchedEffect(contact.contactId, contact.photoUri) {
        val uriString = contact.photoUri
        photo = if (uriString.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(Uri.parse(uriString))?.use { stream ->
                        BitmapFactory.decodeStream(stream)?.asImageBitmap()
                    }
                }.getOrNull()
            }
        }
    }

    val loadedPhoto = photo
    if (loadedPhoto != null) {
        Image(
            bitmap = loadedPhoto,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape),
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = contactInitials(contact.displayName),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
            )
        }
    }
}

internal fun contactInitials(name: String): String {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return "?"
    val words = trimmed.split(Regex("\\s+")).filter { it.isNotEmpty() }
    val leadingLetters = words.mapNotNull { word -> word.firstOrNull { it.isLetter() } }
    return when {
        leadingLetters.isEmpty() -> trimmed.take(2).uppercase(Locale.getDefault())
        leadingLetters.size == 1 -> leadingLetters.first().uppercase(Locale.getDefault())
        else -> (leadingLetters[0].toString() + leadingLetters[1].toString()).uppercase(Locale.getDefault())
    }
}

/** Grouped local file matches with crisp file-type icons, parent folder and human-readable size. */
@Composable
fun FilesResultGroup(
    files: List<FileEntry>,
    onOpenFile: (FileEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (files.isEmpty()) return
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        SearchGroupLabel(text = stringResource(R.string.search_group_files))
        Spacer(modifier = Modifier.size(4.dp))
        files.forEachIndexed { index, file ->
            if (index > 0) Spacer(modifier = Modifier.size(6.dp))
            FileSearchResultRow(
                file = file,
                onClick = { onOpenFile(file) },
            )
        }
    }
}

@Composable
fun FileSearchResultRow(
    file: FileEntry,
    onClick: () -> Unit,
) {
    val parentLabel = file.parentName.ifBlank { stringResource(R.string.files_unknown_folder) }
    val subtitle = stringResource(
        R.string.file_row_subtitle,
        parentLabel,
        formatFileSize(file.sizeBytes),
    )

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.92f),
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = fileTypeIcon(file.fileType),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun fileTypeIcon(type: FileType): ImageVector = when (type) {
    FileType.PDF -> Icons.Filled.PictureAsPdf
    FileType.DOCUMENT -> Icons.Filled.Description
    FileType.IMAGE -> Icons.Filled.Image
    FileType.AUDIO -> Icons.Filled.AudioFile
    FileType.VIDEO -> Icons.Filled.VideoFile
    FileType.ARCHIVE -> Icons.Filled.FolderZip
    FileType.GENERIC -> Icons.AutoMirrored.Filled.InsertDriveFile
}

/** Spotlight row for a resolved search bang (`!yt lo-fi`, `!w kraków`, etc.). */
@Composable
fun SearchBangResultCard(
    bang: ResolvedSearchBang,
    showEnterHint: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.TravelExplore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.search_bang_title, bang.name, bang.query),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "!${bang.prefix}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f),
                    maxLines = 1,
                )
            }
            if (showEnterHint) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.search_enter_indicator),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f),
                )
            }
        }
    }
}

/** Spotlight row for saving a `+ <note>` scratchpad entry locally. */
@Composable
fun QuickNoteCreateCard(
    noteText: String,
    showEnterHint: Boolean,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onSave,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.NoteAdd,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.quick_note_save_title),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                )
                Text(
                    text = noteText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (showEnterHint) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.search_enter_indicator),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.75f),
                )
            }
        }
    }
}

/** Spotlight row for a saved local note (tap copies, trash deletes). */
@Composable
fun QuickNoteResultRow(
    note: QuickNote,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onCopy,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.92f),
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.StickyNote2,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = note.text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onCopy, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Filled.ContentCopy,
                    contentDescription = stringResource(R.string.quick_note_copy_action),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = stringResource(R.string.quick_note_delete_action),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/** Spotlight row for direct phone numbers, timers, and alarms. */
@Composable
fun DirectCommandResultCard(
    command: DirectCommand,
    whatsappAvailable: Boolean,
    showEnterHint: Boolean,
    onExecutePrimary: () -> Unit,
    onSms: (String) -> Unit,
    onWhatsApp: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onExecutePrimary,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val icon = when (command) {
                is DirectCommand.PhoneNumber -> Icons.Filled.Call
                is DirectCommand.SetTimer -> Icons.Filled.Timer
                is DirectCommand.SetAlarm -> Icons.Filled.Alarm
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                val (title, subtitle) = when (command) {
                    is DirectCommand.PhoneNumber -> {
                        command.displayNumber to stringResource(R.string.direct_phone_subtitle)
                    }

                    is DirectCommand.SetTimer -> {
                        val mins = command.durationSeconds / 60
                        val secs = command.durationSeconds % 60
                        val formatted = if (mins > 0 && secs > 0) "${mins}m ${secs}s"
                        else if (mins > 0) "${mins} min"
                        else "${secs} s"
                        stringResource(R.string.direct_timer_title, formatted) to
                            (command.label ?: stringResource(R.string.direct_timer_subtitle))
                    }

                    is DirectCommand.SetAlarm -> {
                        val timeText = String.format(Locale.getDefault(), "%02d:%02d", command.hour, command.minute)
                        stringResource(R.string.direct_alarm_title, timeText) to
                            (command.label ?: stringResource(R.string.direct_alarm_subtitle))
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (command is DirectCommand.PhoneNumber) {
                IconButton(onClick = { onSms(command.dialNumber) }, modifier = Modifier.size(38.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Sms,
                        contentDescription = stringResource(R.string.contact_action_sms),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }
                if (whatsappAvailable) {
                    IconButton(onClick = { onWhatsApp(command.dialNumber) }, modifier = Modifier.size(38.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Chat,
                            contentDescription = stringResource(R.string.contact_action_whatsapp),
                            tint = WhatsAppGreen,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            } else if (showEnterHint) {
                Text(
                    text = stringResource(R.string.search_enter_indicator),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f),
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }
}

/** Spotlight row for a searchable static/dynamic app shortcut. */
@Composable
fun SearchableShortcutRow(
    item: SearchableAppShortcut,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.92f),
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val bitmap = item.shortcut.icon
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp)),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.shortcut.shortLabel,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.appLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private val CALENDAR_EVENT_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM, HH:mm")
private val CALENDAR_EVENT_ALLDAY_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM")

/** Spotlight row for a local calendar event matched in Universal Search. */
@Composable
fun CalendarEventSearchRow(
    event: UpcomingEvent,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val timeLabel = remember(event.beginMillis, event.allDay) {
        val zdt = Instant.ofEpochMilli(event.beginMillis).atZone(ZoneId.systemDefault())
        if (event.allDay) zdt.format(CALENDAR_EVENT_ALLDAY_FORMATTER) else zdt.format(CALENDAR_EVENT_DATE_FORMATTER)
    }
    val subtitle = if (!event.location.isNullOrBlank()) "$timeLabel · ${event.location}" else timeLabel
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.92f),
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Event,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
