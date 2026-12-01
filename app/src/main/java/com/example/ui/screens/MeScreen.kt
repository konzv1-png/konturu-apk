package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import android.net.Uri
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.VerifiedUser
import com.example.data.model.SubtitleFontPreset
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.KuramaGold
import com.example.ui.theme.KuramaGreen
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.TextSecondary

@Composable
fun MeScreen(
  preferences: PlayerPreferences,
  history: List<HistoryEntity>,
  bookmarks: List<BookmarkEntity>,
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
  modifier: Modifier = Modifier,
) {
  var selectedTab by remember(initialSection) { mutableIntStateOf(initialSection) }
  var showDomainDialog by remember { mutableStateOf(false) }
  var showSubtitleFontDialog by remember { mutableStateOf(false) }

  Box(modifier = modifier.fillMaxSize()) {
    LazyColumn(
      modifier =
        Modifier
          .fillMaxSize()
          .background(DarkBackground)
          .windowInsetsPadding(WindowInsets.statusBars),
      contentPadding = PaddingValues(14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
    item {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Image(
          painter = painterResource(id = R.drawable.ic_kurama_brand_logo),
          contentDescription = "Logo Kuramanime",
          contentScale = ContentScale.Crop,
          modifier = Modifier.size(36.dp).clip(CircleShape),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Saya & Pengaturan",
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            color = Color.White,
          )
          Text(
            text = "Versi ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
            color = TextSecondary,
            fontSize = 11.sp,
          )
        }
      }
    }

    // Smart Enhance & Player Settings Card
    item {
      Surface(
        color = DarkSurfaceElevated,
        shape = RoundedCornerShape(14.dp),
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
                  color = TextSecondary,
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
                  Modifier.clip(RoundedCornerShape(50))
                    .background(if (active) KuramaGreen else DarkBackground)
                    .clickable { onSelectEnhanceMode(mode) }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("me_enhance_mode_${mode.name.lowercase()}"),
              ) {
                Text(
                  text = mode.label,
                  color = if (active) Color.Black else Color.White,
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
              Text("Saturasi Smart Enhance", color = TextSecondary, fontSize = 12.sp)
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
                  inactiveTrackColor = DarkBackground,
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
                    Modifier.clip(RoundedCornerShape(8.dp))
                      .background(if (active) KuramaGreen else DarkBackground)
                      .clickable { onSelectDefaultDecoder(mode) }
                      .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                  Text(
                    text = mode.badgeLabel,
                    color = if (active) Color.Black else Color.White,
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
                .clip(RoundedCornerShape(8.dp))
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
                  color = TextSecondary,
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
                .clip(RoundedCornerShape(8.dp))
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
                Text(preferences.baseUrl, color = TextSecondary, fontSize = 12.sp)
              }
            }
            Text("Ubah", color = KuramaGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
          }

          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable { onOpenBrowserVerify(preferences.baseUrl) }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = KuramaGold)
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text("Verifikasi Browser (Cloudflare)", color = Color.White, fontWeight = FontWeight.SemiBold)
              Text("Ketuk jika daftar anime atau video perlu verifikasi", color = TextSecondary, fontSize = 12.sp)
            }
          }
        }
      }
    }

    // History vs Bookmarks Toggle
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier.weight(1f)
              .clip(RoundedCornerShape(10.dp))
              .background(if (selectedTab == 0) KuramaGreen else DarkSurfaceElevated)
              .clickable { selectedTab = 0 }
              .padding(vertical = 10.dp),
          contentAlignment = Alignment.Center,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              Icons.Rounded.History,
              contentDescription = null,
              tint = if (selectedTab == 0) Color.Black else Color.White,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              "Riwayat (${history.size})",
              color = if (selectedTab == 0) Color.Black else Color.White,
              fontWeight = FontWeight.Bold,
              fontSize = 13.sp,
            )
          }
        }

        Box(
          modifier =
            Modifier.weight(1f)
              .clip(RoundedCornerShape(10.dp))
              .background(if (selectedTab == 1) KuramaGreen else DarkSurfaceElevated)
              .clickable { selectedTab = 1 }
              .padding(vertical = 10.dp),
          contentAlignment = Alignment.Center,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              Icons.Rounded.Bookmark,
              contentDescription = null,
              tint = if (selectedTab == 1) Color.Black else Color.White,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              "Favorit (${bookmarks.size})",
              color = if (selectedTab == 1) Color.Black else Color.White,
              fontWeight = FontWeight.Bold,
              fontSize = 13.sp,
            )
          }
        }

        if (selectedTab == 0 && history.isNotEmpty()) {
          IconButton(onClick = onClearHistory) {
            Icon(Icons.Rounded.DeleteSweep, contentDescription = "Hapus riwayat", tint = TextSecondary)
          }
        }
      }
    }

    if (selectedTab == 0) {
      if (history.isEmpty()) {
        item {
          Text(
            text = "Belum ada riwayat tontonan.",
            color = TextSecondary,
            modifier = Modifier.padding(vertical = 24.dp),
          )
        }
      } else {
        items(history, key = { it.animeId }) { item ->
          Surface(
            color = DarkSurfaceElevated,
            shape = RoundedCornerShape(12.dp),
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
                modifier = Modifier.width(64.dp).height(86.dp).clip(RoundedCornerShape(8.dp)),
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
                  trackColor = Color.White.copy(alpha = 0.16f),
                  modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(4.dp)),
                )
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
          Text(
            text = "Belum ada anime di koleksi favorit.",
            color = TextSecondary,
            modifier = Modifier.padding(vertical = 24.dp),
          )
        }
      } else {
        items(bookmarks, key = { it.id }) { bm ->
          Surface(
            color = DarkSurfaceElevated,
            shape = RoundedCornerShape(12.dp),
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
                modifier = Modifier.width(64.dp).height(86.dp).clip(RoundedCornerShape(8.dp)),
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
                  color = TextSecondary,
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
