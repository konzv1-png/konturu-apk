package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.HomeCategory
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.KuramaGreen
import com.example.ui.theme.KuramanimeLogoFontFamily
import com.example.ui.theme.OutfitFontFamily

@Composable
fun TopOverlayBar(
  selectedCategory: HomeCategory,
  onSelectCategory: (HomeCategory) -> Unit,
  onSearchClick: () -> Unit,
  searchPlaceholder: String = "Cari anime sub Indo...",
  accentTint: Color = KuramaGreen,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .background(
          Brush.verticalGradient(
            colors =
              listOf(
                Color(0xFF07090F).copy(alpha = 0.84f),
                accentTint.copy(alpha = 0.14f),
                Color.Transparent,
              ),
          ),
        )
        .windowInsetsPadding(WindowInsets.statusBars)
        .padding(top = 8.dp, bottom = 8.dp),
  ) {
    // Top Brand + Liquid Glass Search Bar
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.testTag("brand_logo"),
      ) {
        Image(
          painter = painterResource(id = R.drawable.ic_kurama_brand_logo),
          contentDescription = "Logo Kuramanime",
          contentScale = ContentScale.Crop,
          modifier = Modifier.size(30.dp).clip(CircleShape),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text =
            buildAnnotatedString {
              withStyle(SpanStyle(color = Color.White)) { append("Kurama") }
              withStyle(SpanStyle(color = KuramaGreen)) { append("nime") }
            },
          fontFamily = KuramanimeLogoFontFamily,
          fontWeight = FontWeight.Black,
          fontSize = 19.sp,
          letterSpacing = (-0.8).sp,
          maxLines = 1,
        )
      }

      Spacer(modifier = Modifier.width(12.dp))

      Row(
        modifier =
          Modifier.weight(1f)
            .height(38.dp)
            .liquidGlass(
              shape = RoundedCornerShape(19.dp),
              tintColor = accentTint,
              baseAlpha = 0.42f,
              tintAlpha = 0.16f,
              borderWidth = 0.9.dp,
              topSheenAlpha = 0.14f,
            )
            .clickable(onClick = onSearchClick)
            .padding(horizontal = 14.dp)
            .testTag("home_search_bar"),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = searchPlaceholder,
          color = Color.White.copy(alpha = 0.86f),
          style = MaterialTheme.typography.bodyMedium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
          imageVector = Icons.Rounded.Search,
          contentDescription = "Cari anime",
          tint = Color.White.copy(alpha = 0.92f),
          modifier = Modifier.size(20.dp),
        )
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    // Clean text-based Category Tabs Row with small active bar indicator
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 14.dp),
      horizontalArrangement = Arrangement.spacedBy(18.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      HomeCategory.entries.forEach { category ->
        val isSelected = category == selectedCategory
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier =
            Modifier.clip(RoundedCornerShape(8.dp))
              .clickable { onSelectCategory(category) }
              .padding(horizontal = 2.dp, vertical = 4.dp)
              .testTag("category_tab_${category.name.lowercase()}"),
        ) {
          Text(
            text = category.label,
            fontFamily = OutfitFontFamily,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            fontSize = if (isSelected) 16.sp else 14.sp,
            color = if (isSelected) Color.White else Color.White.copy(alpha = 0.76f),
          )
          Spacer(modifier = Modifier.height(3.dp))
          if (isSelected) {
            Box(
              modifier =
                Modifier.width(24.dp)
                  .height(3.dp)
                  .clip(RoundedCornerShape(2.dp))
                  .background(KuramaGreen),
            )
          } else {
            Spacer(modifier = Modifier.height(3.dp))
          }
        }
      }
    }
  }
}
