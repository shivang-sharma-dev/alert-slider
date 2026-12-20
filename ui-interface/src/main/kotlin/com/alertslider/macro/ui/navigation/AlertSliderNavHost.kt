package com.alertslider.macro.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.alertslider.macro.model.SliderConfiguration
import com.alertslider.macro.model.SliderPosition
import com.alertslider.macro.model.SlotConfig
import com.alertslider.macro.ui.contract.AlertSliderUiDependencies
import com.alertslider.macro.ui.design.AlertSliderTheme
import com.alertslider.macro.ui.design.StudioCanvasBackground
import com.alertslider.macro.ui.design.components.FloatingPillNavBar
import com.alertslider.macro.ui.design.components.PillNavDestination
import com.alertslider.macro.ui.screens.home.HomeDashboardScreen
import com.alertslider.macro.ui.screens.picker.AppShortcutPickerScreen
import com.alertslider.macro.ui.screens.recordings.RecordingsScreen
import com.alertslider.macro.ui.screens.setup.ShizukuSetupScreen
import com.alertslider.macro.ui.screens.slot.SlotConfigBottomSheet
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch

private object Routes {
    const val DASHBOARD = "dashboard"
    const val RECORDINGS = "recordings"
    const val SETUP = "setup"
    const val PICKER = "picker/{position}/{shortcutsOnly}"

    fun picker(position: SliderPosition, shortcutsOnly: Boolean) =
        "picker/${position.name}/$shortcutsOnly"
}

