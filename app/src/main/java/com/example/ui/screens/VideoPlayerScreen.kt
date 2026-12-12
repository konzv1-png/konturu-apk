package com.example.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.app.PictureInPictureParams
import android.content.ContentValues
import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.util.Rational
import android.view.Gravity
import android.view.TextureView
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.text.Cue
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.SubtitleView
import okhttp3.OkHttpClient
import com.example.data.model.AspectRatioMode
import com.example.data.model.DecoderMode
import com.example.data.model.EpisodeStreamResult
import com.example.data.model.SmartEnhanceMode
import com.example.data.model.SubtitleFontPreset
import com.example.data.model.UiState
import com.example.data.remote.WebViewHtmlFetcher
import com.example.ui.components.SmartEnhanceOverlayAnimation
import com.example.ui.components.SmartEnhanceRenderHelper
import com.example.ui.state.PlayerUiSettings
import com.example.ui.theme.KuramaEnhanceViolet
import com.example.ui.theme.KuramaGold
import com.example.ui.theme.KuramaGreen
import com.example.ui.theme.KuramaPlayerBlue
import kotlinx.coroutines.delay
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlin.math.abs

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalFoundationApi::class)
@Composable
fun VideoPlayerScreen(
  streamState: UiState<EpisodeStreamResult>,
  selectedSource: com.example.data.model.VideoSource?,
  isResolvingSource: Boolean,
  settings: PlayerUiSettings,
  resumePositionMs: Long,
  okHttpClient: OkHttpClient,
  switchErrorMessage: String? = null,
  onClearSwitchError: () -> Unit = {},
  onPlayerSourceError: (com.example.data.model.VideoSource, Boolean) -> Unit = { _, _ -> },
  onSelectSource: (com.example.data.model.VideoSource) -> Unit,
  onToggleSmartEnhance: () -> Boolean,
  onSelectEnhanceMode: (SmartEnhanceMode) -> Unit,
  onUpdateSmartEnhance: (com.example.data.model.SmartEnhanceConfig) -> Unit,
  onSelectDecoder: (DecoderMode) -> Unit,
  onCycleSpeed: () -> Float,
  onCycleAspectRatio: () -> AspectRatioMode,
  onToggleLock: () -> Unit,
  onToggleMute: () -> Unit,
  onToggleMirror: () -> Unit,
  onToggleVerticalFlip: () -> Unit,
  onToggleNightMode: () -> Unit,
  onToggleVolumeBoost: () -> Unit,
  onToggleBackgroundPlay: () -> Unit,
  onToggleLoop: () -> Unit,
  onToggleAbRepeat: (Long) -> Unit,
  onSetSleepTimer: (Int?) -> Unit,
  onSelectSubtitleFontPreset: (SubtitleFontPreset) -> Unit = {},
  onImportExternalSubtitleFont: (Uri) -> Unit = {},
  onUpdateSubtitleAppearance: (Float, Float, Float) -> Unit = { _, _, _ -> },
  onPersistProgress: (Long, Long) -> Unit,
  onNavigateEpisode: (String, Int) -> Unit,
  onOpenBrowserVerify: (String) -> Unit,
  onRetry: () -> Unit,
  onExit: () -> Unit,
) {
  val context = LocalContext.current
  val activity = context as? Activity

  var isLandscape by remember { mutableStateOf(true) }
  var showControls by remember { mutableStateOf(true) }
  var showExpandedQuickTools by remember { mutableStateOf(false) }
  var showDecoderDialog by remember { mutableStateOf(false) }
  var showDisplayDialog by remember { mutableStateOf(false) }
  var showServerDialog by remember { mutableStateOf(false) }
  var showSubtitleFontDialog by remember { mutableStateOf(false) }
  var showRightMenu by remember { mutableStateOf(false) }
  var useWebEmbedFallback by remember { mutableStateOf(false) }

  var enhanceAnimTrigger by remember { mutableIntStateOf(0) }
  var showEnhanceToast by remember { mutableStateOf(false) }
  var statusToastMessage by remember { mutableStateOf<String?>(null) }

  var isPlaying by remember { mutableStateOf(true) }
  var currentPositionMs by remember { mutableLongStateOf(0L) }
  var totalDurationMs by remember { mutableLongStateOf(0L) }
  var isBuffering by remember { mutableStateOf(true) }
  var videoAspectRatio by remember { mutableFloatStateOf(16f / 9f) }
  var subtitleCues by remember { mutableStateOf<List<Cue>>(emptyList()) }
  var brightnessHud by remember { mutableFloatStateOf(-1f) }
  var volumeHud by remember { mutableFloatStateOf(-1f) }
  var scrubTargetMs by remember { mutableStateOf<Long?>(null) }
  var scrubStartMs by remember { mutableLongStateOf(0L) }

  val currentSelectedSource by rememberUpdatedState(selectedSource)
  val textureViewRef = remember { mutableStateOf<TextureView?>(null) }

  // Keep screen always on while VideoPlayerScreen is open
  DisposableEffect(activity) {
    activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    onDispose {
      activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
  }

  // Enter landscape + immersive fullscreen while player is active
  DisposableEffect(isLandscape) {
    if (activity != null) {
      activity.requestedOrientation =
        if (isLandscape) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
      val controller = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
      controller.systemBarsBehavior =
        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
      controller.hide(WindowInsetsCompat.Type.systemBars())
    }
    onDispose {
      if (activity != null) {
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        val controller = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        controller.show(WindowInsetsCompat.Type.systemBars())
      }
    }
  }

  // Build ExoPlayer keyed by decoderMode so user can switch HW / HW+ / SW seamlessly
  val exoPlayerPair =
    remember(settings.decoderMode) {
      val renderersFactory =
        DefaultRenderersFactory(context).apply {
          when (settings.decoderMode) {
            DecoderMode.HW -> setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF)
            DecoderMode.HW_PLUS -> setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
            DecoderMode.SW -> {
              setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
              setMediaCodecSelector { mimeType, requiresSecureDecoder, requiresTunnelingDecoder ->
                val all =
                  MediaCodecSelector.DEFAULT.getDecoderInfos(
                    mimeType,
                    requiresSecureDecoder,
                    requiresTunnelingDecoder,
                  )
                val sw = all.filter { isSoftwareCodec(it) }
                sw.ifEmpty { all }
              }
            }
          }
        }

      val httpFactory =
        OkHttpDataSource.Factory(okHttpClient)
          .setUserAgent(WebViewHtmlFetcher.DESKTOP_USER_AGENT)

      val loadControl =
        DefaultLoadControl.Builder()
          .setBufferDurationsMs(12_000, 40_000, 500, 1_000)
          .setPrioritizeTimeOverSizeThresholds(true)
          .build()

      val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)

      Pair(
        ExoPlayer.Builder(context, renderersFactory)
          .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
          .setLoadControl(loadControl)
          .build()
          .apply {
            trackSelectionParameters =
              trackSelectionParameters
                .buildUpon()
                .setPreferredTextLanguage("ind")
                .setSelectUndeterminedTextLanguage(true)
                .build()
          },
        httpFactory,
      )
    }

  val exoPlayer = remember(settings.decoderMode) { exoPlayerPair.first }
  val httpDataSourceFactory = remember(settings.decoderMode) { exoPlayerPair.second }

  DisposableEffect(exoPlayer) {
    val listener =
      object : Player.Listener {
        override fun onIsPlayingChanged(playing: Boolean) {
          isPlaying = playing
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
          isBuffering = playbackState == Player.STATE_BUFFERING
          if (playbackState == Player.STATE_READY) {
            totalDurationMs = exoPlayer.duration.coerceAtLeast(0L)
          }
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
          if (videoSize.width > 0 && videoSize.height > 0) {
            val ratio = (videoSize.width.toFloat() * videoSize.pixelWidthHeightRatio) / videoSize.height.toFloat()
            if (ratio in 0.4f..3.5f) {
              videoAspectRatio = ratio
            }
          }
        }

        override fun onCues(cueGroup: CueGroup) {
          subtitleCues = cueGroup.cues
        }

        override fun onPlayerError(error: PlaybackException) {
          isBuffering = false
          val isNetError = isNetworkPlaybackError(error)
          val failedSrc = currentSelectedSource
          if (failedSrc != null) {
            onPlayerSourceError(failedSrc, isNetError)
          } else {
            statusToastMessage =
              if (isNetError) "Tidak ada koneksi internet. Periksa jaringan Anda."
              else "Gagal memutar video."
          }
        }
      }
    exoPlayer.addListener(listener)
    onDispose {
      onPersistProgress(exoPlayer.currentPosition, exoPlayer.duration)
      exoPlayer.removeListener(listener)
      exoPlayer.release()
    }
  }

  // Surface ViewModel server switch errors cleanly as toast
  LaunchedEffect(switchErrorMessage) {
    if (!switchErrorMessage.isNullOrBlank()) {
      statusToastMessage = switchErrorMessage
      onClearSwitchError()
    }
  }

  // Load selected stream URL into ExoPlayer with Referer & Cookie headers
  LaunchedEffect(selectedSource, exoPlayer) {
    val src = selectedSource
    val savedSeekMs = maxOf(exoPlayer.currentPosition, currentPositionMs, resumePositionMs)
    if (src == null) {
      useWebEmbedFallback = false
      exoPlayer.playWhenReady = false
      exoPlayer.pause()
      exoPlayer.stop()
      exoPlayer.clearMediaItems()
      isBuffering = false
      return@LaunchedEffect
    }
    if (!src.isDirectStream) {
      // Stop ExoPlayer audio immediately so background sound never leaks behind WebView
      exoPlayer.playWhenReady = false
      exoPlayer.pause()
      exoPlayer.stop()
      exoPlayer.clearMediaItems()
      isBuffering = false
      useWebEmbedFallback = true
      return@LaunchedEffect
    }
    useWebEmbedFallback = false
    val headers = src.headers.toMutableMap()
    val cookie =
      runCatching { android.webkit.CookieManager.getInstance().getCookie(src.streamUrl) }.getOrNull()
    if (!cookie.isNullOrBlank()) {
      headers["Cookie"] = cookie
    }
    httpDataSourceFactory.setDefaultRequestProperties(headers)

    exoPlayer.setMediaItem(MediaItem.fromUri(src.streamUrl), savedSeekMs.coerceAtLeast(0L))
    exoPlayer.prepare()
    exoPlayer.playWhenReady = true
  }

  // Apply playback parameters, mute, boost, loop, and Smart Enhance hardware shader
  LaunchedEffect(settings, textureViewRef.value) {
    exoPlayer.playbackParameters = PlaybackParameters(settings.playbackSpeed)
    exoPlayer.volume =
      when {
        settings.isMuted -> 0f
        settings.volumeBoost -> 1.5f
        else -> 1f
      }
    exoPlayer.repeatMode =
      if (settings.isLooping) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF

    textureViewRef.value?.let { tv ->
      SmartEnhanceRenderHelper.applyToTextureView(
        textureView = tv,
        config = settings.smartEnhance,
        nightMode = settings.nightMode,
      )
    }
  }

  // Periodic playback progress, A-B Repeat, and watch history saving
  LaunchedEffect(exoPlayer, settings.abRepeatStartMs, settings.abRepeatEndMs) {
    var tick = 0
    while (true) {
      currentPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
      val dur = exoPlayer.duration
      if (dur > 0) totalDurationMs = dur

      val abStart = settings.abRepeatStartMs
      val abEnd = settings.abRepeatEndMs
      if (abStart != null && abEnd != null && currentPositionMs >= abEnd) {
        exoPlayer.seekTo(abStart)
      }

      tick++
      if (tick % 10 == 0 && totalDurationMs > 0L) {
        onPersistProgress(currentPositionMs, totalDurationMs)
      }
      delay(500L)
    }
  }

  // Auto-hide controls after 4 seconds
  LaunchedEffect(showControls, isPlaying, showRightMenu, showDecoderDialog, showDisplayDialog, showSubtitleFontDialog, scrubTargetMs) {
    if (showControls && isPlaying && !showRightMenu && !showDecoderDialog && !showDisplayDialog && !showSubtitleFontDialog && scrubTargetMs == null) {
      delay(4000L)
      showControls = false
    }
  }

  // Auto-dismiss Smart Enhance toast
  LaunchedEffect(enhanceAnimTrigger) {
    if (enhanceAnimTrigger > 0) {
      showEnhanceToast = true
      delay(2200L)
      showEnhanceToast = false
    }
  }

  // Auto-dismiss generic status toast
  LaunchedEffect(statusToastMessage) {
    if (statusToastMessage != null) {
      delay(2000L)
      statusToastMessage = null
    }
  }

  // Sleep Timer countdown
  LaunchedEffect(settings.sleepTimerMinutes) {
    val mins = settings.sleepTimerMinutes ?: return@LaunchedEffect
    delay(mins * 60_000L)
    exoPlayer.pause()
    onSetSleepTimer(null)
    statusToastMessage = "Sleep Timer selesai — video dijeda."
  }

  BackHandler {
    onPersistProgress(exoPlayer.currentPosition, exoPlayer.duration)
    onExit()
  }

  val streamResult = (streamState as? UiState.Success)?.data

  Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
    when {
      streamState is UiState.Loading -> {
        CircularProgressIndicator(color = KuramaGreen, modifier = Modifier.align(Alignment.Center))
      }

      streamState is UiState.Error -> {
        Column(
          modifier = Modifier.align(Alignment.Center).padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(text = streamState.message, color = Color.White.copy(alpha = 0.85f))
          Spacer(modifier = Modifier.height(14.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
              onClick = onRetry,
              colors = ButtonDefaults.buttonColors(containerColor = KuramaGreen, contentColor = Color.Black),
            ) { Text("Coba Lagi", fontWeight = FontWeight.Bold) }
            if (streamState.targetUrl.isNotBlank()) {
              OutlinedButton(onClick = { onOpenBrowserVerify(streamState.targetUrl) }) {
                Text("Verifikasi Browser", color = KuramaGold)
              }
            }
          }
        }
      }

      useWebEmbedFallback && selectedSource != null -> {
        EmbedWebViewPlayer(
          url = selectedSource.streamUrl,
          referer = streamResult?.watchPageUrl.orEmpty(),
          onDirectMediaSniffed = { directUrl ->
            useWebEmbedFallback = false
            onSelectSource(
              selectedSource.copy(
                serverName = "${selectedSource.serverName} (Native)",
                streamUrl = directUrl,
                isDirectStream = true,
              ),
            )
          },
          modifier = Modifier.fillMaxSize(),
        )
      }

      else -> {
        // Native TextureView ExoPlayer sized to exact video aspect ratio (prevents horizontal edge smearing)
        BoxWithConstraints(
          modifier = Modifier.fillMaxSize().clipToBounds(),
          contentAlignment = Alignment.Center,
        ) {
          val containerRatio =
            if (maxHeight.value > 0f) maxWidth.value / maxHeight.value else 16f / 9f

          val sizeModifier =
            when (settings.aspectRatio) {
              AspectRatioMode.STRETCH -> Modifier.fillMaxSize()
              AspectRatioMode.FILL -> {
                if (containerRatio > videoAspectRatio) {
                  Modifier.width(maxWidth).height(maxWidth / videoAspectRatio)
                } else {
                  Modifier.width(maxHeight * videoAspectRatio).height(maxHeight)
                }
              }
              AspectRatioMode.RATIO_16_9 -> {
                val target = 16f / 9f
                if (containerRatio > target) Modifier.width(maxHeight * target).height(maxHeight)
                else Modifier.width(maxWidth).height(maxWidth / target)
              }
              AspectRatioMode.RATIO_4_3 -> {
                val target = 4f / 3f
                if (containerRatio > target) Modifier.width(maxHeight * target).height(maxHeight)
                else Modifier.width(maxWidth).height(maxWidth / target)
              }
              AspectRatioMode.FIT -> {
                if (containerRatio > videoAspectRatio) {
                  Modifier.width(maxHeight * videoAspectRatio).height(maxHeight)
                } else {
                  Modifier.width(maxWidth).height(maxWidth / videoAspectRatio)
                }
              }
            }

          AndroidView(
            factory = { ctx ->
              val tv =
                TextureView(ctx).apply {
                  keepScreenOn = true
                  clipToOutline = true
                  layoutParams =
                    FrameLayout.LayoutParams(
                      ViewGroup.LayoutParams.MATCH_PARENT,
                      ViewGroup.LayoutParams.MATCH_PARENT,
                      Gravity.CENTER,
                    )
                  exoPlayer.setVideoTextureView(this)
                  textureViewRef.value = this
                  SmartEnhanceRenderHelper.applyToTextureView(
                    textureView = this,
                    config = settings.smartEnhance,
                    nightMode = settings.nightMode,
                  )
                }
              FrameLayout(ctx).apply {
                keepScreenOn = true
                clipChildren = true
                clipToPadding = true
                clipToOutline = true
                setBackgroundColor(android.graphics.Color.BLACK)
                addView(tv)
              }
            },
            update = { container ->
              val tv = container.getChildAt(0) as? TextureView ?: return@AndroidView
              if (textureViewRef.value !== tv) {
                exoPlayer.setVideoTextureView(tv)
                textureViewRef.value = tv
              }
              SmartEnhanceRenderHelper.applyToTextureView(
                textureView = tv,
                config = settings.smartEnhance,
                nightMode = settings.nightMode,
              )
            },
            modifier =
              sizeModifier.graphicsLayer {
                scaleX = if (settings.isMirrored) -1f else 1f
                scaleY = if (settings.isVerticalFlipped) -1f else 1f
              },
          )

          // MKV Softsub subtitle overlay: transparent background, rounded bold default or custom external font, always at bottom
          if (subtitleCues.isNotEmpty()) {
            MkvBottomSubtitleOverlay(
              cues = subtitleCues,
              fontPreset = settings.subtitleFontPreset,
              customFontPath = settings.customSubtitleFontPath,
              fontScale = settings.subtitleFontScale,
              outlineThickness = settings.subtitleOutlineThickness,
              bottomPaddingDp = settings.subtitleBottomPaddingDp,
              modifier = sizeModifier,
            )
          }
        }
      }
    }

    // Gesture Capture Overlay (Tap, Double Tap Seek, Horizontal Seek Scrub, Brightness/Volume Drag)
    if (!useWebEmbedFallback) {
      Box(
        modifier =
          Modifier.fillMaxSize()
            .pointerInput(settings.isLocked) {
              detectTapGestures(
                onTap = { showControls = !showControls },
                onDoubleTap = { offset ->
                  if (!settings.isLocked) {
                    val isRight = offset.x > size.width / 2f
                    val delta = if (isRight) 10_000L else -10_000L
                    val target = (exoPlayer.currentPosition + delta).coerceIn(0L, totalDurationMs.coerceAtLeast(1L))
                    exoPlayer.seekTo(target)
                    statusToastMessage = if (isRight) "+10 detik" else "-10 detik"
                  }
                },
              )
            }
            .pointerInput(settings.isLocked, totalDurationMs) {
              if (!settings.isLocked && totalDurationMs > 0L) {
                detectHorizontalDragGestures(
                  onDragStart = {
                    scrubStartMs = exoPlayer.currentPosition.coerceAtLeast(currentPositionMs)
                    scrubTargetMs = scrubStartMs
                  },
                  onDragEnd = {
                    scrubTargetMs?.let { target ->
                      currentPositionMs = target
                      exoPlayer.seekTo(target)
                    }
                    scrubTargetMs = null
                  },
                  onDragCancel = {
                    scrubTargetMs = null
                  },
                ) { _, dragAmount ->
                  val deltaMs = (dragAmount / size.width.coerceAtLeast(1) * 90_000f).toLong()
                  val next = ((scrubTargetMs ?: scrubStartMs) + deltaMs).coerceIn(0L, totalDurationMs)
                  scrubTargetMs = next
                }
              }
            }
            .pointerInput(settings.isLocked) {
              if (!settings.isLocked) {
                detectVerticalDragGestures(
                  onDragEnd = {
                    brightnessHud = -1f
                    volumeHud = -1f
                  },
                  onDragCancel = {
                    brightnessHud = -1f
                    volumeHud = -1f
                  },
                ) { change, dragAmount ->
                  val isLeft = change.position.x < size.width / 2f
                  val deltaPercent = -dragAmount / (size.height * 0.7f)
                  if (isLeft && activity != null) {
                    val lp = activity.window.attributes
                    val currentB = if (lp.screenBrightness < 0f) 0.5f else lp.screenBrightness
                    val nextB = (currentB + deltaPercent).coerceIn(0.05f, 1f)
                    lp.screenBrightness = nextB
                    activity.window.attributes = lp
                    brightnessHud = nextB
                  } else if (!isLeft) {
                    val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                    val curVol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
                    val step = if (deltaPercent > 0.03f) 1 else if (deltaPercent < -0.03f) -1 else 0
                    if (step != 0) {
                      val nextVol = (curVol + step).coerceIn(0, maxVol)
                      am.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
                      volumeHud = nextVol.toFloat() / maxVol.toFloat()
                    }
                  }
                }
              }
            },
      )
    }

    // Smart Enhance Visual Burst, Split Wipe & Pill Toast (exact match to video)
    SmartEnhanceOverlayAnimation(
      triggerId = enhanceAnimTrigger,
      enabled = settings.smartEnhance.enabled,
      modeLabel = settings.smartEnhance.mode.label,
      showToast = showEnhanceToast,
      splitCompareActive = settings.smartEnhance.splitCompare,
    )

    // Centered Scrubbing Timestamp + Delta Overlay (matches reference player)
    scrubTargetMs?.let { targetMs ->
      val deltaMs = targetMs - scrubStartMs
      val sign = if (deltaMs >= 0L) "+" else "-"
      Column(
        modifier = Modifier.align(Alignment.Center),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = formatDuration(targetMs),
          color = Color.White,
          fontSize = 46.sp,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "[$sign${formatDuration(abs(deltaMs))}]",
          color = Color.White.copy(alpha = 0.92f),
          fontSize = 20.sp,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }

    // Brightness / Volume Drag HUD
    if ((brightnessHud >= 0f || volumeHud >= 0f) && scrubTargetMs == null) {
      Surface(
        color = Color(0xCC181B22),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.align(Alignment.Center),
      ) {
        Text(
          text =
            if (brightnessHud >= 0f) "Kecerahan ${(brightnessHud * 100).toInt()}%"
            else "Volume ${(volumeHud * 100).toInt()}%",
          color = Color.White,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )
      }
    }

    // Generic Status Toast
    if (statusToastMessage != null && !showEnhanceToast && scrubTargetMs == null) {
      Surface(
        color = Color(0xCC1C2029),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.align(Alignment.Center).padding(top = 86.dp),
      ) {
        Text(
          text = statusToastMessage.orEmpty(),
          color = Color.White,
          fontSize = 13.sp,
          fontWeight = FontWeight.Medium,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
      }
    }

    if (isResolvingSource) {
      Surface(
        color = Color(0xCC181B22),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.align(Alignment.Center),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CircularProgressIndicator(color = KuramaPlayerBlue, modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
          Text("Menghubungkan server video...", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
      }
    } else if (isBuffering && streamState is UiState.Success && !useWebEmbedFallback && selectedSource != null) {
      CircularProgressIndicator(
        color = KuramaPlayerBlue,
        modifier = Modifier.align(Alignment.Center).size(42.dp),
      )
    }

    // Locked Mode Overlay (only shows small lock icon when tapped)
    if (settings.isLocked) {
      AnimatedVisibility(
        visible = showControls,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.BottomStart).padding(20.dp),
      ) {
        IconButton(
          onClick = onToggleLock,
          modifier =
            Modifier.size(48.dp)
              .clip(CircleShape)
              .background(Color.Black.copy(alpha = 0.6f))
              .testTag("player_unlock_button"),
        ) {
          Icon(Icons.Rounded.Lock, contentDescription = "Buka Kunci", tint = KuramaPlayerBlue)
        }
      }
    } else if (useWebEmbedFallback) {
      Row(
        modifier =
          Modifier.align(Alignment.TopCenter)
            .fillMaxWidth()
            .background(
              Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent)),
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          IconButton(onClick = onExit) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = Color.White)
          }
          Text(
            text = streamResult?.let { "${it.episodeLabel} • ${it.animeTitle}" } ?: "Web Player",
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Box(
          modifier =
            Modifier.clip(RoundedCornerShape(8.dp))
              .background(KuramaPlayerBlue.copy(alpha = 0.85f))
              .clickable { showServerDialog = true }
              .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
          Text("Ganti Server", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
      }
    } else {
      // Full MX-style Player Controls HUD (exact match to reference video)
      AnimatedVisibility(
        visible = showControls,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.fillMaxSize(),
      ) {
        Box(modifier = Modifier.fillMaxSize()) {
          // Top Scrim + Top Bar + Upper-Left Quick Actions (100% MX-style reference)
          Column(
            modifier =
              Modifier.align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                  Brush.verticalGradient(
                    listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent),
                  ),
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(
                  onClick = {
                    onPersistProgress(exoPlayer.currentPosition, exoPlayer.duration)
                    onExit()
                  },
                  modifier = Modifier.testTag("player_back_button"),
                ) {
                  Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali",
                    tint = Color.White,
                  )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text =
                    streamResult?.let { "${it.episodeLabel} • ${it.animeTitle}" } ?: "Memuat...",
                  color = Color.White,
                  fontWeight = FontWeight.Medium,
                  fontSize = 16.sp,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              // Right Top Icons (exact order): PiP, Audio, ScreenRotation, HW+ text, 3-Dot More
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(onClick = {
                  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null) {
                    val params = PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build()
                    activity.enterPictureInPictureMode(params)
                  }
                }) {
                  Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "PiP", tint = Color.White, modifier = Modifier.size(21.dp))
                }
                IconButton(onClick = onToggleMute) {
                  Icon(
                    imageVector =
                      if (settings.isMuted) Icons.AutoMirrored.Rounded.VolumeOff
                      else Icons.Rounded.MusicNote,
                    contentDescription = "Audio",
                    tint = Color.White,
                    modifier = Modifier.size(21.dp),
                  )
                }
                IconButton(onClick = { isLandscape = !isLandscape }) {
                  Icon(Icons.Rounded.ScreenRotation, contentDescription = "Putar Layar", tint = Color.White, modifier = Modifier.size(21.dp))
                }
                Box(
                  modifier =
                    Modifier.clip(RoundedCornerShape(6.dp))
                      .clickable { showDecoderDialog = true }
                      .padding(horizontal = 10.dp, vertical = 10.dp)
                      .testTag("player_decoder_pill"),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = settings.decoderMode.badgeLabel,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                  )
                }
                IconButton(
                  onClick = { showRightMenu = true },
                  modifier = Modifier.testTag("player_more_button"),
                ) {
                  Icon(Icons.Rounded.MoreVert, contentDescription = "Menu Lainnya", tint = Color.White)
                }
              }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Row 2: Clean Quick Tools (Equalizer, 1X, Aspect, Bg Play, Smart Enhance circle, Expand >)
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .padding(start = 6.dp)
                  .horizontalScroll(rememberScrollState()),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              QuickRoundIconButton(
                icon = Icons.Rounded.Tune,
                label = "Edit Warna",
                onClick = { showDisplayDialog = true },
                testTag = "quick_display_button",
              )

              // 1X Speed Text Action
              Box(
                modifier =
                  Modifier.size(34.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.42f))
                    .clickable {
                      val next = onCycleSpeed()
                      statusToastMessage = "Kecepatan: ${next}X"
                    }
                    .testTag("quick_speed_button"),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = if (settings.playbackSpeed == 1.0f) "1X" else "${settings.playbackSpeed}X",
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                  fontSize = 11.sp,
                )
              }

              QuickRoundIconButton(
                icon = Icons.Rounded.AspectRatio,
                label = "Aspect",
                onClick = {
                  val next = onCycleAspectRatio()
                  statusToastMessage = "Rasio: ${next.label}"
                },
              )

              QuickRoundIconButton(
                icon = Icons.Rounded.Headphones,
                label = "Bg Play",
                active = settings.backgroundPlay,
                onClick = {
                  onToggleBackgroundPlay()
                  statusToastMessage =
                    if (!settings.backgroundPlay) "Background Play aktif" else "Background Play nonaktif"
                },
              )

              // Clean Smart Enhance circle (tap: toggle + burst animation; long press: Edit dialog)
              Box(
                modifier =
                  Modifier.size(34.dp)
                    .clip(CircleShape)
                    .background(
                      if (settings.smartEnhance.enabled) KuramaEnhanceViolet.copy(alpha = 0.35f)
                      else Color.Black.copy(alpha = 0.42f),
                    )
                    .then(
                      if (settings.smartEnhance.enabled) {
                        Modifier.border(1.8.dp, KuramaEnhanceViolet, CircleShape)
                      } else Modifier,
                    )
                    .combinedClickable(
                      onClick = {
                        onToggleSmartEnhance()
                        enhanceAnimTrigger++
                      },
                      onLongClick = { showDisplayDialog = true },
                    )
                    .testTag("quick_smart_enhance_button"),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.AutoAwesome,
                  contentDescription = "Smart Enhance",
                  tint = Color.White,
                  modifier = Modifier.size(18.dp),
                )
              }

              if (showExpandedQuickTools) {
                // Server & Quality selector inside expanded tools
                Box(
                  modifier =
                    Modifier.clip(RoundedCornerShape(18.dp))
                      .background(Color.Black.copy(alpha = 0.55f))
                      .border(1.dp, KuramaPlayerBlue.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                      .clickable { showServerDialog = true }
                      .padding(horizontal = 10.dp, vertical = 7.dp)
                      .testTag("quick_server_chip"),
                ) {
                  val q = selectedSource?.quality ?: "720p"
                  val sub = selectedSource?.subType?.takeIf { it.isNotBlank() && it != "Stream" }
                  Text(
                    text = if (sub != null) "Server • $q ($sub)" else "Server • $q",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                  )
                }

                QuickRoundIconButton(
                  icon = Icons.Rounded.ClosedCaption,
                  label = "Subtitle / Server",
                  onClick = { showServerDialog = true },
                )
                QuickRoundIconButton(
                  icon =
                    if (settings.isMuted) Icons.AutoMirrored.Rounded.VolumeOff
                    else Icons.AutoMirrored.Rounded.VolumeUp,
                  label = "Mute",
                  active = settings.isMuted,
                  onClick = onToggleMute,
                )
                QuickRoundIconButton(
                  icon = Icons.Rounded.Bedtime,
                  label = "Sleep",
                  active = settings.sleepTimerMinutes != null,
                  onClick = {
                    val next =
                      when (settings.sleepTimerMinutes) {
                        null -> 15
                        15 -> 30
                        30 -> 60
                        else -> null
                      }
                    onSetSleepTimer(next)
                    statusToastMessage = next?.let { "Sleep Timer: $it menit" } ?: "Sleep Timer mati"
                  },
                )
                QuickRoundIconButton(
                  icon = Icons.Rounded.RepeatOne,
                  label = "A-B",
                  active = settings.abRepeatStartMs != null,
                  onClick = {
                    onToggleAbRepeat(currentPositionMs)
                    statusToastMessage =
                      when {
                        settings.abRepeatStartMs == null -> "Titik A ditandai"
                        settings.abRepeatEndMs == null -> "A-B Repeat aktif"
                        else -> "A-B Repeat dimatikan"
                      }
                  },
                )
                QuickRoundIconButton(
                  icon = Icons.Rounded.Flip,
                  label = "Mirror",
                  active = settings.isMirrored,
                  onClick = onToggleMirror,
                )
                QuickRoundIconButton(
                  icon = Icons.Rounded.NightsStay,
                  label = "Night",
                  active = settings.nightMode,
                  onClick = onToggleNightMode,
                )
                QuickRoundIconButton(
                  icon = Icons.Rounded.Repeat,
                  label = "Loop",
                  active = settings.isLooping,
                  onClick = onToggleLoop,
                )
                QuickRoundIconButton(
                  icon = Icons.Rounded.CameraAlt,
                  label = "Screenshot",
                  onClick = {
                    val bmp = textureViewRef.value?.bitmap
                    if (bmp != null) {
                      saveBitmapScreenshot(context, bmp)
                      statusToastMessage = "Screenshot tersimpan ke Galeri!"
                    } else {
                      statusToastMessage = "Gagal mengambil screenshot."
                    }
                  },
                )
              }

              // Expand / Collapse Chevron ">"
              Box(
                modifier =
                  Modifier.size(28.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.42f))
                    .clickable { showExpandedQuickTools = !showExpandedQuickTools }
                    .testTag("quick_tools_expand_button"),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.ChevronRight,
                  contentDescription = "Alat Lainnya",
                  tint = Color.White,
                  modifier =
                    Modifier.size(18.dp).graphicsLayer {
                      rotationZ = if (showExpandedQuickTools) 180f else 0f
                    },
                )
              }
            }
          }

          // Bottom Scrim + Slim Sky-Blue Seekbar + Dead-Centered Transport Controls
          Column(
            modifier =
              Modifier.align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                  Brush.verticalGradient(
                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.80f)),
                  ),
                )
                .padding(horizontal = 16.dp, vertical = 10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              val displayPosMs = scrubTargetMs ?: currentPositionMs
              Text(
                text = formatDuration(displayPosMs),
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
              )
              CompactPlayerSeekbar(
                progress =
                  if (totalDurationMs > 0) (displayPosMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)
                  else 0f,
                enabled = totalDurationMs > 0 && !settings.isLocked,
                onSeekStart = {
                  scrubStartMs = currentPositionMs
                },
                onSeekChange = { fraction ->
                  if (totalDurationMs > 0) {
                    val target = (fraction * totalDurationMs).toLong()
                    scrubTargetMs = target
                    currentPositionMs = target
                  }
                },
                onSeekEnd = {
                  scrubTargetMs?.let { target ->
                    exoPlayer.seekTo(target)
                    currentPositionMs = target
                  }
                  scrubTargetMs = null
                },
                modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
              )
              Text(
                text = formatDuration(totalDurationMs),
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              IconButton(
                onClick = onToggleLock,
                modifier = Modifier.testTag("player_lock_button"),
              ) {
                Icon(Icons.Rounded.LockOpen, contentDescription = "Kunci Layar", tint = Color.White)
              }

              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(26.dp),
              ) {
                IconButton(
                  enabled = streamResult?.prevEpisodeUrl != null,
                  onClick = {
                    val prev = streamResult?.prevEpisodeUrl ?: return@IconButton
                    onNavigateEpisode(prev, (streamResult.episodeNumber - 1).coerceAtLeast(1))
                  },
                ) {
                  Icon(
                    Icons.Rounded.SkipPrevious,
                    contentDescription = "Episode Sebelumnya",
                    tint = if (streamResult?.prevEpisodeUrl != null) Color.White else Color.White.copy(alpha = 0.35f),
                    modifier = Modifier.size(30.dp),
                  )
                }

                IconButton(
                  onClick = {
                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                  },
                  modifier = Modifier.size(48.dp).testTag("player_play_pause_button"),
                ) {
                  Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Jeda" else "Putar",
                    tint = Color.White,
                    modifier = Modifier.size(38.dp),
                  )
                }

                IconButton(
                  enabled = streamResult?.nextEpisodeUrl != null,
                  onClick = {
                    val next = streamResult?.nextEpisodeUrl ?: return@IconButton
                    onNavigateEpisode(next, streamResult.episodeNumber + 1)
                  },
                ) {
                  Icon(
                    Icons.Rounded.SkipNext,
                    contentDescription = "Episode Selanjutnya",
                    tint = if (streamResult?.nextEpisodeUrl != null) Color.White else Color.White.copy(alpha = 0.35f),
                    modifier = Modifier.size(30.dp),
                  )
                }
              }

              // Balances LockOpen on the left so transport buttons stay dead-centered
              Spacer(modifier = Modifier.width(48.dp))
            }
          }
        }
      }
    }

    // Dialogs & Right-Side Settings Drawer
    if (showDecoderDialog) {
      DecoderSelectorDialog(
        currentMode = settings.decoderMode,
        onSelect = onSelectDecoder,
        onDismiss = { showDecoderDialog = false },
      )
    }

    if (showDisplayDialog) {
      DisplayTuningDialog(
        settings = settings,
        onSelectEnhanceMode = onSelectEnhanceMode,
        onUpdateSmartEnhance = onUpdateSmartEnhance,
        onToggleNightMode = onToggleNightMode,
        onToggleVolumeBoost = onToggleVolumeBoost,
        onDismiss = { showDisplayDialog = false },
      )
    }

    if (showServerDialog && streamResult != null) {
      ServerSelectorDialog(
        sources = streamResult.sources,
        selectedSource = selectedSource,
        onSelectSource = {
          showServerDialog = false
          onSelectSource(it)
        },
        onOpenWebFallback = {
          showServerDialog = false
          useWebEmbedFallback = true
        },
        onDismiss = { showServerDialog = false },
      )
    }

    if (showSubtitleFontDialog) {
      SubtitleFontSelectorDialog(
        currentPreset = settings.subtitleFontPreset,
        customFontPath = settings.customSubtitleFontPath,
        customFontName = settings.customSubtitleFontName,
        fontScale = settings.subtitleFontScale,
        outlineThickness = settings.subtitleOutlineThickness,
        bottomPaddingDp = settings.subtitleBottomPaddingDp,
        accentColor = KuramaPlayerBlue,
        onSelectPreset = onSelectSubtitleFontPreset,
        onImportExternalFont = onImportExternalSubtitleFont,
        onUpdateAppearance = onUpdateSubtitleAppearance,
        onDismiss = { showSubtitleFontDialog = false },
      )
    }

    PlayerRightSideMenu(
      visible = showRightMenu,
      settings = settings,
      currentQualityLabel =
        selectedSource?.let { src ->
          val sub = src.subType.takeIf { it.isNotBlank() }
          if (sub != null) "${src.quality} • $sub" else "${src.quality} • ${src.serverName}"
        } ?: "720p",
      onDismiss = { showRightMenu = false },
      onCycleAspectRatio = {
        val next = onCycleAspectRatio()
        statusToastMessage = "Rasio: ${next.label}"
      },
      onOpenDisplaySettings = {
        showRightMenu = false
        showDisplayDialog = true
      },
      onOpenServerDialog = {
        showRightMenu = false
        showServerDialog = true
      },
      onOpenSubtitleFontDialog = {
        showRightMenu = false
        showSubtitleFontDialog = true
      },
      onToggleSmartEnhance = {
        onToggleSmartEnhance()
        enhanceAnimTrigger++
      },
      onToggleRotation = { isLandscape = !isLandscape },
      onToggleBackgroundPlay = onToggleBackgroundPlay,
      onToggleMirror = onToggleMirror,
      onCycleSleepTimer = {
        val next =
          when (settings.sleepTimerMinutes) {
            null -> 15
            15 -> 30
            30 -> 60
            else -> null
          }
        onSetSleepTimer(next)
      },
      onCycleSpeed = {
        val next = onCycleSpeed()
        statusToastMessage = "Kecepatan: ${next}X"
      },
    )
  }
}

