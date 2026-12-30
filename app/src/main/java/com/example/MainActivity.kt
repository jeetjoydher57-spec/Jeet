package com.example

import android.os.Bundle
import android.view.HapticFeedbackConstants
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.carrom.AppTab
import com.example.carrom.CarromViewModel
import com.example.carrom.HapticCue
import com.example.ui.screens.BoardScreen
import com.example.ui.screens.ShotsScreen
import com.example.ui.screens.TipsScreen
import com.example.ui.theme.BrassGold
import com.example.ui.theme.CarromAimTheme
import com.example.ui.theme.WalnutSurface
import com.example.ui.theme.WalnutSurfaceElevated

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CarromAimTheme {
                CarromAimApp()
            }
        }
    }
}

@Composable
fun CarromAimApp(viewModel: CarromViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val view = LocalView.current

    LaunchedEffect(viewModel) {
        viewModel.haptics.collect { cue ->
            val constant = when (cue) {
                HapticCue.LightTick -> HapticFeedbackConstants.CLOCK_TICK
                HapticCue.Strike -> HapticFeedbackConstants.VIRTUAL_KEY
                HapticCue.Pocket -> HapticFeedbackConstants.CONFIRM
                HapticCue.Foul -> HapticFeedbackConstants.REJECT
            }
            view.performHapticFeedback(constant)
        }
    }

    // Back button from secondary tabs returns to main Board tab
    BackHandler(enabled = uiState.activeTab != AppTab.BOARD) {
        viewModel.selectTab(AppTab.BOARD)
    }

    val navItems = listOf(
        Triple(AppTab.BOARD, stringResource(R.string.tab_board), Pair(Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports)),
        Triple(AppTab.SHOTS, stringResource(R.string.tab_shots), Pair(Icons.Filled.GridView, Icons.Outlined.GridView)),
        Triple(AppTab.TIPS, stringResource(R.string.tab_tips), Pair(Icons.Filled.Tune, Icons.Outlined.Tune)),
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 760.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = WalnutSurface,
                        tonalElevation = 0.dp,
                    ) {
                        navItems.forEach { (tab, label, icons) ->
                            val selected = uiState.activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = BrassGold,
                                    selectedTextColor = BrassGold,
                                    indicatorColor = WalnutSurfaceElevated,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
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
                    NavigationRail(containerColor = WalnutSurface) {
                        navItems.forEach { (tab, label, icons) ->
                            val selected = uiState.activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = BrassGold,
                                    selectedTextColor = BrassGold,
                                    indicatorColor = WalnutSurfaceElevated,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }

                when (uiState.activeTab) {
                    AppTab.BOARD -> BoardScreen(
                        uiState = uiState,
                        onModeChange = viewModel::switchGameMode,
                        onGuideDepthChange = viewModel::setGuideDepth,
                        onBaselineChange = viewModel::moveStrikerBaseline,
                        onAimUpdate = viewModel::updateAim,
                        onShotRelease = viewModel::releaseShot,
                        onAimCancel = viewModel::cancelAim,
                        onUndo = viewModel::undoLastShot,
                        onReset = viewModel::resetBoard,
                        onNextDrill = viewModel::loadNextDrill,
                        onExitDrill = viewModel::exitDrillToPractice,
                        modifier = Modifier.weight(1f),
                    )
                    AppTab.SHOTS -> ShotsScreen(
                        uiState = uiState,
                        onCategorySelect = viewModel::selectDrillCategory,
                        onSelectDrill = viewModel::loadDrill,
                        modifier = Modifier.weight(1f),
                    )
                    AppTab.TIPS -> TipsScreen(
                        settings = uiState.settings,
                        onUpdateSettings = viewModel::updateSettings,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
