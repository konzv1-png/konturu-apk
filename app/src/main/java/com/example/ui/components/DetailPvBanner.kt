package com.example.ui.components

import android.content.Context
import android.graphics.Matrix
import android.view.TextureView
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MergingMediaSource
import coil.compose.AsyncImage
import com.example.data.model.MalPromoVideo
import com.example.data.model.PvDirectStream
import com.example.data.remote.WebViewHtmlFetcher
import com.example.ui.theme.KuramaGold
import com.example.ui.theme.KuramaGreen
import kotlinx.coroutines.delay
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * Clean hardware-rendered TextureView container with center-crop Matrix transform.
 * Avoids parent LAYER_TYPE_HARDWARE / saveLayer so TextureView never renders black on MIUI/HyperOS.
 */
private class CenterCropVideoContainer(context: Context) : FrameLayout(context) {
  val textureView =
    TextureView(context).apply {
      layoutParams =
        LayoutParams(
          ViewGroup.LayoutParams.MATCH_PARENT,
          ViewGroup.LayoutParams.MATCH_PARENT,
        )
    }

  private var lastW = 0
  private var lastH = 0
  private var videoW = 16
  private var videoH = 9
  private var pixelAspect = 1f

  init {
    clipChildren = true
    clipToPadding = true
    addView(textureView)
    textureView.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
      applyCenterCropMatrix()
    }
  }

  fun updateVideoAspect(width: Int, height: Int, pixelWidthHeightRatio: Float) {
    if (width > 0 && height > 0) {
      videoW = width
      videoH = height
      pixelAspect = if (pixelWidthHeightRatio > 0f) pixelWidthHeightRatio else 1f
      applyCenterCropMatrix()
    }
  }

  private fun applyCenterCropMatrix() {
    val w = textureView.width.takeIf { it > 0 } ?: lastW
    val h = textureView.height.takeIf { it > 0 } ?: lastH
    if (w <= 0 || h <= 0 || videoW <= 0 || videoH <= 0) return
    val viewRatio = w.toFloat() / h.toFloat()
    val videoRatio = (videoW.toFloat() * pixelAspect) / videoH.toFloat()
    val scaleX: Float
    val scaleY: Float
    if (videoRatio > viewRatio) {
      scaleX = videoRatio / viewRatio
      scaleY = 1f
    } else {
      scaleX = 1f
      scaleY = viewRatio / videoRatio
    }
    val matrix = Matrix()
    matrix.setScale(scaleX, scaleY, w / 2f, h / 2f)
    textureView.setTransform(matrix)
  }

  override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
    super.onSizeChanged(w, h, oldw, oldh)
    lastW = w
    lastH = h
    applyCenterCropMatrix()
  }
}

fun computeDetailBannerFadeColor(palette: AnimeBackdropPalette): Color {
  val darkBase = Color(0xFF070A12)
  val tinted = lerp(darkBase, palette.dominant, 0.28f)
  return lerp(tinted, palette.secondary, 0.14f)
}

