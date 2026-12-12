package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.KuramaGreen
import com.example.ui.theme.KuramaRedBadge
import com.example.ui.theme.TextMuted

enum class MainTab(
  val label: String,
  val activeIcon: ImageVector,
  val inactiveIcon: ImageVector,
  val testTag: String,
  val hasNewBadge: Boolean = false,
) {
  HOME("Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
  EXPLORE("Explore", Icons.Filled.GridView, Icons.Outlined.GridView, "nav_explore"),
  SCHEDULE(
    "Jadwal Rilis",
    Icons.Filled.CalendarMonth,
    Icons.Outlined.CalendarMonth,
    "nav_schedule",
    hasNewBadge = true,
  ),
  DOWNLOAD("Download", Icons.Filled.Download, Icons.Outlined.Download, "nav_download"),
  ME("Me", Icons.Filled.Person, Icons.Outlined.Person, "nav_me"),
}

@Composable
fun KuramanimeBottomNavBar(
  selectedTab: MainTab,
  onSelectTab: (MainTab) -> Unit,
  useLiquidGlass: Boolean = false,
  accentTint: Color = KuramaGreen,
  modifier: Modifier = Modifier,
) {
  val containerModifier =
    if (useLiquidGlass) {
      modifier
        .fillMaxWidth()
        .background(Color(0xFF0B0E17).copy(alpha = 0.72f))
        .background(
          androidx.compose.ui.graphics.Brush.horizontalGradient(
            colors =
              listOf(
                Color.White.copy(alpha = 0.08f),
                accentTint.copy(alpha = 0.14f),
                Color.White.copy(alpha = 0.06f),
              ),
          ),
        )
        .windowInsetsPadding(WindowInsets.navigationBars)
    } else {
      modifier
        .fillMaxWidth()
        .background(DarkSurface.copy(alpha = 0.98f))
        .windowInsetsPadding(WindowInsets.navigationBars)
    }

  Column(modifier = containerModifier) {
    HorizontalDivider(
      thickness = if (useLiquidGlass) 0.8.dp else 0.5.dp,
      color = if (useLiquidGlass) Color.White.copy(alpha = 0.24f) else BorderSubtle.copy(alpha = 0.6f),
    )
    Row(
      modifier = Modifier.fillMaxWidth().height(62.dp).padding(horizontal = 4.dp),
      horizontalArrangement = Arrangement.SpaceAround,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      MainTab.entries.forEach { tab ->
        val selected = tab == selectedTab
        val tint = if (selected) KuramaGreen else if (useLiquidGlass) Color.White.copy(alpha = 0.68f) else TextMuted
        val interactionSource = remember { MutableInteractionSource() }

        Box(
          modifier =
            Modifier.weight(1f)
              .height(54.dp)
              .clip(RoundedCornerShape(12.dp))
              .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = KuramaGreen),
              ) { onSelectTab(tab) }
              .testTag(tab.testTag),
          contentAlignment = Alignment.Center,
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Box(contentAlignment = Alignment.TopEnd) {
              Icon(
                imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                contentDescription = tab.label,
                tint = tint,
                modifier = Modifier.size(24.dp),
              )
              if (tab.hasNewBadge) {
                Box(
                  modifier =
                    Modifier.offset(x = 18.dp, y = (-6).dp)
                      .clip(RoundedCornerShape(50))
                      .background(KuramaRedBadge)
                      .padding(horizontal = 5.dp, vertical = 1.dp),
                ) {
                  Text(
                    text = "New",
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 10.sp,
                  )
                }
              }
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
              text = tab.label,
              color = tint,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}
