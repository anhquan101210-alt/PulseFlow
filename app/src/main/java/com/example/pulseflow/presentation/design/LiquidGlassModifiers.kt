package com.example.pulseflow.presentation.design

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.PulseSurfaceTokens

fun Modifier.liquidGlassRim(
  shape: Shape,
  surfaceTokens: PulseSurfaceTokens,
  reduceMotion: Boolean = false,
  strokeWidth: Dp = 1.dp,
): Modifier {
  if (!surfaceTokens.isLiquidGlass) return this
  return this.drawWithCache {
    val strokePx = strokeWidth.toPx()
    val highlight =
      if (reduceMotion) surfaceTokens.specularRimHighlight.copy(alpha = surfaceTokens.specularRimHighlight.alpha * 0.7f)
      else surfaceTokens.specularRimHighlight
    val shadow = surfaceTokens.specularRimShadow
    val brush =
      Brush.linearGradient(
        colors = listOf(highlight, Color.Transparent, shadow),
        start = Offset.Zero,
        end = Offset(size.width, size.height),
      )
    val outline = shape.createOutline(size, layoutDirection, this)
    val strokeStyle = Stroke(width = strokePx)
    onDrawWithContent {
      drawContent()
      drawOutline(
        outline = outline,
        brush = brush,
        style = strokeStyle,
      )
    }
  }
}

fun Modifier.liquidGlassTopEdge(
  surfaceTokens: PulseSurfaceTokens,
  reduceMotion: Boolean = false,
  rimColor: Color = surfaceTokens.sheetRimTopColor,
  strokeWidth: Dp = 1.dp,
): Modifier {
  if (!surfaceTokens.isLiquidGlass) return this
  return this.drawWithCache {
    val strokePx = strokeWidth.toPx()
    val effectiveColor =
      if (reduceMotion) rimColor.copy(alpha = rimColor.alpha * 0.7f)
      else rimColor
    val edgeBrush =
      Brush.horizontalGradient(
        colors = listOf(Color.Transparent, effectiveColor, Color.Transparent),
      )
    onDrawWithContent {
      drawContent()
      drawLine(
        brush = edgeBrush,
        start = Offset(0f, strokePx * 0.5f),
        end = Offset(size.width, strokePx * 0.5f),
        strokeWidth = strokePx,
      )
    }
  }
}
