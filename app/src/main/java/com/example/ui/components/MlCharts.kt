package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ml.ConfusionMatrixData
import com.example.ml.ScatterPoint
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Locale
import kotlin.math.abs

@Composable
fun LossCurveChart(
  values: List<Double>,
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier,
) {
  val primary = MaterialTheme.colorScheme.primary
  val outline = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp,
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(title, style = MaterialTheme.typography.titleMedium)
          Text(
            subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (values.isNotEmpty()) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
          ) {
            Text(
              text = "${String.format(Locale.US, "%.3f", values.first())} -> ${String.format(Locale.US, "%.3f", values.last())}",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
      }
      Spacer(modifier = Modifier.height(14.dp))
      val finiteValues = values.filter { it.isFinite() }
      if (finiteValues.size < 2) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(140.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            "Train a model to plot convergence curve",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        Canvas(
          modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
        ) {
          val pad = 12.dp.toPx()
          val w = size.width - pad * 2
          val h = size.height - pad * 2
          val minVal = finiteValues.minOrNull() ?: 0.0
          val maxVal = finiteValues.maxOrNull() ?: 1.0
          val span = (maxVal - minVal).coerceAtLeast(1e-5)

          // Horizontal guide lines
          for (step in 0..3) {
            val y = pad + h * (step / 3f)
            drawLine(
              color = outline,
              start = Offset(pad, y),
              end = Offset(pad + w, y),
              strokeWidth = 1.dp.toPx(),
            )
          }

          val points = finiteValues.mapIndexed { idx, v ->
            val x = pad + w * (idx.toFloat() / (finiteValues.size - 1).coerceAtLeast(1))
            val normY = ((v - minVal) / span).toFloat()
            val y = pad + h * (1f - normY)
            Offset(x, y)
          }

          val linePath = Path().apply {
            points.forEachIndexed { idx, pt ->
              if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
            }
          }

          val fillPath = Path().apply {
            addPath(linePath)
            lineTo(points.last().x, pad + h)
            lineTo(points.first().x, pad + h)
            close()
          }

          drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
              colors = listOf(primary.copy(alpha = 0.28f), primary.copy(alpha = 0.02f)),
              startY = pad,
              endY = pad + h,
            ),
          )
          drawPath(
            path = linePath,
            color = primary,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
          )
          drawCircle(color = primary, radius = 4.5.dp.toPx(), center = points.last())
        }
      }
    }
  }
}

