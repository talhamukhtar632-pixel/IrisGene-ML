package com.example

import com.example.ml.AlgorithmType
import com.example.ml.DatasetType
import com.example.ml.Hyperparameters
import com.example.ml.MlEngine
import com.example.ml.SeedDatasets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MlEngineTest {

  private val threeClassSamples = SeedDatasets.initialEntities()
    .filter { it.datasetKey == DatasetType.EYE_COLOR_3CLASS.name }
    .map { it.toMlSample(DatasetType.EYE_COLOR_3CLASS) }

  private val binarySamples = SeedDatasets.initialEntities()
    .filter { it.datasetKey == DatasetType.EYE_COLOR_BINARY.name }
    .map { it.toMlSample(DatasetType.EYE_COLOR_BINARY) }

  @Test
  fun softmaxLogisticRegressionPredictsEyeColorsAccurately() {
    val result = MlEngine.trainAndEvaluate(
      dataset = DatasetType.EYE_COLOR_3CLASS,
      algorithm = AlgorithmType.LOGISTIC_REGRESSION,
      samples = threeClassSamples,
      hyperparams = Hyperparameters(learningRate = 0.14, epochs = 140, standardizeFeatures = true),
    )

    assertTrue("Loss should decrease", result.lossCurve.last() < result.lossCurve.first())
    assertTrue("Accuracy should be >= 0.85, was ${result.accuracy}", (result.accuracy ?: 0.0) >= 0.85)
    assertEquals(3, result.confusionMatrix?.labels?.size)

    val bluePred = MlEngine.predict(result.modelSnapshot, listOf(2.0, 0.0, 2.0, 2.0, 1.0))
    assertEquals("Blue", bluePred.predictedLabel)
    assertTrue(bluePred.outOfRangeWarnings.isEmpty())

    val hazelPred = MlEngine.predict(result.modelSnapshot, listOf(1.0, 2.0, 1.0, 1.0, 1.0))
    assertEquals("Green / Hazel", hazelPred.predictedLabel)

    val brownPred = MlEngine.predict(result.modelSnapshot, listOf(0.0, 0.0, 0.0, 0.0, 0.0))
    assertEquals("Brown", brownPred.predictedLabel)
  }

  @Test
  fun linearRegressionPredictsMelaninIndexWithStrongR2() {
    val result = MlEngine.trainAndEvaluate(
      dataset = DatasetType.EYE_COLOR_3CLASS,
      algorithm = AlgorithmType.LINEAR_REGRESSION,
      samples = threeClassSamples,
      hyperparams = Hyperparameters(learningRate = 0.12, epochs = 150, standardizeFeatures = true),
    )

    assertTrue("RMSE loss should drop", result.lossCurve.last() < result.lossCurve.first())
    assertTrue("R2 score should be >= 0.80, was ${result.r2Score}", (result.r2Score ?: 0.0) >= 0.80)

    val blueMelanin = MlEngine.predict(result.modelSnapshot, listOf(2.0, 0.0, 2.0, 2.0, 2.0)).predictedScore ?: 100.0
    val brownMelanin = MlEngine.predict(result.modelSnapshot, listOf(0.0, 0.0, 0.0, 0.0, 0.0)).predictedScore ?: 0.0
    assertTrue("Blue genotype melanin ($blueMelanin) should be < 32", blueMelanin < 32.0)
    assertTrue("Brown genotype melanin ($brownMelanin) should be > 70", brownMelanin > 70.0)
  }

  @Test
  fun knnClassifiesThreeClassAndBinaryEyeColorDatasets() {
    val res3 = MlEngine.trainAndEvaluate(
      dataset = DatasetType.EYE_COLOR_3CLASS,
      algorithm = AlgorithmType.KNN_CLASSIFIER,
      samples = threeClassSamples,
      hyperparams = Hyperparameters(kNeighbors = 5, standardizeFeatures = true),
    )
    assertTrue("3-class KNN accuracy should be >= 0.80", (res3.accuracy ?: 0.0) >= 0.80)

    val resBin = MlEngine.trainAndEvaluate(
      dataset = DatasetType.EYE_COLOR_BINARY,
      algorithm = AlgorithmType.KNN_CLASSIFIER,
      samples = binarySamples,
      hyperparams = Hyperparameters(kNeighbors = 5, standardizeFeatures = true),
    )
    assertTrue("Binary KNN accuracy should be >= 0.85", (resBin.accuracy ?: 0.0) >= 0.85)
    assertEquals("Brown Iris", MlEngine.predict(resBin.modelSnapshot, listOf(0.0, 0.0, 0.0, 0.0, 0.0)).predictedLabel)
  }

  @Test
  fun kMeansClustersAndGuardrailsFlagInvalidAlleles() {
    val result = MlEngine.trainAndEvaluate(
      dataset = DatasetType.EYE_COLOR_3CLASS,
      algorithm = AlgorithmType.K_MEANS,
      samples = threeClassSamples,
      hyperparams = Hyperparameters(numClusters = 3, standardizeFeatures = true),
    )
    assertTrue("Inertia should decrease or stay <= start", result.lossCurve.last() <= result.lossCurve.first())

    val guardrailPred = MlEngine.predict(result.modelSnapshot, listOf(5.0, 0.0, 1.0, 1.0, 1.0))
    assertTrue("Out-of-range allele count should emit warning", guardrailPred.outOfRangeWarnings.isNotEmpty())
  }

  @Test
  fun unscaledRegressionStaysFiniteAndAlignsShortVectors() {
    val linearUnscaled = MlEngine.trainAndEvaluate(
      dataset = DatasetType.EYE_COLOR_3CLASS,
      algorithm = AlgorithmType.LINEAR_REGRESSION,
      samples = threeClassSamples,
      hyperparams = Hyperparameters(learningRate = 0.25, epochs = 100, standardizeFeatures = false),
    )
    assertTrue("All loss values must be finite", linearUnscaled.lossCurve.all { it.isFinite() })
    assertNotNull("Expected unscaled warning", linearUnscaled.convergenceWarning)

    val alignedPred = MlEngine.predict(linearUnscaled.modelSnapshot, listOf(2.0, 0.0))
    assertNotNull(alignedPred.predictedLabel)
  }
}
