package com.typeway.launcher.media

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import com.typeway.launcher.service.TypewayNotificationListenerService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lifecycle-aware "Now Playing" observer using the existing opt-in Notification Access permission
 * and [MediaSessionManager.getActiveSessions]. Never requests a new Android permission; any
 * [SecurityException] (access not granted or revoked) is handled gracefully by clearing state.
 */
class NowPlayingController(context: Context) {

    private val appContext = context.applicationContext
    private val mediaSessionManager: MediaSessionManager? =
        appContext.getSystemService(MediaSessionManager::class.java)
    private val listenerComponent = ComponentName(appContext, TypewayNotificationListenerService::class.java)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow<NowPlayingState?>(null)
    val state: StateFlow<NowPlayingState?> = _state.asStateFlow()

    private var started = false
    private var listenerRegistered = false
    private var activeController: MediaController? = null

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

    /** Opens the playing app via its MediaSession activity, falling back to its launch intent. */
    fun openPlayer() {
        val controller = activeController ?: return
        val openedViaSession = runCatching {
            val pending = controller.sessionActivity
            if (pending != null) {
                pending.send()
                true
            } else {
                false
            }
        }.getOrDefault(false)
        if (openedViaSession) return

        val packageName = runCatching { controller.packageName }.getOrNull() ?: return
        val launchIntent = runCatching {
            appContext.packageManager.getLaunchIntentForPackage(packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }.getOrNull() ?: return
        runCatching { appContext.startActivity(launchIntent) }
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
            _state.value = null
            return
        }
        val metadata = runCatching { controller.metadata }.getOrNull()
        val title = metadataTitle(metadata)
        if (title.isBlank()) {
            _state.value = null
            return
        }
        val playbackStatus = runCatching { controller.playbackState?.state }.getOrNull()
        if (playbackStatus == PlaybackState.STATE_STOPPED ||
            playbackStatus == PlaybackState.STATE_NONE ||
            playbackStatus == PlaybackState.STATE_ERROR
        ) {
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
        _state.value = NowPlayingState(
            title = title,
            artist = artist,
            sourcePackage = sourcePackage,
            isPlaying = playbackStatus == PlaybackState.STATE_PLAYING,
        )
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

    private fun resolveAppLabel(packageName: String): String = runCatching {
        val info = appContext.packageManager.getApplicationInfo(packageName, 0)
        appContext.packageManager.getApplicationLabel(info)?.toString()?.trim()
    }.getOrNull()?.takeIf { it.isNotEmpty() } ?: packageName

    private fun detachActiveController() {
        val controller = activeController
        activeController = null
        if (controller != null) {
            runCatching { controller.unregisterCallback(controllerCallback) }
        }
    }
}
