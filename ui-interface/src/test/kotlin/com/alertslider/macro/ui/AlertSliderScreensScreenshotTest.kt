package com.alertslider.macro.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alertslider.macro.model.AppShortcutInfo
import com.alertslider.macro.model.AudioRecordingItem
import com.alertslider.macro.model.DiagnosticStatus
import com.alertslider.macro.model.DiagnosticsProvider
import com.alertslider.macro.model.EngineController
import com.alertslider.macro.model.EngineLiveState
import com.alertslider.macro.model.InstalledAppInfo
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
import com.alertslider.macro.ui.design.components.ActionItem
import com.alertslider.macro.ui.navigation.AlertSliderApp
import com.dropbox.differ.SimpleImageComparator
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Half resolution keeps the glow gradients from bloating the repository. The comparison allows each
 * colour channel to be off by 2 of 255, because macOS and Linux round blended colours differently.
 */
@OptIn(ExperimentalRoborazziApi::class)
private val HALF_SIZE = RoborazziOptions(
    recordOptions = RoborazziOptions.RecordOptions(resizeScale = 0.5),
    compareOptions = RoborazziOptions.CompareOptions(imageComparator = SimpleImageComparator(maxDistance = 0.016f)),
)

private const val PHONE_DARK = "w412dp-h915dp-night-xxhdpi"
private const val PHONE_SYSTEM_LIGHT = "w412dp-h915dp-notnight-xxhdpi"

private val NOTHING_GRANTED = DiagnosticStatus(shizukuStatus = ShizukuStatus.NOT_INSTALLED)
private val MOSTLY_GRANTED = DiagnosticStatus(
    shizukuStatus = ShizukuStatus.READY,
    isServiceRunning = true,
    hasMicPermission = true,
    hasNotificationPermission = true,
    hasDndPolicyAccess = true,
    isBatteryOptimizationDisabled = true,
    androidSdkInt = 36,
)

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = PHONE_DARK)
class AlertSliderScreensScreenshotTest {

    private val voiceSlot = SlotConfig(
        position = SliderPosition.TOP,
        action = SliderAction.VoiceRecording(RecordingTriggerMode.HOLD_IN_POSITION),
    )
    private val config = MutableStateFlow(
        SliderConfiguration(
            serviceEnabled = true,
            slots = mapOf(
                SliderPosition.TOP to voiceSlot,
                SliderPosition.MIDDLE to SlotConfig(
                    position = SliderPosition.MIDDLE,
                    action = SliderAction.SystemToggle(SystemToggleType.FLASHLIGHT),
                ),
                SliderPosition.BOTTOM to SlotConfig(
                    position = SliderPosition.BOTTOM,
                    action = SliderAction.LaunchApp("com.spotify.music", "Spotify"),
                ),
            ),
        ),
    )
    private val onboardingCompleted = MutableStateFlow(true)
    private val live = MutableStateFlow(
        EngineLiveState(currentPosition = SliderPosition.TOP, isServiceRunning = true),
    )

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun hideTestActionBar() {
        composeRule.activity.actionBar?.hide()
    }

    @Test
    @Config(qualifiers = PHONE_SYSTEM_LIGHT)
    fun home_staysDarkOnLightSystem() = captureApp("home_voice.png")

    @Test
    fun home_voice() = captureApp("home_voice.png")

    /** Android 12 cannot run the ring shader and draws the simpler ring instead. */
    @Test
    @Config(sdk = [31])
    fun home_android12() = captureApp("home_android12.png")

    @Test
    fun home_eachAction() {
        launchApp()
        ActionItem.entries.filter { it != ActionItem.VOICE_RECORDING }.forEach { item ->
            // Neighbours of the centred icon are always on screen, so walk along the row.
            composeRule.onNodeWithContentDescription(item.title).performClick()
            capture("home_${item.name.lowercase()}.png")
        }
    }

    @Test
    fun home_followsPositionSwitch() = captureApp("home_middle.png") {
        composeRule.onNodeWithText("Middle").performClick()
    }

    @Test
    fun home_notice() = captureApp("home_notice.png", diagnostics = NOTHING_GRANTED, bottomNeedsShizuku = true) {
        composeRule.onNodeWithText("Bottom").performClick()
    }

