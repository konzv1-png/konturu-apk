package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import android.net.Uri
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.VerifiedUser
import com.example.data.model.MalAuthSession
import com.example.data.model.MalSyncLink
import com.example.data.model.SubtitleFontPreset
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.ui.res.painterResource
import com.example.BuildConfig
import com.example.R
import com.example.data.local.BookmarkEntity
import com.example.data.local.HistoryEntity
import com.example.data.local.PlayerPreferences
import com.example.data.model.DecoderMode
import com.example.data.model.SmartEnhanceMode
import com.example.ui.components.AnimeBackdropPalette
import com.example.ui.components.AnimeLiquidGlassBackdrop
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.liquidGlass
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.KuramaEnhanceViolet
import com.example.ui.theme.KuramaGold
import com.example.ui.theme.KuramaGreen
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.TextSecondary

@Composable
fun MeScreen(
  preferences: PlayerPreferences,
  history: List<HistoryEntity>,
  bookmarks: List<BookmarkEntity>,
  malSession: MalAuthSession? = null,
  malAutoSync: Boolean = true,
  malSyncLinks: Map<String, MalSyncLink> = emptyMap(),
  isMalConfigured: Boolean = false,
  malIsBusy: Boolean = false,
  initialSection: Int = 0,
  onResumeHistory: (HistoryEntity) -> Unit,
  onOpenBookmark: (BookmarkEntity) -> Unit,
  onClearHistory: () -> Unit,
  onToggleDefaultSmartEnhance: (Boolean) -> Unit,
  onSelectEnhanceMode: (SmartEnhanceMode) -> Unit,
  onUpdateEnhanceTuning: (SmartEnhanceMode, Float, Float, Float, Float) -> Unit,
  onSelectDefaultDecoder: (DecoderMode) -> Unit,
  onSelectSubtitleFontPreset: (SubtitleFontPreset) -> Unit = {},
  onImportExternalSubtitleFont: (Uri) -> Unit = {},
  onUpdateSubtitleAppearance: (Float, Float, Float) -> Unit = { _, _, _ -> },
  onUpdateBaseUrl: (String) -> Unit,
  onOpenBrowserVerify: (String) -> Unit,
  onMalLogin: () -> Unit = {},
  onMalLogout: () -> Unit = {},
  onMalRefreshProfile: () -> Unit = {},
  onToggleMalAutoSync: (Boolean) -> Unit = {},
  onMalSyncAllHistory: (Boolean) -> Unit = {},
  bottomContentPadding: Dp = 0.dp,
  onBackdropAccentChanged: (Color) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  var selectedTab by remember(initialSection) { mutableIntStateOf(initialSection) }
  var showDomainDialog by remember { mutableStateOf(false) }
  var showSubtitleFontDialog by remember { mutableStateOf(false) }
  var includeBookmarksInSync by remember { mutableStateOf(true) }

  var backdropPalette by remember {
    mutableStateOf(
      AnimeBackdropPalette(
        dominant = Color(0xFF1E1A36),
        vibrant = KuramaGreen,
        secondary = KuramaEnhanceViolet,
      ),
    )
  }
  val featuredPosterUrl =
    history.firstOrNull { it.posterUrl.isNotBlank() }?.posterUrl
      ?: bookmarks.firstOrNull { it.posterUrl.isNotBlank() }?.posterUrl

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

    LazyColumn(
      modifier =
        Modifier
          .fillMaxSize()
          .windowInsetsPadding(WindowInsets.statusBars),
      contentPadding = PaddingValues(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 24.dp + bottomContentPadding),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
    item {
      LiquidGlassSurface(
        shape = RoundedCornerShape(20.dp),
        tintColor = backdropPalette.vibrant,
        baseAlpha = 0.36f,
        tintAlpha = 0.14f,
        borderWidth = 0.8.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
          Image(
            painter = painterResource(id = R.drawable.ic_kurama_brand_logo),
            contentDescription = "Logo Kuramanime",
            contentScale = ContentScale.Crop,
            modifier =
              Modifier.size(40.dp)
                .clip(CircleShape)
                .border(1.dp, Color.White.copy(alpha = 0.42f), CircleShape),
          )
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Saya & Pengaturan",
              fontFamily = OutfitFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 21.sp,
              color = Color.White,
            )
            Text(
              text = "Versi ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
              color = Color.White.copy(alpha = 0.72f),
              fontSize = 11.sp,
            )
          }
        }
      }
    }

    // MyAnimeList Account & Watch-List Sync Liquid Glass Card
    item {
      val malBlue = Color(0xFF2E51A2)
      LiquidGlassSurface(
        shape = RoundedCornerShape(22.dp),
        tintColor = malBlue,
        baseAlpha = 0.40f,
        tintAlpha = 0.22f,
        borderWidth = 0.9.dp,
        topSheenAlpha = 0.12f,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              if (malSession != null && malSession.pictureUrl.isNotBlank()) {
                AsyncImage(
                  model = malSession.pictureUrl,
                  contentDescription = "Avatar ${malSession.username}",
                  contentScale = ContentScale.Crop,
                  modifier =
                    Modifier.size(42.dp)
                      .clip(CircleShape)
                      .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                )
              } else {
                Box(
                  modifier =
                    Modifier.size(42.dp)
                      .clip(CircleShape)
                      .background(malBlue.copy(alpha = 0.85f))
                      .border(1.dp, Color.White.copy(alpha = 0.40f), CircleShape),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = malSession?.username?.take(2)?.uppercase() ?: "MAL",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                  )
                }
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = malSession?.username ?: "MyAnimeList Sync",
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                  fontSize = 16.sp,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text =
                    if (malSession != null) {
                      "Ditonton: ${malSession.watchingCount}  •  Selesai: ${malSession.completedCount}"
                    } else {
                      "Sinkronkan anime yang sedang ditonton & selesai ke akun MAL"
                    },
                  color = Color.White.copy(alpha = 0.78f),
                  fontSize = 12.sp,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }

            if (malSession != null) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                  onClick = onMalRefreshProfile,
                  enabled = !malIsBusy,
                  modifier = Modifier.size(48.dp).testTag("me_mal_refresh_button"),
                ) {
                  Icon(
                    Icons.Rounded.Refresh,
                    contentDescription = "Perbarui profil MyAnimeList",
                    tint = Color.White.copy(alpha = 0.88f),
                  )
                }
                IconButton(
                  onClick = onMalLogout,
                  enabled = !malIsBusy,
                  modifier = Modifier.size(48.dp).testTag("me_mal_logout_button"),
                ) {
                  Icon(
                    Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = "Keluar MyAnimeList",
                    tint = Color(0xFFFFB4AB),
                  )
                }
              }
            }
          }

          if (malSession == null) {
            if (!isMalConfigured) {
              Box(
                modifier =
                  Modifier.fillMaxWidth()
                    .liquidGlass(
                      shape = RoundedCornerShape(12.dp),
                      tintColor = KuramaGold,
                      baseAlpha = 0.36f,
                      tintAlpha = 0.14f,
                      borderWidth = 0.7.dp,
                    )
                    .padding(10.dp),
              ) {
                Text(
                  text =
                    "Client ID belum diatur. Tambahkan MAL_CLIENT_ID di panel Secrets AI Studio dan daftarkan Redirect URI: kuramanime://mal/callback",
                  color = KuramaGold,
                  fontSize = 11.sp,
                  lineHeight = 16.sp,
                )
              }
            }
            Button(
              onClick = onMalLogin,
              enabled = !malIsBusy,
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = malBlue,
                  contentColor = Color.White,
                ),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("me_mal_login_button"),
            ) {
              if (malIsBusy) {
                CircularProgressIndicator(
                  color = Color.White,
                  modifier = Modifier.size(18.dp),
                  strokeWidth = 2.dp,
                )
              } else {
                Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Login dengan MyAnimeList", fontWeight = FontWeight.Bold, fontSize = 14.sp)
              }
            }
          } else {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Auto-Sync Saat Nonton", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text(
                  "Perbarui episode & status selesai otomatis di MAL",
                  color = Color.White.copy(alpha = 0.70f),
                  fontSize = 11.sp,
                )
              }
              Switch(
                checked = malAutoSync,
                onCheckedChange = onToggleMalAutoSync,
                colors =
                  SwitchDefaults.colors(
                    checkedThumbColor = Color.Black,
                    checkedTrackColor = KuramaGreen,
                  ),
                modifier = Modifier.testTag("me_mal_autosync_switch"),
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Box(
                modifier =
                  Modifier.liquidGlass(
                    shape = RoundedCornerShape(12.dp),
                    tintColor = if (includeBookmarksInSync) KuramaGreen else malBlue,
                    baseAlpha = if (includeBookmarksInSync) 0.44f else 0.30f,
                    tintAlpha = if (includeBookmarksInSync) 0.22f else 0.12f,
                    borderWidth = 0.7.dp,
                  )
                    .clickable { includeBookmarksInSync = !includeBookmarksInSync }
                    .padding(horizontal = 10.dp, vertical = 10.dp)
                    .testTag("me_mal_include_bookmarks_chip"),
              ) {
                Text(
                  text = if (includeBookmarksInSync) "✓ +Favorit" else "+Favorit",
                  color = if (includeBookmarksInSync) KuramaGreen else Color.White.copy(alpha = 0.80f),
                  fontSize = 12.sp,
                  fontWeight = FontWeight.SemiBold,
                )
              }

              Button(
                onClick = { onMalSyncAllHistory(includeBookmarksInSync) },
                enabled = !malIsBusy && (history.isNotEmpty() || (includeBookmarksInSync && bookmarks.isNotEmpty())),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = KuramaGreen,
                    contentColor = Color.Black,
                  ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("me_mal_sync_all_button"),
              ) {
                if (malIsBusy) {
                  CircularProgressIndicator(
                    color = Color.Black,
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text("Menyinkronkan...", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                } else {
                  Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "Sinkronkan Sekarang",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                  )
                }
              }
            }
          }
        }
      }
    }

    // Smart Enhance & Player Settings Liquid Glass Card
    item {
      LiquidGlassSurface(
        shape = RoundedCornerShape(22.dp),
        tintColor = backdropPalette.vibrant,
        baseAlpha = 0.38f,
        tintAlpha = 0.14f,
        borderWidth = 0.9.dp,
        topSheenAlpha = 0.10f,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = KuramaGreen)
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text("Smart Enhance Otomatis", color = Color.White, fontWeight = FontWeight.SemiBold)
                Text(
                  "Mode: ${preferences.enhanceMode.label} • Saturasi ${(preferences.enhanceSaturation * 100).toInt()}%",
                  color = Color.White.copy(alpha = 0.74f),
                  fontSize = 12.sp,
                )
              }
            }
            Switch(
              checked = preferences.defaultSmartEnhance,
              onCheckedChange = onToggleDefaultSmartEnhance,
              colors =
                SwitchDefaults.colors(
                  checkedThumbColor = Color.Black,
                  checkedTrackColor = KuramaGreen,
                ),
              modifier = Modifier.testTag("me_smart_enhance_switch"),
            )
          }

          // Mode Selector: Standar | Vivid | Sinematik | Kustom
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            SmartEnhanceMode.entries.forEach { mode ->
              val active = preferences.enhanceMode == mode
              Box(
                modifier =
                  Modifier.liquidGlass(
                    shape = RoundedCornerShape(50),
                    tintColor = if (active) KuramaGreen else backdropPalette.vibrant,
                    baseAlpha = if (active) 0.50f else 0.34f,
                    tintAlpha = if (active) 0.30f else 0.14f,
                    borderWidth = if (active) 1.dp else 0.7.dp,
                  )
                    .clickable { onSelectEnhanceMode(mode) }
                    .padding(horizontal = 13.dp, vertical = 7.dp)
                    .testTag("me_enhance_mode_${mode.name.lowercase()}"),
              ) {
                Text(
                  text = mode.label,
                  color = if (active) KuramaGreen else Color.White.copy(alpha = 0.85f),
                  fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                  fontSize = 12.sp,
                )
              }
            }
          }

          // Quick Saturation Slider
          Column(modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text("Saturasi Smart Enhance", color = Color.White.copy(alpha = 0.76f), fontSize = 12.sp)
              Text(
                "${(preferences.enhanceSaturation * 100).toInt()}%",
                color = KuramaGreen,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
              )
            }
            Slider(
              value = preferences.enhanceSaturation,
              onValueChange = { sat ->
                onUpdateEnhanceTuning(
                  SmartEnhanceMode.CUSTOM,
                  preferences.enhanceSharpness,
                  preferences.enhanceContrast,
                  sat,
                  preferences.enhanceBrightness,
                )
              },
              valueRange = 0.5f..1.8f,
              colors =
                SliderDefaults.colors(
                  thumbColor = KuramaGreen,
                  activeTrackColor = KuramaGreen,
                  inactiveTrackColor = Color.White.copy(alpha = 0.16f),
                ),
              modifier = Modifier.height(30.dp),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("Decoder Default", color = Color.White, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              DecoderMode.entries.forEach { mode ->
                val active = preferences.defaultDecoder == mode
                Box(
                  modifier =
                    Modifier.liquidGlass(
                      shape = RoundedCornerShape(10.dp),
                      tintColor = if (active) KuramaGreen else backdropPalette.vibrant,
                      baseAlpha = if (active) 0.50f else 0.34f,
                      tintAlpha = if (active) 0.28f else 0.14f,
                      borderWidth = if (active) 1.dp else 0.7.dp,
                    )
                      .clickable { onSelectDefaultDecoder(mode) }
                      .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                  Text(
                    text = mode.badgeLabel,
                    color = if (active) KuramaGreen else Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                  )
                }
              }
            }
          }

          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { showSubtitleFontDialog = true }
                .padding(vertical = 4.dp)
                .testTag("me_subtitle_font_row"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            val activeFontLabel =
              if (preferences.subtitleFontPreset == SubtitleFontPreset.EXTERNAL && preferences.customSubtitleFontName.isNotBlank()) {
                preferences.customSubtitleFontName
              } else {
                preferences.subtitleFontPreset.label
              }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Icon(Icons.Rounded.TextFields, contentDescription = null, tint = KuramaGold)
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text("Pengaturan Subtitle MKV", color = Color.White, fontWeight = FontWeight.SemiBold)
                Text(
                  "$activeFontLabel • ${(preferences.subtitleFontScale * 100).toInt()}% • Outline ${(preferences.subtitleOutlineThickness * 1000).toInt()}",
                  color = Color.White.copy(alpha = 0.72f),
                  fontSize = 12.sp,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            Text("Atur", color = KuramaGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
          }

          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { showDomainDialog = true }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Icon(Icons.Rounded.Language, contentDescription = null, tint = KuramaGold)
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text("Domain Sumber Kuramanime", color = Color.White, fontWeight = FontWeight.SemiBold)
                Text(preferences.baseUrl, color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp)
              }
            }
            Text("Ubah", color = KuramaGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
          }

          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { onOpenBrowserVerify(preferences.baseUrl) }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = KuramaGold)
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text("Verifikasi Browser (Cloudflare)", color = Color.White, fontWeight = FontWeight.SemiBold)
              Text("Ketuk jika daftar anime atau video perlu verifikasi", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp)
            }
          }
        }
      }
    }

    // History vs Bookmarks Liquid Glass Toggle
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier.weight(1f)
              .liquidGlass(
                shape = RoundedCornerShape(14.dp),
                tintColor = if (selectedTab == 0) KuramaGreen else backdropPalette.vibrant,
                baseAlpha = if (selectedTab == 0) 0.50f else 0.34f,
                tintAlpha = if (selectedTab == 0) 0.28f else 0.14f,
                borderWidth = if (selectedTab == 0) 1.dp else 0.7.dp,
              )
              .clickable { selectedTab = 0 }
              .padding(vertical = 11.dp),
          contentAlignment = Alignment.Center,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              Icons.Rounded.History,
              contentDescription = null,
              tint = if (selectedTab == 0) KuramaGreen else Color.White,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              "Riwayat (${history.size})",
              color = if (selectedTab == 0) KuramaGreen else Color.White,
              fontWeight = FontWeight.Bold,
              fontSize = 13.sp,
            )
          }
        }

        Box(
          modifier =
            Modifier.weight(1f)
              .liquidGlass(
                shape = RoundedCornerShape(14.dp),
                tintColor = if (selectedTab == 1) KuramaGreen else backdropPalette.vibrant,
                baseAlpha = if (selectedTab == 1) 0.50f else 0.34f,
                tintAlpha = if (selectedTab == 1) 0.28f else 0.14f,
                borderWidth = if (selectedTab == 1) 1.dp else 0.7.dp,
              )
              .clickable { selectedTab = 1 }
              .padding(vertical = 11.dp),
          contentAlignment = Alignment.Center,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              Icons.Rounded.Bookmark,
              contentDescription = null,
              tint = if (selectedTab == 1) KuramaGreen else Color.White,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              "Favorit (${bookmarks.size})",
              color = if (selectedTab == 1) KuramaGreen else Color.White,
              fontWeight = FontWeight.Bold,
              fontSize = 13.sp,
            )
          }
        }

        if (selectedTab == 0 && history.isNotEmpty()) {
          IconButton(
            onClick = onClearHistory,
            modifier = Modifier.size(48.dp),
          ) {
            Box(
              modifier =
                Modifier.size(38.dp)
                  .liquidGlass(
                    shape = CircleShape,
                    tintColor = backdropPalette.secondary,
                    baseAlpha = 0.36f,
                    tintAlpha = 0.16f,
                    borderWidth = 0.7.dp,
                  ),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Rounded.DeleteSweep, contentDescription = "Hapus riwayat", tint = Color.White.copy(alpha = 0.85f))
            }
          }
        }
      }
    }

    if (selectedTab == 0) {
      if (history.isEmpty()) {
        item {
          Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Belum ada riwayat tontonan.",
              color = Color.White.copy(alpha = 0.72f),
              fontSize = 13.sp,
            )
          }
        }
      } else {
        items(history, key = { it.animeId }) { item ->
          LiquidGlassSurface(
            shape = RoundedCornerShape(16.dp),
            tintColor = backdropPalette.vibrant,
            baseAlpha = 0.36f,
            tintAlpha = 0.14f,
            borderWidth = 0.8.dp,
            modifier = Modifier.fillMaxWidth().clickable { onResumeHistory(item) },
          ) {
            Row(
              modifier = Modifier.padding(10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              AsyncImage(
                model = item.posterUrl,
                contentDescription = item.animeTitle,
                contentScale = ContentScale.Crop,
                modifier =
                  Modifier.width(64.dp)
                    .height(86.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(BorderStroke(0.8.dp, Color.White.copy(alpha = 0.30f)), RoundedCornerShape(10.dp)),
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = item.animeTitle,
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                  fontSize = 14.sp,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "${item.episodeLabel} • ${formatTime(item.positionMs)} / ${formatTime(item.durationMs)}",
                  color = KuramaGreen,
                  fontSize = 12.sp,
                )
                Spacer(modifier = Modifier.height(6.dp))
                val progress =
                  if (item.durationMs > 0) item.positionMs.toFloat() / item.durationMs.toFloat()
                  else 0f
                LinearProgressIndicator(
                  progress = { progress.coerceIn(0f, 1f) },
                  color = KuramaGreen,
                  trackColor = Color.White.copy(alpha = 0.18f),
                  modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(4.dp)),
                )
                malSyncLinks[item.animeId]?.let { link ->
                  Spacer(modifier = Modifier.height(5.dp))
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                      Icons.Rounded.CloudDone,
                      contentDescription = null,
                      tint = Color(0xFF7FA6FF),
                      modifier = Modifier.size(13.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                      text = "MAL: ${link.syncedStatus.labelId} • Ep ${link.syncedWatchedEpisodes}",
                      color = Color(0xFFAAC4FF),
                      fontSize = 11.sp,
                      fontWeight = FontWeight.Medium,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
              IconButton(onClick = { onResumeHistory(item) }) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Lanjutkan", tint = KuramaGreen)
              }
            }
          }
        }
      }
    } else {
      if (bookmarks.isEmpty()) {
        item {
          Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Belum ada anime di koleksi favorit.",
              color = Color.White.copy(alpha = 0.72f),
              fontSize = 13.sp,
            )
          }
        }
      } else {
        items(bookmarks, key = { it.id }) { bm ->
          LiquidGlassSurface(
            shape = RoundedCornerShape(16.dp),
            tintColor = backdropPalette.secondary,
            baseAlpha = 0.36f,
            tintAlpha = 0.14f,
            borderWidth = 0.8.dp,
            modifier = Modifier.fillMaxWidth().clickable { onOpenBookmark(bm) },
          ) {
            Row(
              modifier = Modifier.padding(10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              AsyncImage(
                model = bm.posterUrl,
                contentDescription = bm.title,
                contentScale = ContentScale.Crop,
                modifier =
                  Modifier.width(64.dp)
                    .height(86.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(BorderStroke(0.8.dp, Color.White.copy(alpha = 0.30f)), RoundedCornerShape(10.dp)),
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = bm.title,
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                  fontSize = 14.sp,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = listOf(bm.status, bm.episodeText).filter { it.isNotBlank() }.joinToString(" • "),
                  color = Color.White.copy(alpha = 0.74f),
                  fontSize = 12.sp,
                )
              }
            }
          }
        }
      }
    }
  }

  if (showDomainDialog) {
    var urlInput by remember { mutableStateOf(preferences.baseUrl) }
    AlertDialog(
      onDismissRequest = { showDomainDialog = false },
      containerColor = DarkSurfaceElevated,
      title = { Text("Ubah Domain Kuramanime", color = Color.White, fontWeight = FontWeight.Bold) },
      text = {
        OutlinedTextField(
          value = urlInput,
          onValueChange = { urlInput = it },
          singleLine = true,
          label = { Text("Base URL") },
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onUpdateBaseUrl(urlInput)
            showDomainDialog = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = KuramaGreen, contentColor = Color.Black),
        ) { Text("Simpan", fontWeight = FontWeight.Bold) }
      },
      dismissButton = {
        TextButton(onClick = { showDomainDialog = false }) { Text("Batal", color = TextSecondary) }
      },
    )
  }
  if (showSubtitleFontDialog) {
    SubtitleFontSelectorDialog(
      currentPreset = preferences.subtitleFontPreset,
      customFontPath = preferences.customSubtitleFontPath,
      customFontName = preferences.customSubtitleFontName,
      fontScale = preferences.subtitleFontScale,
      outlineThickness = preferences.subtitleOutlineThickness,
      bottomPaddingDp = preferences.subtitleBottomPaddingDp,
      accentColor = KuramaGreen,
      onSelectPreset = onSelectSubtitleFontPreset,
      onImportExternalFont = onImportExternalSubtitleFont,
      onUpdateAppearance = onUpdateSubtitleAppearance,
      onDismiss = { showSubtitleFontDialog = false },
    )
  }
  }
}

private fun formatTime(ms: Long): String {
  val totalSec = (ms / 1000L).coerceAtLeast(0L)
  val min = totalSec / 60L
  val sec = totalSec % 60L
  return String.format("%02d:%02d", min, sec)
}
