package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.ml.DatasetType
import com.example.ml.SeedDatasets
import kotlinx.coroutines.flow.Flow

@Database(
  entities = [DatasetSampleEntity::class, ExperimentRunEntity::class],
  version = 2,
  exportSchema = false,
)
abstract class MlDatabase : RoomDatabase() {
  abstract fun mlDao(): MlDao

  companion object {
    @Volatile private var instance: MlDatabase? = null

    fun getInstance(context: Context): MlDatabase {
      return instance ?: synchronized(this) {
        instance ?: Room.databaseBuilder(
          context.applicationContext,
          MlDatabase::class.java,
          "iris_gene_ml_database",
        )
          .fallbackToDestructiveMigration(dropAllTables = true)
          .build()
          .also { instance = it }
      }
    }
  }
}

class MlRepository(private val mlDao: MlDao) {

  suspend fun ensureSeeded() {
    if (mlDao.countAllSamples() == 0) {
      mlDao.insertSamples(SeedDatasets.initialEntities())
    }
  }

  fun observeSamples(datasetType: DatasetType): Flow<List<DatasetSampleEntity>> =
    mlDao.observeSamples(datasetType.name)

  suspend fun getSamplesOnce(datasetType: DatasetType): List<DatasetSampleEntity> =
    mlDao.getSamplesOnce(datasetType.name)

  fun observeExperimentRuns(): Flow<List<ExperimentRunEntity>> =
    mlDao.observeExperimentRuns()

  suspend fun addSample(sample: DatasetSampleEntity) {
    mlDao.insertSample(sample)
  }

  suspend fun deleteUserSample(id: Int) {
    mlDao.deleteUserSample(id)
  }

  suspend fun resetDatasetToBaseline(datasetType: DatasetType) {
    mlDao.clearUserSamples(datasetType.name)
  }

  suspend fun saveExperimentRun(run: ExperimentRunEntity) {
    mlDao.insertExperimentRun(run)
  }

  suspend fun clearExperiments() {
    mlDao.clearExperimentRuns()
  }
}