    @Test
    fun home_normalSlider() {
        launchApp(serviceEnabled = false)
        capture("home_normal.png")
        composeRule.onNodeWithText("In use").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Torch").assertDoesNotExist()

        composeRule.onNodeWithContentDescription("Settings").performClick()
        composeRule.onNodeWithText("Normal Alert Slider").performClick()
        composeRule.onNodeWithContentDescription("Back").performClick()
        assertTrue(config.value.serviceEnabled)
        assertEquals(voiceSlot, config.value.slotFor(SliderPosition.TOP))
        composeRule.onNodeWithText("In use").assertExists()
    }

    @Test
    fun wakeScreen_isSavedFromSettings() {
        launchApp()
        composeRule.onNodeWithContentDescription("Settings").performClick()
        composeRule.onNodeWithText("Wake screen").performClick()
        composeRule.waitForIdle()
        assertTrue(config.value.wakeScreenForLaunch)
    }

    @Test
    fun setButton_savesOnlyWhenTapped() {
        launchApp()
        composeRule.onNodeWithText("In use").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Torch").performClick()
        composeRule.onNodeWithText("Set").assertIsEnabled()
        assertEquals(voiceSlot, config.value.slotFor(SliderPosition.TOP))

        composeRule.onNodeWithText("Set").performClick()
        composeRule.onNodeWithText("In use").assertIsNotEnabled()
        assertEquals(
            SliderAction.SystemToggle(SystemToggleType.FLASHLIGHT),
            config.value.slotFor(SliderPosition.TOP).action,
        )
    }

    @Test
    fun setButton_waitsForAnAppToBeChosen() {
        launchApp()
        swipeIconRowTo(ActionItem.OPEN_APP)
        composeRule.onNodeWithText("Set").assertIsNotEnabled()

        composeRule.onNodeWithText("Choose app").performClick()
        composeRule.onNodeWithText("Spotify").performClick()
        composeRule.onNodeWithText("Set").performClick()
        assertEquals(
            SliderAction.LaunchApp("com.spotify.music", "Spotify"),
            config.value.slotFor(SliderPosition.TOP).action,
        )
    }

    @Test
    fun physicalSlider_movesTheScreenAndDropsThePreview() {
        launchApp()
        composeRule.onNodeWithContentDescription("Torch").performClick()
        live.value = live.value.copy(currentPosition = SliderPosition.BOTTOM)
        composeRule.onNodeWithText("Spotify").assertExists()
        live.value = live.value.copy(currentPosition = SliderPosition.TOP)
        composeRule.onNodeWithText("Voice Recording").assertExists()
        composeRule.onNodeWithText("In use").assertExists()
    }

    @Test
    fun swipes_moveOneActionAtATime() {
        launchApp()
        composeRule.onNodeWithContentDescription("Voice Recording").performTouchInput {
            swipe(center, center.copy(x = center.x - 60.dp.toPx()), durationMillis = 600)
        }
        composeRule.onNodeWithText("Torch").assertExists()
        composeRule.onNodeWithText("Torch").performTouchInput {
            swipe(center, center.copy(x = center.x - 80.dp.toPx()), durationMillis = 300)
        }
        composeRule.onNodeWithText("Do Not Disturb").assertExists()
        composeRule.onNodeWithText("Do Not Disturb").performTouchInput {
            swipe(center, center.copy(x = center.x + 80.dp.toPx()), durationMillis = 300)
        }
        composeRule.onNodeWithText("Torch").assertExists()
        composeRule.onNodeWithText("Set").assertIsEnabled()
    }

    @Test
    fun recordings() = captureApp("recordings.png") {
        composeRule.onNodeWithContentDescription("Recordings").performClick()
    }

    @Test
    fun settings() = captureApp("settings.png") {
        composeRule.onNodeWithContentDescription("Settings").performClick()
    }

    @Test
    fun picker() = captureApp("picker.png") {
        swipeIconRowTo(ActionItem.OPEN_APP)
        composeRule.onNodeWithText("Choose app").performClick()
    }

    @Test
    fun shortcutPicker() = captureApp("picker_shortcuts.png") {
        swipeIconRowTo(ActionItem.APP_SHORTCUT)
        composeRule.onNodeWithText("Choose").performClick()
        composeRule.onNodeWithText("Spotify").performClick()
    }

