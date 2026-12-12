package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.data.model.AnimeItem
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.KuramaGold
import com.example.ui.theme.KuramaGreen
import com.example.ui.theme.TextPrimary

@Composable
fun AnimePosterCard(
  item: AnimeItem,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  watchProgress: Float? = null,
) {
  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(10.dp))
        .clickable(onClick = onClick)
        .testTag("anime_card_${item.id}"),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .aspectRatio(0.68f)
          .clip(RoundedCornerShape(10.dp))
          .background(DarkSurfaceVariant)
          .border(
            BorderStroke(
              width = 0.8.dp,
              brush =
                Brush.linearGradient(
                  colors =
                    listOf(
                      Color.White.copy(alpha = 0.34f),
                      Color.White.copy(alpha = 0.08f),
                      Color.White.copy(alpha = 0.16f),
                    ),
                ),
            ),
            RoundedCornerShape(10.dp),
          ),
    ) {
      AsyncImage(
        model = item.posterUrl,
        contentDescription = item.title,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )

      // Bottom scrim for episode label legibility
      Box(
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .fillMaxWidth()
            .height(54.dp)
            .background(
              Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)),
              ),
            ),
      )

      // Top-right badge pill (Continue / Ongoing / Movie / Selesai)
      val badgeText =
        if (watchProgress != null && watchProgress > 0f) "Continue"
        else item.badgeTopRight
      if (badgeText.isNotBlank()) {
        val isMovieOrVip = badgeText.contains("movie", ignoreCase = true)
        val bgColor =
          when {
            isMovieOrVip -> KuramaGold
            badgeText.equals("Continue", true) || badgeText.equals("Ongoing", true) -> KuramaGreen
            else -> Color.Black.copy(alpha = 0.72f)
          }
        val fgColor =
          when {
            isMovieOrVip -> Color(0xFF1F180D)
            badgeText.equals("Continue", true) || badgeText.equals("Ongoing", true) -> Color.Black
            else -> Color.White
          }

        Box(
          modifier =
            Modifier.align(Alignment.TopEnd)
              .clip(RoundedCornerShape(bottomStart = 6.dp))
              .background(bgColor)
              .padding(horizontal = 7.dp, vertical = 3.dp),
        ) {
          Text(
            text = badgeText,
            color = fgColor,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            maxLines = 1,
          )
        }
      }

      // Bottom-left episode / schedule info
      val bottomLabel =
        if (item.scheduleTime.isNotBlank()) "${item.episodeText} • ${item.scheduleTime}"
        else item.episodeText
      if (bottomLabel.isNotBlank()) {
        Text(
          text = bottomLabel,
          color = Color.White,
          fontSize = 11.sp,
          fontWeight = FontWeight.Medium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier =
            Modifier.align(Alignment.BottomStart)
              .padding(horizontal = 7.dp, vertical = if (watchProgress != null) 8.dp else 6.dp),
        )
      }

      if (watchProgress != null && watchProgress > 0f) {
        LinearProgressIndicator(
          progress = { watchProgress.coerceIn(0f, 1f) },
          color = KuramaGreen,
          trackColor = Color.White.copy(alpha = 0.25f),
          modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp),
        )
      }
    }

    Spacer(modifier = Modifier.height(6.dp))

    Text(
      text = item.title,
      color = TextPrimary,
      fontSize = 13.sp,
      lineHeight = 17.sp,
      fontWeight = FontWeight.Medium,
      minLines = 2,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
