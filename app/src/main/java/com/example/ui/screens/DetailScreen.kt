package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.HistoryEntity
import com.example.data.model.AnimeDetail
import com.example.data.model.AnimeItem
import com.example.data.model.EpisodeItem
import com.example.data.model.UiState
import com.example.data.model.VideoSource
import com.example.ui.components.AnimePosterCard
import com.example.ui.state.DownloadPickerState
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.KuramaEnhanceViolet
import com.example.ui.theme.KuramaGold
import com.example.ui.theme.KuramaGreen
import com.example.ui.theme.KuramaPlayerBlue
import com.example.ui.theme.KuramaRedBadge
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun DetailScreen(
  detailState: UiState<AnimeDetail>,
  isBookmarked: Boolean,
  lastHistory: HistoryEntity?,
  downloadPickerState: DownloadPickerState? = null,
  downloadFeedbackMessage: String? = null,
  onBack: () -> Unit,
  onToggleBookmark: () -> Unit,
  onPlayEpisode: (AnimeDetail, EpisodeItem) -> Unit,
  onDownloadEpisode: (EpisodeItem) -> Unit,
  onConfirmDownloadSource: (VideoSource) -> Unit = {},
  onDismissDownloadPicker: () -> Unit = {},
  onClearDownloadFeedback: () -> Unit = {},
  onRelatedAnimeClick: (AnimeItem) -> Unit,
  onRetry: () -> Unit,
  onOpenBrowserVerify: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier.fillMaxSize().background(DarkBackground)) {
    when (detailState) {
      is UiState.Loading -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator(color = KuramaGreen)
        }
        IconButton(
          onClick = onBack,
          modifier =
            Modifier.windowInsetsPadding(WindowInsets.statusBars)
              .padding(10.dp)
              .clip(CircleShape)
              .background(Color.Black.copy(alpha = 0.5f)),
        ) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = Color.White)
        }
      }

      is UiState.Error -> {
        Column(
          modifier = Modifier.fillMaxSize().padding(24.dp),
          verticalArrangement = Arrangement.Center,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(text = detailState.message, color = TextSecondary)
          Spacer(modifier = Modifier.height(14.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
              onClick = onRetry,
              colors = ButtonDefaults.buttonColors(containerColor = KuramaGreen, contentColor = Color.Black),
            ) { Text("Coba Lagi", fontWeight = FontWeight.Bold) }
            if (detailState.targetUrl.isNotBlank()) {
              OutlinedButton(onClick = { onOpenBrowserVerify(detailState.targetUrl) }) {
                Text("Verifikasi Browser", color = KuramaGold)
              }
            }
          }
        }
        IconButton(
          onClick = onBack,
          modifier =
            Modifier.windowInsetsPadding(WindowInsets.statusBars)
              .padding(10.dp)
              .clip(CircleShape)
              .background(Color.Black.copy(alpha = 0.5f)),
        ) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = Color.White)
        }
      }

      is UiState.Success -> {
        val detail = detailState.data
        var expandSynopsis by remember { mutableStateOf(false) }

        LazyColumn(
          contentPadding = PaddingValues(bottom = 32.dp),
          modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars),
        ) {
          // Top Backdrop Hero
          item {
            Box(modifier = Modifier.fillMaxWidth().height(340.dp)) {
              AsyncImage(
                model = detail.posterUrl,
                contentDescription = detail.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
              Box(
                modifier =
                  Modifier.fillMaxSize()
                    .background(
                      Brush.verticalGradient(
                        0.0f to DarkBackground.copy(alpha = 0.65f),
                        0.45f to DarkBackground.copy(alpha = 0.25f),
                        1.0f to DarkBackground,
                      ),
                    ),
              )

              // Top Navigation Actions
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
                    Modifier.clip(CircleShape)
                      .background(Color.Black.copy(alpha = 0.45f))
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
                    Modifier.clip(CircleShape)
                      .background(Color.Black.copy(alpha = 0.45f))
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

              // Poster + Title Row at Bottom of Hero
              Row(
                modifier =
                  Modifier.align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Bottom,
              ) {
                AsyncImage(
                  model = detail.posterUrl,
                  contentDescription = null,
                  contentScale = ContentScale.Crop,
                  modifier =
                    Modifier.width(102.dp)
                      .height(146.dp)
                      .clip(RoundedCornerShape(10.dp)),
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = detail.title,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 21.sp,
                    lineHeight = 26.sp,
                    color = Color.White,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                  )
                  if (detail.alternativeTitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                      text = detail.alternativeTitle,
                      color = TextSecondary,
                      fontSize = 12.sp,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  Spacer(modifier = Modifier.height(8.dp))
                  Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    if (detail.score.isNotBlank()) {
                      Surface(
                        color = KuramaGold.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(6.dp),
                      ) {
                        Row(
                          modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          Icon(
                            Icons.Rounded.Star,
                            contentDescription = null,
                            tint = KuramaGold,
                            modifier = Modifier.size(13.dp),
                          )
                          Spacer(modifier = Modifier.width(3.dp))
                          Text(
                            text = detail.score,
                            color = KuramaGold,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                          )
                        }
                      }
                    }
                    Surface(
                      color = KuramaGreen.copy(alpha = 0.2f),
                      shape = RoundedCornerShape(6.dp),
                    ) {
                      Text(
                        text = detail.status,
                        color = KuramaGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                      )
                    }
                    Text(
                      text = "${detail.type} • ${detail.duration}",
                      color = TextSecondary,
                      fontSize = 11.sp,
                    )
                  }
                }
              }
            }
          }

          // Primary Play CTA Button
          item {
            val resumeEpisode =
              lastHistory?.let { hist -> detail.episodes.find { it.number == hist.episodeNumber } }
            val primaryEp = resumeEpisode ?: detail.episodes.firstOrNull()

            if (primaryEp != null) {
              Button(
                onClick = { onPlayEpisode(detail, primaryEp) },
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = KuramaGreen,
                    contentColor = Color.Black,
                  ),
                shape = RoundedCornerShape(12.dp),
                modifier =
                  Modifier.fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .height(50.dp)
                    .testTag("detail_play_primary_button"),
              ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text =
                    if (resumeEpisode != null) "Lanjutkan ${resumeEpisode.label}"
                    else "Tonton ${primaryEp.label} (Smart Enhance)",
                  fontWeight = FontWeight.ExtraBold,
                  fontSize = 15.sp,
                )
              }
            }
          }

          // Genre Chips
          if (detail.genres.isNotEmpty()) {
            item {
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                detail.genres.forEach { genre ->
                  Surface(
                    color = DarkSurfaceElevated,
                    border = BorderStroke(0.5.dp, BorderSubtle),
                    shape = RoundedCornerShape(50),
                  ) {
                    Text(
                      text = genre,
                      color = TextSecondary,
                      fontSize = 12.sp,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                  }
                }
              }
            }
          }

          // Synopsis
          item {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
              Text(
                text = "Sinopsis",
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = Color.White,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = detail.synopsis,
                color = TextSecondary,
                fontSize = 13.sp,
                lineHeight = 20.sp,
                maxLines = if (expandSynopsis) Int.MAX_VALUE else 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable { expandSynopsis = !expandSynopsis },
              )
              if (detail.studio.isNotBlank() || detail.season.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text =
                    listOfNotNull(
                        detail.studio.takeIf { it.isNotBlank() }?.let { "Studio: $it" },
                        detail.season.takeIf { it.isNotBlank() }?.let { "Musim: $it" },
                      )
                      .joinToString("  •  "),
                  color = KuramaGold,
                  fontSize = 12.sp,
                )
              }
            }
          }

          // Episodes Header
          item {
            Text(
              text = "Daftar Episode (${detail.episodes.size})",
              fontFamily = OutfitFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 17.sp,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            )
          }

          items(detail.episodes, key = { "ep_${it.number}" }) { ep ->
            val isLastWatched = lastHistory?.episodeNumber == ep.number
            Surface(
              color = if (isLastWatched) KuramaGreen.copy(alpha = 0.14f) else DarkSurfaceElevated,
              border = if (isLastWatched) BorderStroke(1.dp, KuramaGreen) else null,
              shape = RoundedCornerShape(10.dp),
              modifier =
                Modifier.fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 4.dp)
                  .clickable { onPlayEpisode(detail, ep) }
                  .testTag("episode_item_${ep.number}"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                  Box(
                    modifier =
                      Modifier.size(34.dp)
                        .clip(CircleShape)
                        .background(if (isLastWatched) KuramaGreen else DarkBackground),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.PlayArrow,
                      contentDescription = null,
                      tint = if (isLastWatched) Color.Black else KuramaGreen,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                  Spacer(modifier = Modifier.width(12.dp))
                  Column {
                    Text(
                      text = ep.label,
                      color = Color.White,
                      fontWeight = FontWeight.SemiBold,
                      fontSize = 14.sp,
                    )
                    if (isLastWatched) {
                      Text(
                        text = "Terakhir ditonton",
                        color = KuramaGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                  }
                }

                IconButton(
                  onClick = { onDownloadEpisode(ep) },
                  modifier = Modifier.testTag("download_ep_${ep.number}"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = "Unduh ${ep.label}",
                    tint = Color.White.copy(alpha = 0.85f),
                  )
                }
              }
            }
          }

          if (detail.relatedAnime.isNotEmpty()) {
            item {
              Text(
                text = "Rekomendasi Terkait",
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
              )
              LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                items(detail.relatedAnime, key = { "rel_${it.id}" }) { rel ->
                  Box(modifier = Modifier.width(114.dp)) {
                    AnimePosterCard(item = rel, onClick = { onRelatedAnimeClick(rel) })
                  }
                }
              }
            }
          }
        }
      }
    }

    if (downloadPickerState != null) {
      val animeTitle = (detailState as? UiState.Success)?.data?.title.orEmpty()
      DownloadSourcePickerDialog(
        pickerState = downloadPickerState,
        animeTitle = animeTitle,
        onSelectSource = onConfirmDownloadSource,
        onDismiss = onDismissDownloadPicker,
      )
    }

    if (!downloadFeedbackMessage.isNullOrBlank()) {
      LaunchedEffect(downloadFeedbackMessage) {
        delay(2600L)
        onClearDownloadFeedback()
      }
      Surface(
        color = Color(0xEE18212C),
        border = BorderStroke(1.dp, KuramaGreen.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(12.dp),
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 18.dp),
      ) {
        Text(
          text = downloadFeedbackMessage,
          color = Color.White,
          fontSize = 13.sp,
          fontWeight = FontWeight.Medium,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        )
      }
    }
  }
}

