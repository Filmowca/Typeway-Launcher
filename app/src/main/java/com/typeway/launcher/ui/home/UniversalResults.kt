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
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Sms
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
import com.typeway.launcher.search.ContactEntry
import com.typeway.launcher.search.FileEntry
import com.typeway.launcher.search.FileType
import com.typeway.launcher.search.formatFileSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

private val GroupLabelShadow = Shadow(
    color = Color.Black.copy(alpha = 0.55f),
    offset = Offset(0f, 1.5f),
    blurRadius = 6f,
)

@Composable
private fun SearchGroupLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            shadow = GroupLabelShadow,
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
            ContactResultRow(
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
private fun ContactResultRow(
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
            FileResultRow(
                file = file,
                onClick = { onOpenFile(file) },
            )
        }
    }
}

@Composable
private fun FileResultRow(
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