@Composable
fun AlertSliderApp(deps: AlertSliderUiDependencies) {
    AlertSliderTheme {
        val navController = rememberNavController()
        val scope = rememberCoroutineScope()
        val hazeState = remember { HazeState() }

        val config by deps.configRepository.configFlow.collectAsStateWithLifecycle(
            initialValue = SliderConfiguration(),
        )
        val liveState by deps.engineController.liveState.collectAsStateWithLifecycle()
        val diagnostics by deps.diagnosticsProvider.diagnostics.collectAsStateWithLifecycle()
        val recordings by deps.recordingsRepository.recordingsFlow.collectAsStateWithLifecycle(
            initialValue = emptyList(),
        )

        var activeSheetSlot by remember { mutableStateOf<SlotConfig?>(null) }

        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route
        val showBottomBar = currentRoute in listOf(Routes.DASHBOARD, Routes.RECORDINGS, Routes.SETUP)

        val destinations = remember {
            listOf(
                PillNavDestination(Routes.DASHBOARD, "Slider", Icons.Rounded.Tune),
                PillNavDestination(Routes.RECORDINGS, "Recordings", Icons.Rounded.GraphicEq),
                PillNavDestination(Routes.SETUP, "Setup", Icons.Rounded.Settings),
            )
        }

        val bottomBarClearance = PaddingValues(bottom = 92.dp)

        Box(modifier = Modifier.fillMaxSize()) {
            StudioCanvasBackground(modifier = Modifier.hazeSource(state = hazeState)) {
                Scaffold(
                    containerColor = Color.Transparent,
                ) { _ ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding(),
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = Routes.DASHBOARD,
                        ) {
                            composable(Routes.DASHBOARD) {
                                HomeDashboardScreen(
                                    config = config,
                                    liveState = liveState,
                                    diagnostics = diagnostics,
                                    onToggleService = { enabled ->
                                        scope.launch {
                                            deps.configRepository.setServiceEnabled(enabled)
                                            if (enabled) {
                                                deps.engineController.startService()
                                            } else {
                                                deps.engineController.stopService()
                                            }
                                        }
                                    },
                                    onToggleStockBehavior = { enabled ->
                                        scope.launch { deps.configRepository.setStockSliderBehaviorEnabled(enabled) }
                                    },
                                    onUpdateSlot = { updated ->
                                        scope.launch { deps.configRepository.updateSlot(updated) }
                                    },
                                    onEditSlot = { pos ->
                                        activeSheetSlot = config.slotFor(pos)
                                    },
                                    onOpenPickerForSlot = { pos, shortcutsOnly ->
                                        activeSheetSlot = config.slotFor(pos)
                                        navController.navigate(Routes.picker(pos, shortcutsOnly))
                                    },
                                    onTestSlot = { pos -> deps.engineController.testSlot(pos) },
                                    onStopRecording = { deps.engineController.stopActiveRecording() },
                                    onClearError = { deps.engineController.clearError() },
                                    modifier = Modifier.padding(bottomBarClearance),
                                )

                                activeSheetSlot?.let { slotDraft ->
                                    SlotConfigBottomSheet(
                                        initialSlot = slotDraft,
                                        onOpenAppPicker = { shortcutsOnly, currentDraft ->
                                            activeSheetSlot = currentDraft
                                            navController.navigate(Routes.picker(slotDraft.position, shortcutsOnly))
                                        },
                                        onSave = { updated ->
                                            scope.launch {
                                                deps.configRepository.updateSlot(updated)
                                                activeSheetSlot = null
                                            }
                                        },
                                        onDismiss = { activeSheetSlot = null },
                                    )
                                }
                            }

                            composable(Routes.RECORDINGS) {
                                RecordingsScreen(
                                    recordings = recordings,
                                    onShare = { item ->
                                        deps.platformActions.shareRecordingUri(
                                            item.contentUri,
                                            item.displayName,
                                        )
                                    },
                                    onDelete = { id ->
                                        scope.launch { deps.recordingsRepository.deleteRecording(id) }
                                    },
                                    modifier = Modifier.padding(bottomBarClearance),
                                )
                            }

                            composable(Routes.SETUP) {
                                ShizukuSetupScreen(
                                    diagnostics = diagnostics,
                                    platformActions = deps.platformActions,
                                    onRequestShizuku = { deps.diagnosticsProvider.requestShizukuPermission() },
                                    onAutoGrantViaShizuku = {
                                        deps.diagnosticsProvider.autoGrantPrivilegedPermissions()
                                    },
                                    onRefreshDiagnostics = { deps.diagnosticsProvider.refreshDiagnostics() },
                                    modifier = Modifier.padding(bottomBarClearance),
                                )
                            }

                            composable(
                                route = Routes.PICKER,
                                arguments = listOf(
                                    navArgument("position") { type = NavType.StringType },
                                    navArgument("shortcutsOnly") { type = NavType.BoolType },
                                ),
                            ) { entry ->
                                val posName = entry.arguments?.getString("position") ?: SliderPosition.TOP.name
                                val position = SliderPosition.valueOf(posName)
                                val shortcutsOnly = entry.arguments?.getBoolean("shortcutsOnly") ?: false

                                AppShortcutPickerScreen(
                                    shortcutsOnly = shortcutsOnly,
                                    fetchInstalledApps = { deps.diagnosticsProvider.fetchInstalledApps() },
                                    fetchShortcuts = { pkg -> deps.diagnosticsProvider.fetchAppShortcuts(pkg) },
                                    onActionSelected = { selectedAction ->
                                        val base = activeSheetSlot?.takeIf { it.position == position }
                                            ?: config.slotFor(position)
                                        val updated = base.copy(action = selectedAction)
                                        if (activeSheetSlot != null) {
                                            activeSheetSlot = updated
                                        } else {
                                            scope.launch { deps.configRepository.updateSlot(updated) }
                                        }
                                        navController.popBackStack()
                                    },
                                    onBack = { navController.popBackStack() },
                                )
                            }
                        }
                    }
                }
            }

            if (showBottomBar) {
                FloatingPillNavBar(
                    destinations = destinations,
                    currentRoute = currentRoute,
                    hazeState = hazeState,
                    onSelectRoute = { route ->
                        navController.navigate(route) {
                            launchSingleTop = true
                            popUpTo(Routes.DASHBOARD)
                        }
                    },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }
}