@Composable
private fun CompactPlayerSeekbar(
  progress: Float,
  enabled: Boolean,
  onSeekStart: () -> Unit,
  onSeekChange: (Float) -> Unit,
  onSeekEnd: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isDragging by remember { mutableStateOf(false) }
  val currentEnabled by rememberUpdatedState(enabled)
  val currentOnSeekStart by rememberUpdatedState(onSeekStart)
  val currentOnSeekChange by rememberUpdatedState(onSeekChange)
  val currentOnSeekEnd by rememberUpdatedState(onSeekEnd)

  Box(
    modifier =
      modifier
        .height(28.dp)
        .pointerInput(Unit) {
          detectTapGestures { offset ->
            if (!currentEnabled || size.width <= 0) return@detectTapGestures
            val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
            currentOnSeekStart()
            currentOnSeekChange(fraction)
            currentOnSeekEnd()
          }
        }
        .pointerInput(Unit) {
          detectHorizontalDragGestures(
            onDragStart = { offset ->
              if (!currentEnabled || size.width <= 0) return@detectHorizontalDragGestures
              isDragging = true
              currentOnSeekStart()
              val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
              currentOnSeekChange(fraction)
            },
            onDragEnd = {
              if (isDragging) {
                isDragging = false
                currentOnSeekEnd()
              }
            },
            onDragCancel = {
              if (isDragging) {
                isDragging = false
                currentOnSeekEnd()
              }
            },
            onHorizontalDrag = { change, _ ->
              if (!currentEnabled || size.width <= 0) return@detectHorizontalDragGestures
              change.consume()
              val fraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
              currentOnSeekChange(fraction)
            },
          )
        }
        .testTag("player_timeline_seekbar"),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxWidth().height(16.dp)) {
      val clamped = progress.coerceIn(0f, 1f)
      val thumbRadiusPx = if (isDragging) 7.dp.toPx() else 5.5.dp.toPx()
      val trackHeightPx = 3.dp.toPx()
      val usableWidth = (size.width - thumbRadiusPx * 2f).coerceAtLeast(1f)
      val startX = thumbRadiusPx
      val endX = size.width - thumbRadiusPx
      val thumbX = startX + clamped * usableWidth
      val centerY = size.height / 2f

      drawLine(
        color = Color.White.copy(alpha = 0.34f),
        start = Offset(startX, centerY),
        end = Offset(endX, centerY),
        strokeWidth = trackHeightPx,
        cap = StrokeCap.Butt,
      )
      if (thumbX > startX) {
        drawLine(
          color = KuramaPlayerBlue,
          start = Offset(startX, centerY),
          end = Offset(thumbX, centerY),
          strokeWidth = trackHeightPx,
          cap = StrokeCap.Butt,
        )
      }
      drawCircle(
        color = KuramaPlayerBlue,
        radius = thumbRadiusPx,
        center = Offset(thumbX, centerY),
      )
    }
  }
}

