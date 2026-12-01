package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.AnimeItem
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.KuramaGreen
import com.example.ui.theme.OutfitFontFamily
import kotlinx.coroutines.delay

@Composable
fun HeroBanner(
  items: List<AnimeItem>,
  onAnimeClick: (AnimeItem) -> Unit,
  onPlayClick: (AnimeItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (items.isEmpty()) return

  val pagerState = rememberPagerState(pageCount = { items.size })

  LaunchedEffect(items.size) {
    while (true) {
      delay(5000L)
      if (items.size > 1 && !pagerState.isScrollInProgress) {
        val next = (pagerState.currentPage + 1) % items.size
        pagerState.animateScrollToPage(next)
      }
    }
  }

  Box(modifier = modifier.fillMaxWidth().height(430.dp)) {
    HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
      val item = items[page]
      Box(
        modifier =
          Modifier.fillMaxSize()
            .clickable { onAnimeClick(item) }
            .testTag("hero_banner_item_$page"),
      ) {
        AsyncImage(
          model = item.posterUrl,
          contentDescription = item.title,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )

        // Cinematic dark gradient fade into #0D0E12
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                Brush.verticalGradient(
                  0.0f to DarkBackground.copy(alpha = 0.45f),
                  0.35f to Color.Transparent,
                  0.65f to DarkBackground.copy(alpha = 0.65f),
                  1.0f to DarkBackground,
                ),
              ),
        )

        // Bottom overlay info + green circular play button
        Row(
          modifier =
            Modifier.align(Alignment.BottomCenter)
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 14.dp),
          verticalAlignment = Alignment.Bottom,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = item.title,
              style =
                TextStyle(
                  fontFamily = OutfitFontFamily,
                  fontWeight = FontWeight.ExtraBold,
                  fontSize = 26.sp,
                  lineHeight = 30.sp,
                  color = Color.White,
                  shadow =
                    Shadow(
                      color = Color.Black.copy(alpha = 0.85f),
                      offset = Offset(0f, 3f),
                      blurRadius = 10f,
                    ),
                ),
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Badges Row matching screenshot ("TOP 1 | High Popularity | Dolby AUDIO | Original")
            Row(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                color = KuramaGreen,
                shape = RoundedCornerShape(4.dp),
              ) {
                Text(
                  text = "TOP ${page + 1}",
                  color = Color.Black,
                  fontWeight = FontWeight.ExtraBold,
                  fontSize = 11.sp,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }

              Surface(
                color = Color.White.copy(alpha = 0.18f),
                shape = RoundedCornerShape(4.dp),
              ) {
                Text(
                  text = if (item.score.isNotBlank()) "Skor ${item.score}" else "Populer",
                  color = Color.White,
                  fontWeight = FontWeight.Medium,
                  fontSize = 11.sp,
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
              }

              Surface(
                color = Color.Black.copy(alpha = 0.55f),
                shape = RoundedCornerShape(4.dp),
              ) {
                Text(
                  text = "SUB INDO",
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                  fontSize = 10.sp,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }

              if (item.badgeTopRight.isNotBlank()) {
                Surface(
                  color = KuramaGreen.copy(alpha = 0.18f),
                  border = BorderStroke(1.dp, KuramaGreen),
                  shape = RoundedCornerShape(4.dp),
                ) {
                  Text(
                    text = item.badgeTopRight,
                    color = KuramaGreen,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
              text =
                listOfNotNull(
                    item.title,
                    item.episodeText.takeIf { it.isNotBlank() },
                    item.quality.takeIf { it.isNotBlank() },
                  )
                  .joinToString("  |  "),
              color = Color.White.copy(alpha = 0.88f),
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Spacer(modifier = Modifier.width(12.dp))

          // Right side: Vibrant Green Circular Play Button + Pager Dots
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
              modifier =
                Modifier.size(50.dp)
                  .clip(CircleShape)
                  .background(KuramaGreen)
                  .clickable { onPlayClick(item) }
                  .testTag("hero_play_button"),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "Putar anime",
                tint = Color(0xFF0A0D0B),
                modifier = Modifier.size(32.dp),
              )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              repeat(items.size) { dotIdx ->
                val active = dotIdx == pagerState.currentPage
                Box(
                  modifier =
                    Modifier.width(if (active) 12.dp else 5.dp)
                      .height(4.dp)
                      .clip(CircleShape)
                      .background(
                        if (active) Color.White else Color.White.copy(alpha = 0.38f),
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
