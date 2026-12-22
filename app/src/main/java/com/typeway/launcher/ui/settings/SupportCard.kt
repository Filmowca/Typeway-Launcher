package com.typeway.launcher.ui.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.typeway.launcher.R
import com.typeway.launcher.data.SupportLinkKind
import com.typeway.launcher.data.SupportLinks
import com.typeway.launcher.ui.theme.LocalAppDarkTheme

internal val SupportLightSurface = Color(0xFFFFF7CC)
internal val SupportLightBorder = Color(0xFFEBD071)
internal val SupportLightText = Color(0xFF3D2E00)
internal val SupportLightPill = Color(0xFFF1DC8C)

internal val SupportDarkSurface = Color(0xFF342B12)
internal val SupportDarkBorder = Color(0xFF66541F)
internal val SupportDarkText = Color(0xFFFCEEB5)
internal val SupportDarkPill = Color(0xFF4A3D1A)

/** Opens a support URL via ACTION_VIEW; missing browsers are handled without crashing. */
fun openSupportUrl(context: Context, url: String, failureMessage: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, failureMessage, Toast.LENGTH_SHORT).show()
    } catch (_: Exception) {
        Toast.makeText(context, failureMessage, Toast.LENGTH_SHORT).show()
    }
}

/**
 * Warm, cozy Material 3 support card at the top of Settings. Persisted collapsed state turns it
 * into a compact one-line strip; expanded state shows the friendly message and two tonal pill
 * links ordered by locale (Polish: Suppi.pl first, other locales: Ko-fi first).
 */
@Composable
fun SupportCard(
    collapsed: Boolean,
    onCollapsedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = LocalAppDarkTheme.current
    val surfaceColor = if (dark) SupportDarkSurface else SupportLightSurface
    val borderColor = if (dark) SupportDarkBorder else SupportLightBorder
    val textColor = if (dark) SupportDarkText else SupportLightText
    val pillColor = if (dark) SupportDarkPill else SupportLightPill
    val context = LocalContext.current
    val failureMessage = stringResource(R.string.support_link_failed)
    val orderedLinks = SupportLinks.orderedForLocale()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(if (collapsed) 50 else 24),
        color = surfaceColor,
        contentColor = textColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        if (collapsed) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onCollapsedChange(false) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.support_card_collapsed),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.support_card_expand),
                    tint = textColor.copy(alpha = 0.8f),
                    modifier = Modifier.size(22.dp),
                )
            }
        } else {
            Column(
                modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 14.dp),
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        text = stringResource(R.string.support_card_message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = textColor,
                        modifier = Modifier
                            .weight(1f)
                            .padding(top = 4.dp),
                    )
                    IconButton(
                        onClick = { onCollapsedChange(true) },
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowUp,
                            contentDescription = stringResource(R.string.support_card_collapse),
                            tint = textColor.copy(alpha = 0.75f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.size(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    orderedLinks.forEach { kind ->
                        val labelRes = when (kind) {
                            SupportLinkKind.SUPPI -> R.string.support_link_suppi
                            SupportLinkKind.KOFI -> R.string.support_link_kofi
                        }
                        Surface(
                            onClick = {
                                openSupportUrl(context, SupportLinks.url(kind), failureMessage)
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(50),
                            color = pillColor,
                            contentColor = textColor,
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = textColor,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
