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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ml.DatasetType
import com.example.ml.MlSample
import com.example.ui.PulseMlUiState
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DataExplorerScreen(
  uiState: PulseMlUiState,
  samples: List<MlSample>,
  onSelectDataset: (DatasetType) -> Unit,
  onSetClassFilter: (Int?) -> Unit,
  onAddSample: (features: List<Double>, classIndex: Int, continuousTarget: Double) -> Unit,
  onDeleteUserSample: (Int) -> Unit,
  onResetBaseline: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val dataset = uiState.selectedDataset
  var showAddDialog by remember { mutableStateOf(false) }

  val datasetSamples = remember(samples, dataset) {
    samples.filter { it.features.size == dataset.featureNames.size }
  }
  val filteredSamples = remember(datasetSamples, uiState.classFilter) {
    if (uiState.classFilter == null) datasetSamples
    else datasetSamples.filter { it.classIndex == uiState.classFilter }
  }
  val userAddedCount = datasetSamples.count { it.isUserAdded }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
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
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.TableChart,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Column {
                Text("Dataset Explorer", style = MaterialTheme.typography.titleLarge)
                Text(
                  text = "${datasetSamples.size} total rows ($userAddedCount custom added)",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(12.dp))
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
                  .testTag("data_dataset_${ds.name.lowercase()}"),
              )
            }
          }

          Spacer(modifier = Modifier.height(10.dp))
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            FilterChip(
              selected = uiState.classFilter == null,
              onClick = { onSetClassFilter(null) },
              label = { Text("All (${datasetSamples.size})") },
              modifier = Modifier.minimumInteractiveComponentSize(),
            )
            dataset.classLabels.forEachIndexed { idx, label ->
              val count = datasetSamples.count { it.classIndex == idx }
              FilterChip(
                selected = uiState.classFilter == idx,
                onClick = { onSetClassFilter(idx) },
                label = { Text("$label ($count)") },
                modifier = Modifier.minimumInteractiveComponentSize(),
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Button(
              onClick = { showAddDialog = true },
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("add_sample_button"),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = null)
              Spacer(modifier = Modifier.width(6.dp))
              Text("Add Labeled Row")
            }
            if (userAddedCount > 0) {
              OutlinedButton(
                onClick = onResetBaseline,
                modifier = Modifier
                  .height(48.dp)
                  .testTag("reset_dataset_button"),
              ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Reset")
              }
            }
          }
        }
      }
    }

    if (filteredSamples.isEmpty()) {
      item {
        Surface(
          modifier = Modifier
            .widthIn(max = 680.dp)
            .fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        ) {
          Text(
            text = "No matching records in this filter yet.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(18.dp),
          )
        }
      }
    }

    items(filteredSamples, key = { it.id }) { sample ->
      val label = dataset.classLabels.getOrElse(sample.classIndex) { "Class ${sample.classIndex}" }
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
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = when {
                  label == "Brown" || label == "Brown Iris" -> MaterialTheme.colorScheme.secondaryContainer
                  label == "Blue" || label == "Light Iris" -> MaterialTheme.colorScheme.primaryContainer
                  else -> MaterialTheme.colorScheme.surfaceVariant
                },
              ) {
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelSmall,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
              if (dataset.supportsRegression) {
                Text(
                  text = "Melanin: ${String.format(Locale.US, "%.0f", sample.continuousTarget)}",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (sample.isUserAdded) {
                Surface(
                  shape = RoundedCornerShape(6.dp),
                  color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f),
                ) {
                  Text(
                    text = "Custom",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                  )
                }
              }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = dataset.featureNames.mapIndexed { idx, fname ->
                val short = fname.substringBefore(" ")
                "$short=${String.format(Locale.US, "%.1f", sample.features.getOrElse(idx) { 0.0 })}"
              }.joinToString("  •  "),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          if (sample.isUserAdded) {
            IconButton(
              onClick = { onDeleteUserSample(sample.id) },
              modifier = Modifier.testTag("delete_sample_${sample.id}"),
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete custom sample",
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
        }
      }
    }
  }

  if (showAddDialog) {
    AddSampleDialog(
      dataset = dataset,
      onDismiss = { showAddDialog = false },
      onConfirm = { feats, cls, target ->
        onAddSample(feats, cls, target)
        showAddDialog = false
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddSampleDialog(
  dataset: DatasetType,
  onDismiss: () -> Unit,
  onConfirm: (List<Double>, Int, Double) -> Unit,
) {
  val fieldStates = remember(dataset) {
    mutableStateListOf(*dataset.defaultInput.map { it.toString() }.toTypedArray())
  }
  var selectedClass by remember(dataset) { mutableIntStateOf(1.coerceAtMost(dataset.classLabels.lastIndex)) }
  var examScoreText by remember(dataset) { mutableStateOf("75.0") }
  var errorText by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Add Labeled ${dataset.title} Row") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        dataset.featureNames.forEachIndexed { idx, name ->
          val range = dataset.featureRanges[idx]
          OutlinedTextField(
            value = fieldStates[idx],
            onValueChange = { fieldStates[idx] = it },
            label = { Text("$name (${range.start}–${range.endInclusive})") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
        if (dataset.supportsRegression) {
          OutlinedTextField(
            value = examScoreText,
            onValueChange = { examScoreText = it },
            label = { Text("Iris Melanin Index (0–100)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
        Text("Eye Color Phenotype", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          dataset.classLabels.forEachIndexed { idx, cls ->
            FilterChip(
              selected = selectedClass == idx,
              onClick = { selectedClass = idx },
              label = { Text(cls) },
            )
          }
        }
        if (errorText != null) {
          Text(
            text = errorText!!,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val parsed = mutableListOf<Double>()
          for (i in dataset.featureNames.indices) {
            val v = fieldStates[i].trim().replace(',', '.').toDoubleOrNull()
            val range = dataset.featureRanges[i]
            if (v == null || v.isNaN() || v < range.start || v > range.endInclusive) {
              errorText = "${dataset.featureNames[i]} must be between ${range.start} and ${range.endInclusive}."
              return@Button
            }
            parsed.add(v)
          }
          val score = if (dataset.supportsRegression) {
            val s = examScoreText.trim().replace(',', '.').toDoubleOrNull()
            if (s == null || s < 0.0 || s > 100.0) {
              errorText = "Iris Melanin Index must be between 0 and 100."
              return@Button
            }
            s
          } else {
            50.0
          }
          onConfirm(parsed, selectedClass, score)
        },
        modifier = Modifier.testTag("confirm_add_sample_button"),
      ) {
        Text("Save Row")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
