package com.example.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val PulseExpressiveShapes =
  Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(30.dp),
  )

val PulseFlowShapes: Shapes = PulseExpressiveShapes

object PulseExpressiveShapeTokens {
  val CardHero = RoundedCornerShape(30.dp)
  val CardSection = RoundedCornerShape(28.dp)
  val Tile = RoundedCornerShape(24.dp)
  val Pill = CircleShape
  val FabSquircle = RoundedCornerShape(24.dp)
  val BottomSheetTop = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
}