@Composable
private fun QuickRoundIconButton(
  icon: ImageVector,
  label: String,
  active: Boolean = false,
  onClick: () -> Unit,
  testTag: String? = null,
) {
  Box(
    modifier =
      Modifier.size(34.dp)
        .clip(CircleShape)
        .background(
          if (active) KuramaPlayerBlue.copy(alpha = 0.42f)
          else Color.Black.copy(alpha = 0.42f),
        )
        .clickable(onClick = onClick)
        .let { if (testTag != null) it.testTag(testTag) else it },
    contentAlignment = Alignment.Center,
  ) {
    Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(18.dp))
  }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun EmbedWebViewPlayer(
  url: String,
  referer: String,
  onDirectMediaSniffed: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var webViewRef by remember { mutableStateOf<WebView?>(null) }
  val currentOnDirectMediaSniffed by rememberUpdatedState(onDirectMediaSniffed)

  DisposableEffect(url) {
    onDispose {
      webViewRef?.let { wv ->
        runCatching {
          (wv.parent as? ViewGroup)?.removeView(wv)
          wv.stopLoading()
          wv.loadUrl("about:blank")
          wv.onPause()
          wv.removeAllViews()
          wv.destroy()
        }
      }
      webViewRef = null
    }
  }

  key(url) {
    AndroidView(
      factory = { ctx ->
        WebView(ctx).apply {
          keepScreenOn = true
          android.webkit.CookieManager.getInstance().setAcceptCookie(true)
          android.webkit.CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
          settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            mediaPlaybackRequiresUserGesture = false
            userAgentString = WebViewHtmlFetcher.DESKTOP_USER_AGENT
            cacheMode = WebSettings.LOAD_DEFAULT
          }
          setDownloadListener { downloadUrl, _, _, mimeType, _ ->
            if (downloadUrl.isNullOrBlank() || WebViewHtmlFetcher.isAdUrl(downloadUrl)) return@setDownloadListener
            val normalized =
              WebViewHtmlFetcher.extractPixeldrainDirectUrl(downloadUrl)
                ?: downloadUrl
            if (WebViewHtmlFetcher.isDirectMediaUrl(normalized) || mimeType.startsWith("video/", true)) {
              post { currentOnDirectMediaSniffed(normalized) }
            }
          }
          webViewClient =
            object : WebViewClient() {
              override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?,
              ): Boolean {
                val nextUrl = request?.url?.toString().orEmpty()
                if (nextUrl.isBlank() || WebViewHtmlFetcher.isAdUrl(nextUrl)) {
                  return true
                }
                val currentTagUrl = (view?.tag as? String).orEmpty()
                val isAlreadyPixeldrainPage =
                  currentTagUrl.contains("pixeldrain.com/u/", true) ||
                    currentTagUrl.contains("pixeldrain.com/d/", true)
                val isPixeldrainHotlink =
                  nextUrl.contains("/api/file/", true) || nextUrl.contains("/api/filesystem/", true)
                if (WebViewHtmlFetcher.isDirectMediaUrl(nextUrl) &&
                  !(isAlreadyPixeldrainPage && isPixeldrainHotlink)
                ) {
                  post { currentOnDirectMediaSniffed(nextUrl) }
                  return true
                }
                return false
              }

              override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?,
              ): WebResourceResponse? {
                val reqUrl = request?.url?.toString().orEmpty()
                if (WebViewHtmlFetcher.isAdUrl(reqUrl)) {
                  return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                }
                val currentTagUrl = (view?.tag as? String).orEmpty()
                val isAlreadyPixeldrainPage =
                  currentTagUrl.contains("pixeldrain.com/u/", true) ||
                    currentTagUrl.contains("pixeldrain.com/d/", true)
                val isPixeldrainHotlink =
                  reqUrl.contains("/api/file/", true) || reqUrl.contains("/api/filesystem/", true)
                if (WebViewHtmlFetcher.isDirectMediaUrl(reqUrl) &&
                  !(isAlreadyPixeldrainPage && isPixeldrainHotlink)
                ) {
                  post { currentOnDirectMediaSniffed(reqUrl) }
                }
                return super.shouldInterceptRequest(view, request)
              }

              override fun onPageFinished(view: WebView?, loadedUrl: String?) {
                super.onPageFinished(view, loadedUrl)
                view?.evaluateJavascript(
                  "(function(){try{window.open=function(u){if(u)location.href=u;return null;};document.querySelectorAll('a[target=\"_blank\"]').forEach(function(a){a.removeAttribute('target');});}catch(e){}})();",
                  null,
                )
              }

              override fun onRenderProcessGone(
                view: WebView?,
                detail: RenderProcessGoneDetail?,
              ): Boolean {
                webViewRef = null
                runCatching {
                  (view?.parent as? ViewGroup)?.removeView(view)
                  view?.destroy()
                }
                return true
              }
            }
          webViewRef = this
          tag = url
          loadUrl(url, if (referer.isNotBlank()) mapOf("Referer" to referer) else emptyMap())
        }
      },
      update = { wv ->
        if (wv.tag != url && url.startsWith("http")) {
          wv.tag = url
          wv.loadUrl(url, if (referer.isNotBlank()) mapOf("Referer" to referer) else emptyMap())
        }
      },
      modifier = modifier,
    )
  }
}

