package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.toBitmap
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.ui.theme.KuramaEnhanceViolet
import com.example.ui.theme.KuramaGreen
import com.example.ui.theme.KuramaPlayerBlue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Immutable
data class AnimeBackdropPalette(
  val dominant: Color = Color(0xFF19223B),
  val vibrant: Color = KuramaGreen,
  val secondary: Color = Color(0xFF3E1F56),
)

/**
 * Extracts dominant, vibrant primary, and secondary glow colors from an anime poster drawable
 * on a background dispatcher using a tiny 20x28 bitmap so scrolling/swiping stays smooth.
 */
suspend fun extractAnimePalette(drawable: Drawable): AnimeBackdropPalette =
  withContext(Dispatchers.Default) {
    val fallback = AnimeBackdropPalette()
    val bitmap =
      runCatching { drawable.toBitmap(width = 20, height = 28, config = Bitmap.Config.ARGB_8888) }
        .getOrNull() ?: return@withContext fallback

    try {
      val width = bitmap.width
      val height = bitmap.height
      val pixels = IntArray(width * height)
      bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

      var sumR = 0L
      var sumG = 0L
      var sumB = 0L
      var count = 0L

      var bestVibrantScore = -1f
      var bestVibrantColor = fallback.vibrant.toArgb()

      var bestSecondaryScore = -1f
      var bestSecondaryColor = fallback.secondary.toArgb()

      val hsl = FloatArray(3)
      val bestVibrantHsl = FloatArray(3)

      for (argb in pixels) {
        val alpha = (argb ushr 24) and 0xFF
        if (alpha < 180) continue

        val r = (argb ushr 16) and 0xFF
        val g = (argb ushr 8) and 0xFF
        val b = argb and 0xFF

        sumR += r
        sumG += g
        sumB += b
        count++

        ColorUtils.RGBToHSL(r, g, b, hsl)
        val sat = hsl[1]
        val light = hsl[2]
        if (light in 0.16f..0.82f && sat >= 0.18f) {
          val lightBalance = 1f - kotlin.math.abs(light - 0.52f)
          val score = sat * 2.2f + lightBalance * 0.9f
          if (score > bestVibrantScore) {
            bestVibrantScore = score
            bestVibrantColor = argb
            bestVibrantHsl[0] = hsl[0]
            bestVibrantHsl[1] = hsl[1]
            bestVibrantHsl[2] = hsl[2]
          }
        }
      }

      if (count == 0L) return@withContext fallback

      val avgR = (sumR / count).toInt()
      val avgG = (sumG / count).toInt()
      val avgB = (sumB / count).toInt()

      for (argb in pixels) {
        val alpha = (argb ushr 24) and 0xFF
        if (alpha < 180) continue
        ColorUtils.colorToHSL(argb, hsl)
        val sat = hsl[1]
        val light = hsl[2]
        if (light in 0.16f..0.80f && sat >= 0.16f) {
          val hueDiffRaw = kotlin.math.abs(hsl[0] - bestVibrantHsl[0])
          val hueDiff = kotlin.math.min(hueDiffRaw, 360f - hueDiffRaw)
          if (hueDiff >= 32f) {
            val score = sat * 1.8f + (hueDiff / 180f)
            if (score > bestSecondaryScore) {
              bestSecondaryScore = score
              bestSecondaryColor = argb
            }
          }
        }
      }

      val dominantTuned =
        tuneBackdropColor(android.graphics.Color.rgb(avgR, avgG, avgB), minSat = 0.28f, targetLight = 0.30f)
      val vibrantTuned = tuneBackdropColor(bestVibrantColor, minSat = 0.56f, targetLight = 0.54f)
      val secondaryTuned =
        if (bestSecondaryScore > 0f) {
          tuneBackdropColor(bestSecondaryColor, minSat = 0.46f, targetLight = 0.44f)
        } else {
          ColorUtils.colorToHSL(bestVibrantColor, hsl)
          hsl[0] = (hsl[0] + 48f) % 360f
          hsl[1] = hsl[1].coerceIn(0.45f, 0.85f)
          hsl[2] = 0.42f
          Color(ColorUtils.HSLToColor(hsl))
        }

      AnimeBackdropPalette(
        dominant = dominantTuned,
        vibrant = vibrantTuned,
        secondary = secondaryTuned,
      )
    } finally {
      if (!bitmap.isRecycled) {
        bitmap.recycle()
      }
    }
  }

