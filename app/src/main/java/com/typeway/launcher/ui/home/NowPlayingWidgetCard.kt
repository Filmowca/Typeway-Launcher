package com.typeway.launcher.ui.home

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.typeway.launcher.R
import com.typeway.launcher.media.NowPlayingFormat
import com.typeway.launcher.media.NowPlayingState
import com.typeway.launcher.ui.components.LocalFrostedGlassEnabled
import com.typeway.launcher.ui.components.rememberTypewayHaptics
import com.typeway.launcher.ui.theme.LocalAmoledBlack

/**
 * Polished Material 3 / Material You "Now Playing" media card designed to live as a page inside
 * the unified left-right Home panel. Adapts to dynamic Material You colors, all pastel palettes,
 * dark mode and AMOLED True Black, and fills the panel height cleanly.
 */
@Composable
fun NowPlayingWidgetCard(
    state: NowPlayingState,
    onOpen: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val amoled = LocalAmoledBlack.current
    val frostedGlass = LocalFrostedGlassEnabled.current
    val haptics = rememberTypewayHaptics()
    val openPlayerLabel = stringResource(R.string.now_playing_open_player)
    val cardShape = RoundedCornerShape(24.dp)
    // Subtle primaryContainer tint (~12%) over surfaceContainerHigh, with deeper frosted
    // translucency + luminous hairline border when Frosted Glass is enabled.
    val cardColor = lerp(colors.surfaceContainerHigh, colors.primaryContainer, 0.12f)
        .copy(alpha = if (frostedGlass) 0.72f else 0.90f)
    val border = when {
        frostedGlass -> BorderStroke(1.dp, colors.onSurface.copy(alpha = 0.22f))
        amoled -> BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.60f))
        else -> null
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        shape = cardShape,
        color = cardColor,
        contentColor = colors.onSurface,
        border = border,
        tonalElevation = 0.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(cardShape)
                .clickable(
                    onClickLabel = openPlayerLabel,
                    role = Role.Button,
                    onClick = onOpen,
                ),
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val dense = maxHeight < 78.dp
            val horizontalPadding = if (dense) 10.dp else 12.dp
            val verticalPadding = if (dense) 6.dp else 8.dp
            val artSize = if (maxHeight.value.isFinite()) {
                minOf(56.dp, (maxHeight - verticalPadding * 2).coerceAtLeast(36.dp))
            } else {
                56.dp
            }
            val playButtonSize = if (dense) 38.dp else 42.dp
            val hasProgress = state.durationMs > 0L
            val artistLine = state.artist.ifBlank { state.appLabel.orEmpty() }
            val progress = NowPlayingFormat.progressFraction(state.positionMs, state.durationMs)

            Box(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = horizontalPadding,
                            end = 6.dp,
                            top = verticalPadding,
                            bottom = verticalPadding + if (hasProgress) 2.dp else 0.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AlbumArtwork(
                            state = state,
                            size = artSize,
                        )
                        Spacer(modifier = Modifier.width(if (dense) 8.dp else 10.dp))
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 4.dp),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = state.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (artistLine.isNotBlank()) {
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = artistLine,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(2.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        TransportButton(
                            icon = Icons.Filled.SkipPrevious,
                            contentDescription = stringResource(R.string.now_playing_previous),
                            onClick = {
                                haptics.tick()
                                onPrevious()
                            },
                        )
                        PlayPauseButton(
                            isPlaying = state.isPlaying,
                            size = playButtonSize,
                            onClick = {
                                haptics.confirm()
                                onTogglePlayPause()
                            },
                        )
                        TransportButton(
                            icon = Icons.Filled.SkipNext,
                            contentDescription = stringResource(R.string.now_playing_next),
                            onClick = {
                                haptics.tick()
                                onNext()
                            },
                        )
                    }
                }

                if (hasProgress) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .align(Alignment.BottomCenter),
                        color = colors.primary,
                        trackColor = colors.onSurfaceVariant.copy(alpha = 0.18f),
                    )
                }
            }
            }
        }
    }
}

@Composable
private fun AlbumArtwork(
    state: NowPlayingState,
    size: Dp,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        val art = state.albumArt
        if (art != null) {
            Image(
                bitmap = art,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = Icons.Filled.MusicNote,
                contentDescription = null,
                tint = colors.onPrimaryContainer,
                modifier = Modifier.size(size * 0.5f),
            )
        }
    }
}

@Composable
private fun TransportButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(34.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun PlayPauseButton(
    isPlaying: Boolean,
    size: Dp,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val cornerRadius by animateDpAsState(
        targetValue = if (isPlaying) 14.dp else 24.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "playPauseCorner",
    )
    val containerColor = if (isPlaying) colors.primaryContainer else colors.primary
    val contentColor = if (isPlaying) colors.onPrimaryContainer else colors.onPrimary
    FilledIconButton(
        onClick = onClick,
        modifier = Modifier.size(size),
        shape = RoundedCornerShape(cornerRadius),
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
    ) {
        Icon(
            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            contentDescription = stringResource(
                if (isPlaying) R.string.now_playing_pause else R.string.now_playing_play,
            ),
            modifier = Modifier.size(23.dp),
        )
    }
}