private enum class SubtitleZone {
  TOP_START,
  TOP_CENTER,
  TOP_END,
  CENTER_START,
  CENTER,
  CENTER_END,
  BOTTOM_START,
  BOTTOM_CENTER,
  BOTTOM_END,
}

private data class PositionedSubtitleCue(
  val text: String,
  val zone: SubtitleZone,
  val textAlign: TextAlign,
  val color: Color,
  val alpha: Float,
  val isItalic: Boolean,
  val isWatermark: Boolean,
)

@UnstableApi
@Composable
private fun MkvBottomSubtitleOverlay(
  cues: List<Cue>,
  fontPreset: SubtitleFontPreset,
  customFontPath: String,
  fontScale: Float = 1.0f,
  outlineThickness: Float = 0.085f,
  bottomPaddingDp: Float = 16f,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val subtitleTypeface =
    remember(fontPreset, customFontPath) {
      resolveSubtitleTypeface(context, fontPreset, customFontPath)
    }
  val subtitleFontFamily =
    remember(fontPreset, customFontPath, subtitleTypeface) {
      if (fontPreset == SubtitleFontPreset.VARELA_ROUND) {
        FontFamily(subtitleTypeface)
      } else {
        resolveSubtitleFontFamily(fontPreset, customFontPath)
      }
    }
  val positionedCues =
    remember(cues) {
      parsePositionedSubtitleCues(cues)
    }
  val bitmapCues =
    remember(cues) {
      cues.filter { it.bitmap != null }
    }

  BoxWithConstraints(modifier = modifier.testTag("mkv_subtitle_overlay")) {
    if (bitmapCues.isNotEmpty()) {
      AndroidView(
        factory = { ctx ->
          SubtitleView(ctx).apply {
            setApplyEmbeddedStyles(true)
            setApplyEmbeddedFontSizes(true)
            setFractionalTextSize((0.048f * fontScale).coerceIn(0.03f, 0.085f))
            setBottomPaddingFraction(0.055f)
          }
        },
        update = { sv ->
          sv.setFractionalTextSize((0.048f * fontScale).coerceIn(0.03f, 0.085f))
          sv.setStyle(
            CaptionStyleCompat(
              android.graphics.Color.WHITE,
              android.graphics.Color.TRANSPARENT,
              android.graphics.Color.TRANSPARENT,
              CaptionStyleCompat.EDGE_TYPE_OUTLINE,
              android.graphics.Color.BLACK,
              subtitleTypeface,
            ),
          )
          sv.setCues(bitmapCues)
        },
        modifier = Modifier.fillMaxSize(),
      )
    }

    if (positionedCues.isNotEmpty()) {
      val baseFontSizeSp = ((maxHeight.value * 0.047f) * fontScale).coerceIn(10f, 34f)
      val density = LocalDensity.current
      val bottomPad = bottomPaddingDp.dp.coerceIn(4.dp, (maxHeight * 0.28f).coerceAtLeast(6.dp))
      val topPad = (maxHeight * 0.032f).coerceIn(10.dp, 18.dp)
      val sidePad = (maxWidth * 0.045f).coerceIn(18.dp, 36.dp)
      val baseFontWeight =
        if (fontPreset == SubtitleFontPreset.EXTERNAL) FontWeight.Normal else FontWeight.Bold

      val groupedByZone = remember(positionedCues) { positionedCues.groupBy { it.zone } }

      groupedByZone.forEach { (zone, zoneCues) ->
        val boxAlignment =
          when (zone) {
            SubtitleZone.TOP_START -> Alignment.TopStart
            SubtitleZone.TOP_CENTER -> Alignment.TopCenter
            SubtitleZone.TOP_END -> Alignment.TopEnd
            SubtitleZone.CENTER_START -> Alignment.CenterStart
            SubtitleZone.CENTER -> Alignment.Center
            SubtitleZone.CENTER_END -> Alignment.CenterEnd
            SubtitleZone.BOTTOM_START -> Alignment.BottomStart
            SubtitleZone.BOTTOM_CENTER -> Alignment.BottomCenter
            SubtitleZone.BOTTOM_END -> Alignment.BottomEnd
          }
        val columnHorizontalAlignment =
          when (zone) {
            SubtitleZone.TOP_START, SubtitleZone.CENTER_START, SubtitleZone.BOTTOM_START -> Alignment.Start
            SubtitleZone.TOP_END, SubtitleZone.CENTER_END, SubtitleZone.BOTTOM_END -> Alignment.End
            else -> Alignment.CenterHorizontally
          }
        val zonePadding =
          when (zone) {
            SubtitleZone.TOP_START -> Modifier.padding(start = sidePad, end = sidePad, top = topPad)
            SubtitleZone.TOP_CENTER -> Modifier.padding(start = sidePad, end = sidePad, top = topPad)
            SubtitleZone.TOP_END -> Modifier.padding(start = sidePad, end = 16.dp, top = topPad)
            SubtitleZone.CENTER_START, SubtitleZone.CENTER, SubtitleZone.CENTER_END ->
              Modifier.padding(horizontal = sidePad, vertical = 12.dp)
            SubtitleZone.BOTTOM_START, SubtitleZone.BOTTOM_CENTER, SubtitleZone.BOTTOM_END ->
              Modifier.padding(start = sidePad, end = sidePad, bottom = bottomPad)
          }

        Column(
          modifier = Modifier.align(boxAlignment).then(zonePadding),
          horizontalAlignment = columnHorizontalAlignment,
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          zoneCues.forEach { cueItem ->
            val cueFontSizeSp =
              when {
                cueItem.isWatermark -> (baseFontSizeSp * 0.78f).coerceIn(11f, 15f)
                zone != SubtitleZone.BOTTOM_CENTER -> (baseFontSizeSp * 0.90f).coerceIn(10f, 30f)
                else -> baseFontSizeSp
              }
            val cueStyle =
              TextStyle(
                fontFamily = subtitleFontFamily,
                fontWeight =
                  if (cueItem.isWatermark) FontWeight.SemiBold else baseFontWeight,
                fontStyle = if (cueItem.isItalic) FontStyle.Italic else FontStyle.Normal,
                fontSize = cueFontSizeSp.sp,
                lineHeight = (cueFontSizeSp * 1.22f).sp,
                textAlign = cueItem.textAlign,
              )

            if (cueItem.isWatermark) {
              // Subtle top-right watermark matching clean desktop/mobile players
              Text(
                text = cueItem.text,
                style =
                  cueStyle.copy(
                    color = Color.White.copy(alpha = cueItem.alpha.coerceAtMost(0.24f)),
                    shadow =
                      Shadow(
                        color = Color.Black.copy(alpha = 0.28f),
                        offset = Offset(0f, 1f),
                        blurRadius = 2f,
                      ),
                  ),
              )
            } else {
              val strokeWidthPx = with(density) { (cueFontSizeSp * outlineThickness).sp.toPx() }
              Box(contentAlignment = Alignment.Center) {
                if (outlineThickness > 0.005f) {
                  Text(
                    text = cueItem.text,
                    style =
                      cueStyle.copy(
                        color = Color.Black.copy(alpha = cueItem.alpha),
                        drawStyle =
                          Stroke(
                            width = strokeWidthPx,
                            join = StrokeJoin.Round,
                            cap = StrokeCap.Round,
                          ),
                      ),
                  )
                }
                Text(
                  text = cueItem.text,
                  style =
                    cueStyle.copy(
                      color = cueItem.color.copy(alpha = cueItem.alpha),
                      shadow =
                        Shadow(
                          color = Color.Black.copy(alpha = 0.78f * cueItem.alpha),
                          offset = Offset(0f, 1.5f),
                          blurRadius = 2.5f,
                        ),
                    ),
                )
              }
            }
          }
        }
      }
    }
  }
}

