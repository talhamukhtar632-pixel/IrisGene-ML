package com.example.ml

import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.random.Random

object MlEngine {

  fun computeFeatureStats(samples: List<MlSample>, featureCount: Int): FeatureStats {
    if (samples.isEmpty()) {
      return FeatureStats(
        means = List(featureCount) { 0.0 },
        stds = List(featureCount) { 1.0 },
        mins = List(featureCount) { 0.0 },
        maxs = List(featureCount) { 1.0 },
      )
    }
    val n = samples.size.toDouble()
    val means = List(featureCount) { j -> samples.sumOf { it.features[j] } / n }
    val stds = List(featureCount) { j ->
      val variance = samples.sumOf { (it.features[j] - means[j]).pow(2) } / n
      val s = sqrt(variance)
      if (s < 1e-6) 1.0 else s
    }
    val mins = List(featureCount) { j -> samples.minOf { it.features[j] } }
    val maxs = List(featureCount) { j -> samples.maxOf { it.features[j] } }
    return FeatureStats(means, stds, mins, maxs)
  }

  private fun transform(
    features: List<Double>,
    stats: FeatureStats,
    standardize: Boolean,
  ): List<Double> {
    val dim = stats.means.size
    val aligned = if (features.size == dim) features else List(dim) { i -> features.getOrElse(i) { 0.0 } }
    if (!standardize) return aligned
    return aligned.mapIndexed { i, v -> (v - stats.means[i]) / stats.stds[i] }
  }

  private fun softmax(logits: DoubleArray): DoubleArray {
    val maxLogit = logits.maxOrNull() ?: 0.0
    val exps = DoubleArray(logits.size) { i ->
      exp((logits[i] - maxLogit).coerceIn(-30.0, 0.0))
    }
    val sum = exps.sum().coerceAtLeast(1e-9)
    return DoubleArray(logits.size) { i -> exps[i] / sum }
  }

  fun trainAndEvaluate(
    dataset: DatasetType,
    algorithm: AlgorithmType,
    samples: List<MlSample>,
    hyperparams: Hyperparameters,
  ): TrainingResult {
    val featureCount = dataset.featureNames.size
    val compatibleSamples = samples.filter { it.features.size == featureCount }
    require(compatibleSamples.size >= 10) {
      "At least 10 valid ${dataset.title} samples are required to train and evaluate."
    }

    val shuffled = compatibleSamples.shuffled(Random(42))
    val splitIndex = (shuffled.size * hyperparams.trainSplitRatio)
      .toInt()
      .coerceIn(5, shuffled.size - 3)
    val trainSet = shuffled.subList(0, splitIndex)
    val testSet = shuffled.subList(splitIndex, shuffled.size)
    val stats = computeFeatureStats(trainSet, featureCount)

    return when (algorithm) {
      AlgorithmType.LOGISTIC_REGRESSION ->
        trainSoftmaxLogisticRegression(dataset, trainSet, testSet, stats, hyperparams)

      AlgorithmType.LINEAR_REGRESSION ->
        trainLinearRegression(dataset, trainSet, testSet, stats, hyperparams)

      AlgorithmType.KNN_CLASSIFIER ->
        trainKnn(dataset, trainSet, testSet, stats, hyperparams)

      AlgorithmType.K_MEANS ->
        trainKMeans(dataset, compatibleSamples, stats, hyperparams)
    }
  }

