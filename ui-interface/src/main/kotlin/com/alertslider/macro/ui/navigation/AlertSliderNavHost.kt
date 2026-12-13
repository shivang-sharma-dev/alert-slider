package com.alertslider.macro.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import com.alertslider.macro.ui.screens.home.HomeDashboardScreen
import com.alertslider.macro.ui.screens.picker.AppShortcutPickerScreen
import com.alertslider.macro.ui.screens.recordings.RecordingsScreen
import com.alertslider.macro.ui.screens.setup.ShizukuSetupScreen
import com.alertslider.macro.ui.screens.slot.SlotConfigScreen
import kotlinx.coroutines.launch

private object Routes {
    const val DASHBOARD = "dashboard"
    const val RECORDINGS = "recordings"
    const val SETUP = "setup"
    const val SLOT_CONFIG = "slot/{position}"
    const val PICKER = "picker/{position}/{shortcutsOnly}"

    fun slotConfig(position: SliderPosition) = "slot/${position.name}"
    fun picker(position: SliderPosition, shortcutsOnly: Boolean) =
        "picker/${position.name}/$shortcutsOnly"
}

@Composable
fun AlertSliderApp(deps: AlertSliderUiDependencies) {
    AlertSliderTheme {
        val navController = rememberNavController()
        val scope = rememberCoroutineScope()

        val config by deps.configRepository.configFlow.collectAsStateWithLifecycle(
            initialValue = SliderConfiguration(),
        )
        val liveState by deps.engineController.liveState.collectAsStateWithLifecycle()
        val diagnostics by deps.diagnosticsProvider.diagnostics.collectAsStateWithLifecycle()
        val recordings by deps.recordingsRepository.recordingsFlow.collectAsStateWithLifecycle(
            initialValue = emptyList(),
        )

        var pendingSlotDraft by remember { mutableStateOf<SlotConfig?>(null) }

        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route
        val showBottomBar = currentRoute in listOf(Routes.DASHBOARD, Routes.RECORDINGS, Routes.SETUP)

        Scaffold(
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar {
                        NavigationBarItem(
                            selected = currentRoute == Routes.DASHBOARD,
                            onClick = {
                                navController.navigate(Routes.DASHBOARD) {
                                    launchSingleTop = true
                                    popUpTo(Routes.DASHBOARD)
                                }
                            },
                            icon = { Icon(Icons.Rounded.Tune, contentDescription = null) },
                            label = { Text("Slider") },
                        )
                        NavigationBarItem(
                            selected = currentRoute == Routes.RECORDINGS,
                            onClick = {
                                navController.navigate(Routes.RECORDINGS) {
                                    launchSingleTop = true
                                    popUpTo(Routes.DASHBOARD)
                                }
                            },
                            icon = { Icon(Icons.Rounded.GraphicEq, contentDescription = null) },
                            label = { Text("Recordings") },
                        )
                        NavigationBarItem(
                            selected = currentRoute == Routes.SETUP,
                            onClick = {
                                navController.navigate(Routes.SETUP) {
                                    launchSingleTop = true
                                    popUpTo(Routes.DASHBOARD)
                                }
                            },
                            icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                            label = { Text("Setup") },
                        )
                    }
                }
            },
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Routes.DASHBOARD,
                modifier = Modifier.padding(innerPadding),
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
                        onEditSlot = { pos ->
                            pendingSlotDraft = config.slotFor(pos)
                            navController.navigate(Routes.slotConfig(pos))
                        },
                        onTestSlot = { pos -> deps.engineController.testSlot(pos) },
                        onStopRecording = { deps.engineController.stopActiveRecording() },
                        onOpenSetup = { navController.navigate(Routes.SETUP) },
                        onClearError = { deps.engineController.clearError() },
                    )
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
                    )
                }

                composable(
                    route = Routes.SLOT_CONFIG,
                    arguments = listOf(navArgument("position") { type = NavType.StringType }),
                ) { entry ->
                    val posName = entry.arguments?.getString("position") ?: SliderPosition.TOP.name
                    val position = SliderPosition.valueOf(posName)
                    val draft = pendingSlotDraft?.takeIf { it.position == position }
                        ?: config.slotFor(position)

                    SlotConfigScreen(
                        initialSlot = draft,
                        onOpenAppPicker = { shortcutsOnly, currentDraft ->
                            pendingSlotDraft = currentDraft
                            navController.navigate(Routes.picker(position, shortcutsOnly))
                        },
                        onSave = { updated ->
                            scope.launch {
                                deps.configRepository.updateSlot(updated)
                                pendingSlotDraft = null
                                navController.popBackStack()
                            }
                        },
                        onBack = {
                            pendingSlotDraft = null
                            navController.popBackStack()
                        },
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
                            val base = pendingSlotDraft?.takeIf { it.position == position }
                                ?: config.slotFor(position)
                            pendingSlotDraft = base.copy(action = selectedAction)
                            navController.popBackStack()
                        },
                        onBack = { navController.popBackStack() },
                    )
                }
            }
        }
    }
}
