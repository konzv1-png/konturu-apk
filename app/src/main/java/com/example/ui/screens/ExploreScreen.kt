package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AnimeItem
import com.example.data.model.UiState
import com.example.ui.components.AnimePosterCard
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.KuramaGold
import com.example.ui.theme.KuramaGreen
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
  modifier: Modifier = Modifier,
) {
  val focusManager = LocalFocusManager.current

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .background(DarkBackground)
        .windowInsetsPadding(WindowInsets.statusBars),
  ) {
    Text(
      text = "Jelajah Katalog Anime",
      fontFamily = OutfitFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 22.sp,
      color = Color.White,
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
    )

    OutlinedTextField(
      value = query,
      onValueChange = { onUpdateFilters(it, selectedGenre, selectedStatus) },
      placeholder = { Text("Cari judul anime...", color = TextSecondary) },
      leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = KuramaGreen) },
      trailingIcon = {
        if (query.isNotEmpty()) {
          IconButton(onClick = { onUpdateFilters("", selectedGenre, selectedStatus) }) {
            Icon(Icons.Rounded.Close, contentDescription = "Hapus", tint = TextSecondary)
          }
        }
      },
      singleLine = true,
      keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
      keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
      shape = RoundedCornerShape(14.dp),
      colors =
        OutlinedTextFieldDefaults.colors(
          focusedBorderColor = KuramaGreen,
          unfocusedBorderColor = BorderSubtle,
          focusedContainerColor = DarkSurfaceElevated,
          unfocusedContainerColor = DarkSurfaceElevated,
          focusedTextColor = Color.White,
          unfocusedTextColor = Color.White,
        ),
      modifier =
        Modifier.fillMaxWidth().padding(horizontal = 14.dp).testTag("explore_search_input"),
    )

    Spacer(modifier = Modifier.height(10.dp))

    // Status filter chips
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 14.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      STATUS_OPTIONS.forEach { (key, label) ->
        val selected = selectedStatus == key
        FilterChip(
          selected = selected,
          onClick = { onUpdateFilters(query, selectedGenre, key) },
          label = { Text(label, fontSize = 12.sp) },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = KuramaGreen,
              selectedLabelColor = Color.Black,
              containerColor = DarkSurfaceElevated,
              labelColor = TextSecondary,
            ),
        )
      }
    }

    // Genre filter chips
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 14.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      GENRE_OPTIONS.forEach { (key, label) ->
        val selected = selectedGenre == key
        FilterChip(
          selected = selected,
          onClick = { onUpdateFilters(query, key, selectedStatus) },
          label = { Text(label, fontSize = 12.sp) },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = KuramaGold,
              selectedLabelColor = Color.Black,
              containerColor = DarkSurfaceElevated,
              labelColor = TextSecondary,
            ),
        )
      }
    }

    Spacer(modifier = Modifier.height(6.dp))

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val columns = if (maxWidth >= 700.dp) 5 else 3
      when (exploreState) {
        is UiState.Loading -> {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = KuramaGreen)
          }
        }
        is UiState.Error -> {
          Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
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
                OutlinedButton(onClick = { onOpenBrowserVerify(exploreState.targetUrl) }) {
                  Text("Verifikasi Browser", color = KuramaGold)
                }
              }
            }
          }
        }
        is UiState.Success -> {
          val list = exploreState.data
          if (list.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
              Text("Tidak ada anime yang cocok dengan filter.", color = TextSecondary)
            }
          } else {
            LazyVerticalGrid(
              columns = GridCells.Fixed(columns),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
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
                  OutlinedButton(onClick = onLoadMore) {
                    Text("Muat Halaman Berikutnya", color = KuramaGreen)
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