  private fun trainSoftmaxLogisticRegression(
    dataset: DatasetType,
    trainSet: List<MlSample>,
    testSet: List<MlSample>,
    stats: FeatureStats,
    hp: Hyperparameters,
  ): TrainingResult {
    val dim = dataset.featureNames.size
    val numClasses = dataset.classLabels.size
    val weights = Array(numClasses) { DoubleArray(dim) }
    val biases = DoubleArray(numClasses)
    val lossCurve = mutableListOf<Double>()

    val xTrain = trainSet.map { transform(it.features, stats, hp.standardizeFeatures) }
    val yTrain = trainSet.map { it.classIndex.coerceIn(0, numClasses - 1) }
    val n = trainSet.size.toDouble()
    val lr = hp.learningRate.coerceIn(0.005, 1.0)
    val epochs = hp.epochs.coerceIn(10, 400)
    val l2Reg = 0.005

    for (epoch in 0 until epochs) {
      val gradW = Array(numClasses) { DoubleArray(dim) }
      val gradB = DoubleArray(numClasses)
      var totalLoss = 0.0

      for (i in trainSet.indices) {
        val x = xTrain[i]
        val y = yTrain[i]
        val logits = DoubleArray(numClasses) { c ->
          var z = biases[c]
          for (j in 0 until dim) z += weights[c][j] * x[j]
          z
        }
        val probs = softmax(logits)
        totalLoss += -ln(probs[y].coerceAtLeast(1e-7))

        for (c in 0 until numClasses) {
          val target = if (c == y) 1.0 else 0.0
          val err = probs[c] - target
          for (j in 0 until dim) {
            gradW[c][j] += err * x[j]
          }
          gradB[c] += err
        }
      }

      for (c in 0 until numClasses) {
        for (j in 0 until dim) {
          weights[c][j] -= lr * ((gradW[c][j] / n) + l2Reg * weights[c][j])
        }
        biases[c] -= lr * (gradB[c] / n)
      }
      lossCurve.add(totalLoss / n)
    }

    val matrix = Array(numClasses) { IntArray(numClasses) }
    val scatter = mutableListOf<ScatterPoint>()
    for ((idx, sample) in testSet.withIndex()) {
      val x = transform(sample.features, stats, hp.standardizeFeatures)
      val logits = DoubleArray(numClasses) { c ->
        var z = biases[c]
        for (j in 0 until dim) z += weights[c][j] * x[j]
        z
      }
      val probs = softmax(logits)
      val pred = probs.indices.maxByOrNull { probs[it] } ?: 0
      val actual = sample.classIndex.coerceIn(0, numClasses - 1)
      matrix[actual][pred]++
      val jitter = ((idx % 5) - 2) * 0.05
      scatter.add(
        ScatterPoint(
          x = sample.features[0] + jitter,
          y = sample.continuousTarget,
          actualClass = actual,
          predictedClass = pred,
        )
      )
    }

    val metrics = computeMacroMetrics(matrix)
    val classWeightsList = weights.map { it.toList() }
    val classBiasesList = biases.toList()
    val brownOrLastWeights = classWeightsList.lastOrNull() ?: List(dim) { 0.0 }

    return TrainingResult(
      algorithm = AlgorithmType.LOGISTIC_REGRESSION,
      dataset = dataset,
      lossCurve = lossCurve,
      accuracy = metrics.accuracy,
      precision = metrics.precision,
      recall = metrics.recall,
      f1Score = metrics.f1,
      confusionMatrix = ConfusionMatrixData(dataset.classLabels, matrix.map { it.toList() }),
      featureWeights = brownOrLastWeights,
      bias = classBiasesList.lastOrNull() ?: 0.0,
      scatterPoints = scatter,
      trainCount = trainSet.size,
      testCount = testSet.size,
      modelSnapshot = TrainedModelSnapshot(
        algorithm = AlgorithmType.LOGISTIC_REGRESSION,
        dataset = dataset,
        standardizeFeatures = hp.standardizeFeatures,
        featureStats = stats,
        weights = brownOrLastWeights,
        bias = classBiasesList.lastOrNull() ?: 0.0,
        classWeights = classWeightsList,
        classBiases = classBiasesList,
      ),
    )
  }