private fun tuneBackdropColor(argb: Int, minSat: Float, targetLight: Float): Color {
  val hsl = FloatArray(3)
  ColorUtils.colorToHSL(argb, hsl)
  hsl[1] = hsl[1].coerceAtLeast(minSat).coerceAtMost(0.92f)
  hsl[2] = ((hsl[2] + targetLight) * 0.5f).coerceIn(0.24f, 0.62f)
  return Color(ColorUtils.HSLToColor(hsl))
}

/**
 * Lightweight full-bleed Liquid Glass backdrop driven by the active anime's artwork and palette.
 * Uses a tiny downscaled poster blur + cached GPU gradient shaders (zero per-frame animation loop)
 * so scrolling and UI interaction stay 60/120fps responsive without battery/thermal lag.
 */
@Composable
fun AnimeLiquidGlassBackdrop(
  posterUrl: String?,
  palette: AnimeBackdropPalette,
  onPaletteExtracted: (AnimeBackdropPalette) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var latestDrawable by remember(posterUrl) { mutableStateOf<Drawable?>(null) }

  LaunchedEffect(latestDrawable, posterUrl) {
    val drawable = latestDrawable ?: return@LaunchedEffect
    val extracted = extractAnimePalette(drawable)
    onPaletteExtracted(extracted)
  }

  val animDominant by animateColorAsState(
    targetValue = palette.dominant,
    animationSpec = tween(durationMillis = 420),
    label = "liquid_dominant",
  )
  val animVibrant by animateColorAsState(
    targetValue = palette.vibrant,
    animationSpec = tween(durationMillis = 420),
    label = "liquid_vibrant",
  )
  val animSecondary by animateColorAsState(
    targetValue = palette.secondary,
    animationSpec = tween(durationMillis = 420),
    label = "liquid_secondary",
  )

  Box(modifier = modifier.fillMaxSize().background(Color(0xFF07090F))) {
    // 1. Tiny downscaled poster blurred gently -> ~1/25th GPU memory & instantaneous blur
    if (!posterUrl.isNullOrBlank()) {
      val posterModifier =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          Modifier.fillMaxSize().blur(24.dp).alpha(0.42f)
        } else {
          Modifier.fillMaxSize().alpha(0.24f)
        }

      val request =
        remember(posterUrl, context) {
          ImageRequest.Builder(context)
            .data(posterUrl)
            .size(160, 240)
            .allowHardware(false)
            .crossfade(300)
            .build()
        }

      AsyncImage(
        model = request,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        onSuccess = { state -> latestDrawable = state.result.drawable },
        modifier = posterModifier,
      )
    }

    // 2. Cached ambient liquid-light caustic wash + dark legibility veil in a single GPU pass
    Box(
      modifier =
        Modifier.fillMaxSize()
          .drawWithCache {
            val w = size.width
            val h = size.height
            val baseWash =
              Brush.verticalGradient(
                0.0f to animDominant.copy(alpha = 0.40f),
                0.45f to animSecondary.copy(alpha = 0.22f),
                1.0f to animDominant.copy(alpha = 0.34f),
              )
            val orb1Center = Offset(w * 0.24f, h * 0.22f)
            val orb1Brush =
              Brush.radialGradient(
                colors =
                  listOf(
                    animVibrant.copy(alpha = 0.36f),
                    animVibrant.copy(alpha = 0.12f),
                    Color.Transparent,
                  ),
                center = orb1Center,
                radius = (w * 0.85f).coerceAtLeast(1f),
              )
            val orb2Center = Offset(w * 0.78f, h * 0.54f)
            val orb2Brush =
              Brush.radialGradient(
                colors =
                  listOf(
                    animSecondary.copy(alpha = 0.38f),
                    animSecondary.copy(alpha = 0.12f),
                    Color.Transparent,
                  ),
                center = orb2Center,
                radius = (w * 0.85f).coerceAtLeast(1f),
              )
            val orb3Center = Offset(w * 0.36f, h * 0.86f)
            val orb3Brush =
              Brush.radialGradient(
                colors =
                  listOf(
                    animVibrant.copy(alpha = 0.22f),
                    animDominant.copy(alpha = 0.18f),
                    Color.Transparent,
                  ),
                center = orb3Center,
                radius = (w * 0.80f).coerceAtLeast(1f),
              )
            val contrastVeil =
              Brush.verticalGradient(
                0.0f to Color(0xFF06080E).copy(alpha = 0.28f),
                0.40f to Color(0xFF070A12).copy(alpha = 0.44f),
                0.78f to Color(0xFF070A12).copy(alpha = 0.60f),
                1.0f to Color(0xFF06080E).copy(alpha = 0.72f),
              )

            onDrawBehind {
              if (w <= 0f || h <= 0f) return@onDrawBehind
              drawRect(brush = baseWash)
              drawCircle(brush = orb1Brush, center = orb1Center, radius = w * 0.85f)
              drawCircle(brush = orb2Brush, center = orb2Center, radius = w * 0.85f)
              drawCircle(brush = orb3Brush, center = orb3Center, radius = w * 0.80f)
              drawRect(brush = contrastVeil)
            }
          },
    )
  }
}