private val WATERMARK_REGEX =
  Regex("^(kuramanime(\\.(ing|tv|com|net|id|org))?|t\\.me/kuramanime.*)$", RegexOption.IGNORE_CASE)

@UnstableApi
private fun parsePositionedSubtitleCues(cues: List<Cue>): List<PositionedSubtitleCue> {
  val seen = LinkedHashSet<Pair<SubtitleZone, String>>()
  val result = ArrayList<PositionedSubtitleCue>(cues.size)

  for (cue in cues) {
    if (cue.bitmap != null) continue
    val cleaned = cleanSubtitleCueText(cue.text) ?: continue
    val singleLineCheck = cleaned.replace("\n", " ").trim()
    val isWatermark = WATERMARK_REGEX.matches(singleLineCheck)

    val (spanColor, spanAlpha, isItalic) = extractCueStyleMetadata(cue.text)
    val zone = if (isWatermark) SubtitleZone.TOP_END else resolveCueZone(cue)
    val textAlign =
      when (zone) {
        SubtitleZone.TOP_START, SubtitleZone.CENTER_START, SubtitleZone.BOTTOM_START -> TextAlign.Start
        SubtitleZone.TOP_END, SubtitleZone.CENTER_END, SubtitleZone.BOTTOM_END -> TextAlign.End
        else -> TextAlign.Center
      }

    val key = zone to cleaned
    if (seen.add(key)) {
      val displayColor =
        if (zone == SubtitleZone.BOTTOM_CENTER || spanColor == Color.Black) {
          Color.White
        } else {
          spanColor
        }
      result.add(
        PositionedSubtitleCue(
          text = cleaned,
          zone = zone,
          textAlign = textAlign,
          color = displayColor,
          alpha = if (isWatermark) spanAlpha.coerceAtMost(0.24f) else spanAlpha,
          isItalic = isItalic,
          isWatermark = isWatermark,
        ),
      )
    }
  }
  return result
}

