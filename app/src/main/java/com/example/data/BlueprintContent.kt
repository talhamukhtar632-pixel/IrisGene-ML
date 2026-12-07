package com.example.data

data class BlueprintStep(
  val number: Int,
  val title: String,
  val subtitle: String,
  val keyPoints: List<String>,
  val projectExample: String,
)

object BlueprintContent {

  val steps: List<BlueprintStep> = listOf(
    BlueprintStep(
      number = 1,
      title = "Start From Your Goal",
      subtitle = "Why, Who, and Deep Value",
      keyPoints = listOf(
        "Why: Eye color is NOT controlled by a single 'one-gene' Punnett square—it is a polygenic trait shaped by interacting pigmentation genes (HERC2, OCA2, SLC24A4, SLC45A2, TYR). Explaining how gene variants shift melanin levels through real ML makes genetics clear and testable.",
        "Who: (1) BS AI & Bioinformatics students presenting an interpretable ML project for grading/viva, and (2) biology learners exploring how SNP allele changes alter eye color.",
        "Deep Value: Zero black-box predictions. Every gene change updates a live simulated human iris AND reveals exact ML gene weights, probabilities, loss curves, and confusion matrices.",
      ),
      projectExample = "Core question answered: Predict eye color (Blue, Green/Hazel, Brown) and Iris Melanin Index (0–100) from 5 pigmentation gene allele dosages (0, 1, or 2 variants).",
    ),
    BlueprintStep(
      number = 2,
      title = "User Capabilities & Guardrails",
      subtitle = "User-Centric Features Before Tech",
      keyPoints = listOf(
        "Core User Actions: Adjust allele sliders (0, 1, or 2 variant alleles) for 5 eye-color genes, view the live simulated eye color change, compare 4 ML algorithms, tune hyperparameters, inspect confusion matrices/loss curves, and add custom DNA profiles.",
        "Guardrail 1 (Allele Bounds): Validate gene allele inputs strictly in [0.0..2.0] and Melanin Index in [0..100]; flag out-of-distribution inputs before inference.",
        "Guardrail 2 (Data Leakage Prevention): Compute Z-score mean & standard deviation ONLY on the training split before evaluating the test split.",
        "Guardrail 3 (Safe Training & Reset): Enforce minimum 10 samples, gradient-step stability clamping, and 1-tap baseline reset.",
      ),
      projectExample = "If someone enters an invalid allele count (>2) or disables scaling with a high learning rate, IrisGene ML guards stability and warns the user.",
    ),
    BlueprintStep(
      number = 3,
      title = "Define Data Models",
      subtitle = "Entities & Relationships (Storage-Agnostic)",
      keyPoints = listOf(
        "Dataset -> has many -> MlSample: Each dataset defines the 5 SNP gene schemas (HERC2, OCA2, SLC24A4, SLC45A2, TYR), valid allele ranges (0–2), and phenotype labels (Blue, Green/Hazel, Brown).",
        "Hyperparameters + MlSample list -> MlEngine.trainAndEvaluate() -> TrainingResult + TrainedModelSnapshot (weights, biases, feature means/stds, or cluster centroids).",
        "TrainedModelSnapshot + Input Gene Vector -> PredictionOutput (predicted eye color, probabilities, Melanin Index, and per-gene contribution).",
        "ExperimentRun logs timestamped training runs so hyperparameter tuning can be compared side-by-side.",
      ),
      projectExample = "Relationship flow: [Gene Dataset] 1──* [Genetic Profile] ──▶ [MlEngine] ──▶ [TrainedModel] ──▶ [Eye Color & Melanin Prediction]",
    ),
    BlueprintStep(
      number = 4,
      title = "Nail the MVP",
      subtitle = "Minimum Viable Scope That Truly Works",
      keyPoints = listOf(
        "Must-Have Core: 1 curated 5-gene eye-color dataset, 1 working classifier (Softmax Logistic Regression), 5 gene allele sliders, a live visual iris color preview, and accuracy + loss readout.",
        "Cut From MVP: Raw 23andMe/VCF file parsing, camera iris scanning, cloud user accounts, and deep CNNs.",
        "IrisGene ML Extends Cleanly: Adds KNN, Linear Regression (Melanin Index), K-Means clustering, Binary Light-vs-Brown comparison, and local Room storage.",
      ),
      projectExample = "Strip to barebones: HERC2 + OCA2 + 3 modifier sliders -> Softmax classifier -> Live eye color preview.",
    ),
    BlueprintStep(
      number = 5,
      title = "Wireframe for UX First",
      subtitle = "Information Flow Over Decoration",
      keyPoints = listOf(
        "Tab 1 — Predict (Hero Flow): Live simulated human iris preview + predicted color + 5 gene allele sliders + explainable gene contribution bars.",
        "Tab 2 — Train & Eval: Switch algorithms, adjust hyperparameters, train live, and inspect Loss Curve, Confusion Matrix, Scatter Plot, and Experiment History.",
        "Tab 3 — Data Explorer: Filter genetic profiles by eye color, add new DNA profiles with validation, or reset to baseline.",
        "Tab 4 — Blueprint: Built-in 9-step engineering guide and viva defense prep.",
      ),
      projectExample = "A teacher testing your app sees eye color transform live on Tab 1 in a single tap on the Ancestral Brown / Classic Blue presets.",
    ),
    BlueprintStep(
      number = 6,
      title = "Right-Size Future & Scope",
      subtitle = "Avoid Over- or Under-Engineering",
      keyPoints = listOf(
        "Semester Scope: Pure Kotlin ML math + clean MVVM + Room SQLite avoids unnecessary cloud microservices, external Python servers, or paid API dependencies.",
        "Future Extensions (V2): Parent-to-child Punnett + polygenic inheritance simulator, CSV/TSV SNP import, or Decision Tree / Random Forest classifier.",
        "Testability: Keeping MlEngine pure Kotlin (zero Android UI imports) makes all ML math verifiable via fast JVM unit tests.",
      ),
      projectExample = "MlEngine runs independently of Android Compose, so training convergence and accuracy are tested directly in MlEngineTest.kt.",
    ),
    BlueprintStep(
      number = 7,
      title = "Presentation & Architecture",
      subtitle = "Why Mobile App Fits the Interaction",
      keyPoints = listOf(
        "Form Factor: Native Android app—portable for classroom/viva demos and runs 100% offline with zero campus Wi-Fi risk.",
        "Architecture (MVVM + Repository): Compose UI observes StateFlow from PulseMlViewModel, coordinating MlEngine (ML math) and MlRepository (Room SQLite).",
        "Adaptive Layout: Bottom NavigationBar on phones and NavigationRail on tablets/foldables.",
      ),
      projectExample = "Live visual iris rendering + instant gene sliders make polygenic inheritance immediately intuitive on a phone screen.",
    ),
    BlueprintStep(
      number = 8,
      title = "Tech Stack & Deployment",
      subtitle = "Best Tools & Viable Delivery",
      keyPoints = listOf(
        "Language & UI: Kotlin + Jetpack Compose + Material 3 + Custom Canvas Iris Renderer & Charts.",
        "ML Compute: Pure Kotlin numerical engine (Softmax Multinomial Logistic Regression, Linear Regression, KNN, K-Means).",
        "Local Storage: Android Room + KSP + Coroutines Flow for genetic datasets and experiment logs.",
        "Deployment: Single self-contained APK/AAB via Gradle—zero servers or billing required.",
      ),
      projectExample = "One APK runs offline on Android 7.0+ (API 24+) with zero external network calls.",
    ),
    BlueprintStep(
      number = 9,
      title = "The Development Process",
      subtitle = "From Bare Bones to Tested Release",
      keyPoints = listOf(
        "1. Bare Bones: Standard Gradle KTS layout, ml / data / ui package split, naming conventions, Git version control.",
        "2. Data & Schema: Room entities, DAO Flows, 60-profile IrisPlex-inspired SeedDatasets, and MlRepository.",
        "3. ML Engine: Deterministic train/test split, Z-score scaling, Softmax Gradient Descent, Linear Regression, KNN, K-Means.",
        "4. Frontend & Visuals: Live Canvas Iris Renderer, gene sliders, Loss/Confusion/Scatter charts, Data Explorer, Blueprint.",
        "5. Testing & CI: JVM unit tests (MlEngineTest) + Gradle build verification at every milestone.",
      ),
      projectExample = "Run MlEngineTest to verify Softmax accuracy, Melanin Index R², KNN voting, K-Means inertia, and allele guardrails.",
    ),
  )

  val vivaChecklist: List<String> = listOf(
    "Explain why HERC2 (rs12913832) has the largest ML weight: it acts as the master switch controlling OCA2 melanin expression.",
    "Demonstrate switching HERC2 from 0 (Brown) -> 1 (Green/Hazel) -> 2 (Blue) on Tab 1 and show the live iris & feature contribution bars.",
    "Show how OCA2 (rs1800407) and SLC24A4 shift eye color toward Green/Hazel even when HERC2 = 2.",
    "Toggle Z-Score Scaling OFF vs ON in the Train tab to show why feature scaling stabilizes Gradient Descent.",
    "Compare Confusion Matrices between 3-Class Eye Color and Binary Light-vs-Brown Iris datasets.",
  )
}
