package com.typeway.launcher.media

import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.os.UserManager
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.typeway.launcher.service.TypewayNotificationListenerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lifecycle-aware "Now Playing" observer using the existing opt-in Notification Access permission
 * and [MediaSessionManager.getActiveSessions]. Never requests a new Android permission; any
 * [SecurityException] (access not granted or revoked) is handled gracefully by clearing state.
 *
 * Exposes a downsampled album artwork bitmap (decoded on [Dispatchers.IO], max ~128 px) and live
 * playback progress while playing, in addition to the existing title/artist/state metadata.
 */
class NowPlayingController(context: Context) {

    private val appContext = context.applicationContext
    private val mediaSessionManager: MediaSessionManager? =
        appContext.getSystemService(MediaSessionManager::class.java)
    private val listenerComponent = ComponentName(appContext, TypewayNotificationListenerService::class.java)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow<NowPlayingState?>(null)
    val state: StateFlow<NowPlayingState?> = _state.asStateFlow()

    private var started = false
    private var listenerRegistered = false
    private var activeController: MediaController? = null

    private var artworkJob: Job? = null
    private var progressJob: Job? = null
    private var artworkKey: String? = null
    private var cachedArtwork: ImageBitmap? = null
    private var artworkGeneration = 0

    private var basePositionMs = 0L
    private var lastPositionUpdateTimeMs = 0L
    private var playbackSpeed = 1f
    private var durationMs = 0L

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        onSessionsChanged(controllers)
    }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            updateFromActiveController()
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            updateFromActiveController()
        }

        override fun onSessionDestroyed() {
            mainHandler.post {
                if (started) refreshSessions()
            }
        }
    }

    /** Registers for active media session updates (safe to call repeatedly). */
    fun start() {
        started = true
        if (!NotificationAccess.isGranted(appContext)) {
            unregisterSessionListener()
            detachActiveController()
            _state.value = null
            return
        }
        val manager = mediaSessionManager
        if (manager == null) {
            detachActiveController()
            _state.value = null
            return
        }
        if (!listenerRegistered) {
            try {
                manager.addOnActiveSessionsChangedListener(sessionsListener, listenerComponent, mainHandler)
                listenerRegistered = true
            } catch (_: SecurityException) {
                handleAccessLost()
                return
            } catch (_: Exception) {
                handleAccessLost()
                return
            }
        }
        refreshSessions()
    }

    /** Unregisters listeners and clears state when Home/Settings leaves the foreground. */
    fun stop() {
        started = false
        unregisterSessionListener()
        detachActiveController()
        _state.value = null
    }

    /**
     * Re-checks Notification Access after returning from system settings (user may have granted
     * or revoked it while Typeway was paused).
     */
    fun onPermissionMaybeChanged() {
        if (!started) return
        if (!NotificationAccess.isGranted(appContext)) {
            unregisterSessionListener()
            detachActiveController()
            _state.value = null
            return
        }
        if (!listenerRegistered) {
            start()
        } else {
            refreshSessions()
        }
    }

    fun previous() {
        val controller = activeController ?: return
        runCatching { controller.transportControls.skipToPrevious() }
    }

    fun next() {
        val controller = activeController ?: return
        runCatching { controller.transportControls.skipToNext() }
    }

    fun togglePlayPause() {
        val controller = activeController ?: return
        val isPlaying = runCatching { controller.playbackState?.state == PlaybackState.STATE_PLAYING }
            .getOrDefault(false)
        runCatching {
            if (isPlaying) controller.transportControls.pause() else controller.transportControls.play()
        }
    }

    /**
     * Opens the playing app on Android 14/15/16 from the foreground [activityContext]:
     * 1. sessionActivity PendingIntent with background-activity-launch mode ALLOWED (API 34+),
     * 2. package launch intent with RESET_TASK_IF_NEEDED,
     * 3. LauncherApps.startMainActivity across all UserManager profiles (Work / Dual Messenger).
     */
    fun openPlayer(activityContext: Context) {
        val controller = activeController
        val sessionPendingIntent = controller?.let { runCatching { it.sessionActivity }.getOrNull() }
        val packageName = NowPlayingOpenPlan.resolvePackage(
            controllerPackage = runCatching { controller?.packageName }.getOrNull(),
            statePackage = _state.value?.sourcePackage,
        )
        val launchContext = activityContext
        NowPlayingOpenPlan.attemptToOpen(hasSessionActivity = sessionPendingIntent != null) { attempt ->
            when (attempt) {
                PlayerOpenAttempt.SESSION_ACTIVITY -> sessionPendingIntent != null &&
                    sendSessionActivity(launchContext, sessionPendingIntent)

                PlayerOpenAttempt.LAUNCH_INTENT -> packageName != null &&
                    launchViaLaunchIntent(launchContext, packageName)

                PlayerOpenAttempt.LAUNCHER_APPS -> packageName != null &&
                    launchViaLauncherApps(launchContext, packageName)
            }
        }
    }

    private fun sendSessionActivity(activityContext: Context, pending: PendingIntent): Boolean {
        val options = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ActivityOptions.makeBasic()
                .setPendingIntentBackgroundActivityStartMode(
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED,
                )
                .toBundle()
        } else {
            null
        }
        return try {
            if (options != null) {
                pending.send(activityContext, 0, null, null, null, null, options)
            } else {
                pending.send(activityContext, 0, null, null, null, null)
            }
            true
        } catch (_: PendingIntent.CanceledException) {
            false
        } catch (_: SecurityException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    private fun launchViaLaunchIntent(activityContext: Context, packageName: String): Boolean {
        val launchIntent = runCatching {
            activityContext.packageManager.getLaunchIntentForPackage(packageName)
        }.getOrNull() ?: return false
        launchIntent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED,
        )
        return runCatching { activityContext.startActivity(launchIntent) }.isSuccess
    }

    private fun launchViaLauncherApps(activityContext: Context, packageName: String): Boolean {
        val launcherApps = activityContext.getSystemService(LauncherApps::class.java) ?: return false
        val userManager = activityContext.getSystemService(UserManager::class.java)
        val profiles = runCatching { userManager?.userProfiles }
            .getOrNull()
            ?.filterNotNull()
            .orEmpty()
            .ifEmpty { listOf(Process.myUserHandle()) }
        for (user in profiles) {
            val activities = runCatching {
                launcherApps.getActivityList(packageName, user)
            }.getOrNull().orEmpty()
            val activity = activities.firstOrNull() ?: continue
            val launched = runCatching {
                launcherApps.startMainActivity(activity.componentName, user, null, null)
            }.isSuccess
            if (launched) return true
        }
        return false
    }

    private fun refreshSessions() {
        val manager = mediaSessionManager ?: return
        val controllers = try {
            manager.getActiveSessions(listenerComponent)
        } catch (_: SecurityException) {
            handleAccessLost()
            return
        } catch (_: Exception) {
            handleAccessLost()
            return
        }
        onSessionsChanged(controllers)
    }

    private fun handleAccessLost() {
        unregisterSessionListener()
        detachActiveController()
        _state.value = null
    }

    private fun unregisterSessionListener() {
        if (listenerRegistered) {
            runCatching { mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsListener) }
            listenerRegistered = false
        }
    }

    private fun onSessionsChanged(controllers: List<MediaController>?) {
        if (!started) return
        val selected = controllers.orEmpty()
            .mapNotNull { controller ->
                val rank = rankController(controller)
                if (rank > 0) controller to rank else null
            }
            .sortedWith(
                compareByDescending<Pair<MediaController, Int>> { it.second }
                    .thenByDescending { it.first.playbackState?.lastPositionUpdateTime ?: 0L }
                    .thenBy { it.first.packageName.orEmpty() },
            )
            .firstOrNull()
            ?.first

        if (selected == null) {
            detachActiveController()
            _state.value = null
            return
        }

        val current = activeController
        if (current == null || current.sessionToken != selected.sessionToken) {
            detachActiveController()
            activeController = selected
            runCatching { selected.registerCallback(controllerCallback, mainHandler) }
        }
        updateFromActiveController()
    }

    private fun rankController(controller: MediaController): Int {
        val metadata = runCatching { controller.metadata }.getOrNull()
        if (metadataTitle(metadata).isBlank()) return 0
        return when (runCatching { controller.playbackState?.state }.getOrNull()) {
            PlaybackState.STATE_PLAYING -> 5
            PlaybackState.STATE_PAUSED -> 4
            PlaybackState.STATE_BUFFERING,
            PlaybackState.STATE_CONNECTING,
            PlaybackState.STATE_FAST_FORWARDING,
            PlaybackState.STATE_REWINDING,
            PlaybackState.STATE_SKIPPING_TO_NEXT,
            PlaybackState.STATE_SKIPPING_TO_PREVIOUS -> 3

            PlaybackState.STATE_STOPPED,
            PlaybackState.STATE_NONE,
            PlaybackState.STATE_ERROR -> 0

            else -> 2 // active session with metadata but unknown playback state
        }
    }

    private fun updateFromActiveController() {
        val controller = activeController
        if (controller == null) {
            clearPlaybackJobs()
            _state.value = null
            return
        }
        val metadata = runCatching { controller.metadata }.getOrNull()
        val title = metadataTitle(metadata)
        if (title.isBlank()) {
            clearPlaybackJobs()
            _state.value = null
            return
        }
        val playbackState = runCatching { controller.playbackState }.getOrNull()
        val playbackStatus = playbackState?.state
        if (playbackStatus == PlaybackState.STATE_STOPPED ||
            playbackStatus == PlaybackState.STATE_NONE ||
            playbackStatus == PlaybackState.STATE_ERROR
        ) {
            clearPlaybackJobs()
            _state.value = null
            return
        }

        val sourcePackage = runCatching { controller.packageName }.getOrNull()
        val appLabel = sourcePackage?.let { resolveAppLabel(it) }
        val rawArtist = NowPlayingFormat.clean(metadata?.description?.subtitle)
            .ifEmpty { metadataString(metadata, MediaMetadata.METADATA_KEY_ARTIST) }
            .ifEmpty { metadataString(metadata, MediaMetadata.METADATA_KEY_ALBUM_ARTIST) }
            .ifEmpty { metadataString(metadata, MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE) }
        val artist = NowPlayingFormat.displayArtist(rawArtist, appLabel)
        val isPlaying = playbackStatus == PlaybackState.STATE_PLAYING

        durationMs = metadataLong(metadata, MediaMetadata.METADATA_KEY_DURATION).coerceAtLeast(0L)
        basePositionMs = (playbackState?.position ?: 0L).coerceAtLeast(0L)
        val nowElapsed = SystemClock.elapsedRealtime()
        val updateTime = playbackState?.lastPositionUpdateTime?.takeIf { it > 0L } ?: nowElapsed
        lastPositionUpdateTimeMs = updateTime
        playbackSpeed = playbackState?.playbackSpeed?.takeIf { it.isFinite() && it > 0f } ?: 1f
        val positionMs = if (isPlaying) {
            NowPlayingFormat.advancePosition(
                playbackPositionMs = basePositionMs,
                lastPositionUpdateTimeMs = updateTime,
                playbackSpeed = playbackSpeed,
                nowElapsedRealtimeMs = nowElapsed,
                durationMs = durationMs,
            )
        } else {
            NowPlayingFormat.clampPosition(basePositionMs, durationMs)
        }

        val metadataArtworkKey = buildString {
            append(title)
            append('|')
            append(artist)
            append('|')
            append(metadataString(metadata, MediaMetadata.METADATA_KEY_ALBUM))
            append('|')
            append(durationMs)
        }
        val albumArt: ImageBitmap?
        if (metadataArtworkKey == artworkKey) {
            albumArt = cachedArtwork
        } else {
            artworkGeneration += 1
            artworkJob?.cancel()
            artworkJob = null
            artworkKey = metadataArtworkKey
            cachedArtwork = null
            albumArt = null
            val artSource = metadataBitmap(metadata)
            if (artSource != null) {
                val generation = artworkGeneration
                val sessionToken = controller.sessionToken
                artworkJob = scope.launch {
                    val scaled = decodeScaledArtwork(artSource)
                    if (generation == artworkGeneration &&
                        activeController?.sessionToken == sessionToken &&
                        scaled != null
                    ) {
                        cachedArtwork = scaled
                        _state.value = _state.value?.copy(albumArt = scaled)
                    }
                }
            }
        }

        _state.value = NowPlayingState(
            title = title,
            artist = artist,
            sourcePackage = sourcePackage,
            isPlaying = isPlaying,
            albumArt = albumArt,
            appLabel = appLabel,
            positionMs = positionMs,
            durationMs = durationMs,
        )
        updateProgressTicker(controller, isPlaying)
    }

    private fun updateProgressTicker(controller: MediaController, isPlaying: Boolean) {
        progressJob?.cancel()
        progressJob = null
        if (!isPlaying) return
        val sessionToken = controller.sessionToken
        progressJob = scope.launch {
            while (isActive) {
                delay(PROGRESS_TICK_MS)
                val current = _state.value ?: break
                if (activeController?.sessionToken != sessionToken) break
                val position = NowPlayingFormat.advancePosition(
                    playbackPositionMs = basePositionMs,
                    lastPositionUpdateTimeMs = lastPositionUpdateTimeMs,
                    playbackSpeed = playbackSpeed,
                    nowElapsedRealtimeMs = SystemClock.elapsedRealtime(),
                    durationMs = durationMs,
                )
                if (position != current.positionMs) {
                    _state.value = current.copy(positionMs = position)
                }
            }
        }
    }

    private fun clearPlaybackJobs() {
        artworkJob?.cancel()
        artworkJob = null
        progressJob?.cancel()
        progressJob = null
        artworkGeneration += 1
        artworkKey = null
        cachedArtwork = null
        basePositionMs = 0L
        lastPositionUpdateTimeMs = 0L
        playbackSpeed = 1f
        durationMs = 0L
    }

    private fun metadataTitle(metadata: MediaMetadata?): String {
        val fromDescription = NowPlayingFormat.clean(metadata?.description?.title)
        if (fromDescription.isNotEmpty()) return fromDescription
        val fromDisplayTitle = metadataString(metadata, MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
        if (fromDisplayTitle.isNotEmpty()) return fromDisplayTitle
        return metadataString(metadata, MediaMetadata.METADATA_KEY_TITLE)
    }

    private fun metadataString(metadata: MediaMetadata?, key: String): String =
        NowPlayingFormat.clean(runCatching { metadata?.getString(key) }.getOrNull())

    private fun metadataLong(metadata: MediaMetadata?, key: String): Long =
        runCatching { metadata?.getLong(key) }.getOrNull() ?: 0L

    private fun metadataBitmap(metadata: MediaMetadata?): Bitmap? {
        if (metadata == null) return null
        for (key in ARTWORK_KEYS) {
            val bitmap = runCatching { metadata.getBitmap(key) }.getOrNull() ?: continue
            if (!bitmap.isRecycled && bitmap.width > 0 && bitmap.height > 0) return bitmap
        }
        return null
    }

    /** Decodes and downsizes artwork on [Dispatchers.IO]; only the small result is retained. */
    private suspend fun decodeScaledArtwork(source: Bitmap?): ImageBitmap? = withContext(Dispatchers.IO) {
        if (source == null) return@withContext null
        runCatching {
            if (source.isRecycled) return@runCatching null
            val (targetWidth, targetHeight) = NowPlayingFormat.scaledArtworkSize(
                width = source.width,
                height = source.height,
                maxDimensionPx = NowPlayingFormat.MAX_ARTWORK_DIMENSION_PX,
            ) ?: return@runCatching null
            val resized = if (targetWidth == source.width && targetHeight == source.height) {
                // Copy small artwork too so we never hold onto the media session's bitmap.
                runCatching { source.copy(Bitmap.Config.ARGB_8888, false) }.getOrNull()
            } else {
                runCatching {
                    Bitmap.createScaledBitmap(source, targetWidth, targetHeight, true)
                }.getOrNull()
            }
            resized?.asImageBitmap()
        }.getOrNull()
    }

    private fun resolveAppLabel(packageName: String): String = runCatching {
        val info = appContext.packageManager.getApplicationInfo(packageName, 0)
        appContext.packageManager.getApplicationLabel(info)?.toString()?.trim()
    }.getOrNull()?.takeIf { it.isNotEmpty() } ?: packageName

    private fun detachActiveController() {
        clearPlaybackJobs()
        val controller = activeController
        activeController = null
        if (controller != null) {
            runCatching { controller.unregisterCallback(controllerCallback) }
        }
    }

    private companion object {
        const val PROGRESS_TICK_MS = 500L
        val ARTWORK_KEYS = listOf(
            MediaMetadata.METADATA_KEY_ALBUM_ART,
            MediaMetadata.METADATA_KEY_ART,
            MediaMetadata.METADATA_KEY_DISPLAY_ICON,
        )
    }
}