private data class CueStyleMetadata(
  val color: Color,
  val alpha: Float,
  val isItalic: Boolean,
)

private fun extractCueStyleMetadata(raw: CharSequence?): CueStyleMetadata {
  val spanned = raw as? Spanned ?: return CueStyleMetadata(Color.White, 1f, false)
  val colorSpans = spanned.getSpans(0, spanned.length, ForegroundColorSpan::class.java)
  val styleSpans = spanned.getSpans(0, spanned.length, StyleSpan::class.java)
  val isItalic = styleSpans.any { it.style == android.graphics.Typeface.ITALIC || it.style == android.graphics.Typeface.BOLD_ITALIC }
  val firstColorInt = colorSpans.firstOrNull()?.foregroundColor
  if (firstColorInt != null) {
    val alphaInt = android.graphics.Color.alpha(firstColorInt)
    val alphaFloat = (alphaInt / 255f).coerceIn(0.05f, 1f)
    val rgbColor = Color(
      red = android.graphics.Color.red(firstColorInt) / 255f,
      green = android.graphics.Color.green(firstColorInt) / 255f,
      blue = android.graphics.Color.blue(firstColorInt) / 255f,
      alpha = 1f,
    )
    return CueStyleMetadata(rgbColor, alphaFloat, isItalic)
  }
  return CueStyleMetadata(Color.White, 1f, isItalic)
}