  private fun trainLinearRegression(
    dataset: DatasetType,
    trainSet: List<MlSample>,
    testSet: List<MlSample>,
    stats: FeatureStats,
    hp: Hyperparameters,
  ): TrainingResult {
    val dim = dataset.featureNames.size
    val weights = DoubleArray(dim)
    var bias = trainSet.map { it.continuousTarget }.average()
    val lossCurve = mutableListOf<Double>()

    val xTrain = trainSet.map { transform(it.features, stats, hp.standardizeFeatures) }
    val yTrain = trainSet.map { it.continuousTarget }
    val n = trainSet.size.toDouble()
    val effectiveLr = if (hp.standardizeFeatures) {
      hp.learningRate.coerceIn(0.001, 0.3)
    } else {
      hp.learningRate.coerceIn(0.001, 0.05)
    }
    val epochs = hp.epochs.coerceIn(10, 400)

    for (epoch in 0 until epochs) {
      val gradW = DoubleArray(dim)
      var gradB = 0.0
      var sqErr = 0.0

      for (i in trainSet.indices) {
        val x = xTrain[i]
        var yHat = bias
        for (j in 0 until dim) yHat += weights[j] * x[j]
        val err = (yHat - yTrain[i]).coerceIn(-200.0, 200.0)
        sqErr += err * err
        for (j in 0 until dim) gradW[j] += err * x[j]
        gradB += err
      }

      for (j in 0 until dim) {
        val stepW = (effectiveLr * (gradW[j] / n)).coerceIn(-5.0, 5.0)
        weights[j] = (weights[j] - stepW).coerceIn(-100.0, 100.0)
      }
      val stepB = (effectiveLr * (gradB / n)).coerceIn(-5.0, 5.0)
      bias = (bias - stepB).coerceIn(-100.0, 200.0)
      lossCurve.add(sqrt(sqErr / n).coerceAtMost(150.0))
    }

    var sumSqErr = 0.0
    var sumAbsErr = 0.0
    val actuals = testSet.map { it.continuousTarget }
    val meanActual = actuals.average()
    var totalVar = 0.0
    val scatter = mutableListOf<ScatterPoint>()

    for (sample in testSet) {
      val x = transform(sample.features, stats, hp.standardizeFeatures)
      var yHat = bias
      for (j in 0 until dim) yHat += weights[j] * x[j]
      val clampedPred = yHat.coerceIn(0.0, 100.0)
      val diff = clampedPred - sample.continuousTarget
      sumSqErr += diff * diff
      sumAbsErr += abs(diff)
      totalVar += (sample.continuousTarget - meanActual).pow(2)
      val predClass = when {
        dataset == DatasetType.EYE_COLOR_BINARY -> if (clampedPred >= 55.0) 1 else 0
        clampedPred < 32.0 -> 0
        clampedPred < 62.0 -> 1
        else -> 2
      }
      scatter.add(
        ScatterPoint(
          x = sample.continuousTarget,
          y = clampedPred,
          actualClass = sample.classIndex,
          predictedClass = predClass,
        )
      )
    }

    val testN = testSet.size.toDouble().coerceAtLeast(1.0)
    val rmse = sqrt(sumSqErr / testN)
    val mae = sumAbsErr / testN
    val r2 = if (totalVar > 1e-6) (1.0 - (sumSqErr / totalVar)).coerceIn(-1.0, 1.0) else 0.0
    val weightList = weights.toList()

    val warning = if (!hp.standardizeFeatures && hp.learningRate > 0.05) {
      "Unscaled features: learning rate was capped at 0.05 to keep gradient descent stable."
    } else {
      null
    }

    return TrainingResult(
      algorithm = AlgorithmType.LINEAR_REGRESSION,
      dataset = dataset,
      lossCurve = lossCurve,
      rmse = rmse,
      mae = mae,
      r2Score = r2,
      featureWeights = weightList,
      bias = bias,
      scatterPoints = scatter,
      trainCount = trainSet.size,
      testCount = testSet.size,
      convergenceWarning = warning,
      modelSnapshot = TrainedModelSnapshot(
        algorithm = AlgorithmType.LINEAR_REGRESSION,
        dataset = dataset,
        standardizeFeatures = hp.standardizeFeatures,
        featureStats = stats,
        weights = weightList,
        bias = bias,
      ),
    )
  }

