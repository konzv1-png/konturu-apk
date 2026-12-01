package com.example.ui.screens

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.DecoderMode
import com.example.data.model.SmartEnhanceConfig
import com.example.data.model.SmartEnhanceMode
import com.example.data.model.SubtitleFontPreset
import com.example.data.model.VideoSource
import com.example.ui.state.PlayerUiSettings
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.KuramaEnhanceViolet
import com.example.ui.theme.KuramaGold
import com.example.ui.theme.KuramaGreen
import com.example.ui.theme.KuramaPlayerBlue
import com.example.ui.theme.NunitoRoundedFontFamily
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.SubtitleFontFamily
import com.example.ui.theme.VarelaRoundFontFamily
import java.io.File

@Composable
fun DecoderSelectorDialog(
  currentMode: DecoderMode,
  onSelect: (DecoderMode) -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Color(0xFF23252C),
    title = {
      Text(
        text = "Select decoder",
        color = Color.White,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        DecoderMode.entries.forEach { mode ->
          val selected = mode == currentMode
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable {
                  onSelect(mode)
                  onDismiss()
                }
                .padding(vertical = 8.dp, horizontal = 4.dp)
                .testTag("decoder_option_${mode.name.lowercase()}"),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            RadioButton(
              selected = selected,
              onClick = {
                onSelect(mode)
                onDismiss()
              },
              colors =
                RadioButtonDefaults.colors(
                  selectedColor = KuramaPlayerBlue,
                  unselectedColor = Color.White.copy(alpha = 0.7f),
                ),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = mode.displayLabel, color = Color.White, fontSize = 15.sp)
          }
        }
      }
    },
    confirmButton = {},
  )
}