@OptIn(UnstableApi::class)
@Composable
fun DetailPvBanner(
  posterUrl: String,
  bannerFallbackUrl: String = "",
  animeTitle: String,
  promoVideos: List<MalPromoVideo>,
  pvStreams: List<PvDirectStream>,
  selectedPvIndex: Int,
  isResolvingPv: Boolean = false,
  isBookmarked: Boolean,
  backdropPalette: AnimeBackdropPalette = AnimeBackdropPalette(),
  bottomControlsPadding: Dp = 44.dp,
  onSelectPv: (Int) -> Unit,
  onBack: () -> Unit,
  onToggleBookmark: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val accentColor = backdropPalette.vibrant
  val bannerFadeColor = remember(backdropPalette) { computeDetailBannerFadeColor(backdropPalette) }

  val activePromo = promoVideos.getOrNull(selectedPvIndex) ?: promoVideos.firstOrNull()

  // Single stable state holders so ExoPlayer's Player.Listener always updates the active Compose state
  var activeStreamIdx by remember { mutableIntStateOf(0) }
  var isVideoRendered by remember { mutableStateOf(false) }
  var lastFirstStreamUrl by remember { mutableStateOf<String?>(null) }
  var isMuted by remember { mutableStateOf(false) }
  var isUserPaused by remember { mutableStateOf(false) }
  val containerRef = remember { mutableStateOf<CenterCropVideoContainer?>(null) }

  LaunchedEffect(pvStreams) {
    val nextFirst = pvStreams.firstOrNull()?.url
    if (nextFirst != lastFirstStreamUrl) {
      lastFirstStreamUrl = nextFirst
      activeStreamIdx = 0
    }
  }

  val currentStream = pvStreams.getOrNull(activeStreamIdx)
  val latestStreams by rememberUpdatedState(pvStreams)
  val latestActiveIdx by rememberUpdatedState(activeStreamIdx)
  val latestCurrentStream by rememberUpdatedState(currentStream)
  val latestIsUserPaused by rememberUpdatedState(isUserPaused)

  val okHttpClient =
    remember {
      OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
    }

  val playerBundle =
    remember(context) {
      val renderersFactory =
        DefaultRenderersFactory(context).apply {
          setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
          setEnableDecoderFallback(true)
        }
      val httpFactory =
        OkHttpDataSource.Factory(okHttpClient)
          .setUserAgent(WebViewHtmlFetcher.DESKTOP_USER_AGENT)
      val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)
      val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory)
      val loadControl =
        DefaultLoadControl.Builder()
          .setBufferDurationsMs(1_500, 15_000, 200, 400)
          .setPrioritizeTimeOverSizeThresholds(true)
          .build()
      val player =
        ExoPlayer.Builder(context, renderersFactory)
          .setMediaSourceFactory(mediaSourceFactory)
          .setLoadControl(loadControl)
          .setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(C.USAGE_MEDIA)
              .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
              .build(),
            true,
          )
          .build()
          .apply {
            repeatMode = Player.REPEAT_MODE_ONE
            volume = 1f
            playWhenReady = true
          }
      Triple(player, httpFactory, mediaSourceFactory)
    }

  val exoPlayer = playerBundle.first
  val httpFactory = playerBundle.second
  val mediaSourceFactory = playerBundle.third

  DisposableEffect(exoPlayer) {
    val listener =
      object : Player.Listener {
        override fun onRenderedFirstFrame() {
          isVideoRendered = true
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
          if (playbackState == Player.STATE_READY &&
            (exoPlayer.videoFormat != null ||
              exoPlayer.videoSize.width > 0 ||
              exoPlayer.currentTracks.groups.any { it.type == C.TRACK_TYPE_VIDEO && it.isSelected })
          ) {
            isVideoRendered = true
          }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
          if (isPlaying &&
            (exoPlayer.videoFormat != null ||
              exoPlayer.videoSize.width > 0 ||
              exoPlayer.currentTracks.groups.any { it.type == C.TRACK_TYPE_VIDEO && it.isSelected })
          ) {
            isVideoRendered = true
          }
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
          containerRef.value?.updateVideoAspect(
            width = videoSize.width,
            height = videoSize.height,
            pixelWidthHeightRatio = videoSize.pixelWidthHeightRatio,
          )
          if (videoSize.width > 0 && videoSize.height > 0 &&
            (exoPlayer.playbackState == Player.STATE_READY || exoPlayer.isPlaying)
          ) {
            isVideoRendered = true
          }
        }

        override fun onPlayerError(error: PlaybackException) {
          isVideoRendered = false
          val nextIdx = latestActiveIdx + 1
          if (nextIdx < latestStreams.size) {
            activeStreamIdx = nextIdx
          }
        }
      }
    exoPlayer.addListener(listener)
    onDispose {
      exoPlayer.removeListener(listener)
      containerRef.value?.textureView?.let { tv -> exoPlayer.clearVideoTextureView(tv) }
      containerRef.value = null
      exoPlayer.release()
    }
  }

  LaunchedEffect(isMuted) {
    exoPlayer.volume = if (isMuted) 0f else 1f
  }

  LaunchedEffect(currentStream?.url, currentStream?.audioUrl) {
    val stream = currentStream
    if (stream == null) {
      isVideoRendered = false
      exoPlayer.stop()
      exoPlayer.clearMediaItems()
      return@LaunchedEffect
    }
    isVideoRendered = false
    val ua = stream.headers["User-Agent"] ?: WebViewHtmlFetcher.DESKTOP_USER_AGENT
    httpFactory.setUserAgent(ua)
    httpFactory.setDefaultRequestProperties(stream.headers)
    val mediaItem =
      MediaItem.Builder()
        .setUri(stream.url)
        .apply {
          if (stream.url.contains(".m3u8", ignoreCase = true)) {
            setMimeType(MimeTypes.APPLICATION_M3U8)
          }
        }
        .build()
    if (!stream.audioUrl.isNullOrBlank()) {
      val videoSource = mediaSourceFactory.createMediaSource(mediaItem)
      val audioSource = mediaSourceFactory.createMediaSource(MediaItem.fromUri(stream.audioUrl))
      exoPlayer.setMediaSource(MergingMediaSource(videoSource, audioSource))
    } else {
      exoPlayer.setMediaItem(mediaItem)
    }
    exoPlayer.prepare()
    exoPlayer.playWhenReady = !isUserPaused
  }

  // Guarantee isVideoRendered syncs even if Player.Listener events raced during slow buffering
  LaunchedEffect(currentStream?.url, isVideoRendered) {
    val stream = currentStream ?: return@LaunchedEffect
    if (isVideoRendered) return@LaunchedEffect
    var elapsedMs = 0L
    while (!isVideoRendered && latestCurrentStream?.url == stream.url) {
      val hasVideo =
        exoPlayer.videoFormat != null ||
          exoPlayer.videoSize.width > 0 ||
          exoPlayer.currentTracks.groups.any { it.type == C.TRACK_TYPE_VIDEO && it.isSelected }
      if (hasVideo &&
        (exoPlayer.playbackState == Player.STATE_READY || exoPlayer.isPlaying || exoPlayer.currentPosition > 0L)
      ) {
        isVideoRendered = true
        break
      }
      if (elapsedMs >= 2_400L &&
        exoPlayer.playbackState == Player.STATE_READY &&
        !hasVideo &&
        exoPlayer.videoSize.width == 0
      ) {
        val nextIdx = latestActiveIdx + 1
        if (nextIdx < latestStreams.size) {
          activeStreamIdx = nextIdx
        }
        break
      }
      delay(180L)
      elapsedMs += 180L
    }
  }

  // Pause PV automatically when navigating to episode player or backgrounding
  DisposableEffect(lifecycleOwner, exoPlayer) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_PAUSE,
        Lifecycle.Event.ON_STOP -> exoPlayer.pause()
        Lifecycle.Event.ON_RESUME -> {
          if (!latestIsUserPaused && latestCurrentStream != null) {
            exoPlayer.play()
          }
        }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  val artworkAlpha by
    animateFloatAsState(
      targetValue = if (isVideoRendered) 0f else 1f,
      animationSpec = tween(durationMillis = 180),
      label = "pv_artwork_fade",
    )

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          enabled = currentStream != null && isVideoRendered,
        ) {
          isUserPaused = !isUserPaused
          exoPlayer.playWhenReady = !isUserPaused
        },
  ) {
    val fallbackImage =
      activePromo?.thumbnailUrl?.takeIf { it.isNotBlank() }
        ?: bannerFallbackUrl.takeIf { it.isNotBlank() }
        ?: posterUrl

    // Pre-mounted TextureView so SurfaceTexture is ready before ExoPlayer starts preparing
    AndroidView(
      factory = { ctx ->
        CenterCropVideoContainer(ctx).also { vc ->
          containerRef.value = vc
          exoPlayer.setVideoTextureView(vc.textureView)
        }
      },
      update = { vc ->
        if (containerRef.value !== vc) {
          containerRef.value = vc
          exoPlayer.setVideoTextureView(vc.textureView)
        }
      },
      modifier = Modifier.fillMaxSize(),
    )

    // Fallback artwork unmounts completely once video renders so it never covers video
    if (artworkAlpha > 0.01f) {
      AsyncImage(
        model = fallbackImage,
        contentDescription = animeTitle,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize().graphicsLayer { alpha = artworkAlpha },
      )
    }

    // Top scrim so status bar + back/bookmark buttons remain crisp
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(92.dp)
          .align(Alignment.TopCenter)
          .background(
            Brush.verticalGradient(
              0.0f to Color(0xFF07090F).copy(alpha = 0.62f),
              1.0f to Color.Transparent,
            ),
          ),
    )

    // Tall smooth bottom dissolve into AnimeLiquidGlassBackdrop so there is zero hard cut
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              0.44f to Color.Transparent,
              0.62f to bannerFadeColor.copy(alpha = 0.28f),
              0.78f to bannerFadeColor.copy(alpha = 0.66f),
              0.91f to bannerFadeColor.copy(alpha = 0.90f),
              1.0f to bannerFadeColor,
            ),
          ),
    )

    // Top Navigation + Bookmark
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .windowInsetsPadding(WindowInsets.statusBars)
          .padding(horizontal = 12.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(
        onClick = onBack,
        modifier =
          Modifier.liquidGlass(
            shape = CircleShape,
            tintColor = accentColor,
            baseAlpha = 0.46f,
            tintAlpha = 0.18f,
            borderWidth = 0.9.dp,
          )
            .testTag("detail_back_button"),
      ) {
        Icon(
          Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = "Kembali",
          tint = Color.White,
        )
      }

      IconButton(
        onClick = onToggleBookmark,
        modifier =
          Modifier.liquidGlass(
            shape = CircleShape,
            tintColor = if (isBookmarked) KuramaGold else accentColor,
            baseAlpha = 0.46f,
            tintAlpha = if (isBookmarked) 0.24f else 0.18f,
            borderWidth = 0.9.dp,
          )
            .testTag("detail_bookmark_button"),
      ) {
        Icon(
          imageVector =
            if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
          contentDescription = "Favorit",
          tint = if (isBookmarked) KuramaGold else Color.White,
        )
      }
    }

    // Subtle pause indicator only when user taps video to pause
    if (isUserPaused && isVideoRendered) {
      Box(
        modifier =
          Modifier.align(Alignment.Center)
            .padding(bottom = 20.dp)
            .size(52.dp)
            .clip(CircleShape)
            .liquidGlass(
              shape = CircleShape,
              tintColor = accentColor,
              baseAlpha = 0.50f,
              tintAlpha = 0.20f,
              borderWidth = 0.9.dp,
            ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.PlayArrow,
          contentDescription = "Lanjutkan PV",
          tint = Color.White,
          modifier = Modifier.size(30.dp),
        )
      }
    }

    // Bottom Bar: PV selector pills / status (left) + Mute/Unmute toggle (right)
    val showBufferingBadge = !isVideoRendered && (isResolvingPv || currentStream != null)
    if (promoVideos.isNotEmpty() || currentStream != null || showBufferingBadge) {
      Row(
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = bottomControlsPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        if (promoVideos.size > 1) {
          Row(
            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            promoVideos.take(4).forEachIndexed { idx, promo ->
              val active = idx == selectedPvIndex
              val shortLabel =
                promo.title
                  .replace("Promotional Video", "PV", ignoreCase = true)
                  .take(14)
              Box(
                modifier =
                  Modifier.liquidGlass(
                    shape = RoundedCornerShape(50),
                    tintColor = if (active) KuramaGold else accentColor,
                    baseAlpha = if (active) 0.52f else 0.38f,
                    tintAlpha = if (active) 0.28f else 0.14f,
                    borderWidth = if (active) 0.9.dp else 0.6.dp,
                  )
                    .clickable {
                      isUserPaused = false
                      onSelectPv(idx)
                    }
                    .padding(horizontal = 9.dp, vertical = 4.dp),
              ) {
                Text(
                  text = shortLabel,
                  color = if (active) KuramaGold else Color.White.copy(alpha = 0.90f),
                  fontSize = 10.sp,
                  fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                  maxLines = 1,
                )
              }
            }
          }
        } else if (showBufferingBadge) {
          Row(
            modifier =
              Modifier.liquidGlass(
                shape = RoundedCornerShape(50),
                tintColor = accentColor,
                baseAlpha = 0.42f,
                tintAlpha = 0.14f,
                borderWidth = 0.6.dp,
              )
                .padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            CircularProgressIndicator(
              modifier = Modifier.size(10.dp),
              strokeWidth = 1.5.dp,
              color = KuramaGreen,
            )
            Text(
              text = "Memuat PV...",
              color = Color.White.copy(alpha = 0.88f),
              fontSize = 10.sp,
              fontWeight = FontWeight.Medium,
            )
          }
        } else if (currentStream != null && currentStream.sourceLabel.isNotBlank()) {
          Box(
            modifier =
              Modifier.liquidGlass(
                shape = RoundedCornerShape(50),
                tintColor = accentColor,
                baseAlpha = 0.40f,
                tintAlpha = 0.14f,
                borderWidth = 0.6.dp,
              )
                .padding(horizontal = 9.dp, vertical = 4.dp),
          ) {
            Text(
              text = currentStream.sourceLabel,
              color = Color.White.copy(alpha = 0.88f),
              fontSize = 10.sp,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
            )
          }
        } else {
          Spacer(modifier = Modifier.weight(1f))
        }

        if (currentStream != null) {
          Spacer(modifier = Modifier.width(8.dp))
          Box(
            modifier =
              Modifier.size(32.dp)
                .clip(CircleShape)
                .liquidGlass(
                  shape = CircleShape,
                  tintColor = if (!isMuted) KuramaGold else accentColor,
                  baseAlpha = 0.48f,
                  tintAlpha = if (!isMuted) 0.26f else 0.18f,
                  borderWidth = 0.7.dp,
                )
                .clickable { isMuted = !isMuted }
                .testTag("detail_pv_mute_toggle"),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector =
                if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff
                else Icons.AutoMirrored.Rounded.VolumeUp,
              contentDescription = if (isMuted) "Nyalakan suara PV" else "Bisukan PV",
              tint = if (!isMuted) KuramaGold else Color.White,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }
    }
  }
}