  private fun trainKnn(
    dataset: DatasetType,
    trainSet: List<MlSample>,
    testSet: List<MlSample>,
    stats: FeatureStats,
    hp: Hyperparameters,
  ): TrainingResult {
    val numClasses = dataset.classLabels.size
    val matrix = Array(numClasses) { IntArray(numClasses) }
    val scatter = mutableListOf<ScatterPoint>()
    val k = hp.kNeighbors.coerceIn(1, trainSet.size)

    val transformedTrain = trainSet.map {
      it to transform(it.features, stats, hp.standardizeFeatures)
    }

    val errorCurveByK = (1..9).map { candidateK ->
      var errors = 0
      val safeK = candidateK.coerceAtMost(trainSet.size)
      for (testSample in testSet) {
        val q = transform(testSample.features, stats, hp.standardizeFeatures)
        val pred = predictKnnClass(q, transformedTrain, safeK, numClasses, hp.useManhattanDistance).first
        if (pred != testSample.classIndex) errors++
      }
      errors.toDouble() / testSet.size.coerceAtLeast(1)
    }

    for ((idx, testSample) in testSet.withIndex()) {
      val q = transform(testSample.features, stats, hp.standardizeFeatures)
      val (pred, _) = predictKnnClass(q, transformedTrain, k, numClasses, hp.useManhattanDistance)
      val actual = testSample.classIndex.coerceIn(0, numClasses - 1)
      matrix[actual][pred]++
      val jitter = ((idx % 5) - 2) * 0.05
      scatter.add(
        ScatterPoint(
          x = testSample.features[0] + jitter,
          y = testSample.continuousTarget,
          actualClass = actual,
          predictedClass = pred,
        )
      )
    }

    val macro = computeMacroMetrics(matrix)
    val featureImportance = dataset.featureNames.indices.map { j ->
      val classMeans = (0 until numClasses).map { c ->
        val cls = transformedTrain.filter { it.first.classIndex == c }
        if (cls.isEmpty()) 0.0 else cls.sumOf { it.second[j] } / cls.size
      }
      val globalMean = classMeans.average()
      sqrt(classMeans.sumOf { (it - globalMean).pow(2) } / numClasses)
    }

    return TrainingResult(
      algorithm = AlgorithmType.KNN_CLASSIFIER,
      dataset = dataset,
      lossCurve = errorCurveByK,
      accuracy = macro.accuracy,
      precision = macro.precision,
      recall = macro.recall,
      f1Score = macro.f1,
      confusionMatrix = ConfusionMatrixData(dataset.classLabels, matrix.map { it.toList() }),
      featureWeights = featureImportance,
      scatterPoints = scatter,
      trainCount = trainSet.size,
      testCount = testSet.size,
      modelSnapshot = TrainedModelSnapshot(
        algorithm = AlgorithmType.KNN_CLASSIFIER,
        dataset = dataset,
        standardizeFeatures = hp.standardizeFeatures,
        featureStats = stats,
        trainSamples = trainSet,
        kNeighbors = k,
        useManhattanDistance = hp.useManhattanDistance,
      ),
    )
  }