@Composable
fun DisplayTuningDialog(
  settings: PlayerUiSettings,
  onSelectEnhanceMode: (SmartEnhanceMode) -> Unit,
  onUpdateSmartEnhance: (SmartEnhanceConfig) -> Unit,
  onToggleNightMode: () -> Unit,
  onToggleVolumeBoost: () -> Unit,
  onDismiss: () -> Unit,
) {
  val enhance = settings.smartEnhance
  // Live side editor panel so user sees saturation/vivid/standard changes in real time on the video
  Box(modifier = Modifier.fillMaxSize()) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(Color.Black.copy(alpha = 0.18f))
          .clickable(onClick = onDismiss),
    )

    Column(
      modifier =
        Modifier.align(Alignment.CenterEnd)
          .fillMaxHeight()
          .width(340.dp)
          .background(Color(0xE814161D))
          .padding(horizontal = 16.dp, vertical = 12.dp)
          .verticalScroll(rememberScrollState())
          .testTag("smart_enhance_editor_panel"),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = KuramaPlayerBlue, modifier = Modifier.size(20.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Column {
            Text("Edit Smart Enhance", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(enhance.mode.description, color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
        IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
          Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = Color.White)
        }
      }

      // Main Smart Enhance Toggle
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Aktifkan Smart Enhance", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        Switch(
          checked = enhance.enabled,
          onCheckedChange = { onUpdateSmartEnhance(enhance.copy(enabled = it)) },
          colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = KuramaPlayerBlue),
          modifier = Modifier.testTag("enhance_editor_enable_switch"),
        )
      }

      // Preset Modes: Standar | Vivid | Sinematik | Kustom
      Text("Mode Warna & Ketajaman", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        SmartEnhanceMode.entries.forEach { mode ->
          val active = enhance.mode == mode
          Surface(
            color = if (active) KuramaPlayerBlue else DarkSurfaceElevated,
            shape = RoundedCornerShape(50),
            border = if (active) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            modifier =
              Modifier.clip(RoundedCornerShape(50))
                .clickable { onSelectEnhanceMode(mode) }
                .testTag("enhance_mode_${mode.name.lowercase()}"),
          ) {
            Text(
              text = mode.label,
              color = if (active) Color.Black else Color.White,
              fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
              fontSize = 12.sp,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }
        }
      }

      // Saturation Slider
      EnhanceSliderRow(
        label = "Saturasi (Warna)",
        valueText = "${(enhance.saturation * 100).toInt()}%",
        value = enhance.saturation,
        valueRange = 0.5f..1.8f,
        onValueChange = {
          onUpdateSmartEnhance(enhance.copy(enabled = true, mode = SmartEnhanceMode.CUSTOM, saturation = it))
        },
        testTag = "enhance_slider_saturation",
      )

      // Sharpness Slider
      EnhanceSliderRow(
        label = "Ketajaman (Sharpness)",
        valueText = "${(enhance.sharpness * 100).toInt()}%",
        value = enhance.sharpness,
        valueRange = 0f..1.2f,
        onValueChange = {
          onUpdateSmartEnhance(enhance.copy(enabled = true, mode = SmartEnhanceMode.CUSTOM, sharpness = it))
        },
        testTag = "enhance_slider_sharpness",
      )

      // Contrast Slider
      EnhanceSliderRow(
        label = "Kontras",
        valueText = "${(enhance.contrast * 100).toInt()}%",
        value = enhance.contrast,
        valueRange = 0.85f..1.5f,
        onValueChange = {
          onUpdateSmartEnhance(enhance.copy(enabled = true, mode = SmartEnhanceMode.CUSTOM, contrast = it))
        },
        testTag = "enhance_slider_contrast",
      )

      // Brightness Slider
      EnhanceSliderRow(
        label = "Kecerahan",
        valueText = "${if (enhance.brightness >= 0f) "+" else ""}${(enhance.brightness * 100).toInt()}%",
        value = enhance.brightness,
        valueRange = -0.15f..0.20f,
        onValueChange = {
          onUpdateSmartEnhance(enhance.copy(enabled = true, mode = SmartEnhanceMode.CUSTOM, brightness = it))
        },
        testTag = "enhance_slider_brightness",
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Split-Screen Compare", color = Color.White.copy(alpha = 0.9f), fontSize = 12.sp)
        Switch(
          checked = enhance.splitCompare,
          onCheckedChange = { onUpdateSmartEnhance(enhance.copy(splitCompare = it)) },
          colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = KuramaPlayerBlue),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Night Mode (Warm Filter)", color = Color.White.copy(alpha = 0.9f), fontSize = 12.sp)
        Switch(
          checked = settings.nightMode,
          onCheckedChange = { onToggleNightMode() },
          colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = KuramaPlayerBlue),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Boost Volume (150%)", color = Color.White.copy(alpha = 0.9f), fontSize = 12.sp)
        Switch(
          checked = settings.volumeBoost,
          onCheckedChange = { onToggleVolumeBoost() },
          colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = KuramaPlayerBlue),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TextButton(onClick = { onSelectEnhanceMode(SmartEnhanceMode.STANDARD) }) {
          Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White.copy(alpha = 0.75f), modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Reset Standar", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
        }
        TextButton(onClick = onDismiss) {
          Text("Selesai", color = KuramaPlayerBlue, fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
private fun EnhanceSliderRow(
  label: String,
  valueText: String,
  value: Float,
  valueRange: ClosedFloatingPointRange<Float>,
  onValueChange: (Float) -> Unit,
  testTag: String,
) {
  Column(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(label, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
      Text(valueText, color = KuramaPlayerBlue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
    Slider(
      value = value,
      onValueChange = onValueChange,
      valueRange = valueRange,
      colors =
        SliderDefaults.colors(
          thumbColor = KuramaPlayerBlue,
          activeTrackColor = KuramaPlayerBlue,
          inactiveTrackColor = Color.White.copy(alpha = 0.25f),
        ),
      modifier = Modifier.height(30.dp).testTag(testTag),
    )
  }
}

@Composable
fun ServerSelectorDialog(
  sources: List<VideoSource>,
  selectedSource: VideoSource?,
  titleOverride: String? = null,
  subtitleOverride: String? = null,
  dismissLabel: String = "Tutup",
  onSelectSource: (VideoSource) -> Unit,
  onOpenWebFallback: () -> Unit,
  onDismiss: () -> Unit,
) {
  var selectedFilter by remember { mutableStateOf("Semua") }
  val filters =
    remember(sources) {
      buildList {
        add("Semua")
        if (sources.any { !it.isDownloadMirror }) add("Stream")
        if (sources.any { it.subType.equals("Hardsub", ignoreCase = true) }) add("Hardsub")
        if (sources.any { it.subType.equals("Softsub", ignoreCase = true) }) add("Softsub")
      }
    }

  val filteredSources =
    remember(sources, selectedFilter) {
      when (selectedFilter) {
        "Stream" -> sources.filter { !it.isDownloadMirror }
        "Hardsub" -> sources.filter { it.subType.equals("Hardsub", ignoreCase = true) }
        "Softsub" -> sources.filter { it.subType.equals("Softsub", ignoreCase = true) }
        else -> sources
      }
    }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Color(0xFF1E212B),
    title = {
      Column {
        Text(
          text = titleOverride ?: "Pilih Server & Resolusi",
          color = Color.White,
          fontWeight = FontWeight.Bold,
          fontSize = 17.sp,
        )
        Text(
          text = subtitleOverride ?: "Termasuk server streaming & Tautan Unduh (Hardsub / Softsub)",
          color = Color.White.copy(alpha = 0.65f),
          fontSize = 11.sp,
        )
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (filters.size > 1) {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            filters.forEach { tab ->
              val active = selectedFilter == tab
              Surface(
                color = if (active) KuramaPlayerBlue else DarkSurfaceElevated,
                shape = RoundedCornerShape(50),
                modifier =
                  Modifier.clip(RoundedCornerShape(50))
                    .clickable { selectedFilter = tab }
                    .testTag("server_filter_${tab.lowercase()}"),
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

        LazyColumn(
          modifier = Modifier.fillMaxWidth().height(230.dp),
          contentPadding = PaddingValues(vertical = 2.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          items(filteredSources) { src ->
            val active =
              src.streamUrl == selectedSource?.streamUrl && src.serverName == selectedSource.serverName
            Surface(
              color = if (active) KuramaPlayerBlue.copy(alpha = 0.18f) else DarkSurfaceElevated,
              border = if (active) BorderStroke(1.dp, KuramaPlayerBlue) else null,
              shape = RoundedCornerShape(8.dp),
              modifier =
                Modifier.fillMaxWidth().clickable {
                  onSelectSource(src)
                  onDismiss()
                },
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Text(
                      text = "${src.serverName} • ${src.quality}",
                      color = Color.White,
                      fontWeight = FontWeight.SemiBold,
                      fontSize = 13.sp,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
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
                  val detailParts =
                    listOfNotNull(
                      when {
                        src.isDirectStream -> "Native ExoPlayer"
                        src.isDownloadMirror -> "Tautan Unduh (Auto-Stream)"
                        else -> "Embed Player"
                      },
                      src.fileSize.takeIf { it.isNotBlank() },
                    ).joinToString(" • ")
                  Text(
                    text = detailParts,
                    color = if (src.isDirectStream) KuramaPlayerBlue else Color.White.copy(alpha = 0.68f),
                    fontSize = 11.sp,
                  )
                }
                if (active) {
                  Icon(Icons.Rounded.Check, contentDescription = null, tint = KuramaPlayerBlue)
                }
              }
            }
          }
        }

        TextButton(onClick = {
          onOpenWebFallback()
          onDismiss()
        }) {
          Text("Buka via WebView Player (Cadangan)", color = KuramaPlayerBlue, fontSize = 12.sp)
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text(dismissLabel, color = Color.White) }
    },
  )
}

@Composable
fun PlayerRightSideMenu(
  visible: Boolean,
  settings: PlayerUiSettings,
  currentQualityLabel: String = "720p",
  onDismiss: () -> Unit,
  onCycleAspectRatio: () -> Unit,
  onOpenDisplaySettings: () -> Unit,
  onOpenServerDialog: () -> Unit,
  onOpenSubtitleFontDialog: () -> Unit = {},
  onToggleSmartEnhance: () -> Unit,
  onToggleRotation: () -> Unit,
  onToggleBackgroundPlay: () -> Unit,
  onToggleMirror: () -> Unit,
  onCycleSleepTimer: () -> Unit,
  onCycleSpeed: () -> Unit,
) {
  AnimatedVisibility(
    visible = visible,
    enter = slideInHorizontally(initialOffsetX = { it / 2 }),
    exit = slideOutHorizontally(targetOffsetX = { it / 2 }),
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(Color.Black.copy(alpha = 0.25f))
            .clickable(onClick = onDismiss),
      )

      Surface(
        color = Color(0xEB1B1E26),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
        modifier =
          Modifier.align(Alignment.TopEnd)
            .padding(top = 52.dp, end = 14.dp, bottom = 14.dp)
            .width(268.dp)
            .testTag("player_right_menu"),
      ) {
        Column(
          modifier = Modifier.padding(14.dp).verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "Pengaturan Pemutar",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
          )

          Surface(
            color = Color.White.copy(alpha = 0.07f),
            shape = RoundedCornerShape(10.dp),
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onOpenServerDialog)
                .testTag("menu_server_row"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.ClosedCaption, contentDescription = null, tint = KuramaPlayerBlue, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                  Text("Server & Subtitle", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                  Text("Aktif: $currentQualityLabel", color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              }
              Text("Pilih", color = KuramaPlayerBlue, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
          }

          Surface(
            color = Color.White.copy(alpha = 0.07f),
            shape = RoundedCornerShape(10.dp),
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onOpenSubtitleFontDialog)
                .testTag("menu_subtitle_font_row"),
          ) {
            val activeFontLabel =
              if (settings.subtitleFontPreset == SubtitleFontPreset.EXTERNAL && settings.customSubtitleFontName.isNotBlank()) {
                settings.customSubtitleFontName
              } else {
                settings.subtitleFontPreset.label
              }
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.TextFields, contentDescription = null, tint = KuramaPlayerBlue, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                  Text("Pengaturan Subtitle MKV", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                  Text(
                    text = "$activeFontLabel • Outline ${(settings.subtitleOutlineThickness * 1000).toInt()}",
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
              Text("Atur", color = KuramaPlayerBlue, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
          }

          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .clickable(onClick = onOpenDisplaySettings)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = KuramaPlayerBlue, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text("Smart Enhance", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(
                  text = "${settings.smartEnhance.mode.label} • Sat ${(settings.smartEnhance.saturation * 100).toInt()}%",
                  color = Color.White.copy(alpha = 0.65f),
                  fontSize = 11.sp,
                )
              }
            }
            Switch(
              checked = settings.smartEnhance.enabled,
              onCheckedChange = { onToggleSmartEnhance() },
              colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = KuramaPlayerBlue),
            )
          }

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            SideMenuGridItem(Icons.Rounded.Tune, "Edit Warna", onClick = onOpenDisplaySettings)
            SideMenuGridItem(Icons.Rounded.AspectRatio, settings.aspectRatio.label, onClick = onCycleAspectRatio)
            SideMenuGridItem(Icons.Rounded.Speed, "${settings.playbackSpeed}X", onClick = onCycleSpeed)
            SideMenuGridItem(Icons.Rounded.Bedtime, settings.sleepTimerMinutes?.let { "${it}m" } ?: "Sleep", onClick = onCycleSleepTimer)
          }

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            ShortcutCheckbox("Background", settings.backgroundPlay, onClick = onToggleBackgroundPlay, modifier = Modifier.weight(1f))
            ShortcutCheckbox("Mirror", settings.isMirrored, onClick = onToggleMirror, modifier = Modifier.weight(1f))
          }
        }
      }
    }
  }
}

@Composable
private fun SideMenuGridItem(icon: ImageVector, label: String, onClick: () -> Unit) {
  Column(
    modifier =
      Modifier.width(66.dp)
        .clip(RoundedCornerShape(8.dp))
        .clickable(onClick = onClick)
        .padding(vertical = 6.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(22.dp))
    Spacer(modifier = Modifier.height(4.dp))
    Text(label, color = Color.White.copy(alpha = 0.85f), fontSize = 10.sp, textAlign = TextAlign.Center, maxLines = 1)
  }
}

@Composable
private fun ShortcutCheckbox(
  label: String,
  checked: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.clip(RoundedCornerShape(6.dp)).clickable(onClick = onClick).padding(vertical = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Checkbox(
      checked = checked,
      onCheckedChange = { onClick() },
      colors = CheckboxDefaults.colors(checkedColor = KuramaPlayerBlue, uncheckedColor = Color.White.copy(alpha = 0.6f)),
    )
    Text(label, color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp, maxLines = 1)
  }
}

fun resolveSubtitleTypeface(
  context: Context,
  preset: SubtitleFontPreset,
  customFontPath: String,
): Typeface {
  if (preset == SubtitleFontPreset.EXTERNAL && customFontPath.isNotBlank()) {
    val file = File(customFontPath)
    if (file.exists() && file.canRead()) {
      runCatching { return Typeface.createFromFile(file) }
    }
  }
  val resId =
    when (preset) {
      SubtitleFontPreset.VARELA_ROUND -> R.font.varela_round
      SubtitleFontPreset.OPEN_SANS -> R.font.open_sans
      SubtitleFontPreset.OUTFIT -> R.font.outfit
      SubtitleFontPreset.ARIAL_ROUNDED, SubtitleFontPreset.EXTERNAL -> R.font.nunito
    }
  val base = runCatching { ResourcesCompat.getFont(context, resId) }.getOrNull() ?: Typeface.DEFAULT_BOLD
  return Typeface.create(base, Typeface.BOLD)
}

fun resolveSubtitleFontFamily(
  preset: SubtitleFontPreset,
  customFontPath: String,
): FontFamily {
  if (preset == SubtitleFontPreset.EXTERNAL && customFontPath.isNotBlank()) {
    val file = File(customFontPath)
    if (file.exists() && file.canRead()) {
      val extTypeface = runCatching { Typeface.createFromFile(file) }.getOrNull()
      if (extTypeface != null) {
        return FontFamily(extTypeface)
      }
    }
  }
  return when (preset) {
    SubtitleFontPreset.VARELA_ROUND -> VarelaRoundFontFamily
    SubtitleFontPreset.OPEN_SANS -> SubtitleFontFamily
    SubtitleFontPreset.OUTFIT -> OutfitFontFamily
    SubtitleFontPreset.ARIAL_ROUNDED, SubtitleFontPreset.EXTERNAL -> NunitoRoundedFontFamily
  }
}

@Composable
fun SubtitleFontSelectorDialog(
  currentPreset: SubtitleFontPreset,
  customFontPath: String,
  customFontName: String,
  fontScale: Float = 1.0f,
  outlineThickness: Float = 0.085f,
  bottomPaddingDp: Float = 16f,
  accentColor: Color = KuramaPlayerBlue,
  onSelectPreset: (SubtitleFontPreset) -> Unit,
  onImportExternalFont: (Uri) -> Unit,
  onUpdateAppearance: (Float, Float, Float) -> Unit = { _, _, _ -> },
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val fontPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        onImportExternalFont(uri)
      }
    }

  var activeTab by remember { mutableIntStateOf(0) } // 0 = Gaya & Outline, 1 = Font

  val previewFontFamily =
    remember(currentPreset, customFontPath) {
      resolveSubtitleFontFamily(currentPreset, customFontPath)
    }
  val previewTypeface =
    remember(currentPreset, customFontPath) {
      resolveSubtitleTypeface(context, currentPreset, customFontPath)
    }

  BackHandler(onBack = onDismiss)

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isLandscape = maxWidth > maxHeight

    if (isLandscape) {
      // Full-height side drawer in landscape player so video & live subtitle stay visible on the left
      // and every slider/button has generous, comfortable touch targets.
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(Color.Black.copy(alpha = 0.14f))
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
              onClick = onDismiss,
            ),
      )

      Column(
        modifier =
          Modifier.align(Alignment.CenterEnd)
            .fillMaxHeight()
            .width(356.dp)
            .background(Color(0xEB14161D))
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
              onClick = {},
            )
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("subtitle_settings_panel"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        SubtitleSettingsHeader(onDismiss = onDismiss)

        SubtitleSettingsTabs(
          activeTab = activeTab,
          accentColor = accentColor,
          onSelectTab = { activeTab = it },
        )

        Column(
          modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (activeTab == 0) {
            SubtitlePreviewBanner(
              currentPreset = currentPreset,
              previewFontFamily = previewFontFamily,
              previewTypeface = previewTypeface,
              fontScale = fontScale,
              outlineThickness = outlineThickness,
            )
            SubtitleAppearanceControls(
              fontScale = fontScale,
              outlineThickness = outlineThickness,
              bottomPaddingDp = bottomPaddingDp,
              accentColor = accentColor,
              onUpdateAppearance = onUpdateAppearance,
            )
          } else {
            SubtitlePreviewBanner(
              currentPreset = currentPreset,
              previewFontFamily = previewFontFamily,
              previewTypeface = previewTypeface,
              fontScale = fontScale,
              outlineThickness = outlineThickness,
            )
            SubtitleFontListControls(
              currentPreset = currentPreset,
              customFontPath = customFontPath,
              customFontName = customFontName,
              accentColor = accentColor,
              onSelectPreset = onSelectPreset,
              onPickExternalFont = { fontPickerLauncher.launch(arrayOf("*/*")) },
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          TextButton(
            onClick = { onUpdateAppearance(1.0f, 0.085f, 16f) },
            modifier = Modifier.testTag("subtitle_reset_button"),
          ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White.copy(alpha = 0.75f), modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Reset Default", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
          }
          TextButton(onClick = onDismiss) {
            Text("Selesai", color = accentColor, fontWeight = FontWeight.Bold, fontSize = 13.sp)
          }
        }
      }
    } else {
      // Portrait dialog with generous width & height (not squeezed by AlertDialog defaults)
      Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
      ) {
        Surface(
          color = Color(0xFF1E212B),
          shape = RoundedCornerShape(18.dp),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
          modifier =
            Modifier.fillMaxWidth(0.92f)
              .widthIn(max = 460.dp)
              .heightIn(max = 620.dp)
              .testTag("subtitle_settings_dialog"),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            SubtitleSettingsHeader(onDismiss = onDismiss)

            SubtitlePreviewBanner(
              currentPreset = currentPreset,
              previewFontFamily = previewFontFamily,
              previewTypeface = previewTypeface,
              fontScale = fontScale,
              outlineThickness = outlineThickness,
            )

            SubtitleSettingsTabs(
              activeTab = activeTab,
              accentColor = accentColor,
              onSelectTab = { activeTab = it },
            )

            Column(
              modifier = Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState()),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              if (activeTab == 0) {
                SubtitleAppearanceControls(
                  fontScale = fontScale,
                  outlineThickness = outlineThickness,
                  bottomPaddingDp = bottomPaddingDp,
                  accentColor = accentColor,
                  onUpdateAppearance = onUpdateAppearance,
                )
              } else {
                SubtitleFontListControls(
                  currentPreset = currentPreset,
                  customFontPath = customFontPath,
                  customFontName = customFontName,
                  accentColor = accentColor,
                  onSelectPreset = onSelectPreset,
                  onPickExternalFont = { fontPickerLauncher.launch(arrayOf("*/*")) },
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              TextButton(
                onClick = { onUpdateAppearance(1.0f, 0.085f, 16f) },
                modifier = Modifier.testTag("subtitle_reset_button"),
              ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White.copy(alpha = 0.75f), modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Reset Default", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
              }
              TextButton(onClick = onDismiss) {
                Text("Tutup", color = accentColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SubtitleSettingsHeader(onDismiss: () -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
      Icon(Icons.Rounded.TextFields, contentDescription = null, tint = KuramaPlayerBlue, modifier = Modifier.size(20.dp))
      Spacer(modifier = Modifier.width(8.dp))
      Column {
        Text(
          text = "Pengaturan Subtitle MKV",
          color = Color.White,
          fontWeight = FontWeight.Bold,
          fontSize = 16.sp,
        )
        Text(
          text = "Outline, ukuran, jarak bawah & font",
          color = Color.White.copy(alpha = 0.65f),
          fontSize = 11.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
    IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
      Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = Color.White)
    }
  }
}

@Composable
private fun SubtitlePreviewBanner(
  currentPreset: SubtitleFontPreset,
  previewFontFamily: FontFamily,
  previewTypeface: Typeface,
  fontScale: Float,
  outlineThickness: Float,
) {
  Surface(
    color = Color(0xFF2E323D),
    shape = RoundedCornerShape(10.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    val previewFontSp = (15.5f * fontScale).coerceIn(11f, 22f)
    val strokePx = with(LocalDensity.current) { (previewFontSp * outlineThickness).sp.toPx() }
    val previewStyle =
      TextStyle(
        fontFamily =
          if (currentPreset == SubtitleFontPreset.VARELA_ROUND) FontFamily(previewTypeface)
          else previewFontFamily,
        fontWeight = if (currentPreset == SubtitleFontPreset.EXTERNAL) FontWeight.Normal else FontWeight.Bold,
        fontSize = previewFontSp.sp,
        lineHeight = (previewFontSp * 1.22f).sp,
        textAlign = TextAlign.Center,
      )
    Box(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      contentAlignment = Alignment.Center,
    ) {
      if (outlineThickness > 0.005f) {
        Text(
          text = "Sebenarnya kau membayangkan apa?",
          style =
            previewStyle.copy(
              color = Color.Black,
              drawStyle = Stroke(width = strokePx, join = StrokeJoin.Round, cap = StrokeCap.Round),
            ),
        )
      }
      Text(
        text = "Sebenarnya kau membayangkan apa?",
        style =
          previewStyle.copy(
            color = Color.White,
            shadow = Shadow(color = Color.Black.copy(alpha = 0.72f), offset = Offset(0f, 1.5f), blurRadius = 2.5f),
          ),
      )
    }
  }
}

@Composable
private fun SubtitleSettingsTabs(
  activeTab: Int,
  accentColor: Color,
  onSelectTab: (Int) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    listOf("Gaya & Outline", "Pilih Font").forEachIndexed { idx, title ->
      val selected = activeTab == idx
      Surface(
        color = if (selected) accentColor else DarkSurfaceElevated,
        shape = RoundedCornerShape(50),
        modifier =
          Modifier.weight(1f)
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(50))
            .clickable { onSelectTab(idx) }
            .testTag("subtitle_tab_$idx"),
      ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
          Text(
            text = title,
            color = if (selected) Color.Black else Color.White,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
          )
        }
      }
    }
  }
}

@Composable
private fun SubtitleAppearanceControls(
  fontScale: Float,
  outlineThickness: Float,
  bottomPaddingDp: Float,
  accentColor: Color,
  onUpdateAppearance: (Float, Float, Float) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Text(
      text = "Preset Ketebalan Outline",
      color = Color.White.copy(alpha = 0.85f),
      fontSize = 12.sp,
      fontWeight = FontWeight.SemiBold,
    )
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      val presets =
        listOf(
          "Tanpa" to 0f,
          "Tipis" to 0.06f,
          "Standar" to 0.085f,
          "Tebal" to 0.145f,
        )
      presets.forEach { (label, targetVal) ->
        val isCurrent = kotlin.math.abs(outlineThickness - targetVal) < 0.012f
        Surface(
          color = if (isCurrent) accentColor.copy(alpha = 0.22f) else DarkSurfaceElevated,
          border = if (isCurrent) BorderStroke(1.dp, accentColor) else BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
          shape = RoundedCornerShape(10.dp),
          modifier =
            Modifier.weight(1f)
              .heightIn(min = 40.dp)
              .clip(RoundedCornerShape(10.dp))
              .clickable { onUpdateAppearance(fontScale, targetVal, bottomPaddingDp) }
              .testTag("subtitle_outline_preset_${label.lowercase()}"),
        ) {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
            Text(
              text = label,
              color = if (isCurrent) accentColor else Color.White,
              fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
              fontSize = 12.sp,
              textAlign = TextAlign.Center,
            )
          }
        }
      }
    }

    SubtitleSettingSlider(
      label = "Ketebalan Outline",
      valueText =
        if (outlineThickness <= 0.005f) "Mati"
        else String.format("%.1f", outlineThickness * 20f),
      value = outlineThickness,
      valueRange = 0f..0.22f,
      accentColor = accentColor,
      onValueChange = { onUpdateAppearance(fontScale, it, bottomPaddingDp) },
      testTag = "subtitle_outline_slider",
    )

    SubtitleSettingSlider(
      label = "Ukuran Huruf",
      valueText = "${(fontScale * 100).toInt()}%",
      value = fontScale,
      valueRange = 0.72f..1.45f,
      accentColor = accentColor,
      onValueChange = { onUpdateAppearance(it, outlineThickness, bottomPaddingDp) },
      testTag = "subtitle_size_slider",
    )

    SubtitleSettingSlider(
      label = "Jarak dari Bawah",
      valueText = "${bottomPaddingDp.toInt()} dp",
      value = bottomPaddingDp,
      valueRange = 6f..42f,
      accentColor = accentColor,
      onValueChange = { onUpdateAppearance(fontScale, outlineThickness, it) },
      testTag = "subtitle_bottom_slider",
    )
  }
}

@Composable
private fun SubtitleFontListControls(
  currentPreset: SubtitleFontPreset,
  customFontPath: String,
  customFontName: String,
  accentColor: Color,
  onSelectPreset: (SubtitleFontPreset) -> Unit,
  onPickExternalFont: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    SubtitleFontPreset.entries.forEach { preset ->
      val hasExternalFile = customFontPath.isNotBlank() && File(customFontPath).exists()
      val selected = preset == currentPreset
      val itemFont =
        remember(preset, customFontPath) {
          resolveSubtitleFontFamily(preset, customFontPath)
        }
      Surface(
        color = if (selected) accentColor.copy(alpha = 0.16f) else DarkSurfaceElevated,
        border = if (selected) BorderStroke(1.dp, accentColor) else BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
        shape = RoundedCornerShape(10.dp),
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(min = 50.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable {
              if (preset == SubtitleFontPreset.EXTERNAL && !hasExternalFile) {
                onPickExternalFont()
              } else {
                onSelectPreset(preset)
              }
            }
            .testTag("subtitle_font_option_${preset.name.lowercase()}"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text =
                if (preset == SubtitleFontPreset.EXTERNAL && hasExternalFile && customFontName.isNotBlank()) {
                  "Eksternal: $customFontName"
                } else {
                  preset.label
                },
              color = Color.White,
              fontFamily = if (preset == SubtitleFontPreset.EXTERNAL && !hasExternalFile) FontFamily.Default else itemFont,
              fontWeight = if (preset == SubtitleFontPreset.EXTERNAL) FontWeight.Medium else FontWeight.Bold,
              fontSize = 14.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = preset.subtitle,
              color = Color.White.copy(alpha = 0.65f),
              fontSize = 11.sp,
            )
          }
          if (selected) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
          }
        }
      }
    }

    OutlinedButton(
      onClick = onPickExternalFont,
      border = BorderStroke(1.dp, accentColor.copy(alpha = 0.75f)),
      shape = RoundedCornerShape(10.dp),
      modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp).testTag("pick_external_font_button"),
    ) {
      Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = "Pilih Font Eksternal (.ttf / .otf)",
        color = accentColor,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
      )
    }
  }
}

@Composable
private fun SubtitleSettingSlider(
  label: String,
  valueText: String,
  value: Float,
  valueRange: ClosedFloatingPointRange<Float>,
  accentColor: Color,
  onValueChange: (Float) -> Unit,
  testTag: String,
) {
  Column(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(label, color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp, fontWeight = FontWeight.Medium)
      Text(valueText, color = accentColor, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
    Slider(
      value = value,
      onValueChange = onValueChange,
      valueRange = valueRange,
      colors =
        SliderDefaults.colors(
          thumbColor = accentColor,
          activeTrackColor = accentColor,
          inactiveTrackColor = Color.White.copy(alpha = 0.25f),
        ),
      modifier = Modifier.fillMaxWidth().testTag(testTag),
    )
  }
}
