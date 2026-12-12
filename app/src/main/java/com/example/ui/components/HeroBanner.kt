package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.AnimeItem
import com.example.ui.theme.KuramaGreen
import com.example.ui.theme.OutfitFontFamily
import kotlinx.coroutines.delay

@Composable
fun HeroBanner(
  items: List<AnimeItem>,
  onAnimeClick: (AnimeItem) -> Unit,
  onPlayClick: (AnimeItem) -> Unit,
  onActiveAnimeChanged: (AnimeItem) -> Unit = {},
  accentTint: Color = KuramaGreen,
  modifier: Modifier = Modifier,
) {
  if (items.isEmpty()) return

  val pagerState = rememberPagerState(pageCount = { items.size })

  LaunchedEffect(pagerState.currentPage, items) {
    items.getOrNull(pagerState.currentPage)?.let(onActiveAnimeChanged)
  }

  LaunchedEffect(items.size) {
    while (true) {
      delay(5000L)
      if (items.size > 1 && !pagerState.isScrollInProgress) {
        val next = (pagerState.currentPage + 1) % items.size
        pagerState.animateScrollToPage(next)
      }
    }
  }

  Box(modifier = modifier.fillMaxWidth().height(448.dp)) {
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
          modifier =
            Modifier.fillMaxSize()
              .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
              .drawWithContent {
                drawContent()
                drawRect(
                  brush =
                    Brush.verticalGradient(
                      0.0f to Color.Black,
                      0.52f to Color.Black,
                      0.74f to Color.Black.copy(alpha = 0.56f),
                      0.90f to Color.Black.copy(alpha = 0.14f),
                      1.0f to Color.Transparent,
                    ),
                  blendMode = BlendMode.DstIn,
                )
              },
        )

        // Atmospheric scrim blending seamlessly into the liquid glass backdrop below
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                Brush.verticalGradient(
                  0.0f to Color(0xFF07090F).copy(alpha = 0.34f),
                  0.26f to Color.Transparent,
                  0.52f to Color(0xFF07090F).copy(alpha = 0.36f),
                  0.82f to Color(0xFF07090F).copy(alpha = 0.52f),
                  1.0f to Color.Transparent,
                ),
              ),
        )

        // Bottom floating hero info + play button (no boxy container frame)
        Row(
          modifier =
            Modifier.align(Alignment.BottomCenter)
              .fillMaxWidth()
              .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 22.dp),
          verticalAlignment = Alignment.Bottom,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = item.title,
              style =
                TextStyle(
                  fontFamily = OutfitFontFamily,
                  fontWeight = FontWeight.ExtraBold,
                  fontSize = 23.sp,
                  lineHeight = 27.sp,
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

            Spacer(modifier = Modifier.height(8.dp))

            Row(
              horizontalArrangement = Arrangement.spacedBy(5.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                color = KuramaGreen,
                shape = RoundedCornerShape(6.dp),
              ) {
                Text(
                  text = "TOP ${page + 1}",
                  color = Color.Black,
                  fontWeight = FontWeight.ExtraBold,
                  fontSize = 10.sp,
                  maxLines = 1,
                  softWrap = false,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }

              Surface(
                color = Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(6.dp),
              ) {
                Text(
                  text = if (item.score.isNotBlank()) "Skor ${item.score}" else "Populer",
                  color = Color.White,
                  fontWeight = FontWeight.Medium,
                  fontSize = 10.sp,
                  maxLines = 1,
                  softWrap = false,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }

              Surface(
                color = Color.Black.copy(alpha = 0.42f),
                shape = RoundedCornerShape(6.dp),
              ) {
                Text(
                  text = "SUB INDO",
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                  fontSize = 10.sp,
                  maxLines = 1,
                  softWrap = false,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }

              if (item.badgeTopRight.isNotBlank()) {
                Surface(
                  color = accentTint.copy(alpha = 0.24f),
                  shape = RoundedCornerShape(6.dp),
                ) {
                  Text(
                    text = item.badgeTopRight,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(7.dp))

            Text(
              text =
                listOfNotNull(
                    item.title,
                    item.episodeText.takeIf { it.isNotBlank() },
                    item.quality.takeIf { it.isNotBlank() },
                  )
                  .joinToString("  |  "),
              color = Color.White.copy(alpha = 0.88f),
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Spacer(modifier = Modifier.width(12.dp))

          // Right side: Luminous Circular Play Button with glass rim + Pager Dots
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
              modifier =
                Modifier.size(50.dp)
                  .clip(CircleShape)
                  .background(
                    Brush.linearGradient(
                      colors = listOf(KuramaGreen, accentTint.copy(alpha = 0.92f)),
                    ),
                  )
                  .border(1.2.dp, Color.White.copy(alpha = 0.55f), CircleShape)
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

            Spacer(modifier = Modifier.height(9.dp))

            Row(
              horizontalArrangement = Arrangement.spacedBy(4.dp),
              modifier =
                Modifier.clip(RoundedCornerShape(50))
                  .background(Color.Black.copy(alpha = 0.30f))
                  .padding(horizontal = 6.dp, vertical = 3.dp),
            ) {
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