@UnstableApi
private fun resolveCueZone(cue: Cue): SubtitleZone {
  val verticalBucket =
    when {
      cue.line != Cue.DIMEN_UNSET && cue.lineType == Cue.LINE_TYPE_FRACTION -> {
        when {
          cue.line < 0.36f -> 0 // Top
          cue.line <= 0.62f -> 1 // Middle
          else -> 2 // Bottom
        }
      }
      cue.line != Cue.DIMEN_UNSET && cue.lineType == Cue.LINE_TYPE_NUMBER -> {
        when {
          cue.line >= 0f && cue.line < 4f -> 0 // Top
          else -> 2 // Bottom
        }
      }
      cue.line == Cue.DIMEN_UNSET -> 2 // Default unpositioned standard subtitles to bottom
      cue.lineAnchor == Cue.ANCHOR_TYPE_START -> 0
      cue.lineAnchor == Cue.ANCHOR_TYPE_MIDDLE -> 1
      else -> 2
    }

  val horizontalBucket =
    when {
      cue.position != Cue.DIMEN_UNSET -> {
        when {
          cue.position < 0.34f -> 0 // Left
          cue.position > 0.66f -> 2 // Right
          else -> 1 // Center
        }
      }
      cue.positionAnchor == Cue.ANCHOR_TYPE_START -> 0
      cue.positionAnchor == Cue.ANCHOR_TYPE_END -> 2
      else -> 1
    }

  return when (verticalBucket) {
    0 ->
      when (horizontalBucket) {
        0 -> SubtitleZone.TOP_START
        2 -> SubtitleZone.TOP_END
        else -> SubtitleZone.TOP_CENTER
      }
    1 ->
      when (horizontalBucket) {
        0 -> SubtitleZone.CENTER_START
        2 -> SubtitleZone.CENTER_END
        else -> SubtitleZone.CENTER
      }
    else ->
      when (horizontalBucket) {
        0 -> SubtitleZone.BOTTOM_START
        2 -> SubtitleZone.BOTTOM_END
        else -> SubtitleZone.BOTTOM_CENTER
      }
  }
}

