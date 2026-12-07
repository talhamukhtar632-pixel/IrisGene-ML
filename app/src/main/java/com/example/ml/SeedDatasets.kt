package com.example.ml

import com.example.data.DatasetSampleEntity

object SeedDatasets {

  // [HERC2(0-2), OCA2(0-2), SLC24A4(0-2), SLC45A2(0-2), TYR(0-2), classIndex(0=Blue,1=Green/Hazel,2=Brown), melaninIndex(0-100)]
  private val baseGeneticProfiles = listOf(
    // Blue eyes (20 profiles): HERC2=2 (GG) with light modifier alleles -> low melanin (10..26)
    listOf(2.0, 0.0, 2.0, 2.0, 2.0, 0.0, 10.0),
    listOf(2.0, 0.0, 2.0, 2.0, 1.0, 0.0, 12.0),
    listOf(2.0, 0.0, 2.0, 1.0, 2.0, 0.0, 13.0),
    listOf(2.0, 0.0, 1.0, 2.0, 2.0, 0.0, 14.0),
    listOf(2.0, 0.0, 1.0, 2.0, 1.0, 0.0, 16.0),
    listOf(2.0, 0.0, 2.0, 1.0, 1.0, 0.0, 15.0),
    listOf(2.0, 0.0, 1.0, 1.0, 2.0, 0.0, 17.0),
    listOf(2.0, 0.0, 1.0, 1.0, 1.0, 0.0, 19.0),
    listOf(2.0, 0.0, 2.0, 0.0, 2.0, 0.0, 18.0),
    listOf(2.0, 0.0, 0.0, 2.0, 2.0, 0.0, 20.0),
    listOf(2.0, 1.0, 2.0, 2.0, 2.0, 0.0, 17.0),
    listOf(2.0, 1.0, 2.0, 2.0, 1.0, 0.0, 21.0),
    listOf(2.0, 1.0, 2.0, 1.0, 2.0, 0.0, 22.0),
    listOf(2.0, 0.0, 2.0, 0.0, 1.0, 0.0, 21.0),
    listOf(2.0, 0.0, 0.0, 2.0, 1.0, 0.0, 23.0),
    listOf(2.0, 0.0, 1.0, 0.0, 2.0, 0.0, 24.0),
    listOf(2.0, 0.0, 0.0, 1.0, 2.0, 0.0, 25.0),
    listOf(1.0, 0.0, 2.0, 2.0, 2.0, 0.0, 24.0), // Rare HERC2=1 blue via strong light modifiers
    listOf(2.0, 0.0, 1.0, 1.0, 0.0, 0.0, 22.0),
    listOf(2.0, 1.0, 1.0, 2.0, 2.0, 0.0, 23.0),

    // Green / Hazel eyes (20 profiles): HERC2=1..2 with OCA2(rs1800407) modifier -> mid melanin (34..58)
    listOf(2.0, 2.0, 1.0, 1.0, 1.0, 1.0, 36.0),
    listOf(2.0, 2.0, 0.0, 1.0, 1.0, 1.0, 40.0),
    listOf(2.0, 2.0, 1.0, 0.0, 1.0, 1.0, 42.0),
    listOf(2.0, 1.0, 0.0, 0.0, 1.0, 1.0, 39.0),
    listOf(2.0, 2.0, 0.0, 0.0, 0.0, 1.0, 44.0),
    listOf(1.0, 2.0, 2.0, 1.0, 1.0, 1.0, 43.0),
    listOf(1.0, 2.0, 1.0, 2.0, 1.0, 1.0, 45.0),
    listOf(1.0, 2.0, 1.0, 1.0, 2.0, 1.0, 44.0),
    listOf(1.0, 1.0, 2.0, 1.0, 1.0, 1.0, 47.0),
    listOf(1.0, 1.0, 1.0, 2.0, 1.0, 1.0, 48.0),
    listOf(1.0, 1.0, 1.0, 1.0, 2.0, 1.0, 49.0),
    listOf(1.0, 2.0, 2.0, 2.0, 0.0, 1.0, 41.0),
    listOf(1.0, 2.0, 1.0, 1.0, 1.0, 1.0, 50.0),
    listOf(1.0, 2.0, 0.0, 2.0, 1.0, 1.0, 52.0),
    listOf(1.0, 1.0, 2.0, 0.0, 2.0, 1.0, 51.0),
    listOf(1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 54.0),
    listOf(1.0, 2.0, 0.0, 1.0, 2.0, 1.0, 53.0),
    listOf(2.0, 2.0, 2.0, 0.0, 0.0, 1.0, 38.0),
    listOf(1.0, 2.0, 1.0, 0.0, 2.0, 1.0, 56.0),
    listOf(1.0, 1.0, 2.0, 2.0, 0.0, 1.0, 46.0),

    // Brown eyes (20 profiles): HERC2=0 (AA) or HERC2=1 with low light modifiers -> high melanin (66..96)
    listOf(0.0, 0.0, 0.0, 0.0, 0.0, 2.0, 96.0),
    listOf(0.0, 0.0, 1.0, 0.0, 0.0, 2.0, 92.0),
    listOf(0.0, 0.0, 0.0, 1.0, 0.0, 2.0, 91.0),
    listOf(0.0, 0.0, 0.0, 0.0, 1.0, 2.0, 93.0),
    listOf(0.0, 1.0, 0.0, 0.0, 0.0, 2.0, 88.0),
    listOf(0.0, 0.0, 1.0, 1.0, 0.0, 2.0, 86.0),
    listOf(0.0, 0.0, 1.0, 0.0, 1.0, 2.0, 87.0),
    listOf(0.0, 1.0, 1.0, 0.0, 0.0, 2.0, 84.0),
    listOf(0.0, 0.0, 0.0, 1.0, 1.0, 2.0, 89.0),
    listOf(0.0, 1.0, 0.0, 1.0, 0.0, 2.0, 85.0),
    listOf(0.0, 1.0, 0.0, 0.0, 1.0, 2.0, 86.0),
    listOf(0.0, 2.0, 0.0, 0.0, 0.0, 2.0, 79.0),
    listOf(0.0, 1.0, 1.0, 1.0, 0.0, 2.0, 80.0),
    listOf(0.0, 0.0, 2.0, 0.0, 1.0, 2.0, 82.0),
    listOf(0.0, 0.0, 1.0, 2.0, 0.0, 2.0, 81.0),
    listOf(1.0, 0.0, 0.0, 0.0, 0.0, 2.0, 76.0),
    listOf(1.0, 0.0, 1.0, 0.0, 0.0, 2.0, 72.0),
    listOf(1.0, 0.0, 0.0, 1.0, 0.0, 2.0, 71.0),
    listOf(1.0, 0.0, 0.0, 0.0, 1.0, 2.0, 73.0),
    listOf(1.0, 1.0, 0.0, 0.0, 0.0, 2.0, 68.0),
  )

  fun initialEntities(): List<DatasetSampleEntity> {
    val threeClass = baseGeneticProfiles.map { r ->
      DatasetSampleEntity(
        datasetKey = DatasetType.EYE_COLOR_3CLASS.name,
        f0 = r[0],
        f1 = r[1],
        f2 = r[2],
        f3 = r[3],
        f4 = r[4],
        classIndex = r[5].toInt(),
        continuousTarget = r[6],
        isUserAdded = false,
      )
    }

    val binary = baseGeneticProfiles.map { r ->
      val binaryClass = if (r[5].toInt() == 2) 1 else 0 // 0=Light (Blue/Green), 1=Brown
      DatasetSampleEntity(
        datasetKey = DatasetType.EYE_COLOR_BINARY.name,
        f0 = r[0],
        f1 = r[1],
        f2 = r[2],
        f3 = r[3],
        f4 = r[4],
        classIndex = binaryClass,
        continuousTarget = r[6],
        isUserAdded = false,
      )
    }

    return threeClass + binary
  }
}
