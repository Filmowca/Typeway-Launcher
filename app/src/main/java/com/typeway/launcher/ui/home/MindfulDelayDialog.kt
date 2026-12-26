package com.typeway.launcher.ui.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.typeway.launcher.R
import com.typeway.launcher.data.AppEntry
import com.typeway.launcher.ui.components.AppIcon
import kotlinx.coroutines.delay

/** Pure JVM-testable policy deciding whether launching [packageName] triggers Mindful Delay. */
object MindfulDelayPolicy {
    fun shouldIntercept(
        enabled: Boolean,
        selectedPackages: Set<String>,
        packageName: String,
    ): Boolean = enabled && packageName.isNotBlank() && packageName in selectedPackages
}

/**
 * Calm digital-wellbeing breathing pause shown before opening user-selected apps.
 * Encourages intentional app opening without hard lockouts: the primary CTA cancels and returns
 * home, while "Open anyway" unlocks once the countdown finishes.
 */
@Composable
fun MindfulDelayDialog(
    app: AppEntry,
    delaySeconds: Int,
    onCancel: () -> Unit,
    onContinue: () -> Unit,
) {
    val totalSeconds = delaySeconds.coerceIn(1, 30)
    var remaining by remember(app.id, totalSeconds) { mutableIntStateOf(totalSeconds) }

    LaunchedEffect(app.id, totalSeconds) {
        remaining = totalSeconds
        while (remaining > 0) {
            delay(1_000L)
            remaining -= 1
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "mindfulBreath")
    val breathScale by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2_400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "breathScale",
    )

    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier.size(116.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(104.dp)
                            .scale(breathScale)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                    )
                    AppIcon(app = app, size = 56.dp)
                }

                Text(
                    text = stringResource(R.string.mindful_delay_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.mindful_delay_prompt, app.label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = onCancel,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Text(
                        text = stringResource(R.string.mindful_delay_stay_focused),
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                TextButton(
                    onClick = onContinue,
                    enabled = remaining <= 0,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (remaining > 0) {
                            stringResource(R.string.mindful_delay_wait_seconds, app.label, remaining)
                        } else {
                            stringResource(R.string.mindful_delay_open_anyway, app.label)
                        },
                    )
                }
            }
        }
    }
}
