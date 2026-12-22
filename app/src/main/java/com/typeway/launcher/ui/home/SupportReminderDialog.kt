package com.typeway.launcher.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.typeway.launcher.R
import com.typeway.launcher.data.SupportLinkKind
import com.typeway.launcher.data.SupportLinks
import com.typeway.launcher.ui.settings.SupportDarkBorder
import com.typeway.launcher.ui.settings.SupportDarkPill
import com.typeway.launcher.ui.settings.SupportDarkSurface
import com.typeway.launcher.ui.settings.SupportDarkText
import com.typeway.launcher.ui.settings.SupportLightBorder
import com.typeway.launcher.ui.settings.SupportLightPill
import com.typeway.launcher.ui.settings.SupportLightSurface
import com.typeway.launcher.ui.settings.SupportLightText
import com.typeway.launcher.ui.settings.openSupportUrl
import com.typeway.launcher.ui.theme.LocalAppDarkTheme
import kotlinx.coroutines.delay

/**
 * Gentle voluntary support reminder shown only on idle Home according to
 * [com.typeway.launcher.data.SupportReminderManager]. Warm pastel yellow card matching the
 * Settings Support card, locale-ordered support buttons that are always immediately clickable,
 * and a 3-second close cooldown (3 → 2 → 1 → 0) before dismissal is allowed.
 */
@Composable
fun SupportReminderDialog(
    showNeverShowAgain: Boolean,
    onClose: (neverShowAgain: Boolean) -> Unit,
    onSupportClicked: (neverShowAgain: Boolean) -> Unit,
) {
    val dark = LocalAppDarkTheme.current
    val surfaceColor = if (dark) SupportDarkSurface else SupportLightSurface
    val borderColor = if (dark) SupportDarkBorder else SupportLightBorder
    val textColor = if (dark) SupportDarkText else SupportLightText
    val pillColor = if (dark) SupportDarkPill else SupportLightPill
    val context = LocalContext.current
    val failureMessage = stringResource(R.string.support_link_failed)
    val orderedLinks = SupportLinks.orderedForLocale()

    var neverChecked by remember { mutableStateOf(false) }
    var remainingSeconds by remember { mutableIntStateOf(3) }
    LaunchedEffect(Unit) {
        for (seconds in 2 downTo 0) {
            delay(1_000L)
            remainingSeconds = seconds
        }
    }
    val canDismiss = remainingSeconds == 0
    val finalNeverValue = showNeverShowAgain && neverChecked

    Dialog(
        onDismissRequest = {
            if (canDismiss) onClose(finalNeverValue)
        },
        properties = DialogProperties(
            dismissOnBackPress = canDismiss,
            dismissOnClickOutside = canDismiss,
        ),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = surfaceColor,
            contentColor = textColor,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 0.dp,
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Text(
                    text = stringResource(R.string.support_reminder_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.support_reminder_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = textColor.copy(alpha = 0.9f),
                )
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    orderedLinks.forEach { kind ->
                        val labelRes = when (kind) {
                            SupportLinkKind.SUPPI -> R.string.support_link_suppi
                            SupportLinkKind.KOFI -> R.string.support_link_kofi
                        }
                        Surface(
                            onClick = {
                                openSupportUrl(context, SupportLinks.url(kind), failureMessage)
                                onSupportClicked(finalNeverValue)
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
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 11.dp),
                            )
                        }
                    }
                }
                if (showNeverShowAgain) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { neverChecked = !neverChecked }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = neverChecked,
                            onCheckedChange = { neverChecked = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = textColor,
                                uncheckedColor = textColor.copy(alpha = 0.6f),
                                checkmarkColor = surfaceColor,
                            ),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.support_reminder_never_show_again),
                            style = MaterialTheme.typography.bodyMedium,
                            color = textColor,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedButton(
                    onClick = { onClose(finalNeverValue) },
                    enabled = canDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, borderColor),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = textColor,
                        disabledContentColor = textColor.copy(alpha = 0.45f),
                    ),
                ) {
                    Text(
                        text = if (canDismiss) {
                            stringResource(R.string.support_reminder_close)
                        } else {
                            stringResource(R.string.support_reminder_close_countdown, remainingSeconds)
                        },
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}