    @Test
    fun onboarding() {
        launchApp(diagnostics = NOTHING_GRANTED, onboardingDone = false, serviceEnabled = false)
        capture("onboarding_1_welcome.png")
        composeRule.onNodeWithText("Get started").performClick()
        capture("onboarding_2_shizuku.png")
        // Without Shizuku there is nothing to open, so the guide just moves on.
        composeRule.onNodeWithText("Skip for now").assertDoesNotExist()
        composeRule.onNodeWithText("Continue").performClick()
        capture("onboarding_3_permissions.png")
        composeRule.onNodeWithText("Continue").performClick()
        capture("onboarding_4_normal.png")
        composeRule.onNode(isToggleable()).performClick()
        capture("onboarding_4_macros.png")
        assertTrue(config.value.serviceEnabled)

        composeRule.onNodeWithText("Done").performClick()
        composeRule.onNodeWithText("In use").assertExists()
        assertTrue(onboardingCompleted.value)
    }

    private fun swipeIconRowTo(item: ActionItem) {
        ActionItem.entries.take(item.ordinal + 1).forEach {
            composeRule.onNodeWithContentDescription(it.title).performClick()
            composeRule.waitForIdle()
        }
    }

    private fun captureApp(
        fileName: String,
        diagnostics: DiagnosticStatus = MOSTLY_GRANTED,
        bottomNeedsShizuku: Boolean = false,
        navigate: () -> Unit = {},
    ) {
        launchApp(diagnostics, bottomNeedsShizuku = bottomNeedsShizuku)
        navigate()
        capture(fileName)
    }

    private fun launchApp(
        diagnostics: DiagnosticStatus = MOSTLY_GRANTED,
        onboardingDone: Boolean = true,
        serviceEnabled: Boolean = true,
        bottomNeedsShizuku: Boolean = false,
    ) {
        onboardingCompleted.value = onboardingDone
        config.value = config.value.copy(serviceEnabled = serviceEnabled)
        if (bottomNeedsShizuku) {
            val wifi = SlotConfig(SliderPosition.BOTTOM, SliderAction.SystemToggle(SystemToggleType.WIFI))
            config.value = config.value.copy(slots = config.value.slots + (SliderPosition.BOTTOM to wifi))
        }
        val deps = createFakeDependencies(diagnostics)
        composeRule.setContent { AlertSliderApp(deps = deps) }
        composeRule.waitForIdle()
    }

    private fun capture(fileName: String) {
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage(filePath(fileName), HALF_SIZE)
    }

    private fun filePath(name: String) = "src/test/screenshots/$name"

    private fun createFakeDependencies(diagnostics: DiagnosticStatus): AlertSliderUiDependencies {
        val diagnosticsFlow = MutableStateFlow(diagnostics)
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
            override val configFlow: Flow<SliderConfiguration> = config
            override val onboardingCompletedFlow: Flow<Boolean> = onboardingCompleted
            override suspend fun updateSlot(slot: SlotConfig) {
                config.value = config.value.copy(slots = config.value.slots + (slot.position to slot))
            }
            override suspend fun setServiceEnabled(enabled: Boolean) {
                config.value = config.value.copy(serviceEnabled = enabled)
            }
            override suspend fun setWakeScreenForLaunch(enabled: Boolean) {
                config.value = config.value.copy(wakeScreenForLaunch = enabled)
            }
            override suspend fun setOnboardingCompleted(completed: Boolean) {
                onboardingCompleted.value = completed
            }
        }
        val recRepo = object : RecordingsRepository {
            override val recordingsFlow: Flow<List<AudioRecordingItem>> = recordingsFlow
            override suspend fun refresh() {}
            override suspend fun deleteRecording(id: Long): Boolean = true
        }
        val engineController = object : EngineController {
            override val liveState: StateFlow<EngineLiveState> = live
            override fun startService() {}
            override fun stopService() {}
            override fun stopActiveRecording() {}
            override fun clearError() {}
        }
        val diagnosticsProvider = object : DiagnosticsProvider {
            override val diagnostics: StateFlow<DiagnosticStatus> = diagnosticsFlow
            override suspend fun refreshDiagnostics() {}
            override suspend fun requestShizukuPermission() {}
            override suspend fun autoGrantPrivilegedPermissions() = Result.success("Granted")
            override suspend fun fetchInstalledApps() = listOf(
                InstalledAppInfo("com.android.chrome", "Chrome"),
                InstalledAppInfo("com.oneplus.camera", "Camera"),
                InstalledAppInfo("com.google.android.apps.recorder", "Recorder"),
                InstalledAppInfo("com.spotify.music", "Spotify"),
                InstalledAppInfo("com.whatsapp", "WhatsApp"),
            )
            override suspend fun fetchAppShortcuts(packageName: String) = listOf(
                AppShortcutInfo(packageName, "liked", "Liked Songs"),
                AppShortcutInfo(packageName, "search", "Search"),
            )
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