@Composable
private fun DownloadSourcePickerDialog(
  pickerState: DownloadPickerState,
  animeTitle: String,
  onSelectSource: (VideoSource) -> Unit,
  onDismiss: () -> Unit,
) {
  var selectedFilter by remember(pickerState.episode.number) { mutableStateOf("Semua") }
  val filters =
    remember(pickerState.sources) {
      buildList {
        add("Semua")
        val commonRes = listOf("1080p", "720p", "480p", "360p")
        commonRes.forEach { res ->
          val num = res.removeSuffix("p")
          if (pickerState.sources.any { it.quality.contains(num, true) }) {
            add(res)
          }
        }
        if (pickerState.sources.any { it.subType.equals("Hardsub", true) }) add("Hardsub")
        if (pickerState.sources.any { it.subType.equals("Softsub", true) }) add("Softsub")
      }
    }

  val filteredSources =
    remember(pickerState.sources, selectedFilter) {
      when (selectedFilter) {
        "1080p", "720p", "480p", "360p" -> {
          val num = selectedFilter.removeSuffix("p")
          pickerState.sources.filter { it.quality.contains(num, true) }
        }
        "Hardsub" -> pickerState.sources.filter { it.subType.equals("Hardsub", true) }
        "Softsub" -> pickerState.sources.filter { it.subType.equals("Softsub", true) }
        else -> pickerState.sources
      }
    }

  AlertDialog(
    onDismissRequest = { if (!pickerState.isResolvingSelected) onDismiss() },
    containerColor = Color(0xFF1E212B),
    title = {
      Column {
        Text(
          text = "Pilih Resolusi & Server Unduh",
          color = Color.White,
          fontWeight = FontWeight.Bold,
          fontSize = 17.sp,
        )
        Text(
          text = "${pickerState.episode.label}${if (animeTitle.isNotBlank()) " • $animeTitle" else ""}",
          color = TextSecondary,
          fontSize = 12.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (pickerState.isLoading) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            CircularProgressIndicator(color = KuramaGreen, modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Text("Memuat resolusi & server unduhan...", color = Color.White, fontSize = 13.sp)
          }
        } else {
          if (filters.size > 1) {
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              filters.forEach { tab ->
                val active = selectedFilter == tab
                Surface(
                  color = if (active) KuramaGreen else DarkSurfaceElevated,
                  shape = RoundedCornerShape(50),
                  modifier =
                    Modifier.clip(RoundedCornerShape(50))
                      .clickable { selectedFilter = tab }
                      .testTag("download_filter_${tab.lowercase()}"),
                ) {
                  Text(
                    text = tab,
                    color = if (active) Color.Black else Color.White,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                  )
                }
              }
            }
          }

          if (pickerState.isResolvingSelected) {
            Surface(
              color = KuramaPlayerBlue.copy(alpha = 0.14f),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                CircularProgressIndicator(
                  color = KuramaPlayerBlue,
                  modifier = Modifier.size(16.dp),
                  strokeWidth = 2.dp,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                  text = "Mengambil tautan unduhan langsung...",
                  color = Color.White,
                  fontSize = 12.sp,
                )
              }
            }
          }

          if (!pickerState.errorMessage.isNullOrBlank()) {
            Surface(
              color = KuramaRedBadge.copy(alpha = 0.16f),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = pickerState.errorMessage,
                color = Color(0xFFFFB4AB),
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
              )
            }
          }

          if (filteredSources.isNotEmpty()) {
            LazyColumn(
              modifier = Modifier.fillMaxWidth().height(250.dp),
              contentPadding = PaddingValues(vertical = 2.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              items(filteredSources) { src ->
                val isHls = src.streamUrl.contains(".m3u8", ignoreCase = true)
                Surface(
                  color = DarkSurfaceElevated,
                  border = BorderStroke(0.5.dp, BorderSubtle),
                  shape = RoundedCornerShape(8.dp),
                  modifier =
                    Modifier.fillMaxWidth()
                      .clickable(enabled = !pickerState.isResolvingSelected) {
                        onSelectSource(src)
                      },
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        Text(
                          text = "${src.quality} • ${src.serverName}",
                          color = if (isHls) TextSecondary else Color.White,
                          fontWeight = FontWeight.SemiBold,
                          fontSize = 13.sp,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                          modifier = Modifier.weight(1f, fill = false),
                        )
                        if (src.subType.isNotBlank()) {
                          val subColor =
                            when {
                              src.subType.equals("Softsub", true) -> KuramaEnhanceViolet
                              src.subType.equals("Hardsub", true) -> KuramaGold
                              else -> KuramaPlayerBlue
                            }
                          Surface(
                            color = subColor.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(4.dp),
                          ) {
                            Text(
                              text = src.subType,
                              color = subColor,
                              fontSize = 10.sp,
                              fontWeight = FontWeight.Bold,
                              modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                          }
                        }
                      }
                      Spacer(modifier = Modifier.height(2.dp))
                      val meta =
                        listOfNotNull(
                          when {
                            isHls -> "HLS (khusus streaming)"
                            src.isDirectStream -> "Unduh Langsung"
                            src.streamUrl.contains("pixeldrain", true) -> "Ambil Hotlink Pixeldrain"
                            src.isDownloadMirror -> "Mirror Unduh"
                            else -> "Server Embed"
                          },
                          src.fileSize.takeIf { it.isNotBlank() },
                        ).joinToString(" • ")
                      Text(
                        text = meta,
                        color = if (src.isDirectStream && !isHls) KuramaGreen else TextSecondary,
                        fontSize = 11.sp,
                      )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                      imageVector = Icons.Rounded.Download,
                      contentDescription = "Unduh ${src.quality}",
                      tint = if (isHls) TextSecondary else KuramaGreen,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = onDismiss,
        enabled = !pickerState.isResolvingSelected,
      ) {
        Text("Tutup", color = Color.White)
      }
    },
  )
}
