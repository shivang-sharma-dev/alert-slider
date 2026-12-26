package com.alertslider.macro.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.alertslider.macro.model.SliderConfiguration
import com.alertslider.macro.ui.contract.AlertSliderUiDependencies
import com.alertslider.macro.ui.design.AlertSliderTheme
import com.alertslider.macro.ui.design.MacroBackground
import com.alertslider.macro.ui.screens.home.HomeScreen
import com.alertslider.macro.ui.screens.home.SlotEditorState
import com.alertslider.macro.ui.screens.onboarding.OnboardingScreen
import com.alertslider.macro.ui.screens.picker.AppShortcutPickerScreen
import com.alertslider.macro.ui.screens.recordings.RecordingsScreen
import com.alertslider.macro.ui.screens.setup.SettingsScreen
import kotlinx.coroutines.launch

private object Routes {
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val RECORDINGS = "recordings"
    const val SETTINGS = "settings"
    const val PICKER = "picker/{shortcutsOnly}"

    fun picker(shortcutsOnly: Boolean) = "picker/$shortcutsOnly"
}

@Composable
fun AlertSliderApp(deps: AlertSliderUiDependencies) {
    // Null until the saved values have been read, so nothing flashes on screen first.
    val config by deps.configRepository.configFlow.collectAsStateWithLifecycle(initialValue = null)
    val onboardingDone by deps.configRepository.onboardingCompletedFlow
        .collectAsStateWithLifecycle(initialValue = null)

    AlertSliderTheme {
        MacroBackground {
            val loadedConfig = config
            val loadedOnboarding = onboardingDone
            if (loadedConfig != null && loadedOnboarding != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                ) {
                    AppNavigation(deps, loadedConfig, loadedOnboarding)
                }
            }
        }
    }
}

@Composable
private fun AppNavigation(
    deps: AlertSliderUiDependencies,
    config: SliderConfiguration,
    onboardingDone: Boolean,
) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val liveState by deps.engineController.liveState.collectAsStateWithLifecycle()
    val diagnostics by deps.diagnosticsProvider.diagnostics.collectAsStateWithLifecycle()
    val recordings by deps.recordingsRepository.recordingsFlow
        .collectAsStateWithLifecycle(initialValue = emptyList())

    val editor = remember { SlotEditorState(liveState.currentPosition) }
    LaunchedEffect(liveState.currentPosition) { editor.show(liveState.currentPosition) }

    val startRoute = remember { if (onboardingDone) Routes.HOME else Routes.ONBOARDING }
    val back: () -> Unit = { navController.popBackStack() }
    val open: (String) -> Unit = { route -> navController.navigate(route) { launchSingleTop = true } }
    val setNormalSlider: (Boolean) -> Unit = { normal ->
        scope.launch {
            deps.configRepository.setServiceEnabled(!normal)
            if (!normal) deps.engineController.startService() else deps.engineController.stopService()
        }
    }

    NavHost(navController = navController, startDestination = startRoute) {
        composable(Routes.ONBOARDING) {
            OnboardingScreen(
                normalSlider = !config.serviceEnabled,
                diagnostics = diagnostics,
                platformActions = deps.platformActions,
                onNormalSliderChange = setNormalSlider,
                onRequestShizuku = deps.diagnosticsProvider::requestShizukuPermission,
                onAutoGrant = deps.diagnosticsProvider::autoGrantPrivilegedPermissions,
                onRefresh = deps.diagnosticsProvider::refreshDiagnostics,
                onFinish = {
                    scope.launch { deps.configRepository.setOnboardingCompleted(true) }
                    navController.navigate(Routes.HOME) {
                        popUpTo(navController.graph.id) { inclusive = true }
                    }
                },
            )
        }

        composable(Routes.HOME) {
            HomeScreen(
                config = config,
                liveState = liveState,
                diagnostics = diagnostics,
                editor = editor,
                onSaveSlot = { slot -> scope.launch { deps.configRepository.updateSlot(slot) } },
                onOpenPicker = { shortcutsOnly -> open(Routes.picker(shortcutsOnly)) },
                onOpenRecordings = { open(Routes.RECORDINGS) },
                onOpenSettings = { open(Routes.SETTINGS) },
                onStopRecording = deps.engineController::stopActiveRecording,
                onClearError = deps.engineController::clearError,
            )
        }

        composable(Routes.RECORDINGS) {
            RecordingsScreen(
                recordings = recordings,
                onShare = { deps.platformActions.shareRecordingUri(it.contentUri, it.displayName) },
                onDelete = { id -> scope.launch { deps.recordingsRepository.deleteRecording(id) } },
                onBack = back,
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                normalSlider = !config.serviceEnabled,
                wakeScreen = config.wakeScreenForLaunch,
                diagnostics = diagnostics,
                platformActions = deps.platformActions,
                onRequestShizuku = deps.diagnosticsProvider::requestShizukuPermission,
                onAutoGrant = deps.diagnosticsProvider::autoGrantPrivilegedPermissions,
                onNormalSliderChange = setNormalSlider,
                onWakeScreenChange = { enabled ->
                    scope.launch { deps.configRepository.setWakeScreenForLaunch(enabled) }
                },
                onRunGuide = { open(Routes.ONBOARDING) },
                onBack = back,
            )
        }

        composable(
            route = Routes.PICKER,
            arguments = listOf(navArgument("shortcutsOnly") { type = NavType.BoolType }),
        ) { entry ->
            // The slider may move while the picker is open, so remember which position asked.
            val position = remember { editor.position }
            AppShortcutPickerScreen(
                shortcutsOnly = entry.arguments?.getBoolean("shortcutsOnly") ?: false,
                fetchInstalledApps = deps.diagnosticsProvider::fetchInstalledApps,
                fetchShortcuts = deps.diagnosticsProvider::fetchAppShortcuts,
                onActionSelected = { action ->
                    editor.show(position)
                    editor.pickTarget(action)
                    back()
                },
                onBack = back,
            )
        }
    }
}
