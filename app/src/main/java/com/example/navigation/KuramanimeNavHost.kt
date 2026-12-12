package com.example.navigation

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.AppContainer
import com.example.ui.components.CloudflareVerifyDialog
import com.example.ui.components.KuramanimeBottomNavBar
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.MainTab
import kotlinx.coroutines.delay
import com.example.ui.screens.DetailScreen
import com.example.ui.screens.DownloadScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MeScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.state.DetailViewModel
import com.example.ui.state.MainViewModel
import com.example.ui.state.PlayerViewModel
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.KuramaGreen
import kotlinx.serialization.Serializable

@Serializable object RouteMain

@Serializable data class RouteDetail(val animeId: String, val detailUrl: String)

@Serializable
data class RoutePlayer(
  val animeId: String,
  val slug: String,
  val animeTitle: String,
  val posterUrl: String,
  val detailUrl: String,
  val watchUrl: String,
  val episodeNumber: Int,
)

@Composable
fun KuramanimeNavHost(
  appContainer: AppContainer,
  malRedirectUri: Uri? = null,
  onConsumedMalRedirectUri: () -> Unit = {},
) {
  val context = LocalContext.current
  val navController = rememberNavController()
  val mainViewModel: MainViewModel = viewModel(factory = MainViewModel.factory(appContainer.repository))

  val malPendingAuthUri by mainViewModel.malPendingAuthUri.collectAsStateWithLifecycle()
  val malFeedbackMessage by mainViewModel.malFeedbackMessage.collectAsStateWithLifecycle()

  LaunchedEffect(malRedirectUri) {
    val uri = malRedirectUri ?: return@LaunchedEffect
    mainViewModel.handleMalRedirect(uri)
    onConsumedMalRedirectUri()
  }

  LaunchedEffect(malPendingAuthUri) {
    val authUri = malPendingAuthUri ?: return@LaunchedEffect
    runCatching {
      val intent = Intent(Intent.ACTION_VIEW, authUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      context.startActivity(intent)
    }
    mainViewModel.clearPendingMalAuthUri()
  }

  var verifyUrl by remember { mutableStateOf<String?>(null) }
  var selectedTab by remember { mutableStateOf(MainTab.HOME) }
  var meInitialSection by remember { mutableIntStateOf(0) }

  NavHost(navController = navController, startDestination = RouteMain) {
    composable<RouteMain> {
      val selectedCategory by mainViewModel.selectedCategory.collectAsStateWithLifecycle()
      val homeState by mainViewModel.homeState.collectAsStateWithLifecycle()
      val loadingMoreSections by mainViewModel.loadingMoreSections.collectAsStateWithLifecycle()
      val exhaustedSections by mainViewModel.exhaustedSections.collectAsStateWithLifecycle()
      val exploreQuery by mainViewModel.exploreQuery.collectAsStateWithLifecycle()
      val exploreGenre by mainViewModel.exploreGenre.collectAsStateWithLifecycle()
      val exploreStatus by mainViewModel.exploreStatus.collectAsStateWithLifecycle()
      val exploreState by mainViewModel.exploreState.collectAsStateWithLifecycle()
      val selectedDay by mainViewModel.selectedDay.collectAsStateWithLifecycle()
      val scheduleState by mainViewModel.scheduleState.collectAsStateWithLifecycle()
      val preferences by mainViewModel.preferences.collectAsStateWithLifecycle()
      val history by mainViewModel.history.collectAsStateWithLifecycle()
      val bookmarks by mainViewModel.bookmarks.collectAsStateWithLifecycle()
      val downloads by mainViewModel.downloads.collectAsStateWithLifecycle()
      val malSession by mainViewModel.malSession.collectAsStateWithLifecycle()
      val malAutoSync by mainViewModel.malAutoSync.collectAsStateWithLifecycle()
      val malSyncLinks by mainViewModel.malSyncLinks.collectAsStateWithLifecycle()
      val malIsBusy by mainViewModel.malIsBusy.collectAsStateWithLifecycle()

      var tabBackdropAccent by remember { mutableStateOf(KuramaGreen) }

      Scaffold(
        containerColor = DarkBackground,
        bottomBar = {
          KuramanimeBottomNavBar(
            selectedTab = selectedTab,
            onSelectTab = {
              meInitialSection = 0
              selectedTab = it
            },
            useLiquidGlass = true,
            accentTint = tabBackdropAccent,
          )
        },
      ) { innerPadding ->
        val bottomBarPadding = innerPadding.calculateBottomPadding()
        Box(modifier = Modifier.fillMaxSize()) {
          when (selectedTab) {
            MainTab.HOME -> {
              HomeScreen(
                selectedCategory = selectedCategory,
                homeState = homeState,
                history = history,
                loadingMoreSections = loadingMoreSections,
                exhaustedSections = exhaustedSections,
                onSelectCategory = { mainViewModel.selectCategory(it) },
                onSearchClick = { selectedTab = MainTab.EXPLORE },
                onAnimeClick = { anime ->
                  navController.navigate(RouteDetail(animeId = anime.id, detailUrl = anime.detailUrl))
                },
                onHeroPlayClick = { anime ->
                  navController.navigate(RouteDetail(animeId = anime.id, detailUrl = anime.detailUrl))
                },
                onLoadMoreSection = { section -> mainViewModel.loadMoreHomeSection(section) },
                onRetry = { mainViewModel.loadHome() },
                onOpenBrowserVerify = { url -> verifyUrl = url },
                bottomContentPadding = bottomBarPadding,
                onBackdropAccentChanged = { tabBackdropAccent = it },
              )
            }

            MainTab.EXPLORE -> {
              ExploreScreen(
                query = exploreQuery,
                selectedGenre = exploreGenre,
                selectedStatus = exploreStatus,
                exploreState = exploreState,
                onUpdateFilters = { q, g, s ->
                  mainViewModel.updateExploreFilters(query = q, genre = g, status = s)
                },
                onLoadMore = { mainViewModel.loadNextExplorePage() },
                onAnimeClick = { anime ->
                  navController.navigate(RouteDetail(animeId = anime.id, detailUrl = anime.detailUrl))
                },
                onOpenBrowserVerify = { url -> verifyUrl = url },
                bottomContentPadding = bottomBarPadding,
                onBackdropAccentChanged = { tabBackdropAccent = it },
              )
            }

            MainTab.SCHEDULE -> {
              ScheduleScreen(
                selectedDay = selectedDay,
                scheduleState = scheduleState,
                onSelectDay = { mainViewModel.selectScheduleDay(it) },
                onRefresh = { mainViewModel.loadSchedule() },
                onAnimeClick = { anime ->
                  navController.navigate(RouteDetail(animeId = anime.id, detailUrl = anime.detailUrl))
                },
                onOpenBrowserVerify = { url -> verifyUrl = url },
                bottomContentPadding = bottomBarPadding,
                onBackdropAccentChanged = { tabBackdropAccent = it },
              )
            }

            MainTab.DOWNLOAD -> {
              DownloadScreen(
                downloads = downloads,
                onPlayOffline = { dl ->
                  navController.navigate(
                    RoutePlayer(
                      animeId = dl.animeId,
                      slug = dl.slug,
                      animeTitle = dl.animeTitle,
                      posterUrl = dl.posterUrl,
                      detailUrl = "",
                      watchUrl = dl.sourceUrl,
                      episodeNumber = dl.episodeNumber,
                    ),
                  )
                },
                onRetryDownload = { mainViewModel.retryDownload(it) },
                onDeleteDownload = { mainViewModel.deleteDownload(it) },
                bottomContentPadding = bottomBarPadding,
                onBackdropAccentChanged = { tabBackdropAccent = it },
              )
            }

            MainTab.ME -> {
              MeScreen(
                preferences = preferences,
                history = history,
                bookmarks = bookmarks,
                malSession = malSession,
                malAutoSync = malAutoSync,
                malSyncLinks = malSyncLinks,
                isMalConfigured = mainViewModel.isMalConfigured,
                malIsBusy = malIsBusy,
                initialSection = meInitialSection,
                onResumeHistory = { hist ->
                  navController.navigate(
                    RoutePlayer(
                      animeId = hist.animeId,
                      slug = hist.slug,
                      animeTitle = hist.animeTitle,
                      posterUrl = hist.posterUrl,
                      detailUrl = hist.detailUrl,
                      watchUrl = hist.watchUrl,
                      episodeNumber = hist.episodeNumber,
                    ),
                  )
                },
                onOpenBookmark = { bm ->
                  navController.navigate(RouteDetail(animeId = bm.id, detailUrl = bm.detailUrl))
                },
                onClearHistory = { mainViewModel.clearHistory() },
                onToggleDefaultSmartEnhance = { mainViewModel.setDefaultSmartEnhance(it) },
                onSelectEnhanceMode = { mainViewModel.selectEnhanceMode(it) },
                onUpdateEnhanceTuning = { mode, sharp, cont, sat, bright ->
                  mainViewModel.updateEnhanceTuning(mode, sharp, cont, sat, bright)
                },
                onSelectDefaultDecoder = { mainViewModel.setDefaultDecoder(it) },
                onSelectSubtitleFontPreset = { mainViewModel.setSubtitleFontPreset(it) },
                onImportExternalSubtitleFont = { mainViewModel.importExternalSubtitleFont(it) },
                onUpdateSubtitleAppearance = { scale, outline, bottom ->
                  mainViewModel.updateSubtitleAppearance(scale, outline, bottom)
                },
                onUpdateBaseUrl = { mainViewModel.updateBaseUrl(it) },
                onOpenBrowserVerify = { url -> verifyUrl = url },
                onMalLogin = { mainViewModel.startMalLogin() },
                onMalLogout = { mainViewModel.logoutMal() },
                onMalRefreshProfile = { mainViewModel.refreshMalProfile() },
                onToggleMalAutoSync = { mainViewModel.setMalAutoSync(it) },
                onMalSyncAllHistory = { includeBookmarks ->
                  mainViewModel.syncAllHistoryToMal(includeBookmarks)
                },
                bottomContentPadding = bottomBarPadding,
                onBackdropAccentChanged = { tabBackdropAccent = it },
              )
            }
          }
        }
      }
    }

    composable<RouteDetail> { backStackEntry ->
      val args = backStackEntry.toRoute<RouteDetail>()
      val detailVm: DetailViewModel =
        viewModel(
          factory = DetailViewModel.factory(appContainer.repository, args.detailUrl, args.animeId),
        )
      val detailState by detailVm.detailState.collectAsStateWithLifecycle()
      val isBookmarked by detailVm.isBookmarked.collectAsStateWithLifecycle()
      val lastHistory by detailVm.lastHistory.collectAsStateWithLifecycle()
      val downloadPickerState by detailVm.downloadPickerState.collectAsStateWithLifecycle()
      val downloadFeedbackMessage by detailVm.downloadFeedbackMessage.collectAsStateWithLifecycle()
      val malSession by detailVm.malSession.collectAsStateWithLifecycle()
      val malLink by detailVm.malLink.collectAsStateWithLifecycle()
      val malSyncPickerState by detailVm.malSyncPickerState.collectAsStateWithLifecycle()
      val malExtendedInfoState by detailVm.malExtendedInfoState.collectAsStateWithLifecycle()
      val pvStreams by detailVm.pvStreamCandidates.collectAsStateWithLifecycle()
      val selectedPvIndex by detailVm.selectedPvIndex.collectAsStateWithLifecycle()
      val isResolvingPv by detailVm.isResolvingPv.collectAsStateWithLifecycle()

      DetailScreen(
        detailState = detailState,
        isBookmarked = isBookmarked,
        lastHistory = lastHistory,
        downloadPickerState = downloadPickerState,
        downloadFeedbackMessage = downloadFeedbackMessage,
        malSession = malSession,
        malLink = malLink,
        malSyncPickerState = malSyncPickerState,
        malExtendedInfoState = malExtendedInfoState,
        pvStreams = pvStreams,
        selectedPvIndex = selectedPvIndex,
        isResolvingPv = isResolvingPv,
        onSelectPv = { idx -> detailVm.selectPvIndex(idx) },
        onBack = { navController.popBackStack() },
        onToggleBookmark = { detailVm.toggleBookmark() },
        onPlayEpisode = { detail, ep ->
          navController.navigate(
            RoutePlayer(
              animeId = detail.id,
              slug = detail.slug,
              animeTitle = detail.title,
              posterUrl = detail.posterUrl,
              detailUrl = detail.detailUrl,
              watchUrl = ep.watchUrl,
              episodeNumber = ep.number,
            ),
          )
        },
        onDownloadEpisode = { ep -> detailVm.openDownloadPicker(ep) },
        onConfirmDownloadSource = { src -> detailVm.confirmDownloadWithSource(src) },
        onDismissDownloadPicker = { detailVm.dismissDownloadPicker() },
        onClearDownloadFeedback = { detailVm.clearDownloadFeedback() },
        onConnectMal = { mainViewModel.startMalLogin() },
        onOpenMalSync = { detailVm.openMalSyncDialog() },
        onQuickMarkCompletedMal = { detailVm.quickMarkCompletedOnMal() },
        onSearchMalCandidates = { q -> detailVm.searchMalCandidates(q) },
        onSelectMalCandidate = { cand -> detailVm.selectMalCandidate(cand) },
        onUpdateMalStatus = { st -> detailVm.updateMalDialogStatus(st) },
        onUpdateMalEpisodes = { eps -> detailVm.updateMalDialogEpisodes(eps) },
        onUpdateMalScore = { sc -> detailVm.updateMalDialogScore(sc) },
        onSubmitMalSync = { detailVm.submitMalSync() },
        onDismissMalSync = { detailVm.dismissMalSyncDialog() },
        onRelatedAnimeClick = { rel ->
          navController.navigate(RouteDetail(animeId = rel.id, detailUrl = rel.detailUrl))
        },
        onRetry = { detailVm.loadDetail() },
        onOpenBrowserVerify = { url -> verifyUrl = url },
      )
    }

    composable<RoutePlayer> { backStackEntry ->
      val args = backStackEntry.toRoute<RoutePlayer>()
      val playerVm: PlayerViewModel =
        viewModel(
          factory =
            PlayerViewModel.factory(
              repository = appContainer.repository,
              animeId = args.animeId,
              slug = args.slug,
              animeTitle = args.animeTitle,
              posterUrl = args.posterUrl,
              detailUrl = args.detailUrl,
              watchUrl = args.watchUrl,
              episodeNumber = args.episodeNumber,
            ),
        )
      val streamState by playerVm.streamState.collectAsStateWithLifecycle()
      val selectedSource by playerVm.selectedSource.collectAsStateWithLifecycle()
      val isResolvingSource by playerVm.isResolvingSource.collectAsStateWithLifecycle()
      val settings by playerVm.settings.collectAsStateWithLifecycle()
      val resumePositionMs by playerVm.resumePositionMs.collectAsStateWithLifecycle()
      val switchErrorMessage by playerVm.switchErrorMessage.collectAsStateWithLifecycle()

      VideoPlayerScreen(
        streamState = streamState,
        selectedSource = selectedSource,
        isResolvingSource = isResolvingSource,
        settings = settings,
        resumePositionMs = resumePositionMs,
        okHttpClient = appContainer.htmlFetcher.okHttpClient,
        switchErrorMessage = switchErrorMessage,
        onClearSwitchError = { playerVm.clearSwitchError() },
        onPlayerSourceError = { failed, isNet -> playerVm.fallbackToNextDirectSource(failed, isNet) },
        onSelectSource = { playerVm.selectSource(it) },
        onToggleSmartEnhance = { playerVm.toggleSmartEnhance() },
        onSelectEnhanceMode = { playerVm.selectEnhanceMode(it) },
        onUpdateSmartEnhance = { playerVm.updateSmartEnhanceConfig(it) },
        onSelectDecoder = { playerVm.setDecoderMode(it) },
        onCycleSpeed = { playerVm.cyclePlaybackSpeed() },
        onCycleAspectRatio = { playerVm.cycleAspectRatio() },
        onToggleLock = { playerVm.toggleLock() },
        onToggleMute = { playerVm.toggleMute() },
        onToggleMirror = { playerVm.toggleMirror() },
        onToggleVerticalFlip = { playerVm.toggleVerticalFlip() },
        onToggleNightMode = { playerVm.toggleNightMode() },
        onToggleVolumeBoost = { playerVm.toggleVolumeBoost() },
        onToggleBackgroundPlay = { playerVm.toggleBackgroundPlay() },
        onToggleLoop = { playerVm.toggleLoop() },
        onToggleAbRepeat = { playerVm.toggleAbRepeat(it) },
        onSetSleepTimer = { playerVm.setSleepTimer(it) },
        onSelectSubtitleFontPreset = { playerVm.selectSubtitleFontPreset(it) },
        onImportExternalSubtitleFont = { playerVm.importExternalSubtitleFont(it) },
        onUpdateSubtitleAppearance = { scale, outline, bottom ->
          playerVm.updateSubtitleAppearance(scale, outline, bottom)
        },
        onPersistProgress = { pos, dur -> playerVm.persistProgress(pos, dur) },
        onNavigateEpisode = { nextUrl, nextEp -> playerVm.loadEpisode(nextUrl, nextEp) },
        onOpenBrowserVerify = { url -> verifyUrl = url },
        onRetry = { playerVm.loadEpisode(args.watchUrl, args.episodeNumber, forceRefresh = true) },
        onExit = { navController.popBackStack() },
      )
    }
  }

  verifyUrl?.let { url ->
    CloudflareVerifyDialog(
      targetUrl = url,
      onDismiss = { verifyUrl = null },
      onVerified = { loadedUrl, capturedHtml ->
        if (!capturedHtml.isNullOrBlank()) {
          appContainer.htmlFetcher.storeVerifiedHtml(loadedUrl, capturedHtml)
          appContainer.htmlFetcher.storeVerifiedHtml(url, capturedHtml)
        }
        val schemeHost = Regex("^(https?://[^/]+)").find(loadedUrl)?.groupValues?.getOrNull(1)
        if (!schemeHost.isNullOrBlank() && schemeHost.contains("kuramanime", ignoreCase = true)) {
          mainViewModel.updateBaseUrl(schemeHost)
        } else {
          mainViewModel.refreshAllAfterVerification()
        }
        verifyUrl = null
      },
    )
  }

  if (!malFeedbackMessage.isNullOrBlank()) {
    LaunchedEffect(malFeedbackMessage) {
      delay(3400L)
      mainViewModel.clearMalFeedback()
    }
    Box(modifier = Modifier.fillMaxSize()) {
      LiquidGlassSurface(
        tintColor = Color(0xFF2E51A2),
        shape = RoundedCornerShape(16.dp),
        baseAlpha = 0.70f,
        tintAlpha = 0.28f,
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 78.dp),
      ) {
        Text(
          text = malFeedbackMessage.orEmpty(),
          color = Color.White,
          fontSize = 13.sp,
          fontWeight = FontWeight.Medium,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
      }
    }
  }
}
