package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MlDao {
  @Query("SELECT * FROM dataset_samples WHERE datasetKey = :datasetKey ORDER BY isUserAdded DESC, id DESC")
  fun observeSamples(datasetKey: String): Flow<List<DatasetSampleEntity>>

  @Query("SELECT * FROM dataset_samples WHERE datasetKey = :datasetKey ORDER BY isUserAdded DESC, id DESC")
  suspend fun getSamplesOnce(datasetKey: String): List<DatasetSampleEntity>

  @Query("SELECT COUNT(*) FROM dataset_samples")
  suspend fun countAllSamples(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSample(sample: DatasetSampleEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSamples(samples: List<DatasetSampleEntity>)

  @Query("DELETE FROM dataset_samples WHERE id = :id AND isUserAdded = 1")
  suspend fun deleteUserSample(id: Int)

  @Query("DELETE FROM dataset_samples WHERE datasetKey = :datasetKey AND isUserAdded = 1")
  suspend fun clearUserSamples(datasetKey: String)

  @Query("SELECT * FROM experiment_runs ORDER BY timestampMs DESC LIMIT 20")
  fun observeExperimentRuns(): Flow<List<ExperimentRunEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertExperimentRun(run: ExperimentRunEntity)

  @Query("DELETE FROM experiment_runs")
  suspend fun clearExperimentRuns()
}
