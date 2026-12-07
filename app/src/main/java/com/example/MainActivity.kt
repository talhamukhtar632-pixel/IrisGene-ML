package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.PulseMlViewModel
import com.example.ui.screens.BlueprintScreen
import com.example.ui.screens.DataExplorerScreen
import com.example.ui.screens.PredictScreen
import com.example.ui.screens.TrainEvalScreen
import com.example.ui.theme.PulseMlTheme

const val ROUTE_PREDICT = "predict"
const val ROUTE_TRAIN = "train_eval"
const val ROUTE_DATA = "data_explorer"
const val ROUTE_BLUEPRINT = "blueprint"

private data class NavDestination(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val contentDescRes: Int,
  val testTag: String,
)

private val Destinations = listOf(
  NavDestination(
    route = ROUTE_PREDICT,
    label = "Predict",
    selectedIcon = Icons.Rounded.AutoAwesome,
    unselectedIcon = Icons.Outlined.AutoAwesome,
    contentDescRes = R.string.cd_nav_predict,
    testTag = "nav_predict",
  ),
  NavDestination(
    route = ROUTE_TRAIN,
    label = "Train",
    selectedIcon = Icons.Rounded.Analytics,
    unselectedIcon = Icons.Outlined.Analytics,
    contentDescRes = R.string.cd_nav_train,
    testTag = "nav_train",
  ),
  NavDestination(
    route = ROUTE_DATA,
    label = "Data",
    selectedIcon = Icons.Rounded.TableChart,
    unselectedIcon = Icons.Outlined.TableChart,
    contentDescRes = R.string.cd_nav_data,
    testTag = "nav_data",
  ),
  NavDestination(
    route = ROUTE_BLUEPRINT,
    label = "Blueprint",
    selectedIcon = Icons.Rounded.MenuBook,
    unselectedIcon = Icons.Outlined.MenuBook,
    contentDescRes = R.string.cd_nav_blueprint,
    testTag = "nav_blueprint",
  ),
)

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      PulseMlTheme {
        PulseMlApp()
      }
    }
  }
}

@Composable
fun PulseMlApp(
  viewModel: PulseMlViewModel = viewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val samples by viewModel.samples.collectAsStateWithLifecycle()
  val experimentRuns by viewModel.experimentRuns.collectAsStateWithLifecycle()

  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route ?: ROUTE_PREDICT

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(uiState.statusMessage) {
    val msg = uiState.statusMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.dismissStatusMessage()
    }
  }

  fun navigateTo(route: String) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) {
        saveState = true
      }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      bottomBar = {
        if (!useRail) {
          NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
          ) {
            Destinations.forEach { dest ->
              val selected = currentRoute == dest.route
              NavigationBarItem(
                selected = selected,
                onClick = { navigateTo(dest.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = stringResource(id = dest.contentDescRes),
                  )
                },
                label = { Text(dest.label) },
                modifier = Modifier.testTag(dest.testTag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (useRail) {
          NavigationRail(
            modifier = Modifier.fillMaxHeight(),
            containerColor = MaterialTheme.colorScheme.surface,
          ) {
            Destinations.forEach { dest ->
              val selected = currentRoute == dest.route
              NavigationRailItem(
                selected = selected,
                onClick = { navigateTo(dest.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = stringResource(id = dest.contentDescRes),
                  )
                },
                label = { Text(dest.label) },
                modifier = Modifier.testTag(dest.testTag),
              )
            }
          }
        }

        NavHost(
          navController = navController,
          startDestination = ROUTE_PREDICT,
          modifier = Modifier.weight(1f),
        ) {
          composable(ROUTE_PREDICT) {
            PredictScreen(
              uiState = uiState,
              onSelectDataset = viewModel::selectDataset,
              onSelectAlgorithm = viewModel::selectAlgorithm,
              onUpdateFeature = viewModel::updateFeatureInput,
              onApplyPreset = viewModel::applyInputPreset,
            )
          }
          composable(ROUTE_TRAIN) {
            TrainEvalScreen(
              uiState = uiState,
              experimentRuns = experimentRuns,
              onSelectDataset = viewModel::selectDataset,
              onSelectAlgorithm = viewModel::selectAlgorithm,
              onUpdateHyperparams = viewModel::updateHyperparams,
              onTrainAndSave = { viewModel.trainCurrentModel(saveHistory = true) },
              onClearHistory = viewModel::clearExperiments,
            )
          }
          composable(ROUTE_DATA) {
            DataExplorerScreen(
              uiState = uiState,
              samples = samples,
              onSelectDataset = viewModel::selectDataset,
              onSetClassFilter = viewModel::setClassFilter,
              onAddSample = viewModel::addSample,
              onDeleteUserSample = viewModel::deleteUserSample,
              onResetBaseline = viewModel::resetDatasetToBaseline,
            )
          }
          composable(ROUTE_BLUEPRINT) {
            BlueprintScreen(
              vivaCheckedIndices = uiState.vivaCheckedIndices,
              onToggleVivaCheck = viewModel::toggleVivaCheck,
            )
          }
        }
      }
    }
  }
}
