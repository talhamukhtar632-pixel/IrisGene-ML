package com.example.ml

enum class DatasetType(
  val title: String,
  val subtitle: String,
  val featureNames: List<String>,
  val featureUnits: List<String>,
  val featureRanges: List<ClosedFloatingPointRange<Double>>,
  val defaultInput: List<Double>,
  val classLabels: List<String>,
  val targetName: String,
  val supportsRegression: Boolean,
) {
  EYE_COLOR_3CLASS(
    title = "Eye Color (3-Class)",
    subtitle = "60 polygenic SNP profiles predicting Blue, Green/Hazel & Brown eyes",
    featureNames = listOf(
      "HERC2 (rs12913832)",
      "OCA2 (rs1800407)",
      "SLC24A4 (rs12896399)",
      "SLC45A2 (rs16891982)",
      "TYR (rs1393350)",
    ),
    featureUnits = listOf("alleles", "alleles", "alleles", "alleles", "alleles"),
    featureRanges = listOf(
      0.0..2.0,
      0.0..2.0,
      0.0..2.0,
      0.0..2.0,
      0.0..2.0,
    ),
    defaultInput = listOf(1.0, 1.0, 1.0, 1.0, 1.0),
    classLabels = listOf("Blue", "Green / Hazel", "Brown"),
    targetName = "Iris Color & Melanin Index",
    supportsRegression = true,
  ),
  EYE_COLOR_BINARY(
    title = "Light vs. Brown Iris",
    subtitle = "60 genetic profiles classifying Light (Blue/Green) vs. Brown irises",
    featureNames = listOf(
      "HERC2 (rs12913832)",
      "OCA2 (rs1800407)",
      "SLC24A4 (rs12896399)",
      "SLC45A2 (rs16891982)",
      "TYR (rs1393350)",
    ),
    featureUnits = listOf("alleles", "alleles", "alleles", "alleles", "alleles"),
    featureRanges = listOf(
      0.0..2.0,
      0.0..2.0,
      0.0..2.0,
      0.0..2.0,
      0.0..2.0,
    ),
    defaultInput = listOf(1.0, 1.0, 1.0, 1.0, 1.0),
    classLabels = listOf("Light Iris", "Brown Iris"),
    targetName = "Light vs. Brown Eye Color",
    supportsRegression = true,
  ),
}

enum class AlgorithmType(
  val displayName: String,
  val category: String,
  val description: String,
) {
  LOGISTIC_REGRESSION(
    displayName = "Logistic Regression",
    category = "Supervised Classification",
    description = "Trains a multinomial Softmax (or binary) model via gradient descent with cross-entropy loss.",
  ),
  KNN_CLASSIFIER(
    displayName = "K-Nearest Neighbors",
    category = "Supervised Classification",
    description = "Predicts eye color via distance-weighted voting among the K closest genetic profiles.",
  ),
  LINEAR_REGRESSION(
    displayName = "Linear Regression",
    category = "Supervised Regression",
    description = "Fits a multivariate hyperplane to predict continuous Iris Melanin Index (0–100).",
  ),
  K_MEANS(
    displayName = "K-Means Clustering",
    category = "Unsupervised Learning",
    description = "Groups genetic profiles into K pigmentation clusters without using eye-color labels.",
  ),
}

data class Hyperparameters(
  val learningRate: Double = 0.14,
  val epochs: Int = 140,
  val trainSplitRatio: Double = 0.8,
  val standardizeFeatures: Boolean = true,
  val kNeighbors: Int = 5,
  val useManhattanDistance: Boolean = false,
  val numClusters: Int = 3,
)

data class MlSample(
  val id: Int = 0,
  val features: List<Double>,
  val classIndex: Int,
  val continuousTarget: Double,
  val isUserAdded: Boolean = false,
)

data class FeatureStats(
  val means: List<Double>,
  val stds: List<Double>,
  val mins: List<Double>,
  val maxs: List<Double>,
)

data class ConfusionMatrixData(
  val labels: List<String>,
  val matrix: List<List<Int>>,
)

data class ScatterPoint(
  val x: Double,
  val y: Double,
  val actualClass: Int,
  val predictedClass: Int,
  val isCentroid: Boolean = false,
)

data class TrainedModelSnapshot(
  val algorithm: AlgorithmType,
  val dataset: DatasetType,
  val standardizeFeatures: Boolean,
  val featureStats: FeatureStats,
  val weights: List<Double> = emptyList(),
  val bias: Double = 0.0,
  val classWeights: List<List<Double>> = emptyList(),
  val classBiases: List<Double> = emptyList(),
  val trainSamples: List<MlSample> = emptyList(),
  val kNeighbors: Int = 5,
  val useManhattanDistance: Boolean = false,
  val centroids: List<List<Double>> = emptyList(),
)

data class TrainingResult(
  val algorithm: AlgorithmType,
  val dataset: DatasetType,
  val lossCurve: List<Double>,
  val accuracy: Double? = null,
  val precision: Double? = null,
  val recall: Double? = null,
  val f1Score: Double? = null,
  val rmse: Double? = null,
  val mae: Double? = null,
  val r2Score: Double? = null,
  val inertia: Double? = null,
  val confusionMatrix: ConfusionMatrixData? = null,
  val featureWeights: List<Double> = emptyList(),
  val bias: Double = 0.0,
  val scatterPoints: List<ScatterPoint> = emptyList(),
  val trainCount: Int,
  val testCount: Int,
  val modelSnapshot: TrainedModelSnapshot,
  val convergenceWarning: String? = null,
)

data class PredictionOutput(
  val predictedLabel: String,
  val predictedClassIndex: Int = 0,
  val confidence: Double? = null,
  val predictedScore: Double? = null,
  val estimatedMelaninIndex: Double = 50.0,
  val classProbabilities: List<Pair<String, Double>> = emptyList(),
  val featureContributions: List<Pair<String, Double>> = emptyList(),
  val outOfRangeWarnings: List<String> = emptyList(),
)
