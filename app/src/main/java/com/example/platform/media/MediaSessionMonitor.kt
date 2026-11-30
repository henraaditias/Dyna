package com.example.platform.media

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.Rating
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.example.domain.model.MediaSnapshot
import com.example.domain.repository.ActivityRepository
import com.example.domain.repository.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MediaSessionMonitor(
  private val context: Context,
  private val activityRepository: ActivityRepository,
  private val settingsRepository: SettingsRepository,
  private val scope: CoroutineScope,
) {
  private val mediaSessionManager =
    context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
  private val mainHandler = Handler(Looper.getMainLooper())
  private var listenerComponent: ComponentName? = null
  private var activeController: MediaController? = null
  private var isStarted = false

  private val sessionsChangedListener =
    MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
      updateFromControllers(controllers.orEmpty())
    }

  private val controllerCallback =
    object : MediaController.Callback() {
      override fun onPlaybackStateChanged(state: PlaybackState?) {
        publishControllerState(activeController, allowRescanOnStop = true)
      }

      override fun onMetadataChanged(metadata: MediaMetadata?) {
        publishControllerState(activeController, allowRescanOnStop = false)
      }

      override fun onSessionDestroyed() {
        detachCurrentController()
        refreshSessions()
      }
    }

  fun start(notificationListenerComponent: ComponentName) {
    listenerComponent = notificationListenerComponent
    val manager = mediaSessionManager ?: return
    if (isStarted) {
      refreshSessions()
      return
    }
    runCatching {
      manager.addOnActiveSessionsChangedListener(
        sessionsChangedListener,
        notificationListenerComponent,
        mainHandler,
      )
      isStarted = true
      refreshSessions()
    }
  }

  fun stop() {
    val manager = mediaSessionManager
    if (isStarted && manager != null) {
      runCatching { manager.removeOnActiveSessionsChangedListener(sessionsChangedListener) }
    }
    isStarted = false
    detachCurrentController()
    activityRepository.onMediaUpdated(null)
  }

  fun refreshSessions() {
    val manager = mediaSessionManager ?: return
    val component = listenerComponent ?: return
    val controllers =
      runCatching { manager.getActiveSessions(component) }.getOrNull().orEmpty()
    updateFromControllers(controllers)
  }

  fun onMediaNotificationToken(token: MediaSession.Token?) {
    if (token == null) return
    mainHandler.post {
      val existing = activeController
      if (existing != null && existing.sessionToken == token) {
        publishControllerState(existing, allowRescanOnStop = false)
        return@post
      }
      val notificationController = runCatching { MediaController(context, token) }.getOrNull() ?: return@post
      val state = notificationController.playbackState?.state ?: PlaybackState.STATE_NONE
      val existingState = existing?.playbackState?.state ?: PlaybackState.STATE_NONE
      val shouldAdopt =
        existing == null ||
          isActivePlaybackState(state) ||
          (!isActivePlaybackState(existingState) && hasTrackTitle(notificationController.metadata))
      if (shouldAdopt) {
        detachCurrentController()
        activeController = notificationController
        notificationController.registerCallback(controllerCallback, mainHandler)
        publishControllerState(notificationController, allowRescanOnStop = false)
      } else {
        refreshSessions()
      }
    }
  }

  fun togglePlayPause(): Boolean {
    val controller = activeController ?: return false
    val state = controller.playbackState?.state
    return runCatching {
        if (isActivePlaybackState(state)) {
          controller.transportControls.pause()
        } else {
          controller.transportControls.play()
        }
        true
      }
      .getOrDefault(false)
  }

  fun skipToNext(): Boolean {
    val controller = activeController ?: return false
    return runCatching {
        controller.transportControls.skipToNext()
        true
      }
      .getOrDefault(false)
  }

  fun skipToPrevious(): Boolean {
    val controller = activeController ?: return false
    return runCatching {
        controller.transportControls.skipToPrevious()
        true
      }
      .getOrDefault(false)
  }

  fun toggleFavorite(): Boolean {
    val controller = activeController ?: return false
    val playbackState = controller.playbackState
    val favoriteCustomAction = findFavoriteCustomAction(playbackState)
    if (favoriteCustomAction != null) {
      return runCatching {
          controller.transportControls.sendCustomAction(
            favoriteCustomAction,
            favoriteCustomAction.extras,
          )
          mainHandler.postDelayed(
            { publishControllerState(activeController, allowRescanOnStop = false) },
            300L,
          )
          true
        }
        .getOrDefault(false)
    }

    val actions = playbackState?.actions ?: 0L
    if ((actions and PlaybackState.ACTION_SET_RATING) != 0L) {
      val currentHeart =
        controller.metadata?.getRating(MediaMetadata.METADATA_KEY_USER_RATING)?.hasHeart() == true
      return runCatching {
          controller.transportControls.setRating(Rating.newHeartRating(!currentHeart))
          mainHandler.postDelayed(
            { publishControllerState(activeController, allowRescanOnStop = false) },
            300L,
          )
          true
        }
        .getOrDefault(false)
    }
    return false
  }

  private fun updateFromControllers(controllers: List<MediaController>) {
    val preferred =
      controllers.firstOrNull { controller ->
        isActivePlaybackState(controller.playbackState?.state)
      } ?: controllers.firstOrNull { controller ->
        controller.playbackState?.state == PlaybackState.STATE_PAUSED &&
          hasTrackTitle(controller.metadata)
      }

    if (preferred?.sessionToken != activeController?.sessionToken) {
      detachCurrentController()
      activeController = preferred
      preferred?.registerCallback(controllerCallback, mainHandler)
    }

    publishControllerState(preferred, allowRescanOnStop = false)
  }

  private fun isActivePlaybackState(state: Int?): Boolean =
    state == PlaybackState.STATE_PLAYING ||
      state == PlaybackState.STATE_BUFFERING ||
      state == PlaybackState.STATE_CONNECTING ||
      state == PlaybackState.STATE_FAST_FORWARDING ||
      state == PlaybackState.STATE_REWINDING

  private fun hasTrackTitle(metadata: MediaMetadata?): Boolean =
    !extractTitle(metadata).isNullOrBlank()

  private fun extractTitle(metadata: MediaMetadata?): String? =
    metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }
      ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)?.takeIf { it.isNotBlank() }

  private fun publishControllerState(
    controller: MediaController?,
    allowRescanOnStop: Boolean = false,
  ) {
    scope.launch {
      val settings = settingsRepository.settings.first()
      if (!settings.mediaActivityEnabled || !settings.isOverlayEnabled || controller == null) {
        activityRepository.onMediaUpdated(null)
        return@launch
      }

      val playbackState = controller.playbackState
      val stateCode = playbackState?.state ?: PlaybackState.STATE_NONE
      if (stateCode == PlaybackState.STATE_STOPPED || stateCode == PlaybackState.STATE_NONE) {
        if (allowRescanOnStop) {
          val otherActive = findOtherActiveSession(controller.sessionToken)
          if (otherActive != null) {
            updateFromControllers(otherActive)
            return@launch
          }
        }
        activityRepository.onMediaUpdated(null)
        return@launch
      }

      val metadata = controller.metadata
      val title =
        extractTitle(metadata)
          ?: run {
            activityRepository.onMediaUpdated(null)
            return@launch
          }

      val artist =
        metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }
          ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)?.takeIf { it.isNotBlank() }
          ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)?.takeIf { it.isNotBlank() }
          ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_DESCRIPTION)?.takeIf { it.isNotBlank() }
      val duration = (metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L).coerceAtLeast(0L)
      val position = (playbackState?.position ?: 0L).coerceAtLeast(0L)
      val positionUpdatedAt =
        playbackState?.lastPositionUpdateTime?.takeIf { it > 0L } ?: SystemClock.elapsedRealtime()
      val playbackSpeed = (playbackState?.playbackSpeed ?: 1f).let { if (it > 0f) it else 1f }
      val actions = playbackState?.actions ?: 0L
      val pkg = controller.packageName
      val appName =
        runCatching {
            val info = context.packageManager.getApplicationInfo(pkg, 0)
            context.packageManager.getApplicationLabel(info).toString()
          }
          .getOrDefault(pkg)

      val rawArt =
        metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
          ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
          ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
      val albumArt =
        rawArt?.let { bmp ->
          if (bmp.width <= 128 && bmp.height <= 128) bmp
          else Bitmap.createScaledBitmap(bmp, 128, 128, true)
        }

      val favoriteCustom = findFavoriteCustomAction(playbackState)
      val ratingSupported = (actions and PlaybackState.ACTION_SET_RATING) != 0L
      val hasFavorite = favoriteCustom != null || ratingSupported
      val userRating = metadata?.getRating(MediaMetadata.METADATA_KEY_USER_RATING)
      val isFavorited =
        isFavoriteActionSaved(
          actionId = favoriteCustom?.action,
          label = favoriteCustom?.name,
          hasHeartRating = userRating?.hasHeart() == true,
        )

      activityRepository.onMediaUpdated(
        MediaSnapshot(
          packageName = pkg,
          appName = appName,
          title = title,
          artist = artist,
          isPlaying = isActivePlaybackState(stateCode),
          durationMs = duration,
          positionMs = position,
          positionUpdatedElapsedMs = positionUpdatedAt,
          playbackSpeed = playbackSpeed,
          hasPrevious = (actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS) != 0L || actions == 0L,
          hasNext = (actions and PlaybackState.ACTION_SKIP_TO_NEXT) != 0L || actions == 0L,
          albumArt = albumArt,
          hasFavoriteAction = hasFavorite,
          isFavorited = isFavorited,
        )
      )
    }
  }

  private fun findOtherActiveSession(currentToken: MediaSession.Token): List<MediaController>? {
    val manager = mediaSessionManager ?: return null
    val component = listenerComponent ?: return null
    val controllers = runCatching { manager.getActiveSessions(component) }.getOrNull().orEmpty()
    val hasReplacement =
      controllers.any {
        it.sessionToken != currentToken &&
          (isActivePlaybackState(it.playbackState?.state) ||
            (it.playbackState?.state == PlaybackState.STATE_PAUSED && hasTrackTitle(it.metadata)))
      }
    return if (hasReplacement) controllers else null
  }

  private fun findFavoriteCustomAction(playbackState: PlaybackState?): PlaybackState.CustomAction? =
    playbackState?.customActions?.firstOrNull { custom ->
      isFavoriteCustomAction(custom.action, custom.name)
    }

  private fun detachCurrentController() {
    activeController?.let { runCatching { it.unregisterCallback(controllerCallback) } }
    activeController = null
  }

  companion object {
    internal fun isFavoriteCustomAction(actionId: String?, label: CharSequence?): Boolean {
      val combined = "${actionId.orEmpty()} ${label?.toString().orEmpty()}".lowercase()
      return combined.contains("fav") ||
        combined.contains("like") ||
        combined.contains("heart") ||
        combined.contains("love") ||
        combined.contains("save") ||
        combined.contains("simpan") ||
        combined.contains("collection") ||
        combined.contains("koleksi") ||
        combined.contains("library") ||
        combined.contains("bookmark")
    }

    internal fun isFavoriteActionSaved(
      actionId: String?,
      label: CharSequence?,
      hasHeartRating: Boolean = false,
    ): Boolean {
      if (hasHeartRating) return true
      val combined = "${actionId.orEmpty()} ${label?.toString().orEmpty()}".lowercase()
      return when {
        combined.contains("remove") ||
          combined.contains("unlike") ||
          combined.contains("unfav") ||
          combined.contains("unsave") ||
          combined.contains("hapus") ||
          combined.contains("keluarkan") -> true
        combined.contains("add_to") ||
          combined.contains("add ") ||
          combined.contains("tambah") -> false
        combined.contains("saved") ||
          combined.contains("tersimpan") ||
          combined.contains("liked") ||
          combined.contains("in_collection") ||
          combined.contains("favorited") -> true
        else -> false
      }
    }
  }
}