  private fun trainKMeans(
    dataset: DatasetType,
    samples: List<MlSample>,
    stats: FeatureStats,
    hp: Hyperparameters,
  ): TrainingResult {
    val k = hp.numClusters.coerceIn(2, 4)
    val dim = dataset.featureNames.size
    val xAll = samples.map { transform(it.features, stats, hp.standardizeFeatures) }

    val step = (samples.size / k).coerceAtLeast(1)
    var centroids = (0 until k).map { idx ->
      xAll[(idx * step).coerceAtMost(xAll.lastIndex)].toMutableList()
    }

    val assignments = IntArray(samples.size)
    val inertiaCurve = mutableListOf<Double>()

    for (iter in 0 until 25) {
      var inertia = 0.0
      for (i in xAll.indices) {
        var bestC = 0
        var bestDist = Double.MAX_VALUE
        for (c in 0 until k) {
          val d = squaredDistance(xAll[i], centroids[c])
          if (d < bestDist) {
            bestDist = d
            bestC = c
          }
        }
        assignments[i] = bestC
        inertia += bestDist
      }
      inertiaCurve.add(inertia / samples.size)

      val newCentroids = MutableList(k) { MutableList(dim) { 0.0 } }
      val counts = IntArray(k)
      for (i in xAll.indices) {
        val c = assignments[i]
        counts[c]++
        for (j in 0 until dim) {
          newCentroids[c][j] += xAll[i][j]
        }
      }
      for (c in 0 until k) {
        if (counts[c] > 0) {
          for (j in 0 until dim) newCentroids[c][j] /= counts[c]
        } else {
          newCentroids[c] = centroids[c].toMutableList()
        }
      }
      centroids = newCentroids
    }

    val scatter = samples.mapIndexed { idx, s ->
      val jitter = ((idx % 5) - 2) * 0.04
      ScatterPoint(
        x = s.features[0] + jitter,
        y = s.continuousTarget,
        actualClass = s.classIndex,
        predictedClass = assignments[idx],
      )
    }.toMutableList()

    // Plot cluster centroids using mean melanin of cluster members
    centroids.forEachIndexed { c, centroid ->
      val rawX = if (hp.standardizeFeatures) centroid[0] * stats.stds[0] + stats.means[0] else centroid[0]
      val clusterMembers = samples.indices.filter { assignments[it] == c }
      val meanMelanin = if (clusterMembers.isEmpty()) {
        50.0
      } else {
        clusterMembers.sumOf { samples[it].continuousTarget } / clusterMembers.size
      }
      scatter.add(
        ScatterPoint(
          x = rawX,
          y = meanMelanin,
          actualClass = c,
          predictedClass = c,
          isCentroid = true,
        )
      )
    }

    return TrainingResult(
      algorithm = AlgorithmType.K_MEANS,
      dataset = dataset,
      lossCurve = inertiaCurve,
      inertia = inertiaCurve.lastOrNull(),
      featureWeights = centroids.firstOrNull()?.map { abs(it) } ?: emptyList(),
      scatterPoints = scatter,
      trainCount = samples.size,
      testCount = 0,
      modelSnapshot = TrainedModelSnapshot(
        algorithm = AlgorithmType.K_MEANS,
        dataset = dataset,
        standardizeFeatures = hp.standardizeFeatures,
        featureStats = stats,
        centroids = centroids,
      ),
    )
  }

