package com.alertslider.macro.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alertslider.macro.model.AppShortcutInfo
import com.alertslider.macro.model.AudioRecordingItem
import com.alertslider.macro.model.DiagnosticStatus
import com.alertslider.macro.model.DiagnosticsProvider
import com.alertslider.macro.model.EngineController
import com.alertslider.macro.model.EngineLiveState
import com.alertslider.macro.model.InstalledAppInfo
import com.alertslider.macro.model.RecordingState
import com.alertslider.macro.model.RecordingTriggerMode
import com.alertslider.macro.model.RecordingsRepository
import com.alertslider.macro.model.ShizukuStatus
import com.alertslider.macro.model.SliderAction
import com.alertslider.macro.model.SliderConfigRepository
import com.alertslider.macro.model.SliderConfiguration
import com.alertslider.macro.model.SliderPosition
import com.alertslider.macro.model.SlotConfig
import com.alertslider.macro.model.SystemToggleType
import com.alertslider.macro.ui.contract.AlertSliderUiDependencies
import com.alertslider.macro.ui.contract.PlatformUiActions
import com.alertslider.macro.ui.design.AlertSliderTheme
import com.alertslider.macro.ui.design.StudioCanvasBackground
import com.alertslider.macro.ui.navigation.AlertSliderApp
import com.alertslider.macro.ui.screens.picker.AppShortcutPickerScreen
import com.alertslider.macro.ui.screens.slot.SlotConfigBottomSheet
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val PHONE_LIGHT = "w412dp-h915dp-notnight-xxhdpi"
private const val PHONE_DARK = "w412dp-h915dp-night-xxhdpi"

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class AlertSliderScreensScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun hideTestActionBar() {
        composeRule.activity.actionBar?.hide()
    }

    @Test
    @Config(qualifiers = PHONE_LIGHT)
    fun home_light() = captureHome("home_light.png")

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun home_dark() = captureHome("home_dark.png")

    @Test
    @Config(qualifiers = PHONE_LIGHT)
    fun homeMiddle_light() = captureHomePosition("Middle · Vibrate", "home_middle_light.png")

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun homeMiddle_dark() = captureHomePosition("Middle · Vibrate", "home_middle_dark.png")

    @Test
    @Config(qualifiers = PHONE_LIGHT)
    fun slotSheet_light() = captureSlotSheet("slot_sheet_light.png")

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun slotSheet_dark() = captureSlotSheet("slot_sheet_dark.png")

    @Test
    @Config(qualifiers = PHONE_LIGHT)
    fun recordings_light() = captureTab("Recordings", "recordings_light.png")

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun recordings_dark() = captureTab("Recordings", "recordings_dark.png")

    @Test
    @Config(qualifiers = PHONE_LIGHT)
    fun setup_light() = captureTab("Setup", "setup_light.png")

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun setup_dark() = captureTab("Setup", "setup_dark.png")

    @Test
    @Config(qualifiers = PHONE_LIGHT)
    fun picker_light() = capturePicker("picker_light.png")

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun picker_dark() = capturePicker("picker_dark.png")

    private fun captureHome(fileName: String) {
        val deps = createFakeDependencies()
        composeRule.setContent {
            AlertSliderApp(deps = deps)
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage(filePath(fileName))
    }

    private fun captureTab(tabLabel: String, fileName: String) {
        val deps = createFakeDependencies()
        composeRule.setContent {
            AlertSliderApp(deps = deps)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(tabLabel).performClick()
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage(filePath(fileName))
    }

    private fun captureHomePosition(railLabel: String, fileName: String) {
        val deps = createFakeDependencies()
        composeRule.setContent {
            AlertSliderApp(deps = deps)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(railLabel).performClick()
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage(filePath(fileName))
    }

    private fun captureSlotSheet(fileName: String) {
        val deps = createFakeDependencies()
        composeRule.setContent {
            AlertSliderApp(deps = deps)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Top · Silent").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Configure Top").performClick()
        composeRule.waitForIdle()
        composeRule.onNode(isDialog()).captureRoboImage(filePath(fileName))
    }

    private fun capturePicker(fileName: String) {
        val sampleApps = listOf(
            InstalledAppInfo("com.oneplus.camera", "Camera"),
            InstalledAppInfo("com.spotify.music", "Spotify"),
            InstalledAppInfo("com.whatsapp", "WhatsApp"),
            InstalledAppInfo("com.google.android.apps.recorder", "Recorder"),
            InstalledAppInfo("com.android.chrome", "Chrome"),
        )
        composeRule.setContent {
            AlertSliderTheme {
                StudioCanvasBackground {
                    AppShortcutPickerScreen(
                        shortcutsOnly = false,
                        fetchInstalledApps = { sampleApps },
                        fetchShortcuts = { pkg ->
                            if (pkg == "com.spotify.music") {
                                listOf(
                                    AppShortcutInfo(pkg, "liked", "Liked Songs", "Play Liked Songs"),
                                    AppShortcutInfo(pkg, "search", "Search", "Search music"),
                                )
                            } else {
                                emptyList()
                            }
                        },
                        onActionSelected = {},
                        onBack = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage(filePath(fileName))
    }

    private fun filePath(name: String) = "src/test/screenshots/$name"

    private fun createFakeDependencies(): AlertSliderUiDependencies {
        val configFlow = MutableStateFlow(
            SliderConfiguration(
                serviceEnabled = true,
                slots = mapOf(
                    SliderPosition.TOP to SlotConfig(
                        position = SliderPosition.TOP,
                        action = SliderAction.VoiceRecording(RecordingTriggerMode.HOLD_IN_POSITION),
                        restorePreviousRingerMode = true,
                    ),
                    SliderPosition.MIDDLE to SlotConfig(
                        position = SliderPosition.MIDDLE,
                        action = SliderAction.SystemToggle(SystemToggleType.FLASHLIGHT),
                        restorePreviousRingerMode = true,
                    ),
                    SliderPosition.BOTTOM to SlotConfig(
                        position = SliderPosition.BOTTOM,
                        action = SliderAction.LaunchApp("com.spotify.music", "Spotify"),
                        restorePreviousRingerMode = false,
                    ),
                ),
            ),
        )
        val liveStateFlow = MutableStateFlow(
            EngineLiveState(
                currentPosition = SliderPosition.TOP,
                isServiceRunning = true,
                recordingState = RecordingState.Idle,
            ),
        )
        val diagnosticsFlow = MutableStateFlow(
            DiagnosticStatus(
                shizukuStatus = ShizukuStatus.READY,
                isServiceRunning = true,
                hasMicPermission = true,
                hasNotificationPermission = true,
                hasDndPolicyAccess = true,
                hasSystemAlertWindow = false,
                hasWriteSettings = false,
                isBatteryOptimizationDisabled = true,
                androidSdkInt = 36,
            ),
        )
        val recordingsFlow = MutableStateFlow(
            listOf(
                AudioRecordingItem(
                    id = 1L,
                    displayName = "Quick Memo — Top Slider.m4a",
                    contentUri = "content://media/external/audio/media/1",
                    durationMs = 42_000L,
                    sizeBytes = 684_200L,
                    dateAddedEpochSec = 1_765_776_000L,
                ),
                AudioRecordingItem(
                    id = 2L,
                    displayName = "Design Sync Notes.m4a",
                    contentUri = "content://media/external/audio/media/2",
                    durationMs = 195_000L,
                    sizeBytes = 3_145_728L,
                    dateAddedEpochSec = 1_765_772_400L,
                ),
                AudioRecordingItem(
                    id = 3L,
                    displayName = "Reminder Snippet.m4a",
                    contentUri = "content://media/external/audio/media/3",
                    durationMs = 14_000L,
                    sizeBytes = 228_400L,
                    dateAddedEpochSec = 1_765_768_800L,
                ),
            ),
        )

        val configRepo = object : SliderConfigRepository {
            override val configFlow: Flow<SliderConfiguration> = configFlow
            override suspend fun updateSlot(slot: SlotConfig) {
                configFlow.value = configFlow.value.copy(
                    slots = configFlow.value.slots + (slot.position to slot),
                )
            }
            override suspend fun setServiceEnabled(enabled: Boolean) {
                configFlow.value = configFlow.value.copy(serviceEnabled = enabled)
            }
        }
        val recRepo = object : RecordingsRepository {
            override val recordingsFlow: Flow<List<AudioRecordingItem>> = recordingsFlow
            override suspend fun refresh() {}
            override suspend fun deleteRecording(id: Long): Boolean = true
        }
        val engineController = object : EngineController {
            override val liveState: StateFlow<EngineLiveState> = liveStateFlow
            override fun startService() {}
            override fun stopService() {}
            override fun stopActiveRecording() {}
            override fun testSlot(position: SliderPosition) {}
            override fun clearError() {}
        }
        val diagnosticsProvider = object : DiagnosticsProvider {
            override val diagnostics: StateFlow<DiagnosticStatus> = diagnosticsFlow
            override suspend fun refreshDiagnostics() {}
            override suspend fun requestShizukuPermission() {}
            override suspend fun autoGrantPrivilegedPermissions() = Result.success("Granted")
            override suspend fun fetchInstalledApps() = emptyList<InstalledAppInfo>()
            override suspend fun fetchAppShortcuts(packageName: String) = emptyList<AppShortcutInfo>()
        }
        val platformActions = object : PlatformUiActions {
            override fun requestMicAndNotificationPermissions() {}
            override fun openDndPolicySettings() {}
            override fun openOverlaySettings() {}
            override fun openWriteSettings() {}
            override fun openBatteryOptimizationSettings() {}
            override fun openAppDetailsSettings() {}
            override fun openDeveloperOptions() {}
            override fun openShizukuApp() {}
            override fun shareRecordingUri(contentUri: String, displayName: String) {}
        }

        return AlertSliderUiDependencies(
            configRepository = configRepo,
            recordingsRepository = recRepo,
            engineController = engineController,
            diagnosticsProvider = diagnosticsProvider,
            platformActions = platformActions,
        )
    }
}
