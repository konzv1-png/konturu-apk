package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.example.data.local.HistoryEntity
import com.example.data.model.AnimeDetail
import com.example.data.model.AnimeItem
import com.example.data.model.EpisodeItem
import com.example.data.model.MalAnimeCandidate
import com.example.data.model.MalAuthSession
import com.example.data.model.MalStatus
import com.example.data.model.MalSyncLink
import com.example.data.model.PvDirectStream
import com.example.data.model.UiState
import com.example.data.model.VideoSource
import com.example.ui.components.AnimeBackdropPalette
import com.example.ui.components.AnimeLiquidGlassBackdrop
import com.example.ui.components.AnimePosterCard
import com.example.ui.components.CharactersAndVoiceActorsSection
import com.example.ui.components.DetailPvBanner
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.MalInformationDialog
import com.example.ui.components.MoreInformationCard
import com.example.ui.components.liquidGlass
import com.example.ui.state.DownloadPickerState
import com.example.ui.state.MalExtendedInfoState
import com.example.ui.state.MalSyncPickerState
import com.example.ui.theme.BorderSubtle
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
  malSession: MalAuthSession? = null,
  malLink: MalSyncLink? = null,
  malSyncPickerState: MalSyncPickerState? = null,
  malExtendedInfoState: MalExtendedInfoState = MalExtendedInfoState(),
  pvStreams: List<PvDirectStream> = emptyList(),
  selectedPvIndex: Int = 0,
  isResolvingPv: Boolean = false,
  onSelectPv: (Int) -> Unit = {},
  onBack: () -> Unit,
  onToggleBookmark: () -> Unit,
  onPlayEpisode: (AnimeDetail, EpisodeItem) -> Unit,
  onDownloadEpisode: (EpisodeItem) -> Unit,
  onConfirmDownloadSource: (VideoSource) -> Unit = {},
  onDismissDownloadPicker: () -> Unit = {},
  onClearDownloadFeedback: () -> Unit = {},
  onConnectMal: () -> Unit = {},
  onOpenMalSync: () -> Unit = {},
  onQuickMarkCompletedMal: () -> Unit = {},
  onSearchMalCandidates: (String) -> Unit = {},
  onSelectMalCandidate: (MalAnimeCandidate) -> Unit = {},
  onUpdateMalStatus: (MalStatus) -> Unit = {},
  onUpdateMalEpisodes: (Int) -> Unit = {},
  onUpdateMalScore: (Int) -> Unit = {},
  onSubmitMalSync: () -> Unit = {},
  onDismissMalSync: () -> Unit = {},
  onRelatedAnimeClick: (AnimeItem) -> Unit,
  onRetry: () -> Unit,
  onOpenBrowserVerify: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var backdropPalette by remember { mutableStateOf(AnimeBackdropPalette()) }
  val activePosterUrl = (detailState as? UiState.Success)?.data?.posterUrl
  val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

  Box(modifier = modifier.fillMaxSize()) {
    AnimeLiquidGlassBackdrop(
      posterUrl = activePosterUrl,
      palette = backdropPalette,
      onPaletteExtracted = { backdropPalette = it },
      modifier = Modifier.fillMaxSize(),
    )

    when (detailState) {
      is UiState.Loading -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Column(
            modifier = Modifier.padding(horizontal = 28.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            CircularProgressIndicator(color = KuramaGreen)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text = "Memuat detail anime...",
              color = Color.White.copy(alpha = 0.90f),
              fontSize = 13.sp,
            )
          }
        }
        IconButton(
          onClick = onBack,
          modifier =
            Modifier.windowInsetsPadding(WindowInsets.statusBars)
              .padding(12.dp)
              .liquidGlass(
                shape = CircleShape,
                tintColor = backdropPalette.vibrant,
                baseAlpha = 0.44f,
                tintAlpha = 0.18f,
              ),
        ) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = Color.White)
        }
      }

      is UiState.Error -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          LiquidGlassSurface(
            modifier = Modifier.padding(horizontal = 24.dp),
            shape = RoundedCornerShape(24.dp),
            tintColor = backdropPalette.vibrant,
            baseAlpha = 0.50f,
            tintAlpha = 0.15f,
          ) {
            Column(
              modifier = Modifier.padding(24.dp),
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
          }
        }
        IconButton(
          onClick = onBack,
          modifier =
            Modifier.windowInsetsPadding(WindowInsets.statusBars)
              .padding(12.dp)
              .liquidGlass(
                shape = CircleShape,
                tintColor = backdropPalette.vibrant,
                baseAlpha = 0.44f,
                tintAlpha = 0.18f,
              ),
        ) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = Color.White)
        }
      }

      is UiState.Success -> {
        val detail = detailState.data
        val malInfo = malExtendedInfoState.data
        var expandSynopsis by remember { mutableStateOf(false) }
        var showMoreInfoDialog by remember { mutableStateOf(false) }

        LazyColumn(
          contentPadding = PaddingValues(bottom = 32.dp + navBottomPadding),
          modifier = Modifier.fillMaxSize(),
        ) {
          // Top PV Video Banner feathered seamlessly into backdrop & behind Poster/Title row
          item {
            val bannerFadeColor =
              remember(backdropPalette) {
                com.example.ui.components.computeDetailBannerFadeColor(backdropPalette)
              }
            Box(modifier = Modifier.fillMaxWidth()) {
              DetailPvBanner(
                posterUrl = detail.posterUrl,
                bannerFallbackUrl = malInfo?.bannerImageUrl.orEmpty(),
                animeTitle = detail.title,
                promoVideos = malInfo?.promoVideos.orEmpty(),
                pvStreams = pvStreams,
                selectedPvIndex = selectedPvIndex,
                isResolvingPv = isResolvingPv,
                isBookmarked = isBookmarked,
                backdropPalette = backdropPalette,
                bottomControlsPadding = 46.dp,
                onSelectPv = onSelectPv,
                onBack = onBack,
                onToggleBookmark = onToggleBookmark,
                modifier = Modifier.fillMaxWidth().height(278.dp),
              )

              // Soft downward feather continuation so the 278.dp bottom edge melts seamlessly behind poster & title
              Box(
                modifier =
                  Modifier.fillMaxWidth()
                    .padding(top = 278.dp)
                    .height(48.dp)
                    .background(
                      Brush.verticalGradient(
                        0.0f to bannerFadeColor,
                        0.55f to bannerFadeColor.copy(alpha = 0.50f),
                        1.0f to Color.Transparent,
                      ),
                    ),
              )

              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, top = 236.dp, bottom = 10.dp),
                verticalAlignment = Alignment.Bottom,
              ) {
                AsyncImage(
                  model = detail.posterUrl,
                  contentDescription = null,
                  contentScale = ContentScale.Crop,
                  modifier =
                    Modifier.width(94.dp)
                      .height(136.dp)
                      .clip(RoundedCornerShape(14.dp))
                      .border(
                        BorderStroke(
                          width = 1.dp,
                          brush =
                            Brush.linearGradient(
                              colors =
                                listOf(
                                  Color.White.copy(alpha = 0.48f),
                                  backdropPalette.vibrant.copy(alpha = 0.35f),
                                  Color.White.copy(alpha = 0.14f),
                                ),
                            ),
                        ),
                        RoundedCornerShape(14.dp),
                      ),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = detail.title,
                    style =
                      TextStyle(
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        lineHeight = 24.sp,
                        color = Color.White,
                        shadow =
                          Shadow(
                            color = Color.Black.copy(alpha = 0.75f),
                            offset = Offset(0f, 2f),
                            blurRadius = 8f,
                          ),
                      ),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                  )
                  val altLabel =
                    malInfo?.englishTitle?.takeIf { it.isNotBlank() && !it.equals(detail.title, true) }
                      ?: detail.alternativeTitle
                  if (altLabel.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                      text = altLabel,
                      color = Color.White.copy(alpha = 0.74f),
                      fontSize = 11.sp,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  Spacer(modifier = Modifier.height(8.dp))
                  Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    val displayScore =
                      detail.score.takeIf { it.isNotBlank() }
                        ?: malInfo?.score?.takeIf { it.isNotBlank() }
                        ?: ""
                    if (displayScore.isNotBlank()) {
                      Surface(
                        color = KuramaGold.copy(alpha = 0.22f),
                        border = BorderStroke(0.7.dp, KuramaGold.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(8.dp),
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
                            text = displayScore,
                            color = KuramaGold,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            maxLines = 1,
                            softWrap = false,
                          )
                        }
                      }
                    }
                    Surface(
                      color = KuramaGreen.copy(alpha = 0.22f),
                      border = BorderStroke(0.7.dp, KuramaGreen.copy(alpha = 0.60f)),
                      shape = RoundedCornerShape(8.dp),
                    ) {
                      Text(
                        text = detail.status,
                        color = KuramaGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                      )
                    }
                  }
                  val typeDuration =
                    listOf(
                      malInfo?.type?.ifBlank { detail.type } ?: detail.type,
                      malInfo?.duration?.ifBlank { detail.duration } ?: detail.duration,
                    ).filter { it.isNotBlank() }.joinToString(" • ")
                  if (typeDuration.isNotBlank()) {
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                      text = typeDuration,
                      color = Color.White.copy(alpha = 0.78f),
                      fontSize = 11.sp,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
          }

          // Primary Play CTA Button with luminous glass rim
          item {
            val resumeEpisode =
              lastHistory?.let { hist -> detail.episodes.find { it.number == hist.episodeNumber } }
            val primaryEp = resumeEpisode ?: detail.episodes.firstOrNull()

            if (primaryEp != null) {
              Box(
                modifier =
                  Modifier.fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .height(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                      Brush.horizontalGradient(
                        colors = listOf(KuramaGreen, backdropPalette.vibrant.copy(alpha = 0.92f)),
                      ),
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.50f), RoundedCornerShape(16.dp))
                    .clickable { onPlayEpisode(detail, primaryEp) }
                    .testTag("detail_play_primary_button"),
                contentAlignment = Alignment.Center,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color(0xFF0A0D0B),
                    modifier = Modifier.size(24.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text =
                      if (resumeEpisode != null) "Lanjutkan ${resumeEpisode.label}"
                      else "Tonton ${primaryEp.label} (Smart Enhance)",
                    color = Color(0xFF0A0D0B),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                  )
                }
              }
            }
          }

          // MyAnimeList Liquid Glass Sync Bar
          item {
            val malBlue = Color(0xFF2E51A2)
            LiquidGlassSurface(
              shape = RoundedCornerShape(18.dp),
              tintColor = malBlue,
              baseAlpha = 0.38f,
              tintAlpha = 0.22f,
              borderWidth = 0.85.dp,
              topSheenAlpha = 0.11f,
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(
                    imageVector = if (malLink != null) Icons.Rounded.CloudDone else Icons.Rounded.Sync,
                    contentDescription = null,
                    tint = if (malLink != null) Color(0xFF8FB3FF) else Color.White,
                    modifier = Modifier.size(20.dp),
                  )
                  Spacer(modifier = Modifier.width(10.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text =
                        when {
                          malSession == null -> "MyAnimeList"
                          malLink != null -> "MAL: ${malLink.syncedStatus.labelId}"
                          else -> "Sinkronkan ke MyAnimeList"
                        },
                      color = Color.White,
                      fontWeight = FontWeight.Bold,
                      fontSize = 13.sp,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text =
                        when {
                          malSession == null -> "Login agar anime ditonton & selesai otomatis tercatat"
                          malLink != null -> {
                            val totalSuffix = if (malLink.totalEpisodes > 0) "/${malLink.totalEpisodes}" else ""
                            "Ep ${malLink.syncedWatchedEpisodes}$totalSuffix • ${malLink.malTitle}"
                          }
                          else -> "Tandai sedang ditonton atau sudah selesai di akun ${malSession.username}"
                        },
                      color = Color.White.copy(alpha = 0.74f),
                      fontSize = 11.sp,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }

                Spacer(modifier = Modifier.width(8.dp))
                if (malSession == null) {
                  Box(
                    modifier =
                      Modifier.liquidGlass(
                        shape = RoundedCornerShape(12.dp),
                        tintColor = malBlue,
                        baseAlpha = 0.56f,
                        tintAlpha = 0.34f,
                        borderWidth = 0.8.dp,
                      )
                        .clickable { onConnectMal() }
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                        .testTag("detail_mal_login_button"),
                  ) {
                    Text("Login MAL", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                  }
                } else {
                  Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (malLink?.syncedStatus != MalStatus.COMPLETED) {
                      Box(
                        modifier =
                          Modifier.liquidGlass(
                            shape = RoundedCornerShape(12.dp),
                            tintColor = KuramaGreen,
                            baseAlpha = 0.44f,
                            tintAlpha = 0.24f,
                            borderWidth = 0.8.dp,
                          )
                            .clickable { onQuickMarkCompletedMal() }
                            .padding(horizontal = 10.dp, vertical = 9.dp)
                            .testTag("detail_mal_complete_button"),
                      ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                          Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = KuramaGreen, modifier = Modifier.size(14.dp))
                          Spacer(modifier = Modifier.width(4.dp))
                          Text("Selesai", color = KuramaGreen, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                      }
                    }
                    Box(
                      modifier =
                        Modifier.liquidGlass(
                          shape = RoundedCornerShape(12.dp),
                          tintColor = malBlue,
                          baseAlpha = 0.54f,
                          tintAlpha = 0.32f,
                          borderWidth = 0.8.dp,
                        )
                          .clickable { onOpenMalSync() }
                          .padding(horizontal = 11.dp, vertical = 9.dp)
                          .testTag("detail_mal_sync_button"),
                    ) {
                      Text(
                        text = if (malLink != null) "Atur" else "Sync",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                      )
                    }
                  }
                }
              }
            }
          }

          // Frosted Glass Genre Chips
          if (detail.genres.isNotEmpty()) {
            item {
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                detail.genres.forEach { genre ->
                  Box(
                    modifier =
                      Modifier.liquidGlass(
                        shape = RoundedCornerShape(50),
                        tintColor = backdropPalette.vibrant,
                        baseAlpha = 0.34f,
                        tintAlpha = 0.16f,
                        borderWidth = 0.7.dp,
                        topSheenAlpha = 0.10f,
                      ),
                  ) {
                    Text(
                      text = genre,
                      color = Color.White.copy(alpha = 0.90f),
                      fontSize = 12.sp,
                      fontWeight = FontWeight.Medium,
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                  }
                }
              }
            }
          }

          // Liquid Glass Synopsis Card
          item {
            LiquidGlassSurface(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
              shape = RoundedCornerShape(20.dp),
              tintColor = backdropPalette.secondary,
              baseAlpha = 0.36f,
              tintAlpha = 0.14f,
              borderWidth = 0.8.dp,
              topSheenAlpha = 0.10f,
            ) {
              Column(
                modifier =
                  Modifier.fillMaxWidth()
                    .clickable { expandSynopsis = !expandSynopsis }
                    .padding(14.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                      modifier =
                        Modifier.width(4.dp)
                          .height(16.dp)
                          .clip(RoundedCornerShape(2.dp))
                          .background(
                            Brush.verticalGradient(
                              colors = listOf(KuramaGreen, backdropPalette.secondary),
                            ),
                          ),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text = "Sinopsis",
                      fontFamily = OutfitFontFamily,
                      fontWeight = FontWeight.Bold,
                      fontSize = 16.sp,
                      color = Color.White,
                    )
                  }
                  Text(
                    text = if (expandSynopsis) "Ringkas" else "Selengkapnya",
                    color = KuramaGreen,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = detail.synopsis,
                  color = Color.White.copy(alpha = 0.84f),
                  fontSize = 13.sp,
                  lineHeight = 20.sp,
                  maxLines = if (expandSynopsis) Int.MAX_VALUE else 4,
                  overflow = TextOverflow.Ellipsis,
                )
                if (detail.studio.isNotBlank() || detail.season.isNotBlank()) {
                  Spacer(modifier = Modifier.height(10.dp))
                  Text(
                    text =
                      listOfNotNull(
                          detail.studio.takeIf { it.isNotBlank() }?.let { "Studio: $it" },
                          detail.season.takeIf { it.isNotBlank() }?.let { "Musim: $it" },
                        )
                        .joinToString("  •  "),
                    color = KuramaGold,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                  )
                }
              }
            }
          }

          // More Information Card (MyAnimeList full Information sheet)
          item {
            MoreInformationCard(
              detail = detail,
              malInfo = malInfo,
              isLoading = malExtendedInfoState.isLoading,
              accentColor = backdropPalette.secondary,
              onOpenFullInfo = { showMoreInfoDialog = true },
            )
          }

          // Characters & Voice Actors (MyAnimeList paired horizontal layout)
          item {
            CharactersAndVoiceActorsSection(
              characters = malInfo?.characters.orEmpty(),
              isLoading = malExtendedInfoState.isLoading,
              accentColor = backdropPalette.vibrant,
            )
          }

          // Clean Episodes Header
          item {
            Row(
              modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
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
                  text = "Daftar Episode",
                  fontFamily = OutfitFontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 17.sp,
                  color = Color.White,
                )
              }
              Box(
                modifier =
                  Modifier.liquidGlass(
                    shape = RoundedCornerShape(50),
                    tintColor = backdropPalette.vibrant,
                    baseAlpha = 0.32f,
                    tintAlpha = 0.18f,
                    borderWidth = 0.5.dp,
                  ),
              ) {
                Text(
                  text = "${detail.episodes.size} Ep",
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                  fontSize = 11.sp,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }
          }

          // Liquid Glass Episode Items
          items(detail.episodes, key = { "ep_${it.number}" }) { ep ->
            val isLastWatched = lastHistory?.episodeNumber == ep.number
            val itemTint = if (isLastWatched) KuramaGreen else backdropPalette.vibrant

            LiquidGlassSurface(
              shape = RoundedCornerShape(16.dp),
              tintColor = itemTint,
              baseAlpha = if (isLastWatched) 0.48f else 0.34f,
              tintAlpha = if (isLastWatched) 0.22f else 0.13f,
              borderWidth = if (isLastWatched) 1.1.dp else 0.8.dp,
              topSheenAlpha = 0.11f,
              modifier =
                Modifier.fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 4.dp)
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
                      Modifier.size(36.dp)
                        .let { base ->
                          if (isLastWatched) {
                            base.clip(CircleShape)
                              .background(KuramaGreen)
                              .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                          } else {
                            base.liquidGlass(
                              shape = CircleShape,
                              tintColor = backdropPalette.vibrant,
                              baseAlpha = 0.38f,
                              tintAlpha = 0.22f,
                              borderWidth = 0.8.dp,
                              topSheenAlpha = 0.12f,
                            )
                          }
                        },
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
                  modifier = Modifier.size(48.dp).testTag("download_ep_${ep.number}"),
                ) {
                  Box(
                    modifier =
                      Modifier.size(38.dp)
                        .liquidGlass(
                          shape = CircleShape,
                          tintColor = backdropPalette.vibrant,
                          baseAlpha = 0.34f,
                          tintAlpha = 0.18f,
                          borderWidth = 0.7.dp,
                          topSheenAlpha = 0.10f,
                        ),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Download,
                      contentDescription = "Unduh ${ep.label}",
                      tint = Color.White.copy(alpha = 0.90f),
                      modifier = Modifier.size(19.dp),
                    )
                  }
                }
              }
            }
          }

          if (detail.relatedAnime.isNotEmpty()) {
            item {
              Spacer(modifier = Modifier.height(10.dp))
              LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
                shape = RoundedCornerShape(22.dp),
                tintColor = backdropPalette.secondary,
                baseAlpha = 0.36f,
                tintAlpha = 0.14f,
                borderWidth = 0.9.dp,
                topSheenAlpha = 0.10f,
              ) {
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                  ) {
                    Box(
                      modifier =
                        Modifier.width(4.dp)
                          .height(18.dp)
                          .clip(RoundedCornerShape(2.dp))
                          .background(
                            Brush.verticalGradient(
                              colors = listOf(KuramaGreen, backdropPalette.secondary),
                            ),
                          ),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text = "Rekomendasi Terkait",
                      fontFamily = OutfitFontFamily,
                      fontWeight = FontWeight.Bold,
                      fontSize = 17.sp,
                      color = Color.White,
                    )
                  }
                  Spacer(modifier = Modifier.height(10.dp))
                  LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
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

        if (showMoreInfoDialog) {
          MalInformationDialog(
            detail = detail,
            malInfo = malInfo,
            onDismiss = { showMoreInfoDialog = false },
          )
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

    if (malSyncPickerState != null) {
      val detail = (detailState as? UiState.Success)?.data
      MalSyncDialog(
        state = malSyncPickerState,
        totalHint = detail?.totalEpisodes?.filter { it.isDigit() }?.toIntOrNull() ?: detail?.episodes?.size ?: 0,
        onSearch = onSearchMalCandidates,
        onSelectCandidate = onSelectMalCandidate,
        onSelectStatus = onUpdateMalStatus,
        onUpdateEpisodes = onUpdateMalEpisodes,
        onUpdateScore = onUpdateMalScore,
        onSave = onSubmitMalSync,
        onDismiss = onDismissMalSync,
      )
    }

    if (!downloadFeedbackMessage.isNullOrBlank()) {
      LaunchedEffect(downloadFeedbackMessage) {
        delay(2600L)
        onClearDownloadFeedback()
      }
      LiquidGlassSurface(
        tintColor = KuramaGreen,
        shape = RoundedCornerShape(16.dp),
        baseAlpha = 0.54f,
        tintAlpha = 0.22f,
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
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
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

@Composable
private fun MalSyncDialog(
  state: MalSyncPickerState,
  totalHint: Int,
  onSearch: (String) -> Unit,
  onSelectCandidate: (MalAnimeCandidate) -> Unit,
  onSelectStatus: (MalStatus) -> Unit,
  onUpdateEpisodes: (Int) -> Unit,
  onUpdateScore: (Int) -> Unit,
  onSave: () -> Unit,
  onDismiss: () -> Unit,
) {
  var queryText by remember(state.searchQuery) { mutableStateOf(state.searchQuery) }
  val maxEps = state.selectedCandidate?.numEpisodes?.takeIf { it > 0 } ?: totalHint

  AlertDialog(
    onDismissRequest = { if (!state.isSaving) onDismiss() },
    containerColor = Color(0xFF171B26),
    title = {
      Text(
        text = "Sinkronisasi MyAnimeList",
        color = Color.White,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Search query override to match exact MAL entry
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          OutlinedTextField(
            value = queryText,
            onValueChange = { queryText = it },
            singleLine = true,
            label = { Text("Cari judul di MAL", fontSize = 12.sp) },
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = KuramaGreen,
                unfocusedBorderColor = BorderSubtle,
              ),
            modifier = Modifier.weight(1f),
          )
          IconButton(
            onClick = { onSearch(queryText) },
            enabled = !state.isLoading && queryText.isNotBlank(),
            modifier = Modifier.size(48.dp).testTag("mal_dialog_search_button"),
          ) {
            Icon(Icons.Rounded.Search, contentDescription = "Cari anime di MyAnimeList", tint = KuramaGreen)
          }
        }

        if (state.isLoading) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            CircularProgressIndicator(color = KuramaGreen, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Mencari di MyAnimeList...", color = Color.White, fontSize = 12.sp)
          }
        } else if (state.candidates.isNotEmpty()) {
          LazyColumn(
            modifier = Modifier.fillMaxWidth().height(132.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            items(state.candidates, key = { it.malId }) { cand ->
              val selected = state.selectedCandidate?.malId == cand.malId
              Surface(
                color = if (selected) Color(0xFF2E51A2).copy(alpha = 0.34f) else DarkSurfaceElevated,
                border = BorderStroke(if (selected) 1.dp else 0.6.dp, if (selected) KuramaGreen else BorderSubtle),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().clickable { onSelectCandidate(cand) },
              ) {
                Row(
                  modifier = Modifier.padding(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  if (cand.posterUrl.isNotBlank()) {
                    AsyncImage(
                      model = cand.posterUrl,
                      contentDescription = cand.title,
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.width(36.dp).height(50.dp).clip(RoundedCornerShape(6.dp)),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                  }
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = cand.title,
                      color = Color.White,
                      fontWeight = FontWeight.SemiBold,
                      fontSize = 12.sp,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    val epLabel = if (cand.numEpisodes > 0) "${cand.numEpisodes} Ep" else "? Ep"
                    val myInfo = cand.myStatus?.let { " • List: ${it.labelId} (${cand.myWatchedEpisodes})" }.orEmpty()
                    Text(
                      text = "${cand.mediaType.uppercase()} • $epLabel$myInfo",
                      color = if (selected) KuramaGreen else TextSecondary,
                      fontSize = 10.sp,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
          }
        }

        if (!state.errorMessage.isNullOrBlank()) {
          Text(text = state.errorMessage, color = Color(0xFFFFB4AB), fontSize = 11.sp)
        }

        // Status chips
        Text("Status Tontonan", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          MalStatus.entries.forEach { st ->
            val active = state.selectedStatus == st
            Surface(
              color = if (active) KuramaGreen else DarkSurfaceElevated,
              shape = RoundedCornerShape(50),
              modifier = Modifier.clip(RoundedCornerShape(50)).clickable { onSelectStatus(st) },
            ) {
              Text(
                text = st.labelId,
                color = if (active) Color.Black else Color.White,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              )
            }
          }
        }

        // Episode counter
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Episode: ${state.watchedEpisodes}${if (maxEps > 0) " / $maxEps" else ""}",
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
              color = DarkSurfaceElevated,
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.clickable { onUpdateEpisodes(state.watchedEpisodes - 1) },
            ) {
              Text("-1", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
            }
            Surface(
              color = DarkSurfaceElevated,
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.clickable { onUpdateEpisodes(state.watchedEpisodes + 1) },
            ) {
              Text("+1", color = KuramaGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
            }
            if (maxEps > 0) {
              Surface(
                color = DarkSurfaceElevated,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.clickable { onUpdateEpisodes(maxEps) },
              ) {
                Text("Semua", color = KuramaGold, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
              }
            }
          }
        }

        // Score picker (0..10)
        Text(
          text = if (state.selectedScore > 0) "Skor MAL: ${state.selectedScore}/10" else "Skor MAL: Belum dinilai",
          color = TextSecondary,
          fontSize = 11.sp,
          fontWeight = FontWeight.SemiBold,
        )
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          (0..10).forEach { sc ->
            val active = state.selectedScore == sc
            Surface(
              color = if (active) KuramaGold else DarkSurfaceElevated,
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.clickable { onUpdateScore(sc) },
            ) {
              Text(
                text = if (sc == 0) "-" else sc.toString(),
                color = if (active) Color.Black else Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
              )
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onSave,
        enabled = !state.isSaving && !state.isLoading && state.selectedCandidate != null,
        colors = ButtonDefaults.buttonColors(containerColor = KuramaGreen, contentColor = Color.Black),
        modifier = Modifier.testTag("mal_dialog_save_button"),
      ) {
        if (state.isSaving) {
          CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
        } else {
          Text("Simpan ke MAL", fontWeight = FontWeight.Bold)
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !state.isSaving) {
        Text("Batal", color = TextSecondary)
      }
    },
  )
}