private fun cleanSubtitleCueText(raw: CharSequence?): String? {
  if (raw.isNullOrBlank()) return null
  val cleaned =
    raw.toString()
      .replace("\\N", "\n")
      .replace("\\n", "\n")
      .replace("\\h", " ")
      .replace(Regex("\\{[^}]*\\}"), "")
      .replace(Regex("[ \\t]+"), " ")
      .lines()
      .map { it.trim() }
      .filter { it.isNotBlank() }
      .joinToString("\n")
  return cleaned.takeIf { it.isNotBlank() }
}

private fun isNetworkPlaybackError(error: PlaybackException): Boolean {
  if (error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
    error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT
  ) {
    return true
  }
  var cur: Throwable? = error
  while (cur != null) {
    if (cur is UnknownHostException || cur is ConnectException || cur is SocketTimeoutException) {
      return true
    }
    cur = cur.cause
  }
  return false
}

private fun isSoftwareCodec(info: MediaCodecInfo): Boolean {
  val name = info.name.lowercase()
  return name.startsWith("c2.android.") ||
    name.startsWith("omx.google.") ||
    name.contains(".sw.") ||
    info.softwareOnly
}

private fun formatDuration(ms: Long): String {
  val totalSec = (ms / 1000L).coerceAtLeast(0L)
  val hours = totalSec / 3600L
  val mins = (totalSec % 3600L) / 60L
  val secs = totalSec % 60L
  return if (hours > 0) String.format("%d:%02d:%02d", hours, mins, secs)
  else String.format("%02d:%02d", mins, secs)
}

private fun saveBitmapScreenshot(context: Context, bitmap: Bitmap) {
  val filename = "kuramanime_${System.currentTimeMillis()}.png"
  runCatching {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val values =
        ContentValues().apply {
          put(MediaStore.Images.Media.DISPLAY_NAME, filename)
          put(MediaStore.Images.Media.MIME_TYPE, "image/png")
          put(
            MediaStore.Images.Media.RELATIVE_PATH,
            Environment.DIRECTORY_PICTURES + "/Kuramanime",
          )
        }
      val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
      if (uri != null) {
        context.contentResolver.openOutputStream(uri)?.use { out ->
          bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
      }
    } else {
      val dir = File(context.filesDir, "screenshots").apply { if (!exists()) mkdirs() }
      FileOutputStream(File(dir, filename)).use { out ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
      }
    }
  }
}