/**
 * Lightweight translucent Liquid Glass finish with soft top specular blend and whisper-thin rim,
 * avoiding heavy per-item drawWithContent overdraw while scrolling.
 */
fun Modifier.liquidGlass(
  shape: Shape = RoundedCornerShape(20.dp),
  tintColor: Color = KuramaPlayerBlue,
  baseAlpha: Float = 0.34f,
  tintAlpha: Float = 0.10f,
  borderWidth: Dp = 0.5.dp,
  topSheenAlpha: Float = 0.08f,
): Modifier {
  val baseMod =
    this.clip(shape)
      .background(Color(0xFF0C101B).copy(alpha = baseAlpha), shape)
      .background(
        brush =
          Brush.verticalGradient(
            colors =
              listOf(
                Color.White.copy(alpha = topSheenAlpha),
                tintColor.copy(alpha = tintAlpha),
                Color.White.copy(alpha = 0.02f),
              ),
          ),
        shape = shape,
      )
  return if (borderWidth > 0.dp) {
    baseMod.border(
      BorderStroke(
        width = borderWidth,
        brush =
          Brush.linearGradient(
            colors =
              listOf(
                Color.White.copy(alpha = 0.22f),
                tintColor.copy(alpha = 0.16f),
                Color.White.copy(alpha = 0.06f),
              ),
          ),
      ),
      shape = shape,
    )
  } else {
    baseMod
  }
}

@Composable
fun LiquidGlassSurface(
  modifier: Modifier = Modifier,
  shape: Shape = RoundedCornerShape(20.dp),
  tintColor: Color = KuramaEnhanceViolet,
  baseAlpha: Float = 0.34f,
  tintAlpha: Float = 0.10f,
  borderWidth: Dp = 0.5.dp,
  topSheenAlpha: Float = 0.08f,
  content: @Composable BoxScope.() -> Unit,
) {
  Box(
    modifier =
      modifier.liquidGlass(
        shape = shape,
        tintColor = tintColor,
        baseAlpha = baseAlpha,
        tintAlpha = tintAlpha,
        borderWidth = borderWidth,
        topSheenAlpha = topSheenAlpha,
      ),
    content = content,
  )
}
