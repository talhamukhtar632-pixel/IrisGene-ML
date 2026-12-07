package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ExperimentRunEntity
import com.example.ml.AlgorithmType
import com.example.ml.DatasetType
import com.example.ml.Hyperparameters
import com.example.ui.PulseMlUiState
import com.example.ui.components.ConfusionMatrixCard
import com.example.ui.components.LossCurveChart
import com.example.ui.components.ScatterPlotChart
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrainEvalScreen(
  uiState: PulseMlUiState,
  experimentRuns: List<ExperimentRunEntity>,
  onSelectDataset: (DatasetType) -> Unit,
  onSelectAlgorithm: (AlgorithmType) -> Unit,
  onUpdateHyperparams: ((Hyperparameters) -> Hyperparameters) -> Unit,
  onTrainAndSave: () -> Unit,
  onClearHistory: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val hp = uiState.hyperparams
  val result = uiState.trainingResult

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Model & Dataset Configuration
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
              imageVector = Icons.Rounded.Science,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Model & Hyperparameter Lab", style = MaterialTheme.typography.titleLarge)
          }

          Text("Dataset", style = MaterialTheme.typography.titleSmall)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            DatasetType.entries.forEach { ds ->
              FilterChip(
                selected = uiState.selectedDataset == ds,
                onClick = { onSelectDataset(ds) },
                label = { Text(ds.title) },
                modifier = Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("train_dataset_${ds.name.lowercase()}"),
              )
            }
          }

          Text("ML Algorithm", style = MaterialTheme.typography.titleSmall)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            AlgorithmType.entries.forEach { algo ->
              FilterChip(
                selected = uiState.selectedAlgorithm == algo,
                onClick = { onSelectAlgorithm(algo) },
                label = { Text(algo.displayName) },
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("algo_chip_${algo.name.lowercase()}"),
              )
            }
          }

          Text(
            text = "${uiState.selectedAlgorithm.category}: ${uiState.selectedAlgorithm.description}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          // Feature Standardization Toggle
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Z-Score Feature Scaling", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
              Text(
                "Standardizes features using train-split mean & std only (prevents data leakage)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = hp.standardizeFeatures,
              onCheckedChange = { checked ->
                onUpdateHyperparams { it.copy(standardizeFeatures = checked) }
              },
              modifier = Modifier.testTag("standardize_switch"),
            )
          }

          // Train / Test Split
          if (uiState.selectedAlgorithm != AlgorithmType.K_MEANS) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text("Train / Test Split", style = MaterialTheme.typography.bodyMedium)
              Text(
                text = "${(hp.trainSplitRatio * 100).toInt()}% / ${100 - (hp.trainSplitRatio * 100).toInt()}%",
                style = MaterialTheme.typography.labelMedium,
              )
            }
            Slider(
              value = hp.trainSplitRatio.toFloat(),
              onValueChange = { v -> onUpdateHyperparams { it.copy(trainSplitRatio = v.toDouble()) } },
              valueRange = 0.6f..0.9f,
              steps = 5,
              modifier = Modifier.testTag("split_slider"),
            )
          }

          // Algorithm-specific hyperparameters
          when (uiState.selectedAlgorithm) {
            AlgorithmType.LOGISTIC_REGRESSION, AlgorithmType.LINEAR_REGRESSION -> {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text("Learning Rate (α)", style = MaterialTheme.typography.bodyMedium)
                Text(String.format(Locale.US, "%.2f", hp.learningRate), style = MaterialTheme.typography.labelMedium)
              }
              Slider(
                value = hp.learningRate.toFloat(),
                onValueChange = { v -> onUpdateHyperparams { it.copy(learningRate = v.toDouble()) } },
                valueRange = 0.01f..0.30f,
                modifier = Modifier.testTag("lr_slider"),
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text("Gradient Descent Epochs", style = MaterialTheme.typography.bodyMedium)
                Text("${hp.epochs}", style = MaterialTheme.typography.labelMedium)
              }
              Slider(
                value = hp.epochs.toFloat(),
                onValueChange = { v -> onUpdateHyperparams { it.copy(epochs = v.toInt()) } },
                valueRange = 20f..250f,
                modifier = Modifier.testTag("epochs_slider"),
              )
            }
            AlgorithmType.KNN_CLASSIFIER -> {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text("K Neighbors", style = MaterialTheme.typography.bodyMedium)
                Text("K = ${hp.kNeighbors}", style = MaterialTheme.typography.labelMedium)
              }
              Slider(
                value = hp.kNeighbors.toFloat(),
                onValueChange = { v -> onUpdateHyperparams { it.copy(kNeighbors = v.toInt()) } },
                valueRange = 1f..11f,
                steps = 9,
                modifier = Modifier.testTag("knn_k_slider"),
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("Use Manhattan Distance (L1)", style = MaterialTheme.typography.bodyMedium)
                Switch(
                  checked = hp.useManhattanDistance,
                  onCheckedChange = { m -> onUpdateHyperparams { it.copy(useManhattanDistance = m) } },
                  modifier = Modifier.testTag("manhattan_switch"),
                )
              }
            }
            AlgorithmType.K_MEANS -> {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text("Number of Clusters (K)", style = MaterialTheme.typography.bodyMedium)
                Text("K = ${hp.numClusters}", style = MaterialTheme.typography.labelMedium)
              }
              Slider(
                value = hp.numClusters.toFloat(),
                onValueChange = { v -> onUpdateHyperparams { it.copy(numClusters = v.toInt()) } },
                valueRange = 2f..4f,
                steps = 1,
                modifier = Modifier.testTag("kmeans_k_slider"),
              )
            }
          }

          if (uiState.hasPendingHyperparamChanges) {
            Text(
              text = "Hyperparameters updated — tap Train below to refresh metrics & charts.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.secondary,
            )
          }

          Button(
            onClick = onTrainAndSave,
            enabled = !uiState.isTraining,
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("train_model_button"),
          ) {
            if (uiState.isTraining) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
              )
            } else {
              Icon(Icons.Rounded.PlayArrow, contentDescription = null)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text("Train Model & Log Experiment")
          }
        }
      }
    }

    // Metrics Summary Grid
    if (result != null) {
      item {
        Surface(
          modifier = Modifier
            .widthIn(max = 680.dp)
            .fillMaxWidth()
            .testTag("eval_metrics_card"),
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surface,
          tonalElevation = 2.dp,
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Evaluation Metrics", style = MaterialTheme.typography.titleMedium)
              Text(
                text = "Train=${result.trainCount} • Test=${result.testCount}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Spacer(modifier = Modifier.height(12.dp))
            when (result.algorithm) {
              AlgorithmType.LOGISTIC_REGRESSION, AlgorithmType.KNN_CLASSIFIER -> {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  MetricTile("Accuracy", String.format(Locale.US, "%.1f%%", (result.accuracy ?: 0.0) * 100.0), Modifier.weight(1f))
                  MetricTile("Precision", String.format(Locale.US, "%.2f", result.precision ?: 0.0), Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  MetricTile("Recall", String.format(Locale.US, "%.2f", result.recall ?: 0.0), Modifier.weight(1f))
                  MetricTile("F1-Score", String.format(Locale.US, "%.2f", result.f1Score ?: 0.0), Modifier.weight(1f))
                }
              }
              AlgorithmType.LINEAR_REGRESSION -> {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  MetricTile("R² Score", String.format(Locale.US, "%.3f", result.r2Score ?: 0.0), Modifier.weight(1f))
                  MetricTile("RMSE", String.format(Locale.US, "%.2f", result.rmse ?: 0.0), Modifier.weight(1f))
                  MetricTile("MAE", String.format(Locale.US, "%.2f", result.mae ?: 0.0), Modifier.weight(1f))
                }
              }
              AlgorithmType.K_MEANS -> {
                val clusterCount = result.scatterPoints.count { it.isCentroid }.coerceAtLeast(2)
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  MetricTile("WCSS Inertia", String.format(Locale.US, "%.2f", result.inertia ?: 0.0), Modifier.weight(1f))
                  MetricTile("Clusters", "$clusterCount", Modifier.weight(1f))
                }
              }
            }

            if (result.convergenceWarning != null) {
              Spacer(modifier = Modifier.height(10.dp))
              Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
              ) {
                Text(
                  text = result.convergenceWarning,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.padding(12.dp),
                )
              }
            }
          }
        }
      }

      // Loss Curve
      item {
        val (chartTitle, chartSubtitle) = when (result.algorithm) {
          AlgorithmType.LOGISTIC_REGRESSION -> "Cross-Entropy Loss Curve" to "Epoch-by-epoch gradient descent optimization"
          AlgorithmType.LINEAR_REGRESSION -> "RMSE Training Loss Curve" to "Root Mean Squared Error over training epochs"
          AlgorithmType.KNN_CLASSIFIER -> "Error Rate vs K (1..9)" to "Held-out test classification error across K neighbors"
          AlgorithmType.K_MEANS -> "Cluster Inertia Curve" to "Within-cluster sum of squares across Lloyd iterations"
        }
        LossCurveChart(
          values = result.lossCurve,
          title = chartTitle,
          subtitle = chartSubtitle,
          modifier = Modifier.widthIn(max = 680.dp),
        )
      }

      // Confusion Matrix
      if (result.confusionMatrix != null) {
        item {
          ConfusionMatrixCard(
            data = result.confusionMatrix,
            modifier = Modifier.widthIn(max = 680.dp),
          )
        }
      }

      // Scatter Plot
      item {
        val (xLabel, yLabel, title) = when {
          result.algorithm == AlgorithmType.LINEAR_REGRESSION ->
            Triple("Actual Melanin", "Predicted Melanin", "Actual vs. Predicted Melanin Index")
          else ->
            Triple("HERC2 Alleles", "Melanin Index", "HERC2 Dosage vs. Iris Melanin Space")
        }
        val legendLabels = when (result.algorithm) {
          AlgorithmType.K_MEANS -> {
            val k = result.scatterPoints.count { it.isCentroid }.coerceAtLeast(2)
            (1..k).map { "Cluster $it" }
          }
          AlgorithmType.LINEAR_REGRESSION -> when (result.dataset) {
            DatasetType.EYE_COLOR_BINARY -> listOf("Light Iris (<55)", "Brown Iris (≥55)")
            DatasetType.EYE_COLOR_3CLASS -> listOf("Blue (<32)", "Green/Hazel (32–61)", "Brown (≥62)")
          }
          else -> result.dataset.classLabels
        }
        ScatterPlotChart(
          points = result.scatterPoints,
          title = title,
          xLabel = xLabel,
          yLabel = yLabel,
          classLabels = legendLabels,
          isRegressionDiagonal = result.algorithm == AlgorithmType.LINEAR_REGRESSION,
          modifier = Modifier.widthIn(max = 680.dp),
        )
      }
    }

    // Experiment History
    item {
      Row(
        modifier = Modifier
          .widthIn(max = 680.dp)
          .fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Saved Experiment Runs", style = MaterialTheme.typography.titleMedium)
        if (experimentRuns.isNotEmpty()) {
          IconButton(
            onClick = onClearHistory,
            modifier = Modifier.testTag("clear_experiments_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteSweep,
              contentDescription = "Clear experiment history",
            )
          }
        }
      }
    }

    if (experimentRuns.isEmpty()) {
      item {
        Surface(
          modifier = Modifier
            .widthIn(max = 680.dp)
            .fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        ) {
          Text(
            text = "Tap 'Train Model & Log Experiment' above to record and compare hyperparameter runs.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
          )
        }
      }
    } else {
      items(experimentRuns, key = { it.id }) { run ->
        Surface(
          modifier = Modifier
            .widthIn(max = 680.dp)
            .fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surface,
          tonalElevation = 1.dp,
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "${run.algorithmName} • ${run.datasetTitle}",
                style = MaterialTheme.typography.titleSmall,
              )
              Text(
                text = run.hyperparamSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = run.secondaryMetricSummary,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.primaryContainer,
            ) {
              Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.End,
              ) {
                Text(
                  text = run.primaryMetricLabel,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                  text = run.primaryMetricValue,
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun MetricTile(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.primary,
      )
    }
  }
}
