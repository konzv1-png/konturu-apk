package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.DownloadEntity
import com.example.ui.components.AnimeBackdropPalette
import com.example.ui.components.AnimeLiquidGlassBackdrop
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.liquidGlass
import com.example.ui.theme.KuramaGreen
import com.example.ui.theme.KuramaPlayerBlue
import com.example.ui.theme.KuramaRedBadge
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.TextSecondary

@Composable
fun DownloadScreen(
  downloads: List<DownloadEntity>,
  onPlayOffline: (DownloadEntity) -> Unit,
  onRetryDownload: (DownloadEntity) -> Unit,
  onDeleteDownload: (DownloadEntity) -> Unit,
  bottomContentPadding: Dp = 0.dp,
  onBackdropAccentChanged: (Color) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  var backdropPalette by remember {
    mutableStateOf(
      AnimeBackdropPalette(
        dominant = Color(0xFF122336),
        vibrant = KuramaGreen,
        secondary = KuramaPlayerBlue,
      ),
    )
  }
  val featuredPosterUrl = downloads.firstOrNull { it.posterUrl.isNotBlank() }?.posterUrl

  LaunchedEffect(backdropPalette.vibrant) {
    onBackdropAccentChanged(backdropPalette.vibrant)
  }

  Box(modifier = modifier.fillMaxSize()) {
    AnimeLiquidGlassBackdrop(
      posterUrl = featuredPosterUrl,
      palette = backdropPalette,
      onPaletteExtracted = { backdropPalette = it },
      modifier = Modifier.fillMaxSize(),
    )

    Column(
      modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      ) {
        Box(
          modifier =
            Modifier.width(4.dp)
              .height(22.dp)
              .clip(RoundedCornerShape(2.dp))
              .background(
                Brush.verticalGradient(
                  colors = listOf(KuramaGreen, backdropPalette.vibrant),
                ),
              ),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
          text = "Unduhan Offline",
          fontFamily = OutfitFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 22.sp,
          color = Color.White,
        )
      }

      if (downloads.isEmpty()) {
        Box(
          modifier = Modifier.fillMaxSize().padding(horizontal = 32.dp).padding(bottom = bottomContentPadding),
          contentAlignment = Alignment.Center,
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Icon(
              imageVector = Icons.Rounded.DownloadDone,
              contentDescription = null,
              tint = KuramaGreen,
              modifier = Modifier.size(56.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text = "Belum ada episode diunduh",
              color = Color.White,
              fontWeight = FontWeight.Bold,
              fontSize = 16.sp,
              textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "Buka halaman detail anime dan ketuk ikon unduh pada episode untuk menonton offline dengan Smart Enhance.",
              color = Color.White.copy(alpha = 0.78f),
              fontSize = 13.sp,
              textAlign = TextAlign.Center,
            )
          }
        }
      } else {
        LazyColumn(
          contentPadding = PaddingValues(start = 12.dp, top = 8.dp, end = 12.dp, bottom = 20.dp + bottomContentPadding),
          verticalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.fillMaxSize().testTag("downloads_list"),
        ) {
          items(downloads, key = { it.downloadKey }) { item ->
            LiquidGlassSurface(
              shape = RoundedCornerShape(18.dp),
              tintColor = backdropPalette.vibrant,
              baseAlpha = 0.38f,
              tintAlpha = 0.14f,
              borderWidth = 0.9.dp,
              topSheenAlpha = 0.11f,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                AsyncImage(
                  model = item.posterUrl,
                  contentDescription = item.animeTitle,
                  contentScale = ContentScale.Crop,
                  modifier =
                    Modifier.width(70.dp)
                      .height(94.dp)
                      .clip(RoundedCornerShape(12.dp))
                      .border(
                        BorderStroke(0.8.dp, Color.White.copy(alpha = 0.30f)),
                        RoundedCornerShape(12.dp),
                      ),
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = item.animeTitle,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = item.episodeLabel,
                    color = KuramaGreen,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Spacer(modifier = Modifier.height(6.dp))

                  when (item.status) {
                    "DOWNLOADING" -> {
                      LinearProgressIndicator(
                        progress = { item.progress / 100f },
                        color = KuramaGreen,
                        trackColor = Color.White.copy(alpha = 0.18f),
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp)),
                      )
                      Spacer(modifier = Modifier.height(4.dp))
                      Text(
                        text = "Mengunduh ${item.progress}% (${formatBytes(item.downloadedBytes)})",
                        color = TextSecondary,
                        fontSize = 11.sp,
                      )
                    }
                    "COMPLETED" -> {
                      Text(
                        text = "Siap ditonton • ${formatBytes(item.totalBytes)}",
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 12.sp,
                      )
                    }
                    else -> {
                      Text(
                        text = "Gagal mengunduh (server tidak mendukung unduhan langsung)",
                        color = KuramaRedBadge,
                        fontSize = 11.sp,
                      )
                    }
                  }
                }

                if (item.status == "COMPLETED") {
                  IconButton(
                    onClick = { onPlayOffline(item) },
                    modifier = Modifier.size(48.dp),
                  ) {
                    Box(
                      modifier =
                        Modifier.size(36.dp)
                          .liquidGlass(
                            shape = CircleShape,
                            tintColor = KuramaGreen,
                            baseAlpha = 0.42f,
                            tintAlpha = 0.24f,
                            borderWidth = 0.8.dp,
                          ),
                      contentAlignment = Alignment.Center,
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Putar Offline",
                        tint = KuramaGreen,
                        modifier = Modifier.size(20.dp),
                      )
                    }
                  }
                } else if (item.status == "FAILED") {
                  IconButton(
                    onClick = { onRetryDownload(item) },
                    modifier = Modifier.size(48.dp),
                  ) {
                    Box(
                      modifier =
                        Modifier.size(36.dp)
                          .liquidGlass(
                            shape = CircleShape,
                            tintColor = backdropPalette.vibrant,
                            baseAlpha = 0.36f,
                            tintAlpha = 0.18f,
                            borderWidth = 0.8.dp,
                          ),
                      contentAlignment = Alignment.Center,
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Ulangi",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp),
                      )
                    }
                  }
                }

                IconButton(
                  onClick = { onDeleteDownload(item) },
                  modifier = Modifier.size(48.dp),
                ) {
                  Box(
                    modifier =
                      Modifier.size(36.dp)
                        .liquidGlass(
                          shape = CircleShape,
                          tintColor = backdropPalette.secondary,
                          baseAlpha = 0.34f,
                          tintAlpha = 0.15f,
                          borderWidth = 0.7.dp,
                        ),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.DeleteOutline,
                      contentDescription = "Hapus",
                      tint = Color.White.copy(alpha = 0.82f),
                      modifier = Modifier.size(19.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

private fun formatBytes(bytes: Long): String {
  if (bytes <= 0L) return "0 MB"
  val mb = bytes / (1024.0 * 1024.0)
  return String.format("%.1f MB", mb)
}
