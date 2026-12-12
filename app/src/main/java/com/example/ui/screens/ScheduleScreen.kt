package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AnimeItem
import com.example.data.model.ScheduleDay
import com.example.data.model.UiState
import com.example.ui.components.AnimeBackdropPalette
import com.example.ui.components.AnimeLiquidGlassBackdrop
import com.example.ui.components.AnimePosterCard
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.liquidGlass
import com.example.ui.theme.KuramaEnhanceViolet
import com.example.ui.theme.KuramaGold
import com.example.ui.theme.KuramaGreen
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.TextSecondary

@Composable
fun ScheduleScreen(
  selectedDay: ScheduleDay,
  scheduleState: UiState<List<AnimeItem>>,
  onSelectDay: (ScheduleDay) -> Unit,
  onRefresh: () -> Unit,
  onAnimeClick: (AnimeItem) -> Unit,
  onOpenBrowserVerify: (String) -> Unit,
  bottomContentPadding: Dp = 0.dp,
  onBackdropAccentChanged: (Color) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  var backdropPalette by remember {
    mutableStateOf(
      AnimeBackdropPalette(
        dominant = Color(0xFF191D3A),
        vibrant = KuramaGreen,
        secondary = KuramaEnhanceViolet,
      ),
    )
  }
  val featuredPosterUrl =
    (scheduleState as? UiState.Success)?.data?.firstOrNull { it.posterUrl.isNotBlank() }?.posterUrl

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
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.CalendarMonth,
            contentDescription = null,
            tint = KuramaGreen,
            modifier = Modifier.size(26.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Column {
            Text(
              text = "Jadwal Rilis Anime",
              fontFamily = OutfitFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 20.sp,
              color = Color.White,
            )
            Text(
              text = "Update mingguan episode sub Indo",
              fontSize = 12.sp,
              color = Color.White.copy(alpha = 0.76f),
            )
          }
        }
        Box(
          modifier =
            Modifier.liquidGlass(
              shape = RoundedCornerShape(50),
              tintColor = KuramaGreen,
              baseAlpha = 0.36f,
              tintAlpha = 0.22f,
              borderWidth = 0.5.dp,
            ),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Schedule,
              contentDescription = null,
              tint = KuramaGreen,
              modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = selectedDay.label,
              color = Color.White,
              fontWeight = FontWeight.Bold,
              fontSize = 12.sp,
            )
          }
        }
      }

      // Liquid Glass Day-of-week selector tabs
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ScheduleDay.entries.forEach { day ->
          val selected = day == selectedDay
          Box(
            modifier =
              Modifier.liquidGlass(
                shape = RoundedCornerShape(14.dp),
                tintColor = if (selected) KuramaGreen else backdropPalette.vibrant,
                baseAlpha = if (selected) 0.50f else 0.34f,
                tintAlpha = if (selected) 0.30f else 0.13f,
                borderWidth = if (selected) 1.dp else 0.7.dp,
                topSheenAlpha = 0.12f,
              )
                .clickable { onSelectDay(day) }
                .padding(horizontal = 14.dp, vertical = 9.dp)
                .testTag("schedule_day_${day.name.lowercase()}"),
          ) {
            Text(
              text = day.label,
              color = if (selected) KuramaGreen else Color.White.copy(alpha = 0.85f),
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
              fontSize = 13.sp,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = if (maxWidth >= 700.dp) 5 else 3
        when (scheduleState) {
          is UiState.Loading -> {
            Box(
              modifier = Modifier.fillMaxSize().padding(bottom = bottomContentPadding),
              contentAlignment = Alignment.Center,
            ) {
              CircularProgressIndicator(color = KuramaGreen)
            }
          }
          is UiState.Error -> {
            Box(
              modifier = Modifier.fillMaxSize().padding(24.dp).padding(bottom = bottomContentPadding),
              contentAlignment = Alignment.Center,
            ) {
              LiquidGlassSurface(
                shape = RoundedCornerShape(22.dp),
                tintColor = backdropPalette.vibrant,
                baseAlpha = 0.48f,
                tintAlpha = 0.16f,
              ) {
                Column(
                  modifier = Modifier.padding(22.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  Text(text = scheduleState.message, color = TextSecondary)
                  Spacer(modifier = Modifier.height(12.dp))
                  Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                      onClick = onRefresh,
                      colors =
                        ButtonDefaults.buttonColors(
                          containerColor = KuramaGreen,
                          contentColor = Color.Black,
                        ),
                    ) {
                      Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(6.dp))
                      Text("Muat Ulang", fontWeight = FontWeight.Bold)
                    }
                    if (scheduleState.targetUrl.isNotBlank()) {
                      OutlinedButton(
                        onClick = { onOpenBrowserVerify(scheduleState.targetUrl) },
                        border = BorderStroke(1.dp, KuramaGold.copy(alpha = 0.65f)),
                      ) {
                        Text("Verifikasi Browser", color = KuramaGold)
                      }
                    }
                  }
                }
              }
            }
          }
          is UiState.Success -> {
            val list = scheduleState.data
            if (list.isEmpty()) {
              Box(
                modifier = Modifier.fillMaxSize().padding(24.dp).padding(bottom = bottomContentPadding),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "Belum ada jadwal rilis untuk hari ${selectedDay.label}.",
                  color = Color.White.copy(alpha = 0.84f),
                )
              }
            } else {
              LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                contentPadding = PaddingValues(start = 12.dp, top = 10.dp, end = 12.dp, bottom = 20.dp + bottomContentPadding),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize().testTag("schedule_grid"),
              ) {
                items(list, key = { "sched_${it.id}_${it.scheduleDay}_${it.slug}" }) { anime ->
                  AnimePosterCard(item = anime, onClick = { onAnimeClick(anime) })
                }
              }
            }
          }
        }
      }
    }
  }
}
