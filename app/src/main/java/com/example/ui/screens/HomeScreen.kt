package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.HistoryEntity
import com.example.data.model.AnimeItem
import com.example.data.model.HomeCatalog
import com.example.data.model.HomeCategory
import com.example.data.model.UiState
import com.example.ui.components.AnimeBackdropPalette
import com.example.ui.components.AnimeLiquidGlassBackdrop
import com.example.ui.components.AnimePosterCard
import com.example.ui.components.HeroBanner
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.TopOverlayBar
import com.example.ui.components.liquidGlass
import com.example.ui.theme.KuramaGold
import com.example.ui.theme.KuramaGreen
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.TextSecondary

@Composable
fun HomeScreen(
  selectedCategory: HomeCategory,
  homeState: UiState<HomeCatalog>,
  history: List<HistoryEntity>,
  loadingMoreSections: Set<HomeCategory> = emptySet(),
  exhaustedSections: Set<HomeCategory> = emptySet(),
  onSelectCategory: (HomeCategory) -> Unit,
  onSearchClick: () -> Unit,
  onAnimeClick: (AnimeItem) -> Unit,
  onHeroPlayClick: (AnimeItem) -> Unit,
  onLoadMoreSection: (HomeCategory) -> Unit = {},
  onRetry: () -> Unit,
  onOpenBrowserVerify: (String) -> Unit,
  bottomContentPadding: Dp = 0.dp,
  onBackdropAccentChanged: (Color) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val historyMap = remember(history) { history.associateBy { it.animeId } }
  var backdropPalette by remember { mutableStateOf(AnimeBackdropPalette()) }
  var activeHeroItem by remember { mutableStateOf<AnimeItem?>(null) }

  val successCatalog = (homeState as? UiState.Success)?.data
  val fallbackBackdropItem =
    remember(successCatalog, selectedCategory) {
      if (successCatalog == null) {
        null
      } else if (selectedCategory == HomeCategory.FOR_YOU) {
        successCatalog.heroItems.firstOrNull()
          ?: successCatalog.ongoingRow.firstOrNull()
          ?: successCatalog.completedRow.firstOrNull()
          ?: successCatalog.movieRow.firstOrNull()
          ?: successCatalog.gridItems.firstOrNull()
      } else {
        successCatalog.heroItems.firstOrNull() ?: successCatalog.gridItems.firstOrNull()
      }
    }

  LaunchedEffect(selectedCategory, successCatalog) {
    activeHeroItem = fallbackBackdropItem
  }

  val effectivePosterUrl =
    if (homeState is UiState.Success) {
      activeHeroItem?.posterUrl?.takeIf { it.isNotBlank() } ?: fallbackBackdropItem?.posterUrl
    } else {
      null
    }

  LaunchedEffect(backdropPalette.vibrant) {
    onBackdropAccentChanged(backdropPalette.vibrant)
  }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val columns = if (maxWidth >= 700.dp) 5 else 3
    val shelfCardWidth = if (maxWidth >= 700.dp) 136.dp else 118.dp

    AnimeLiquidGlassBackdrop(
      posterUrl = effectivePosterUrl,
      palette = backdropPalette,
      onPaletteExtracted = { backdropPalette = it },
      modifier = Modifier.fillMaxSize(),
    )

    when (homeState) {
      is UiState.Loading -> {
        Box(modifier = Modifier.fillMaxSize().padding(bottom = bottomContentPadding)) {
          Column(
            modifier = Modifier.align(Alignment.Center).padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            CircularProgressIndicator(color = KuramaGreen)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text = "Memuat katalog Kuramanime...",
              color = Color.White.copy(alpha = 0.90f),
              style = MaterialTheme.typography.bodyMedium,
            )
          }
          TopOverlayBar(
            selectedCategory = selectedCategory,
            onSelectCategory = onSelectCategory,
            onSearchClick = onSearchClick,
            accentTint = backdropPalette.vibrant,
          )
        }
      }

      is UiState.Error -> {
        Box(modifier = Modifier.fillMaxSize().padding(bottom = bottomContentPadding)) {
          LiquidGlassSurface(
            modifier =
              Modifier.align(Alignment.Center)
                .padding(horizontal = 24.dp),
            shape = RoundedCornerShape(24.dp),
            tintColor = backdropPalette.vibrant,
            baseAlpha = 0.50f,
            tintAlpha = 0.15f,
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 24.dp, vertical = 24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                imageVector = Icons.Rounded.CloudOff,
                contentDescription = null,
                tint = KuramaGreen,
                modifier = Modifier.size(56.dp),
              )
              Spacer(modifier = Modifier.height(12.dp))
              Text(
                text = "Tidak Dapat Memuat Halaman",
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = Color.White,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = homeState.message,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
              )
              Spacer(modifier = Modifier.height(18.dp))
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                if (homeState.needsBrowserVerification || homeState.targetUrl.isNotBlank()) {
                  Button(
                    onClick = { onOpenBrowserVerify(homeState.targetUrl) },
                    colors =
                      ButtonDefaults.buttonColors(
                        containerColor = KuramaGreen,
                        contentColor = Color.Black,
                      ),
                    modifier = Modifier.testTag("home_verify_button"),
                  ) {
                    Icon(
                      Icons.Rounded.VerifiedUser,
                      contentDescription = null,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Verifikasi Browser", fontWeight = FontWeight.Bold)
                  }
                }
                OutlinedButton(
                  onClick = onRetry,
                  border = BorderStroke(1.dp, KuramaGold.copy(alpha = 0.65f)),
                  modifier = Modifier.testTag("home_retry_button"),
                ) {
                  Icon(
                    Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = KuramaGold,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Coba Lagi", color = KuramaGold, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
          TopOverlayBar(
            selectedCategory = selectedCategory,
            onSelectCategory = onSelectCategory,
            onSearchClick = onSearchClick,
            accentTint = backdropPalette.vibrant,
          )
        }
      }

      is UiState.Success -> {
        val catalog = homeState.data

        Box(modifier = Modifier.fillMaxSize()) {
          if (selectedCategory == HomeCategory.FOR_YOU) {
            val ongoingItems =
              remember(catalog) { catalog.ongoingRow.ifEmpty { catalog.gridItems } }
            val shownKeys =
              remember(catalog) {
                (ongoingItems + catalog.completedRow + catalog.movieRow)
                  .map { it.detailUrl.ifBlank { it.id } }
                  .toSet()
              }
            val extraItems =
              remember(catalog, shownKeys) {
                catalog.gridItems.filter { it.detailUrl.ifBlank { it.id } !in shownKeys }
              }

            LazyColumn(
              contentPadding = PaddingValues(bottom = 24.dp + bottomContentPadding),
              verticalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.fillMaxSize().testTag("home_anime_shelves"),
            ) {
              if (catalog.heroItems.isNotEmpty()) {
                item(key = "hero_banner") {
                  HeroBanner(
                    items = catalog.heroItems,
                    onAnimeClick = onAnimeClick,
                    onPlayClick = onHeroPlayClick,
                    onActiveAnimeChanged = { activeHeroItem = it },
                    accentTint = backdropPalette.vibrant,
                  )
                }
              } else {
                item(key = "top_spacer") {
                  Spacer(modifier = Modifier.height(120.dp))
                }
              }

              if (homeState.isFromCache) {
                item(key = "cache_notice") {
                  LiquidGlassSurface(
                    tintColor = KuramaGold,
                    shape = RoundedCornerShape(14.dp),
                    baseAlpha = 0.42f,
                    tintAlpha = 0.16f,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                  ) {
                    Text(
                      text = "Menampilkan cache lokal. Ketuk tab untuk muat ulang.",
                      color = KuramaGold,
                      fontSize = 12.sp,
                      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                  }
                }
              }

              if (ongoingItems.isNotEmpty()) {
                item(key = "shelf_ongoing") {
                  HorizontalAnimeShelf(
                    title = "Sedang Tayang",
                    subtitle = "Geser samping untuk anime lebih lama",
                    items = ongoingItems,
                    cardWidth = shelfCardWidth,
                    historyMap = historyMap,
                    shelfTint = backdropPalette.vibrant,
                    isLoadingMore = HomeCategory.ONGOING in loadingMoreSections,
                    canLoadMore = HomeCategory.ONGOING !in exhaustedSections,
                    testTag = "shelf_ongoing_row",
                    onSeeAllClick = { onSelectCategory(HomeCategory.ONGOING) },
                    onLoadMore = { onLoadMoreSection(HomeCategory.ONGOING) },
                    onAnimeClick = onAnimeClick,
                  )
                }
              }

              if (catalog.completedRow.isNotEmpty()) {
                item(key = "shelf_completed") {
                  HorizontalAnimeShelf(
                    title = "Selesai Tayang (Batch & Full)",
                    subtitle = "Tamat lengkap siap maraton",
                    items = catalog.completedRow,
                    cardWidth = shelfCardWidth,
                    historyMap = historyMap,
                    shelfTint = backdropPalette.secondary,
                    isLoadingMore = HomeCategory.COMPLETED in loadingMoreSections,
                    canLoadMore = HomeCategory.COMPLETED !in exhaustedSections,
                    testTag = "shelf_completed_row",
                    onSeeAllClick = { onSelectCategory(HomeCategory.COMPLETED) },
                    onLoadMore = { onLoadMoreSection(HomeCategory.COMPLETED) },
                    onAnimeClick = onAnimeClick,
                  )
                }
              }

              if (catalog.movieRow.isNotEmpty()) {
                item(key = "shelf_movie") {
                  HorizontalAnimeShelf(
                    title = "Film Layar Lebar",
                    subtitle = "Anime movie pilihan",
                    items = catalog.movieRow,
                    cardWidth = shelfCardWidth,
                    historyMap = historyMap,
                    shelfTint = backdropPalette.vibrant,
                    isLoadingMore = HomeCategory.MOVIE in loadingMoreSections,
                    canLoadMore = HomeCategory.MOVIE !in exhaustedSections,
                    testTag = "shelf_movie_row",
                    onSeeAllClick = { onSelectCategory(HomeCategory.MOVIE) },
                    onLoadMore = { onLoadMoreSection(HomeCategory.MOVIE) },
                    onAnimeClick = onAnimeClick,
                  )
                }
              }

              if (extraItems.isNotEmpty()) {
                item(key = "shelf_extra") {
                  HorizontalAnimeShelf(
                    title = "Rekomendasi Lainnya",
                    subtitle = null,
                    items = extraItems,
                    cardWidth = shelfCardWidth,
                    historyMap = historyMap,
                    shelfTint = backdropPalette.secondary,
                    isLoadingMore = false,
                    canLoadMore = false,
                    testTag = "shelf_extra_row",
                    onSeeAllClick = null,
                    onLoadMore = {},
                    onAnimeClick = onAnimeClick,
                  )
                }
              }
            }
          } else {
            val gridState = rememberLazyGridState()
            val gridItems = catalog.gridItems
            val isLoadingCategoryMore = selectedCategory in loadingMoreSections
            val canLoadCategoryMore = selectedCategory !in exhaustedSections

            val shouldAutoLoadGrid by remember(gridItems.size, isLoadingCategoryMore, canLoadCategoryMore) {
              derivedStateOf {
                val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                canLoadCategoryMore && !isLoadingCategoryMore && gridItems.isNotEmpty() && lastVisible >= gridItems.size - 4
              }
            }

            LaunchedEffect(shouldAutoLoadGrid, selectedCategory) {
              if (shouldAutoLoadGrid) {
                onLoadMoreSection(selectedCategory)
              }
            }

            LazyVerticalGrid(
              state = gridState,
              columns = GridCells.Fixed(columns),
              contentPadding = PaddingValues(bottom = 24.dp + bottomContentPadding),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalArrangement = Arrangement.spacedBy(14.dp),
              modifier = Modifier.fillMaxSize().testTag("home_anime_grid"),
            ) {
              if (catalog.heroItems.isNotEmpty()) {
                item(span = { GridItemSpan(columns) }) {
                  HeroBanner(
                    items = catalog.heroItems,
                    onAnimeClick = onAnimeClick,
                    onPlayClick = onHeroPlayClick,
                    onActiveAnimeChanged = { activeHeroItem = it },
                    accentTint = backdropPalette.vibrant,
                  )
                }
              } else {
                item(span = { GridItemSpan(columns) }) {
                  Spacer(modifier = Modifier.height(120.dp))
                }
              }

              if (homeState.isFromCache) {
                item(span = { GridItemSpan(columns) }) {
                  LiquidGlassSurface(
                    tintColor = KuramaGold,
                    shape = RoundedCornerShape(14.dp),
                    baseAlpha = 0.42f,
                    tintAlpha = 0.16f,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                  ) {
                    Text(
                      text = "Menampilkan cache lokal. Ketuk tab untuk muat ulang.",
                      color = KuramaGold,
                      fontSize = 12.sp,
                      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                  }
                }
              }

              item(span = { GridItemSpan(columns) }) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Box(
                    modifier =
                      Modifier.width(4.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                          Brush.verticalGradient(
                            colors = listOf(KuramaGreen, backdropPalette.vibrant),
                          ),
                        ),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = selectedCategory.label,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = Color.White,
                  )
                }
              }

              itemsIndexed(
                items = gridItems,
                key = { idx, item -> "cat_${selectedCategory.name}_${idx}_${item.id}_${item.slug}" },
              ) { index, anime ->
                val hist = historyMap[anime.id]
                val progress =
                  if (hist != null && hist.durationMs > 0) {
                    hist.positionMs.toFloat() / hist.durationMs.toFloat()
                  } else null
                AnimePosterCard(
                  item = anime,
                  watchProgress = progress,
                  onClick = { onAnimeClick(anime) },
                  modifier =
                    Modifier.padding(
                      start = if (index % columns == 0) 12.dp else 0.dp,
                      end = if (index % columns == columns - 1) 12.dp else 0.dp,
                    ),
                )
              }

              if (isLoadingCategoryMore || canLoadCategoryMore) {
                item(span = { GridItemSpan(columns) }) {
                  Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    if (isLoadingCategoryMore) {
                      CircularProgressIndicator(
                        color = KuramaGreen,
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 2.5.dp,
                      )
                    } else {
                      Box(
                        modifier =
                          Modifier.minimumInteractiveComponentSize()
                            .liquidGlass(
                              shape = RoundedCornerShape(50),
                              tintColor = backdropPalette.vibrant,
                              baseAlpha = 0.44f,
                              tintAlpha = 0.18f,
                            )
                            .clickable { onLoadMoreSection(selectedCategory) }
                            .padding(horizontal = 22.dp, vertical = 11.dp)
                            .testTag("category_load_more_button"),
                        contentAlignment = Alignment.Center,
                      ) {
                        Text(
                          text = "Muat Anime Lebih Lama",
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

          // Floating Top Overlay Bar + Category Tabs
          TopOverlayBar(
            selectedCategory = selectedCategory,
            onSelectCategory = onSelectCategory,
            onSearchClick = onSearchClick,
            accentTint = backdropPalette.vibrant,
          )
        }
      }
    }
  }
}

@Composable
private fun HorizontalAnimeShelf(
  title: String,
  subtitle: String?,
  items: List<AnimeItem>,
  cardWidth: Dp,
  historyMap: Map<String, HistoryEntity>,
  shelfTint: Color,
  isLoadingMore: Boolean,
  canLoadMore: Boolean,
  testTag: String,
  onSeeAllClick: (() -> Unit)?,
  onLoadMore: () -> Unit,
  onAnimeClick: (AnimeItem) -> Unit,
) {
  val listState = rememberLazyListState()

  val reachedEnd by remember(items.size, isLoadingMore, canLoadMore) {
    derivedStateOf {
      val lastVisibleIndex = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
      canLoadMore && !isLoadingMore && items.isNotEmpty() && lastVisibleIndex >= items.size - 3
    }
  }

  LaunchedEffect(reachedEnd) {
    if (reachedEnd) {
      onLoadMore()
    }
  }

  Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f),
        ) {
          Box(
            modifier =
              Modifier.width(4.dp)
                .height(20.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(
                  Brush.verticalGradient(
                    colors = listOf(KuramaGreen, shelfTint),
                  ),
                ),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Column {
            Text(
              text = title,
              fontFamily = OutfitFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 17.sp,
              color = Color.White,
            )
            if (!subtitle.isNullOrBlank()) {
              Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.70f),
                fontSize = 11.sp,
              )
            }
          }
        }

        if (onSeeAllClick != null) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .liquidGlass(
                  shape = RoundedCornerShape(50),
                  tintColor = shelfTint,
                  baseAlpha = 0.34f,
                  tintAlpha = 0.18f,
                  borderWidth = 0.7.dp,
                  topSheenAlpha = 0.10f,
                )
                .clickable(onClick = onSeeAllClick)
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .testTag("${testTag}_see_all"),
          ) {
            Text(
              text = "Semua",
              color = Color.White,
              fontWeight = FontWeight.SemiBold,
              fontSize = 12.sp,
            )
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
              contentDescription = "Lihat semua $title",
              tint = KuramaGreen,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      LazyRow(
        state = listState,
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth().testTag(testTag),
      ) {
        items(
          items = items,
          key = { item -> "${testTag}_${item.id}_${item.slug}" },
        ) { anime ->
          val hist = historyMap[anime.id]
          val progress =
            if (hist != null && hist.durationMs > 0) {
              hist.positionMs.toFloat() / hist.durationMs.toFloat()
            } else null
          AnimePosterCard(
            item = anime,
            watchProgress = progress,
            onClick = { onAnimeClick(anime) },
            modifier = Modifier.width(cardWidth),
          )
        }

        if (isLoadingMore || canLoadMore) {
          item(key = "${testTag}_load_more") {
            Box(
              modifier =
                Modifier.width(cardWidth)
                  .aspectRatio(0.68f)
                  .liquidGlass(
                    shape = RoundedCornerShape(10.dp),
                    tintColor = shelfTint,
                    baseAlpha = 0.42f,
                    tintAlpha = 0.18f,
                    borderWidth = 0.8.dp,
                    topSheenAlpha = 0.12f,
                  )
                  .clickable(enabled = !isLoadingMore, onClick = onLoadMore)
                  .testTag("${testTag}_load_more_card"),
            ) {
              Column(
                modifier = Modifier.fillMaxSize().padding(12.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                if (isLoadingMore) {
                  CircularProgressIndicator(
                    color = KuramaGreen,
                    modifier = Modifier.size(26.dp),
                    strokeWidth = 2.5.dp,
                  )
                  Spacer(modifier = Modifier.height(8.dp))
                  Text(
                    text = "Memuat...",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                  )
                } else {
                  Icon(
                    imageVector = Icons.Rounded.AddCircleOutline,
                    contentDescription = "Muat anime lainnya",
                    tint = KuramaGreen,
                    modifier = Modifier.size(30.dp),
                  )
                  Spacer(modifier = Modifier.height(8.dp))
                  Text(
                    text = "Muat Anime\nLebih Lama",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    textAlign = TextAlign.Center,
                  )
                }
              }
            }
          }
        }
    }
  }
}
