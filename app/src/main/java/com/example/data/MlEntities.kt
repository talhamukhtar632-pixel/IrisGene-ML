package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.ml.DatasetType
import com.example.ml.MlSample

@Entity(tableName = "dataset_samples")
data class DatasetSampleEntity(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val datasetKey: String,
  val f0: Double,
  val f1: Double,
  val f2: Double,
  val f3: Double,
  val f4: Double,
  val classIndex: Int,
  val continuousTarget: Double,
  val isUserAdded: Boolean = false,
) {
  fun toMlSample(datasetType: DatasetType): MlSample {
    val features = listOf(f0, f1, f2, f3, f4).take(datasetType.featureNames.size)
    return MlSample(
      id = id,
      features = features,
      classIndex = classIndex,
      continuousTarget = continuousTarget,
      isUserAdded = isUserAdded,
    )
  }
}

@Entity(tableName = "experiment_runs")
data class ExperimentRunEntity(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val timestampMs: Long = System.currentTimeMillis(),
  val datasetTitle: String,
  val algorithmName: String,
  val hyperparamSummary: String,
  val primaryMetricLabel: String,
  val primaryMetricValue: String,
  val secondaryMetricSummary: String,
)
