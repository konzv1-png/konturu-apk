package com.example.ui.components

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.os.Build
import android.view.TextureView
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SmartEnhanceConfig
import com.example.ui.theme.KuramaPlayerBlue
import com.example.ui.theme.OutfitFontFamily
import kotlin.math.cos
import kotlin.math.sin

object SmartEnhanceRenderHelper {
  fun applyToTextureView(
    textureView: TextureView,
    config: SmartEnhanceConfig,
    nightMode: Boolean,
  ) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      textureView.setRenderEffect(null)
    }
    textureView.setLayerType(View.LAYER_TYPE_NONE, null)

    if (!config.enabled && !nightMode) {
      textureView.setLayerPaint(null)
      return
    }

    // Use TextureView.setLayerPaint with ColorMatrixColorFilter so SurfaceTexture geometry
    // stays 100% faithful without RenderEffect edge-clamping/stretching artifacts.
    val matrix = ColorMatrix()
    if (config.enabled) {
      val satMatrix = ColorMatrix().apply { setSaturation(config.saturation) }
      matrix.postConcat(satMatrix)

      // Factor sharpness slider subtly into crisp micro-contrast without spatial shader artifacts
      val clarityLift = (config.sharpness * 0.08f).coerceIn(0f, 0.12f)
      val c = (config.contrast + clarityLift).coerceIn(0.8f, 1.65f)
      val t = (1f - c) * 128f + (config.brightness * 255f)
      val contrastMatrix =
        ColorMatrix(
          floatArrayOf(
            c, 0f, 0f, 0f, t,
            0f, c, 0f, 0f, t,
            0f, 0f, c, 0f, t,
            0f, 0f, 0f, 1f, 0f,
          ),
        )
      matrix.postConcat(contrastMatrix)
    }

    if (nightMode) {
      val warmNight =
        ColorMatrix(
          floatArrayOf(
            0.82f, 0f, 0f, 0f, 0f,
            0f, 0.76f, 0f, 0f, 0f,
            0f, 0f, 0.62f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
          ),
        )
      matrix.postConcat(warmNight)
    }

    val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = ColorMatrixColorFilter(matrix) }
    textureView.setLayerPaint(paint)
  }
}

@Composable
fun SmartEnhanceOverlayAnimation(
  triggerId: Int,
  enabled: Boolean,
  modeLabel: String,
  showToast: Boolean,
  splitCompareActive: Boolean,
) {
  val burstProgress = remember { Animatable(0f) }
  val wipeProgress = remember { Animatable(0f) }

  LaunchedEffect(triggerId) {
    if (triggerId > 0) {
      burstProgress.snapTo(0f)
      wipeProgress.snapTo(0f)
      if (enabled) {
        burstProgress.animateTo(1f, tween(950, easing = FastOutSlowInEasing))
        wipeProgress.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
      } else {
        burstProgress.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
      }
    }
  }

  val showBurst = triggerId > 0 && burstProgress.value in 0.01f..0.96f
  val showWipe = triggerId > 0 && enabled && wipeProgress.value in 0.01f..0.98f

  Box(modifier = Modifier.fillMaxSize()) {
    // 1. Radial Dotted Ring + Centered Emblem + "SMART ENHANCE / Immersive visual experience" (matching 00:20 in reference video)
    if (showBurst) {
      val progress = burstProgress.value
      val fade = (1f - (progress - 0.58f).coerceAtLeast(0f) / 0.42f).coerceIn(0f, 1f)

      Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxR = size.minDimension * 0.40f
        val ringCount = 3
        for (ring in 1..ringCount) {
          val radius = maxR * (0.48f + ring * 0.18f) * (0.65f + progress * 0.40f)
          val dotsInRing = 28 + ring * 10
          val dotSize = (2.1f - ring * 0.25f).dp.toPx()
          for (d in 0 until dotsInRing) {
            val angle = (2.0 * Math.PI * d / dotsInRing) + (progress * 0.22f)
            val dx = center.x + (radius * cos(angle)).toFloat()
            val dy = center.y + (radius * sin(angle)).toFloat()
            drawCircle(
              color = Color.White.copy(alpha = fade * (0.85f - ring * 0.18f)),
              radius = dotSize,
              center = Offset(dx, dy),
            )
          }
        }
      }

      Column(
        modifier = Modifier.align(Alignment.Center),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Box(
          modifier =
            Modifier.size(44.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(Color.Black.copy(alpha = 0.45f * fade))
              .border(2.dp, Color.White.copy(alpha = fade), RoundedCornerShape(10.dp)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = Color.White.copy(alpha = fade),
            modifier = Modifier.size(24.dp),
          )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Text(
            text = "SMART ENHANCE",
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 21.sp,
            letterSpacing = 1.6.sp,
            color = Color.White.copy(alpha = fade),
          )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "Immersive visual experience • $modeLabel",
          fontSize = 12.sp,
          fontWeight = FontWeight.Medium,
          color = Color.White.copy(alpha = fade * 0.88f),
        )
      }
    }

    // 2. Split-screen visual wipe bar (matching 0:04 & 0:13 in the video)
    if (showWipe || splitCompareActive) {
      val fraction = if (splitCompareActive) 0.5f else wipeProgress.value
      Box(
        modifier =
          Modifier.fillMaxHeight()
            .width(3.dp)
            .align(Alignment.CenterStart)
            .padding(start = 0.dp),
      )
      Canvas(modifier = Modifier.fillMaxSize()) {
        val x = size.width * fraction
        drawRect(
          color = Color.Black.copy(alpha = 0.18f),
          topLeft = Offset(x, 0f),
          size = androidx.compose.ui.geometry.Size(size.width - x, size.height),
        )
        drawLine(
          brush =
            Brush.verticalGradient(
              listOf(Color.Transparent, Color.White.copy(alpha = 0.9f), Color.Transparent),
            ),
          start = Offset(x, 0f),
          end = Offset(x, size.height),
          strokeWidth = 3.dp.toPx(),
        )
      }
    }

    // 3. Center-bottom pill toast ("Smart Enhance: Vivid" / "Smart Enhance disabled.")
    AnimatedVisibility(
      visible = showToast,
      enter = fadeIn(tween(180)),
      exit = fadeOut(tween(260)),
      modifier = Modifier.align(Alignment.Center).padding(top = 86.dp),
    ) {
      Row(
        modifier =
          Modifier.clip(RoundedCornerShape(10.dp))
            .background(Color(0xCC22252E))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier.size(20.dp)
              .clip(CircleShape)
              .background(if (enabled) KuramaPlayerBlue else Color.Gray),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(14.dp),
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = if (enabled) "Smart Enhance aktif ($modeLabel)" else "Smart Enhance nonaktif.",
          color = Color.White,
          fontSize = 13.sp,
          fontWeight = FontWeight.Medium,
        )
      }
    }
  }
}
