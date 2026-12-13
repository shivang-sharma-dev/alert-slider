package com.alertslider.macro.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import com.alertslider.macro.ui.screens.slot.SlotConfigBottomSheet
import kotlinx.coroutines.launch

private object Routes {
    const val DASHBOARD = "dashboard"
    const val RECORDINGS = "recordings"
    const val SETUP = "setup"
    const val PICKER = "picker/{position}/{shortcutsOnly}"

    fun picker(position: SliderPosition, shortcutsOnly: Boolean) =
        "picker/${position.name}/$shortcutsOnly"
}

@OptIn(ExperimentalMaterial3Api::class)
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

        var activeSheetSlot by remember { mutableStateOf<SlotConfig?>(null) }

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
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
                        recordingsCount = recordings.size,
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
                            activeSheetSlot = config.slotFor(pos)
                        },
                        onTestSlot = { pos -> deps.engineController.testSlot(pos) },
                        onStopRecording = { deps.engineController.stopActiveRecording() },
                        onOpenRecordings = { navController.navigate(Routes.RECORDINGS) },
                        onOpenSetup = { navController.navigate(Routes.SETUP) },
                        onClearError = { deps.engineController.clearError() },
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
                    Scaffold(
                        topBar = {
                            TopAppBar(
                                title = { Text("Recordings") },
                                navigationIcon = {
                                    IconButton(onClick = { navController.popBackStack() }) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = "Back",
                                        )
                                    }
                                },
                            )
                        },
                    ) { recPadding ->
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
                            modifier = Modifier.padding(recPadding),
                        )
                    }
                }

                composable(Routes.SETUP) {
                    Scaffold(
                        topBar = {
                            TopAppBar(
                                title = { Text("Setup & Permissions") },
                                navigationIcon = {
                                    IconButton(onClick = { navController.popBackStack() }) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = "Back",
                                        )
                                    }
                                },
                            )
                        },
                    ) { setupPadding ->
                        ShizukuSetupScreen(
                            diagnostics = diagnostics,
                            platformActions = deps.platformActions,
                            onRequestShizuku = { deps.diagnosticsProvider.requestShizukuPermission() },
                            onAutoGrantViaShizuku = {
                                deps.diagnosticsProvider.autoGrantPrivilegedPermissions()
                            },
                            onRefreshDiagnostics = { deps.diagnosticsProvider.refreshDiagnostics() },
                            modifier = Modifier.padding(setupPadding),
                        )
                    }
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
                            activeSheetSlot = base.copy(action = selectedAction)
                            navController.popBackStack()
                        },
                        onBack = { navController.popBackStack() },
                    )
                }
            }
        }
    }
}
