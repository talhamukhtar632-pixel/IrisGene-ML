package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ml.AlgorithmType
import com.example.ml.DatasetType
import com.example.ui.PulseMlUiState
import com.example.ui.components.FeatureContributionBars
import com.example.ui.components.SimulatedIrisPreview
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PredictScreen(
  uiState: PulseMlUiState,
  onSelectDataset: (DatasetType) -> Unit,
  onSelectAlgorithm: (AlgorithmType) -> Unit,
  onUpdateFeature: (Int, Double) -> Unit,
  onApplyPreset: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val dataset = uiState.selectedDataset
  val prediction = uiState.predictionOutput

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Hero banner
    item {
      Box(
        modifier = Modifier
          .widthIn(max = 680.dp)
          .fillMaxWidth()
          .height(156.dp)
          .clip(RoundedCornerShape(20.dp))
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_iris_hero),
          contentDescription = stringResource(id = R.string.cd_ml_hero),
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(Color(0x550B1120), Color(0xEB0B1120))
              )
            )
        )
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(18.dp),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = Color(0x3314B8A6),
            ) {
              Text(
                text = "POLYGENIC ML",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF5EEAD4),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
            Text(
              text = uiState.selectedAlgorithm.displayName,
              style = MaterialTheme.typography.labelMedium,
              color = Color(0xFFFDE68A),
            )
          }
          Column {
            Text(
              text = "IrisGene ML Predictor",
              style = MaterialTheme.typography.headlineMedium,
              color = Color.White,
            )
            Text(
              text = dataset.subtitle,
              style = MaterialTheme.typography.bodySmall,
              color = Color(0xFFCBD5E1),
            )
          }
        }
      }
    }

    // Dataset & Quick Model Switcher
    item {
      Column(
        modifier = Modifier
          .widthIn(max = 680.dp)
          .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          DatasetType.entries.forEach { ds ->
            FilterChip(
              selected = dataset == ds,
              onClick = { onSelectDataset(ds) },
              label = { Text(ds.title) },
              modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("predict_dataset_${ds.name.lowercase()}"),
            )
          }
        }
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          AlgorithmType.entries.forEach { algo ->
            FilterChip(
              selected = uiState.selectedAlgorithm == algo,
              onClick = { onSelectAlgorithm(algo) },
              label = { Text(algo.displayName) },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("predict_algo_${algo.name.lowercase()}"),
            )
          }
        }
      }
    }

    // Live Visual Iris + Prediction Card
    item {
      val predictedLabel = prediction?.predictedLabel ?: "Training..."
      val melanin = prediction?.estimatedMelaninIndex ?: 50.0
      val accentColor = when {
        predictedLabel == "Blue" -> MaterialTheme.colorScheme.tertiary
        predictedLabel == "Brown" || predictedLabel == "Brown Iris" -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.primary
      }

      Surface(
        modifier = Modifier
          .widthIn(max = 680.dp)
          .fillMaxWidth()
          .testTag("prediction_result_card"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            SimulatedIrisPreview(
              melaninIndex = melanin,
              predictedLabel = predictedLabel,
            )

            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Rounded.Biotech,
                  contentDescription = null,
                  tint = accentColor,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Predicted Eye Color",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = predictedLabel,
                style = MaterialTheme.typography.headlineMedium,
                color = accentColor,
              )
              Spacer(modifier = Modifier.height(4.dp))
              if (prediction != null) {
                if (prediction.predictedScore != null) {
                  Text(
                    text = "Melanin Index: ${String.format(Locale.US, "%.1f", prediction.predictedScore)} / 100",
                    style = MaterialTheme.typography.titleSmall,
                  )
                } else if (prediction.confidence != null) {
                  Text(
                    text = "Confidence: ${String.format(Locale.US, "%.1f", prediction.confidence * 100.0)}%  •  Melanin ~${String.format(Locale.US, "%.0f", melanin)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }

          if (prediction != null && prediction.classProbabilities.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            prediction.classProbabilities.forEach { (cls, prob) ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = cls,
                  style = MaterialTheme.typography.bodySmall,
                  modifier = Modifier.width(102.dp),
                )
                LinearProgressIndicator(
                  progress = { prob.toFloat().coerceIn(0f, 1f) },
                  modifier = Modifier
                    .weight(1f)
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp)),
                  color = if (cls == prediction.predictedLabel) accentColor else MaterialTheme.colorScheme.outline,
                  trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "${String.format(Locale.US, "%.0f", prob * 100)}%",
                  style = MaterialTheme.typography.labelMedium,
                )
              }
            }
          }

          AnimatedVisibility(visible = !prediction?.outOfRangeWarnings.isNullOrEmpty()) {
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.errorContainer,
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Text(
                  text = "Gene Input Guardrail Warning",
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                )
                prediction?.outOfRangeWarnings?.forEach { warn ->
                  Text(
                    text = "• $warn",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                  )
                }
              }
            }
          }
        }
      }
    }

    // Quick Genetics Presets
    item {
      Surface(
        modifier = Modifier
          .widthIn(max = 680.dp)
          .fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.Bolt,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Quick Gene Mutation Presets", style = MaterialTheme.typography.titleSmall)
          }
          Spacer(modifier = Modifier.height(8.dp))
          val presetLabels = listOf(
            "Classic Blue (GG)",
            "Green / Hazel (AG+OCA2)",
            "Ancestral Brown (AA)",
            "Amber-Green Shift",
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            presetLabels.forEachIndexed { idx, label ->
              AssistChip(
                onClick = { onApplyPreset(idx) },
                label = { Text(label) },
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("preset_chip_$idx"),
              )
            }
          }
        }
      }
    }

    // Interactive Gene Allele Sliders
    item {
      Surface(
        modifier = Modifier
          .widthIn(max = 680.dp)
          .fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.Tune,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
              Text("Pigmentation Gene Alleles (0, 1, 2)", style = MaterialTheme.typography.titleMedium)
              Text(
                text = "Slide to mutate variant allele dosage and watch iris color respond live",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          val geneRoles = listOf(
            "Master OCA2 switch (0=AA dark, 1=AG mixed, 2=GG light)",
            "P-protein melanosome modifier (shifts toward Green/Hazel)",
            "Cation exchanger (increases iris lightness)",
            "Melanosome maturation gene (reduces dark eumelanin)",
            "Tyrosinase enzyme activity modifier",
          )

          dataset.featureNames.forEachIndexed { idx, name ->
            val range = dataset.featureRanges[idx]
            val value = uiState.inputFeatures.getOrElse(idx) { range.start }
            val alleleTag = formatGenotypeBadge(idx, value)

            Column(modifier = Modifier.fillMaxWidth()) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                  Text(
                    text = geneRoles.getOrElse(idx) { "" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                  Text(
                    text = alleleTag,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  )
                }
              }
              Slider(
                value = value.toFloat().coerceIn(range.start.toFloat(), range.endInclusive.toFloat()),
                onValueChange = { onUpdateFeature(idx, it.roundToInt().toDouble()) },
                valueRange = 0f..2f,
                steps = 1,
                colors = SliderDefaults.colors(
                  thumbColor = MaterialTheme.colorScheme.primary,
                  activeTrackColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier.testTag("feature_slider_$idx"),
              )
            }
          }
        }
      }
    }

    // Explainability Card
    if (prediction != null && prediction.featureContributions.isNotEmpty()) {
      item {
        Surface(
          modifier = Modifier
            .widthIn(max = 680.dp)
            .fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surface,
          tonalElevation = 2.dp,
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.AutoGraph,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Column {
                Text("Explainable Gene Impact", style = MaterialTheme.typography.titleMedium)
                Text(
                  text = if (uiState.selectedAlgorithm == AlgorithmType.LOGISTIC_REGRESSION ||
                    uiState.selectedAlgorithm == AlgorithmType.LINEAR_REGRESSION
                  ) {
                    "Learned gene contribution (wᵢ × zᵢ) driving this eye color"
                  } else {
                    "Standardized allele distance (z-score) from population mean"
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Spacer(modifier = Modifier.height(14.dp))
            FeatureContributionBars(contributions = prediction.featureContributions)
          }
        }
      }
    }
  }
}

private fun formatGenotypeBadge(geneIndex: Int, value: Double): String {
  val dosage = value.roundToInt().coerceIn(0, 2)
  val genotype = when (geneIndex) {
    0 -> listOf("AA", "AG", "GG")[dosage]
    1 -> listOf("CC", "CT", "TT")[dosage]
    2 -> listOf("GG", "GT", "TT")[dosage]
    3 -> listOf("CC", "CG", "GG")[dosage]
    else -> listOf("GG", "GA", "AA")[dosage]
  }
  return "$dosage ($genotype)"
}