@Composable
fun ConfusionMatrixCard(
  data: ConfusionMatrixData,
  modifier: Modifier = Modifier,
) {
  val primary = MaterialTheme.colorScheme.primary
  val errorColor = MaterialTheme.colorScheme.error
  val maxCell = data.matrix.flatten().maxOrNull()?.coerceAtLeast(1) ?: 1

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp,
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Text("Confusion Matrix (Test Split)", style = MaterialTheme.typography.titleMedium)
      Text(
        "Rows = Actual Class  •  Columns = Predicted Class",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(12.dp))

      // Header row
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Spacer(modifier = Modifier.width(76.dp))
        data.labels.forEach { label ->
          Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
        }
      }
      Spacer(modifier = Modifier.height(6.dp))

      data.matrix.forEachIndexed { rowIdx, row ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = data.labels.getOrElse(rowIdx) { "C$rowIdx" },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
              .width(76.dp)
              .padding(end = 6.dp),
          )
          row.forEachIndexed { colIdx, count ->
            val intensity = (count.toFloat() / maxCell.toFloat()).coerceIn(0.12f, 1f)
            val baseColor = if (rowIdx == colIdx) primary else errorColor
            val bg = if (count == 0) {
              MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            } else {
              baseColor.copy(alpha = 0.14f + 0.36f * intensity)
            }
            Box(
              modifier = Modifier
                .weight(1f)
                .padding(horizontal = 3.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(bg)
                .border(
                  width = if (rowIdx == colIdx) 1.dp else 0.dp,
                  color = if (rowIdx == colIdx) primary.copy(alpha = 0.45f) else Color.Transparent,
                  shape = RoundedCornerShape(10.dp),
                )
                .padding(vertical = 12.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = count.toString(),
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScatterPlotChart(
  points: List<ScatterPoint>,
  title: String,
  xLabel: String,
  yLabel: String,
  classLabels: List<String>,
  isRegressionDiagonal: Boolean,
  modifier: Modifier = Modifier,
) {
  val palette = listOf(
    MaterialTheme.colorScheme.secondary,
    MaterialTheme.colorScheme.primary,
    MaterialTheme.colorScheme.tertiary,
    MaterialTheme.colorScheme.error,
  )
  val outline = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp,
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Text(title, style = MaterialTheme.typography.titleMedium)
      Text(
        "$xLabel (X) vs $yLabel (Y)",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(10.dp))

      if (points.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(160.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text("No scatter points available", style = MaterialTheme.typography.bodySmall)
        }
      } else {
        Canvas(
          modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
        ) {
          val pad = 16.dp.toPx()
          val w = size.width - pad * 2
          val h = size.height - pad * 2

          val minXRaw = points.minOf { it.x }
          val maxXRaw = points.maxOf { it.x }
          val minYRaw = points.minOf { it.y }
          val maxYRaw = points.maxOf { it.y }
          val minX = if (isRegressionDiagonal) minOf(minXRaw, minYRaw) else minXRaw
          val maxX = if (isRegressionDiagonal) maxOf(maxXRaw, maxYRaw) else maxXRaw
          val minY = minX.takeIf { isRegressionDiagonal } ?: minYRaw
          val maxY = maxX.takeIf { isRegressionDiagonal } ?: maxYRaw
          val spanX = (maxX - minX).coerceAtLeast(1e-4)
          val spanY = (maxY - minY).coerceAtLeast(1e-4)

          // Border frame
          drawLine(outline, Offset(pad, pad + h), Offset(pad + w, pad + h), 1.dp.toPx())
          drawLine(outline, Offset(pad, pad), Offset(pad, pad + h), 1.dp.toPx())

          if (isRegressionDiagonal) {
            drawLine(
              color = palette[1].copy(alpha = 0.5f),
              start = Offset(pad, pad + h),
              end = Offset(pad + w, pad),
              strokeWidth = 2.dp.toPx(),
            )
          }

          points.filter { !it.isCentroid }.forEach { pt ->
            val px = pad + w * ((pt.x - minX) / spanX).toFloat()
            val py = pad + h * (1f - ((pt.y - minY) / spanY).toFloat())
            val colorIdx = pt.predictedClass.coerceIn(0, palette.lastIndex)
            drawCircle(
              color = palette[colorIdx].copy(alpha = 0.85f),
              radius = 5.dp.toPx(),
              center = Offset(px, py),
            )
          }

          points.filter { it.isCentroid }.forEach { ct ->
            val px = pad + w * ((ct.x - minX) / spanX).toFloat()
            val py = pad + h * (1f - ((ct.y - minY) / spanY).toFloat())
            val colorIdx = ct.predictedClass.coerceIn(0, palette.lastIndex)
            drawCircle(
              color = Color.White,
              radius = 9.dp.toPx(),
              center = Offset(px, py),
            )
            drawCircle(
              color = palette[colorIdx],
              radius = 6.5.dp.toPx(),
              center = Offset(px, py),
            )
          }
        }
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          val distinctIndices = points.filter { !it.isCentroid }
            .map { it.predictedClass }
            .distinct()
            .sorted()
          distinctIndices.forEach { idx ->
            val label = classLabels.getOrElse(idx) { "Cluster ${idx + 1}" }
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier = Modifier
                  .size(10.dp)
                  .clip(CircleShape)
                  .background(palette[idx.coerceIn(0, palette.lastIndex)])
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(label, style = MaterialTheme.typography.bodySmall)
            }
          }
        }
      }
    }
  }
}

@Composable
fun FeatureContributionBars(
  contributions: List<Pair<String, Double>>,
  modifier: Modifier = Modifier,
) {
  val positiveColor = MaterialTheme.colorScheme.primary
  val negativeColor = MaterialTheme.colorScheme.secondary
  val maxAbs = contributions.maxOfOrNull { abs(it.second) }?.coerceAtLeast(0.1) ?: 1.0

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    contributions.forEach { (name, value) ->
      val ratio = (abs(value) / maxAbs).toFloat().coerceIn(0.04f, 1f)
      val isPositive = value >= 0.0
      val barColor = if (isPositive) positiveColor else negativeColor

      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(name, style = MaterialTheme.typography.bodyMedium)
          Text(
            text = (if (isPositive) "+" else "") + String.format(Locale.US, "%.2f", value),
            style = MaterialTheme.typography.labelMedium,
            color = barColor,
          )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth(ratio)
              .height(8.dp)
              .clip(RoundedCornerShape(4.dp))
              .background(barColor)
          )
        }
      }
    }
  }
}