  fun predict(
    snapshot: TrainedModelSnapshot,
    rawInput: List<Double>,
  ): PredictionOutput {
    val dataset = snapshot.dataset
    val dim = dataset.featureNames.size
    val alignedInput = List(dim) { i -> rawInput.getOrElse(i) { dataset.defaultInput[i] } }
    val warnings = mutableListOf<String>()

    alignedInput.forEachIndexed { i, value ->
      if (value.isNaN() || value.isInfinite()) {
        warnings.add("${dataset.featureNames[i]} must be a valid allele count (0–2).")
      } else {
        val min = snapshot.featureStats.mins.getOrElse(i) { dataset.featureRanges[i].start }
        val max = snapshot.featureStats.maxs.getOrElse(i) { dataset.featureRanges[i].endInclusive }
        if (value < min || value > max) {
          warnings.add(
            "${dataset.featureNames[i]} (${String.format(Locale.US, "%.1f", value)}) is outside training range [${
              String.format(Locale.US, "%.1f", min)
            }–${String.format(Locale.US, "%.1f", max)}]."
          )
        }
      }
    }

    val safeInput = alignedInput.mapIndexed { i, v ->
      val range = dataset.featureRanges[i]
      if (v.isNaN() || v.isInfinite()) range.start else v.coerceIn(range.start, range.endInclusive)
    }
    val x = transform(safeInput, snapshot.featureStats, snapshot.standardizeFeatures)

    return when (snapshot.algorithm) {
      AlgorithmType.LOGISTIC_REGRESSION -> {
        val numClasses = dataset.classLabels.size
        val logits = DoubleArray(numClasses) { c ->
          val wVec = snapshot.classWeights.getOrElse(c) { snapshot.weights }
          var z = snapshot.classBiases.getOrElse(c) { snapshot.bias }
          for (j in x.indices) z += wVec.getOrElse(j) { 0.0 } * x[j]
          z
        }
        val probs = softmax(logits)
        val predIdx = probs.indices.maxByOrNull { probs[it] } ?: 0
        val wPred = snapshot.classWeights.getOrElse(predIdx) { snapshot.weights }
        val contributions = x.indices.map { j ->
          dataset.featureNames[j] to (wPred.getOrElse(j) { 0.0 } * x[j])
        }.sortedByDescending { abs(it.second) }
        val probPairs = dataset.classLabels.mapIndexed { idx, label -> label to probs[idx] }
          .sortedByDescending { it.second }
        val estMelanin = estimateMelaninFromProbs(dataset, probs)

        PredictionOutput(
          predictedLabel = dataset.classLabels[predIdx],
          predictedClassIndex = predIdx,
          confidence = probs[predIdx],
          estimatedMelaninIndex = estMelanin,
          classProbabilities = probPairs,
          featureContributions = contributions,
          outOfRangeWarnings = warnings,
        )
      }

      AlgorithmType.LINEAR_REGRESSION -> {
        var yHat = snapshot.bias
        val contributions = mutableListOf<Pair<String, Double>>()
        for (i in x.indices) {
          val w = snapshot.weights.getOrElse(i) { 0.0 }
          val contrib = w * x[i]
          yHat += contrib
          contributions.add(dataset.featureNames[i] to contrib)
        }
        val melanin = yHat.coerceIn(0.0, 100.0)
        val (label, idx) = when {
          dataset == DatasetType.EYE_COLOR_BINARY ->
            if (melanin >= 55.0) "Brown Iris" to 1 else "Light Iris" to 0
          melanin < 32.0 -> "Blue" to 0
          melanin < 62.0 -> "Green / Hazel" to 1
          else -> "Brown" to 2
        }
        PredictionOutput(
          predictedLabel = label,
          predictedClassIndex = idx,
          predictedScore = melanin,
          estimatedMelaninIndex = melanin,
          featureContributions = contributions.sortedByDescending { abs(it.second) },
          outOfRangeWarnings = warnings,
        )
      }

      AlgorithmType.KNN_CLASSIFIER -> {
        val transformedTrain = snapshot.trainSamples.map {
          it to transform(it.features, snapshot.featureStats, snapshot.standardizeFeatures)
        }
        val numClasses = dataset.classLabels.size
        val (predIdx, probs) = predictKnnClass(
          query = x,
          train = transformedTrain,
          k = snapshot.kNeighbors,
          numClasses = numClasses,
          useManhattan = snapshot.useManhattanDistance,
        )
        val probPairs = dataset.classLabels.mapIndexed { idx, label -> label to probs[idx] }
          .sortedByDescending { it.second }
        val zContributions = x.mapIndexed { i, v -> dataset.featureNames[i] to v }
          .sortedByDescending { abs(it.second) }
        val estMelanin = estimateMelaninFromProbs(dataset, probs.toDoubleArray())

        PredictionOutput(
          predictedLabel = dataset.classLabels[predIdx],
          predictedClassIndex = predIdx,
          confidence = probs[predIdx],
          estimatedMelaninIndex = estMelanin,
          classProbabilities = probPairs,
          featureContributions = zContributions,
          outOfRangeWarnings = warnings,
        )
      }

      AlgorithmType.K_MEANS -> {
        val dists = snapshot.centroids.map { centroid ->
          sqrt(squaredDistance(x, centroid))
        }
        val bestCluster = dists.indices.minByOrNull { dists[it] } ?: 0
        val invDists = dists.map { 1.0 / (it + 0.1) }
        val sumInv = invDists.sum().coerceAtLeast(1e-6)
        val probs = invDists.mapIndexed { idx, v -> "Cluster ${idx + 1}" to (v / sumInv) }
          .sortedByDescending { it.second }
        val zContributions = x.mapIndexed { i, v -> dataset.featureNames[i] to v }
          .sortedByDescending { abs(it.second) }
        // Biological heuristic melanin index for visual iris preview during clustering
        val melaninHint = (90.0 - safeInput[0] * 26.0 - safeInput[1] * 6.0 - safeInput[2] * 5.0 - safeInput[3] * 4.0)
          .coerceIn(10.0, 95.0)

        PredictionOutput(
          predictedLabel = "Cluster ${bestCluster + 1}",
          predictedClassIndex = bestCluster,
          confidence = probs.firstOrNull { it.first == "Cluster ${bestCluster + 1}" }?.second,
          estimatedMelaninIndex = melaninHint,
          classProbabilities = probs,
          featureContributions = zContributions,
          outOfRangeWarnings = warnings,
        )
      }
    }
  }

  private fun estimateMelaninFromProbs(dataset: DatasetType, probs: DoubleArray): Double {
    return if (dataset == DatasetType.EYE_COLOR_BINARY) {
      (probs.getOrElse(0) { 0.5 } * 24.0 + probs.getOrElse(1) { 0.5 } * 84.0).coerceIn(8.0, 95.0)
    } else {
      (probs.getOrElse(0) { 0.33 } * 16.0 +
        probs.getOrElse(1) { 0.33 } * 46.0 +
        probs.getOrElse(2) { 0.34 } * 84.0).coerceIn(8.0, 95.0)
    }
  }

  private fun predictKnnClass(
    query: List<Double>,
    train: List<Pair<MlSample, List<Double>>>,
    k: Int,
    numClasses: Int,
    useManhattan: Boolean,
  ): Pair<Int, List<Double>> {
    val neighbors = train.map { (sample, vec) ->
      val d = if (useManhattan) manhattanDistance(query, vec) else sqrt(squaredDistance(query, vec))
      sample.classIndex.coerceIn(0, numClasses - 1) to d
    }.sortedBy { it.second }.take(k.coerceAtLeast(1))

    val votes = DoubleArray(numClasses)
    for ((cls, dist) in neighbors) {
      votes[cls] += 1.0 / (dist + 0.05)
    }
    val total = votes.sum().coerceAtLeast(1e-6)
    val probs = votes.map { it / total }
    val best = probs.indices.maxByOrNull { probs[it] } ?: 0
    return best to probs
  }

  private fun squaredDistance(a: List<Double>, b: List<Double>): Double {
    var s = 0.0
    for (i in a.indices) {
      val d = a[i] - b[i]
      s += d * d
    }
    return s
  }

  private fun manhattanDistance(a: List<Double>, b: List<Double>): Double {
    var s = 0.0
    for (i in a.indices) {
      s += abs(a[i] - b[i])
    }
    return s
  }

  private data class EvalSummary(
    val accuracy: Double,
    val precision: Double,
    val recall: Double,
    val f1: Double,
  )

  private fun computeMacroMetrics(matrix: Array<IntArray>): EvalSummary {
    val n = matrix.size
    var correct = 0
    var total = 0
    var precSum = 0.0
    var recSum = 0.0
    var activeClasses = 0

    for (i in 0 until n) {
      var colSum = 0
      var rowSum = 0
      for (j in 0 until n) {
        total += matrix[i][j]
        rowSum += matrix[i][j]
        colSum += matrix[j][i]
        if (i == j) correct += matrix[i][j]
      }
      if (rowSum > 0 || colSum > 0) {
        activeClasses++
        val tp = matrix[i][i]
        precSum += if (colSum > 0) tp.toDouble() / colSum else 0.0
        recSum += if (rowSum > 0) tp.toDouble() / rowSum else 0.0
      }
    }
    val denom = activeClasses.coerceAtLeast(1)
    val acc = correct.toDouble() / total.coerceAtLeast(1)
    val prec = precSum / denom
    val rec = recSum / denom
    val f1 = if (prec + rec > 0) 2 * prec * rec / (prec + rec) else 0.0
    return EvalSummary(acc, prec, rec, f1)
  }
}
