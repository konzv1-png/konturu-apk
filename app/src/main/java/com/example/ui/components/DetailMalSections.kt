package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.model.AnimeDetail
import com.example.data.model.MalAnimeExtendedInfo
import com.example.data.model.MalCharacterVoicePair
import com.example.ui.theme.KuramaGold
import com.example.ui.theme.KuramaGreen
import com.example.ui.theme.OutfitFontFamily
import java.text.NumberFormat
import java.util.Locale

@Composable
fun MoreInformationCard(
  detail: AnimeDetail,
  malInfo: MalAnimeExtendedInfo?,
  isLoading: Boolean,
  accentColor: Color,
  onOpenFullInfo: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val typeVal = malInfo?.type?.ifBlank { detail.type } ?: detail.type
  val epsVal = malInfo?.episodes?.ifBlank { detail.totalEpisodes } ?: detail.totalEpisodes
  val statusVal = malInfo?.status?.ifBlank { detail.status } ?: detail.status
  val premieredVal = malInfo?.premiered?.ifBlank { detail.season } ?: detail.season
  val sourceVal = malInfo?.source.orEmpty()
  val ratingVal = malInfo?.rating.orEmpty()
  val studiosVal =
    malInfo?.studios?.takeIf { it.isNotEmpty() }?.joinToString(", ")
      ?: detail.studio
  val broadcastVal = malInfo?.broadcast.orEmpty()

  LiquidGlassSurface(
    modifier =
      modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 6.dp)
        .clickable(onClick = onOpenFullInfo)
        .testTag("detail_more_info_card"),
    shape = RoundedCornerShape(20.dp),
    tintColor = accentColor,
    baseAlpha = 0.36f,
    tintAlpha = 0.14f,
    borderWidth = 0.8.dp,
    topSheenAlpha = 0.10f,
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier =
              Modifier.width(4.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(
                  Brush.verticalGradient(
                    colors = listOf(KuramaGreen, accentColor),
                  ),
                ),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "More Information",
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = Color.White,
          )
          if (malInfo != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
              color = Color(0xFF2E51A2).copy(alpha = 0.42f),
              shape = RoundedCornerShape(6.dp),
              border = BorderStroke(0.6.dp, Color(0xFF7FA6FF).copy(alpha = 0.45f)),
            ) {
              Text(
                text = "MAL",
                color = Color(0xFFBBD0FF),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          if (isLoading && malInfo == null) {
            CircularProgressIndicator(
              color = KuramaGreen,
              modifier = Modifier.size(14.dp),
              strokeWidth = 2.dp,
            )
            Spacer(modifier = Modifier.width(6.dp))
          }
          Text(
            text = "Selengkapnya",
            color = KuramaGreen,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
          )
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = "Lihat semua informasi",
            tint = KuramaGreen,
            modifier = Modifier.size(16.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      val summaryPairs =
        buildList {
          if (typeVal.isNotBlank() || epsVal.isNotBlank()) {
            add("Type" to listOf(typeVal, epsVal.takeIf { it.isNotBlank() }?.let { "$it Eps" }).filterNotNull().filter { it.isNotBlank() }.joinToString(" • "))
          }
          if (statusVal.isNotBlank()) add("Status" to statusVal)
          if (premieredVal.isNotBlank()) add("Premiered" to premieredVal)
          if (broadcastVal.isNotBlank()) add("Broadcast" to broadcastVal)
          if (studiosVal.isNotBlank()) add("Studios" to studiosVal)
          if (sourceVal.isNotBlank()) add("Source" to sourceVal)
          if (ratingVal.isNotBlank()) add("Rating" to ratingVal)
        }.take(5)

      Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        summaryPairs.forEach { (label, value) ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
          ) {
            Text(
              text = label,
              color = Color.White.copy(alpha = 0.56f),
              fontSize = 12.sp,
              fontWeight = FontWeight.Medium,
              modifier = Modifier.width(92.dp),
            )
            Text(
              text = value,
              color = Color.White.copy(alpha = 0.90f),
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }
  }
}

@Composable
fun MalInformationDialog(
  detail: AnimeDetail,
  malInfo: MalAnimeExtendedInfo?,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val english = malInfo?.englishTitle.orEmpty()
  val synonyms = malInfo?.synonyms?.joinToString(", ").orEmpty()
  val japanese = malInfo?.japaneseTitle?.ifBlank { detail.alternativeTitle } ?: detail.alternativeTitle
  val typeVal = malInfo?.type?.ifBlank { detail.type } ?: detail.type
  val epsVal = malInfo?.episodes?.ifBlank { detail.totalEpisodes } ?: detail.totalEpisodes
  val statusVal = malInfo?.status?.ifBlank { detail.status } ?: detail.status
  val airedVal = malInfo?.aired?.ifBlank { detail.aired } ?: detail.aired
  val premieredVal = malInfo?.premiered?.ifBlank { detail.season } ?: detail.season
  val broadcastVal = malInfo?.broadcast.orEmpty()
  val producersVal = malInfo?.producers?.joinToString(", ").orEmpty()
  val licensorsVal = malInfo?.licensors?.joinToString(", ").orEmpty().ifBlank { if (malInfo != null) "Unknown" else "" }
  val studiosVal = malInfo?.studios?.takeIf { it.isNotEmpty() }?.joinToString(", ") ?: detail.studio
  val sourceVal = malInfo?.source.orEmpty()
  val genresVal = (malInfo?.genres?.takeIf { it.isNotEmpty() } ?: detail.genres).joinToString(", ")
  val themesVal = malInfo?.themes?.joinToString(", ").orEmpty()
  val demographicsVal = malInfo?.demographics?.joinToString(", ").orEmpty()
  val durationVal = malInfo?.duration?.ifBlank { detail.duration } ?: detail.duration
  val ratingVal = malInfo?.rating.orEmpty()

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = Color(0xFF131722),
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 24.dp),
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(Icons.Rounded.Info, contentDescription = null, tint = KuramaGreen, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Column {
              Text(
                text = "Information",
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = Color.White,
              )
              Text(
                text = malInfo?.title?.ifBlank { detail.title } ?: detail.title,
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          if (malInfo?.malUrl?.isNotBlank() == true) {
            TextButton(
              onClick = {
                runCatching {
                  context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(malInfo.malUrl))
                      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                  )
                }
              },
            ) {
              Text("MAL", color = Color(0xFF8FB3FF), fontWeight = FontWeight.Bold, fontSize = 12.sp)
              Spacer(modifier = Modifier.width(3.dp))
              Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Buka di MyAnimeList", tint = Color(0xFF8FB3FF), modifier = Modifier.size(14.dp))
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
        Spacer(modifier = Modifier.height(10.dp))

        Column(
          modifier =
            Modifier.fillMaxWidth()
              .heightIn(max = 460.dp)
              .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (english.isNotBlank() || synonyms.isNotBlank() || japanese.isNotBlank()) {
            Text(
              text = "Alternative Titles",
              color = KuramaGold,
              fontWeight = FontWeight.Bold,
              fontSize = 12.sp,
            )
            if (english.isNotBlank()) MalInfoRow("English", english)
            if (synonyms.isNotBlank()) MalInfoRow("Synonyms", synonyms)
            if (japanese.isNotBlank()) MalInfoRow("Japanese", japanese)
            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
          }

          if (typeVal.isNotBlank()) MalInfoRow("Type", typeVal, highlight = true)
          if (epsVal.isNotBlank()) MalInfoRow("Episodes", epsVal)
          if (statusVal.isNotBlank()) MalInfoRow("Status", statusVal)
          if (airedVal.isNotBlank()) MalInfoRow("Aired", airedVal)
          if (premieredVal.isNotBlank()) MalInfoRow("Premiered", premieredVal, highlight = true)
          if (broadcastVal.isNotBlank()) MalInfoRow("Broadcast", broadcastVal)
          if (producersVal.isNotBlank()) MalInfoRow("Producers", producersVal, highlight = true)
          if (licensorsVal.isNotBlank()) MalInfoRow("Licensors", licensorsVal)
          if (studiosVal.isNotBlank()) MalInfoRow("Studios", studiosVal, highlight = true)
          if (sourceVal.isNotBlank()) MalInfoRow("Source", sourceVal)
          if (genresVal.isNotBlank()) MalInfoRow("Genres", genresVal, highlight = true)
          if (themesVal.isNotBlank()) MalInfoRow("Themes", themesVal, highlight = true)
          if (demographicsVal.isNotBlank()) MalInfoRow("Demographic", demographicsVal, highlight = true)
          if (durationVal.isNotBlank()) MalInfoRow("Duration", durationVal)
          if (ratingVal.isNotBlank()) MalInfoRow("Rating", ratingVal)
        }

        Spacer(modifier = Modifier.height(14.dp))
        Button(
          onClick = onDismiss,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = Color(0xFF3E63B8),
              contentColor = Color.White,
            ),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().height(46.dp).testTag("detail_more_info_close_button"),
        ) {
          Text("Close", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
      }
    }
  }
}

@Composable
private fun MalInfoRow(
  label: String,
  value: String,
  highlight: Boolean = false,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.Top,
  ) {
    Text(
      text = label,
      color = Color.White.copy(alpha = 0.58f),
      fontSize = 12.sp,
      fontWeight = FontWeight.Medium,
      textAlign = TextAlign.End,
      modifier = Modifier.width(86.dp).padding(end = 12.dp),
    )
    Text(
      text = value,
      color = if (highlight) Color(0xFF9AC0FF) else Color.White.copy(alpha = 0.92f),
      fontSize = 13.sp,
      fontWeight = FontWeight.Medium,
      lineHeight = 18.sp,
      modifier = Modifier.weight(1f),
    )
  }
}

@Composable
fun CharactersAndVoiceActorsSection(
  characters: List<MalCharacterVoicePair>,
  isLoading: Boolean,
  accentColor: Color,
  modifier: Modifier = Modifier,
) {
  if (!isLoading && characters.isEmpty()) return

  Column(modifier = modifier.fillMaxWidth().padding(vertical = 8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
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
                  colors = listOf(KuramaGreen, accentColor),
                ),
              ),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Characters & Voice Actors",
          fontFamily = OutfitFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 17.sp,
          color = Color.White,
        )
      }

      if (characters.isNotEmpty()) {
        Box(
          modifier =
            Modifier.liquidGlass(
              shape = RoundedCornerShape(50),
              tintColor = Color(0xFF2E51A2),
              baseAlpha = 0.36f,
              tintAlpha = 0.22f,
              borderWidth = 0.6.dp,
            ),
        ) {
          Text(
            text = "${characters.size} Karakter",
            color = Color(0xFFBBD0FF),
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    if (isLoading && characters.isEmpty()) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        CircularProgressIndicator(color = KuramaGreen, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
        Spacer(modifier = Modifier.width(10.dp))
        Text(
          text = "Memuat karakter & seiyuu dari MyAnimeList...",
          color = Color.White.copy(alpha = 0.72f),
          fontSize = 12.sp,
        )
      }
    } else {
      LazyRow(
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().testTag("detail_characters_row"),
      ) {
        items(characters, key = { "char_${it.characterId}_${it.characterName}" }) { pair ->
          CharacterVoiceColumnCard(pair = pair, accentColor = accentColor)
        }
      }
    }
  }
}

@Composable
private fun CharacterVoiceColumnCard(
  pair: MalCharacterVoicePair,
  accentColor: Color,
) {
  Column(
    modifier = Modifier.width(98.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    // Top tile: Anime Character (matches MAL mobile layout)
    PortraitTileCard(
      imageUrl = pair.characterImageUrl,
      name = pair.characterName,
      subBadge = pair.role.takeIf { it.isNotBlank() },
      favoritesCount = pair.characterFavorites,
      fallbackLabel = null,
      accentColor = accentColor,
    )

    // Bottom tile: Paired Voice Actor (Seiyuu)
    if (pair.voiceActorName.isNotBlank()) {
      PortraitTileCard(
        imageUrl = pair.voiceActorImageUrl,
        name = pair.voiceActorName,
        subBadge = null,
        favoritesCount = pair.voiceActorFavorites,
        fallbackLabel = pair.voiceActorLanguage.takeIf { it.isNotBlank() },
        accentColor = Color(0xFF2E51A2),
      )
    }
  }
}

@Composable
private fun PortraitTileCard(
  imageUrl: String,
  name: String,
  subBadge: String?,
  favoritesCount: Int,
  fallbackLabel: String?,
  accentColor: Color,
) {
  Box(
    modifier =
      Modifier.fillMaxWidth()
        .height(126.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(Color(0xFF141824))
        .border(
          BorderStroke(
            width = 0.8.dp,
            color = Color.White.copy(alpha = 0.22f),
          ),
          RoundedCornerShape(12.dp),
        ),
  ) {
    if (imageUrl.isNotBlank()) {
      AsyncImage(
        model = imageUrl,
        contentDescription = name,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    }

    // Subtle top tint bar for favorites / role / language badge
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(34.dp)
          .align(Alignment.TopCenter)
          .background(
            Brush.verticalGradient(
              colors = listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent),
            ),
          ),
    )

    if (favoritesCount > 0) {
      Row(
        modifier =
          Modifier.align(Alignment.TopEnd)
            .padding(4.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color.Black.copy(alpha = 0.58f))
            .padding(horizontal = 5.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Rounded.Favorite,
          contentDescription = null,
          tint = Color(0xFFFF7A90),
          modifier = Modifier.size(10.dp),
        )
        Spacer(modifier = Modifier.width(2.dp))
        Text(
          text = formatCompactUsers(favoritesCount),
          color = Color.White,
          fontSize = 9.sp,
          fontWeight = FontWeight.SemiBold,
        )
      }
    } else if (!fallbackLabel.isNullOrBlank() || !subBadge.isNullOrBlank()) {
      Box(
        modifier =
          Modifier.align(Alignment.TopEnd)
            .padding(4.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(accentColor.copy(alpha = 0.45f))
            .padding(horizontal = 5.dp, vertical = 2.dp),
      ) {
        Text(
          text = fallbackLabel ?: subBadge.orEmpty(),
          color = Color.White,
          fontSize = 9.sp,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
        )
      }
    }

    // Bottom gradient + Name (and subtle role if present)
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .align(Alignment.BottomCenter)
          .background(
            Brush.verticalGradient(
              colors =
                listOf(
                  Color.Transparent,
                  Color.Black.copy(alpha = 0.72f),
                  Color.Black.copy(alpha = 0.92f),
                ),
            ),
          )
          .padding(horizontal = 6.dp, vertical = 6.dp),
    ) {
      Column {
        Text(
          text = name,
          color = Color.White,
          fontWeight = FontWeight.Bold,
          fontSize = 11.sp,
          lineHeight = 13.sp,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        if (!subBadge.isNullOrBlank() && favoritesCount > 0) {
          Text(
            text = subBadge,
            color = KuramaGold.copy(alpha = 0.92f),
            fontSize = 9.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
          )
        }
      }
    }
  }
}

private fun formatCompactUsers(count: Int): String {
  return NumberFormat.getIntegerInstance(Locale.US).format(count)
}
