package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SimulatedIrisPreview(
  melaninIndex: Double,
  predictedLabel: String,
  modifier: Modifier = Modifier,
) {
  val cd = stringResource(id = R.string.cd_iris_preview)

  val (targetOuter, targetInner, targetCollarette) = when {
    predictedLabel == "Blue" -> Triple(
      Color(0xFF0E4DA4),
      Color(0xFF38BDF8),
      Color(0xFFBAE6FD),
    )
    predictedLabel == "Green / Hazel" -> Triple(
      Color(0xFF14532D),
      Color(0xFF22C55E),
      Color(0xFFD97706),
    )
    predictedLabel == "Brown" || predictedLabel == "Brown Iris" -> Triple(
      Color(0xFF3B1A08),
      Color(0xFF78350F),
      Color(0xFFB45309),
    )
    melaninIndex < 32.0 -> Triple(
      Color(0xFF0E4DA4),
      Color(0xFF38BDF8),
      Color(0xFFBAE6FD),
    )
    melaninIndex < 62.0 -> Triple(
      Color(0xFF14532D),
      Color(0xFF22C55E),
      Color(0xFFD97706),
    )
    else -> Triple(
      Color(0xFF3B1A08),
      Color(0xFF78350F),
      Color(0xFFB45309),
    )
  }

  val outerColor by animateColorAsState(targetOuter, tween(350), label = "iris_outer")
  val innerColor by animateColorAsState(targetInner, tween(350), label = "iris_inner")
  val collaretteColor by animateColorAsState(targetCollarette, tween(350), label = "iris_collarette")

  Canvas(
    modifier = modifier
      .size(104.dp)
      .semantics { contentDescription = "$cd: $predictedLabel" }
  ) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val irisRadius = size.minDimension * 0.46f
    val pupilRadius = irisRadius * 0.34f

    // Subtle sclera / shadow ring
    drawCircle(
      color = Color(0xFFE2E8F0).copy(alpha = 0.22f),
      radius = irisRadius * 1.08f,
      center = center,
    )

    // Base iris radial pigmentation gradient
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(collaretteColor, innerColor, outerColor, Color(0xFF090D16)),
        center = center,
        radius = irisRadius,
      ),
      radius = irisRadius,
      center = center,
    )

    // Radial stromal fibers for organic iris texture
    val fiberCount = 44
    for (i in 0 until fiberCount) {
      val angle = (i * (360.0 / fiberCount)) * (Math.PI / 180.0)
      val rStart = pupilRadius * 1.1f
      val rEnd = irisRadius * (if (i % 2 == 0) 0.92f else 0.82f)
      val start = Offset(
        x = center.x + (rStart * cos(angle)).toFloat(),
        y = center.y + (rStart * sin(angle)).toFloat(),
      )
      val end = Offset(
        x = center.x + (rEnd * cos(angle)).toFloat(),
        y = center.y + (rEnd * sin(angle)).toFloat(),
      )
      drawLine(
        color = collaretteColor.copy(alpha = if (i % 3 == 0) 0.38f else 0.18f),
        start = start,
        end = end,
        strokeWidth = 1.4.dp.toPx(),
        cap = StrokeCap.Round,
      )
    }

    // Collarette ring around pupil
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(collaretteColor.copy(alpha = 0.55f), Color.Transparent),
        center = center,
        radius = pupilRadius * 1.65f,
      ),
      radius = pupilRadius * 1.65f,
      center = center,
    )

    // Pupil
    drawCircle(
      color = Color(0xFF05070B),
      radius = pupilRadius,
      center = center,
    )

    // Specular corneal glint
    drawCircle(
      color = Color.White.copy(alpha = 0.82f),
      radius = pupilRadius * 0.28f,
      center = Offset(center.x - pupilRadius * 0.65f, center.y - pupilRadius * 0.65f),
    )
    drawCircle(
      color = Color.White.copy(alpha = 0.45f),
      radius = pupilRadius * 0.12f,
      center = Offset(center.x + pupilRadius * 0.55f, center.y + pupilRadius * 0.45f),
    )
  }
}
