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
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AnimeItem
import com.example.data.model.UiState
import com.example.ui.components.AnimeBackdropPalette
import com.example.ui.components.AnimeLiquidGlassBackdrop
import com.example.ui.components.AnimePosterCard
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.liquidGlass
import com.example.ui.theme.KuramaEnhanceViolet
import com.example.ui.theme.KuramaGold
import com.example.ui.theme.KuramaGreen
import com.example.ui.theme.KuramaPlayerBlue
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.TextSecondary

private val GENRE_OPTIONS =
  listOf(
    "" to "Semua Genre",
    "action" to "Action",
    "adventure" to "Adventure",
    "comedy" to "Comedy",
    "drama" to "Drama",
    "fantasy" to "Fantasy",
    "isekai" to "Isekai",
    "romance" to "Romance",
    "sci-fi" to "Sci-Fi",
    "shounen" to "Shounen",
    "slice-of-life" to "Slice of Life",
    "supernatural" to "Supernatural",
  )

private val STATUS_OPTIONS =
  listOf(
    "" to "Semua Status",
    "ongoing" to "Sedang Tayang",
    "completed" to "Selesai",
  )

@Composable
fun ExploreScreen(
  query: String,
  selectedGenre: String,
  selectedStatus: String,
  exploreState: UiState<List<AnimeItem>>,
  onUpdateFilters: (query: String, genre: String, status: String) -> Unit,
  onLoadMore: () -> Unit,
  onAnimeClick: (AnimeItem) -> Unit,
  onOpenBrowserVerify: (String) -> Unit,
  bottomContentPadding: Dp = 0.dp,
  onBackdropAccentChanged: (Color) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val focusManager = LocalFocusManager.current
  var backdropPalette by remember {
    mutableStateOf(
      AnimeBackdropPalette(
        dominant = Color(0xFF14213D),
        vibrant = KuramaPlayerBlue,
        secondary = KuramaEnhanceViolet,
      ),
    )
  }
  val featuredPosterUrl =
    (exploreState as? UiState.Success)?.data?.firstOrNull { it.posterUrl.isNotBlank() }?.posterUrl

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
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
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
          text = "Jelajah Katalog Anime",
          fontFamily = OutfitFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 22.sp,
          color = Color.White,
        )
      }

      // Frosted Liquid Glass Search Input
      LiquidGlassSurface(
        shape = RoundedCornerShape(18.dp),
        tintColor = backdropPalette.vibrant,
        baseAlpha = 0.40f,
        tintAlpha = 0.16f,
        borderWidth = 0.9.dp,
        topSheenAlpha = 0.12f,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
      ) {
        OutlinedTextField(
          value = query,
          onValueChange = { onUpdateFilters(it, selectedGenre, selectedStatus) },
          placeholder = {
            Text("Cari judul anime...", color = Color.White.copy(alpha = 0.72f))
          },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = KuramaGreen) },
          trailingIcon = {
            if (query.isNotEmpty()) {
              IconButton(onClick = { onUpdateFilters("", selectedGenre, selectedStatus) }) {
                Icon(Icons.Rounded.Close, contentDescription = "Hapus", tint = Color.White.copy(alpha = 0.78f))
              }
            }
          },
          singleLine = true,
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
          keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
          shape = RoundedCornerShape(18.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedBorderColor = Color.Transparent,
              unfocusedBorderColor = Color.Transparent,
              focusedContainerColor = Color.Transparent,
              unfocusedContainerColor = Color.Transparent,
              focusedTextColor = Color.White,
              unfocusedTextColor = Color.White,
            ),
          modifier = Modifier.fillMaxWidth().testTag("explore_search_input"),
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Liquid Glass Status Filter Pills
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        STATUS_OPTIONS.forEach { (key, label) ->
          val selected = selectedStatus == key
          Box(
            modifier =
              Modifier.liquidGlass(
                shape = RoundedCornerShape(50),
                tintColor = if (selected) KuramaGreen else backdropPalette.vibrant,
                baseAlpha = if (selected) 0.50f else 0.34f,
                tintAlpha = if (selected) 0.30f else 0.14f,
                borderWidth = if (selected) 1.dp else 0.7.dp,
                topSheenAlpha = 0.12f,
              )
                .clickable { onUpdateFilters(query, selectedGenre, key) }
                .padding(horizontal = 14.dp, vertical = 7.dp),
          ) {
            Text(
              text = label,
              color = if (selected) Color.White else Color.White.copy(alpha = 0.80f),
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
              fontSize = 12.sp,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      // Liquid Glass Genre Filter Pills
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        GENRE_OPTIONS.forEach { (key, label) ->
          val selected = selectedGenre == key
          Box(
            modifier =
              Modifier.liquidGlass(
                shape = RoundedCornerShape(50),
                tintColor = if (selected) KuramaGold else backdropPalette.secondary,
                baseAlpha = if (selected) 0.48f else 0.32f,
                tintAlpha = if (selected) 0.28f else 0.13f,
                borderWidth = if (selected) 1.dp else 0.7.dp,
                topSheenAlpha = 0.11f,
              )
                .clickable { onUpdateFilters(query, key, selectedStatus) }
                .padding(horizontal = 13.dp, vertical = 7.dp),
          ) {
            Text(
              text = label,
              color = if (selected) KuramaGold else Color.White.copy(alpha = 0.80f),
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
              fontSize = 12.sp,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = if (maxWidth >= 700.dp) 5 else 3
        when (exploreState) {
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
                  Text(text = exploreState.message, color = TextSecondary)
                  Spacer(modifier = Modifier.height(12.dp))
                  Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                      onClick = { onUpdateFilters(query, selectedGenre, selectedStatus) },
                      colors =
                        ButtonDefaults.buttonColors(
                          containerColor = KuramaGreen,
                          contentColor = Color.Black,
                        ),
                    ) { Text("Coba Lagi", fontWeight = FontWeight.Bold) }
                    if (exploreState.targetUrl.isNotBlank()) {
                      OutlinedButton(
                        onClick = { onOpenBrowserVerify(exploreState.targetUrl) },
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
            val list = exploreState.data
            if (list.isEmpty()) {
              Box(
                modifier = Modifier.fillMaxSize().padding(24.dp).padding(bottom = bottomContentPadding),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "Tidak ada anime yang cocok dengan filter.",
                  color = Color.White.copy(alpha = 0.84f),
                )
              }
            } else {
              LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                contentPadding = PaddingValues(start = 12.dp, top = 10.dp, end = 12.dp, bottom = 20.dp + bottomContentPadding),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize().testTag("explore_results_grid"),
              ) {
                items(list, key = { "${it.id}_${it.slug}" }) { anime ->
                  AnimePosterCard(item = anime, onClick = { onAnimeClick(anime) })
                }
                item(span = { GridItemSpan(columns) }) {
                  Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Box(
                      modifier =
                        Modifier.minimumInteractiveComponentSize()
                          .liquidGlass(
                            shape = RoundedCornerShape(50),
                            tintColor = backdropPalette.vibrant,
                            baseAlpha = 0.44f,
                            tintAlpha = 0.18f,
                          )
                          .clickable(onClick = onLoadMore)
                          .padding(horizontal = 22.dp, vertical = 11.dp),
                      contentAlignment = Alignment.Center,
                    ) {
                      Text(
                        text = "Muat Halaman Berikutnya",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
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
}
