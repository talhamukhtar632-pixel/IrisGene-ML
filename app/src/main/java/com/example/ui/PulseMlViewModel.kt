package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DatasetSampleEntity
import com.example.data.ExperimentRunEntity
import com.example.data.MlDatabase
import com.example.data.MlRepository
import com.example.ml.AlgorithmType
import com.example.ml.DatasetType
import com.example.ml.Hyperparameters
import com.example.ml.MlEngine
import com.example.ml.MlSample
import com.example.ml.PredictionOutput
import com.example.ml.TrainingResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.util.Locale
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PulseMlUiState(
  val selectedDataset: DatasetType = DatasetType.EYE_COLOR_3CLASS,
  val selectedAlgorithm: AlgorithmType = AlgorithmType.LOGISTIC_REGRESSION,
  val hyperparams: Hyperparameters = Hyperparameters(),
  val inputFeatures: List<Double> = DatasetType.EYE_COLOR_3CLASS.defaultInput,
  val trainingResult: TrainingResult? = null,
  val predictionOutput: PredictionOutput? = null,
  val isTraining: Boolean = false,
  val statusMessage: String? = null,
  val classFilter: Int? = null,
  val hasPendingHyperparamChanges: Boolean = false,
  val vivaCheckedIndices: Set<Int> = emptySet(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class PulseMlViewModel(application: Application) : AndroidViewModel(application) {

  private val repository: MlRepository =
    MlRepository(MlDatabase.getInstance(application).mlDao())

  private val _uiState = MutableStateFlow(PulseMlUiState())
  val uiState: StateFlow<PulseMlUiState> = _uiState.asStateFlow()

  private data class DatasetSamplesBundle(
    val dataset: DatasetType,
    val samples: List<MlSample>,
  )

  private val selectedDatasetFlow: MutableStateFlow<DatasetType> =
    MutableStateFlow(DatasetType.EYE_COLOR_3CLASS)

  private val datasetSamplesBundle: StateFlow<DatasetSamplesBundle> =
    selectedDatasetFlow
      .flatMapLatest { ds ->
        repository.observeSamples(ds).map { entities ->
          DatasetSamplesBundle(
            dataset = ds,
            samples = entities.map { it.toMlSample(ds) },
          )
        }
      }
      .stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        DatasetSamplesBundle(DatasetType.EYE_COLOR_3CLASS, emptyList()),
      )

  val samples: StateFlow<List<MlSample>> =
    datasetSamplesBundle
      .map { it.samples }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val experimentRuns: StateFlow<List<ExperimentRunEntity>> =
    repository.observeExperimentRuns()
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  init {
    viewModelScope.launch {
      withContext(Dispatchers.IO) {
        repository.ensureSeeded()
      }
      datasetSamplesBundle.collect { bundle ->
        val state = _uiState.value
        if (bundle.dataset == state.selectedDataset &&
          bundle.samples.size >= 10 &&
          state.trainingResult?.dataset != bundle.dataset
        ) {
          trainWithSamples(
            dataset = bundle.dataset,
            algorithm = state.selectedAlgorithm,
            hyperparams = state.hyperparams,
            datasetSamples = bundle.samples,
            saveHistory = false,
          )
        }
      }
    }
  }

  fun selectDataset(dataset: DatasetType) {
    if (dataset == _uiState.value.selectedDataset) return
    _uiState.update {
      it.copy(
        selectedDataset = dataset,
        inputFeatures = dataset.defaultInput,
        classFilter = null,
        trainingResult = null,
        predictionOutput = null,
      )
    }
    selectedDatasetFlow.value = dataset
  }

  fun selectAlgorithm(algorithm: AlgorithmType) {
    _uiState.update { it.copy(selectedAlgorithm = algorithm) }
    trainCurrentModel(saveHistory = false)
  }

  fun updateHyperparams(transform: (Hyperparameters) -> Hyperparameters) {
    _uiState.update {
      it.copy(
        hyperparams = transform(it.hyperparams),
        hasPendingHyperparamChanges = true,
      )
    }
  }

  fun toggleVivaCheck(index: Int) {
    _uiState.update { state ->
      val next = state.vivaCheckedIndices.toMutableSet()
      if (!next.add(index)) next.remove(index)
      state.copy(vivaCheckedIndices = next)
    }
  }

  fun updateFeatureInput(index: Int, value: Double) {
    val current = _uiState.value.inputFeatures.toMutableList()
    if (index in current.indices) {
      current[index] = value
      val snapshot = _uiState.value.trainingResult?.modelSnapshot
      val prediction = snapshot?.takeIf {
        it.dataset == _uiState.value.selectedDataset && current.size == it.dataset.featureNames.size
      }?.let { MlEngine.predict(it, current) }
      _uiState.update {
        it.copy(inputFeatures = current, predictionOutput = prediction)
      }
    }
  }

  fun applyInputPreset(presetIndex: Int) {
    val ds = _uiState.value.selectedDataset
    val preset = when (presetIndex) {
      0 -> listOf(2.0, 0.0, 2.0, 2.0, 1.0) // Classic Blue (HERC2=GG + light modifiers)
      1 -> listOf(1.0, 2.0, 1.0, 1.0, 1.0) // Green / Hazel (HERC2=AG + OCA2 modifier)
      2 -> listOf(0.0, 0.0, 0.0, 0.0, 0.0) // Ancestral Brown (HERC2=AA)
      else -> listOf(2.0, 2.0, 0.0, 1.0, 1.0) // Amber-Green (HERC2=GG + OCA2=2 shift)
    }
    val snapshot = _uiState.value.trainingResult?.modelSnapshot
    val prediction = snapshot?.takeIf {
      it.dataset == ds && preset.size == ds.featureNames.size
    }?.let { MlEngine.predict(it, preset) }
    _uiState.update { it.copy(inputFeatures = preset, predictionOutput = prediction) }
  }

  fun trainCurrentModel(saveHistory: Boolean = true) {
    val bundle = datasetSamplesBundle.value
    val state = _uiState.value
    if (bundle.dataset != state.selectedDataset || bundle.samples.size < 10) return
    trainWithSamples(
      dataset = state.selectedDataset,
      algorithm = state.selectedAlgorithm,
      hyperparams = state.hyperparams,
      datasetSamples = bundle.samples,
      saveHistory = saveHistory,
    )
  }

  private fun trainWithSamples(
    dataset: DatasetType,
    algorithm: AlgorithmType,
    hyperparams: Hyperparameters,
    datasetSamples: List<MlSample>,
    saveHistory: Boolean,
  ) {
    val validSamples = datasetSamples.filter { it.features.size == dataset.featureNames.size }
    if (validSamples.size < 10) return

    _uiState.update { it.copy(isTraining = true) }

    viewModelScope.launch {
      val result = withContext(Dispatchers.Default) {
        MlEngine.trainAndEvaluate(
          dataset = dataset,
          algorithm = algorithm,
          samples = validSamples,
          hyperparams = hyperparams,
        )
      }
      val latestState = _uiState.value
      if (latestState.selectedDataset != dataset) {
        _uiState.update { it.copy(isTraining = false) }
        return@launch
      }
      val prediction = MlEngine.predict(result.modelSnapshot, latestState.inputFeatures)
      _uiState.update {
        it.copy(
          trainingResult = result,
          predictionOutput = prediction,
          isTraining = false,
          hasPendingHyperparamChanges = false,
        )
      }

      if (saveHistory) {
        val (metricLabel, metricValue, secondary) = formatSummary(result, hyperparams)
        withContext(Dispatchers.IO) {
          repository.saveExperimentRun(
            ExperimentRunEntity(
              datasetTitle = result.dataset.title,
              algorithmName = result.algorithm.displayName,
              hyperparamSummary = buildHpSummary(result.algorithm, hyperparams),
              primaryMetricLabel = metricLabel,
              primaryMetricValue = metricValue,
              secondaryMetricSummary = secondary,
            )
          )
        }
      }
    }
  }

  fun setClassFilter(classIdx: Int?) {
    _uiState.update { it.copy(classFilter = classIdx) }
  }

  fun addSample(features: List<Double>, classIndex: Int, continuousTarget: Double) {
    val ds = _uiState.value.selectedDataset
    viewModelScope.launch {
      withContext(Dispatchers.IO) {
        repository.addSample(
          DatasetSampleEntity(
            datasetKey = ds.name,
            f0 = features.getOrElse(0) { 0.0 },
            f1 = features.getOrElse(1) { 0.0 },
            f2 = features.getOrElse(2) { 0.0 },
            f3 = features.getOrElse(3) { 0.0 },
            f4 = features.getOrElse(4) { 0.0 },
            classIndex = classIndex,
            continuousTarget = continuousTarget,
            isUserAdded = true,
          )
        )
      }
      _uiState.update { it.copy(statusMessage = "DNA profile added. Retrain model to measure impact!") }
    }
  }

  fun deleteUserSample(id: Int) {
    viewModelScope.launch(Dispatchers.IO) {
      repository.deleteUserSample(id)
    }
  }

  fun resetDatasetToBaseline() {
    val ds = _uiState.value.selectedDataset
    viewModelScope.launch {
      val refreshed = withContext(Dispatchers.IO) {
        repository.resetDatasetToBaseline(ds)
        repository.getSamplesOnce(ds).map { it.toMlSample(ds) }
      }
      _uiState.update { it.copy(statusMessage = "Dataset reset to baseline 60 genetic profiles.") }
      val state = _uiState.value
      if (state.selectedDataset == ds && refreshed.size >= 10) {
        trainWithSamples(
          dataset = ds,
          algorithm = state.selectedAlgorithm,
          hyperparams = state.hyperparams,
          datasetSamples = refreshed,
          saveHistory = false,
        )
      }
    }
  }

  fun clearExperiments() {
    viewModelScope.launch(Dispatchers.IO) {
      repository.clearExperiments()
    }
  }

  fun dismissStatusMessage() {
    _uiState.update { it.copy(statusMessage = null) }
  }

  private fun buildHpSummary(algo: AlgorithmType, hp: Hyperparameters): String {
    val scale = if (hp.standardizeFeatures) "Scaled" else "Raw"
    return when (algo) {
      AlgorithmType.LOGISTIC_REGRESSION, AlgorithmType.LINEAR_REGRESSION ->
        "LR=${String.format(Locale.US, "%.2f", hp.learningRate)} • Epochs=${hp.epochs} • $scale"
      AlgorithmType.KNN_CLASSIFIER ->
        "K=${hp.kNeighbors} • ${if (hp.useManhattanDistance) "Manhattan" else "Euclidean"} • $scale"
      AlgorithmType.K_MEANS ->
        "Clusters=${hp.numClusters} • $scale"
    }
  }

  private fun formatSummary(result: TrainingResult, hp: Hyperparameters): Triple<String, String, String> {
    return when (result.algorithm) {
      AlgorithmType.LOGISTIC_REGRESSION, AlgorithmType.KNN_CLASSIFIER -> {
        val acc = String.format(Locale.US, "%.1f%%", (result.accuracy ?: 0.0) * 100.0)
        val f1 = String.format(Locale.US, "%.2f", result.f1Score ?: 0.0)
        Triple("Accuracy", acc, "F1=$f1 • Split ${(hp.trainSplitRatio * 100).toInt()}%")
      }
      AlgorithmType.LINEAR_REGRESSION -> {
        val r2 = String.format(Locale.US, "%.3f", result.r2Score ?: 0.0)
        val rmse = String.format(Locale.US, "%.2f", result.rmse ?: 0.0)
        Triple("R² Score", r2, "RMSE=$rmse • Split ${(hp.trainSplitRatio * 100).toInt()}%")
      }
      AlgorithmType.K_MEANS -> {
        val inertia = String.format(Locale.US, "%.2f", result.inertia ?: 0.0)
        Triple("Inertia", inertia, "${hp.numClusters} clusters • N=${result.trainCount}")
      }
    }
  }
}
