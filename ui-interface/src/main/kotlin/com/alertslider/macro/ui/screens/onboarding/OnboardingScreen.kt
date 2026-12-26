package com.alertslider.macro.ui.screens.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.alertslider.macro.model.DiagnosticStatus
import com.alertslider.macro.model.ShizukuStatus
import com.alertslider.macro.ui.contract.PlatformUiActions
import com.alertslider.macro.ui.design.MacroColors
import com.alertslider.macro.ui.design.components.ActionItem
import com.alertslider.macro.ui.design.components.ActionRing
import com.alertslider.macro.ui.design.components.GlassButton
import com.alertslider.macro.ui.design.components.MacroCard
import com.alertslider.macro.ui.design.components.MacroDivider
import com.alertslider.macro.ui.design.components.MacroSwitch
import com.alertslider.macro.ui.design.components.RingPalette
import com.alertslider.macro.ui.screens.setup.PermissionList
import com.alertslider.macro.ui.screens.setup.StatusRow
import com.alertslider.macro.ui.screens.setup.allPermissionsGranted
import com.alertslider.macro.ui.screens.setup.nextStep
import kotlinx.coroutines.launch

private const val STEP_COUNT = 4

@Composable
fun OnboardingScreen(
    normalSlider: Boolean,
    diagnostics: DiagnosticStatus,
    platformActions: PlatformUiActions,
    onNormalSliderChange: (Boolean) -> Unit,
    onRequestShizuku: suspend () -> Unit,
    onAutoGrant: suspend () -> Result<String>,
    onRefresh: suspend () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    val next = { step = (step + 1).coerceAtMost(STEP_COUNT - 1) }

    BackHandler(enabled = step > 0) { step-- }
    LaunchedEffect(step) { onRefresh() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        StepDots(current = step, modifier = Modifier.padding(top = 20.dp, bottom = 8.dp))
        AnimatedContent(
            targetState = step,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            modifier = Modifier.weight(1f),
            label = "onboardingStep",
        ) { shown ->
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when (shown) {
                    0 -> WelcomeStep(onNext = next)
                    1 -> ShizukuStep(
                        status = diagnostics.shizukuStatus,
                        platformActions = platformActions,
                        onRequestShizuku = onRequestShizuku,
                        onNext = next,
                    )
                    2 -> PermissionsStep(diagnostics, platformActions, onAutoGrant, onNext = next)
                    else -> SliderModeStep(normalSlider, onNormalSliderChange, onFinish)
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.WelcomeStep(onNext: () -> Unit) {
    StepRing(
        palette = RingPalette.Rainbow,
        icon = Icons.Rounded.Tune,
        tint = MacroColors.textPrimary,
        title = "MacroAlerts",
        text = "Give each Alert Slider position its own action.",
    )
    StepButtons(primary = "Get started", light = Color.White, onPrimary = onNext)
}

@Composable
private fun ColumnScope.ShizukuStep(
    status: ShizukuStatus,
    platformActions: PlatformUiActions,
    onRequestShizuku: suspend () -> Unit,
    onNext: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val nextStep = status.nextStep()
    // Statuses are declared in the order the user reaches them.
    val reached = status.ordinal

    ScrollingStep(
        title = "Set up Shizuku",
        text = "MacroAlerts needs Shizuku for ADB access. It uses it to turn off Ring, Vibrate and Silent on " +
            "the slider, switch Wi-Fi and Bluetooth and open app shortcuts, without root.",
    ) {
        MacroCard {
            StatusRow(
                title = "1. Install Shizuku",
                subtitle = "A separate app. Use any version you prefer.",
                done = reached > ShizukuStatus.NOT_INSTALLED.ordinal,
                actionText = null,
                onClick = {},
            )
            MacroDivider()
            StatusRow(
                title = "2. Start it",
                subtitle = "In Shizuku, choose Start via Wireless debugging and follow the pairing steps. " +
                    "You need to do this again after a restart.",
                done = reached > ShizukuStatus.NOT_RUNNING.ordinal,
                actionText = null,
                onClick = {},
            )
            MacroDivider()
            StatusRow(
                title = "3. Allow MacroAlerts",
                subtitle = "Tap Allow all the time when Shizuku asks",
                done = status == ShizukuStatus.READY,
                actionText = null,
                onClick = {},
            )
        }
    }
    StepButtons(
        primary = nextStep?.button ?: "Continue",
        light = MacroColors.green,
        onPrimary = {
            when (status) {
                ShizukuStatus.NOT_INSTALLED, ShizukuStatus.READY -> onNext()
                ShizukuStatus.NOT_RUNNING -> platformActions.openShizukuApp()
                ShizukuStatus.PERMISSION_REQUIRED -> scope.launch { onRequestShizuku() }
            }
        },
        secondary = "Skip for now".takeIf { nextStep?.button != null },
        onSecondary = onNext,
    )
}

@Composable
private fun ColumnScope.PermissionsStep(
    diagnostics: DiagnosticStatus,
    platformActions: PlatformUiActions,
    onAutoGrant: suspend () -> Result<String>,
    onNext: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var failure by remember { mutableStateOf<String?>(null) }
    val canGrantAll = diagnostics.shizukuStatus == ShizukuStatus.READY && !diagnostics.allPermissionsGranted()

    ScrollingStep(
        title = "Permissions",
        text = if (canGrantAll) {
            "Allow everything in one tap, or pick them one by one."
        } else {
            "Tap each one to allow it. You can change these later in Settings."
        },
    ) {
        PermissionList(status = diagnostics, actions = platformActions)
        failure?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MacroColors.red)
        }
    }
    StepButtons(
        primary = if (canGrantAll) "Allow all" else "Continue",
        light = MacroColors.green,
        onPrimary = {
            if (canGrantAll) {
                scope.launch {
                    failure = onAutoGrant().exceptionOrNull()?.let { "Couldn't allow everything: ${it.message}" }
                }
            } else {
                onNext()
            }
        },
        secondary = "Continue".takeIf { canGrantAll },
        onSecondary = onNext,
    )
}

@Composable
private fun ColumnScope.SliderModeStep(
    normalSlider: Boolean,
    onNormalSliderChange: (Boolean) -> Unit,
    onFinish: () -> Unit,
) {
    StepRing(
        palette = if (normalSlider) ActionItem.NO_ACTION.palette else ActionItem.AUTO_ROTATE.palette,
        icon = Icons.Rounded.PowerSettingsNew,
        tint = if (normalSlider) MacroColors.textPrimary else MacroColors.green,
        title = if (normalSlider) "Normal Alert Slider" else "Macros are on",
        text = if (normalSlider) {
            "Turn this off to run your macros instead of Ring, Vibrate and Silent."
        } else {
            "You can switch back any time on the main screen."
        },
    ) {
        MacroSwitch(checked = normalSlider, onCheckedChange = onNormalSliderChange)
    }
    StepButtons(primary = "Done", light = MacroColors.green, onPrimary = onFinish)
}

@Composable
private fun ColumnScope.StepRing(
    palette: RingPalette,
    icon: ImageVector,
    tint: Color,
    title: String,
    text: String,
    control: @Composable () -> Unit = {},
) {
    ActionRing(
        palette = palette,
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 30.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(60.dp))
            Spacer(Modifier.height(20.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MacroColors.textPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MacroColors.textSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(14.dp))
            control()
        }
    }
}

@Composable
private fun ColumnScope.ScrollingStep(
    title: String,
    text: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(title, style = MaterialTheme.typography.headlineMedium, color = MacroColors.textPrimary)
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MacroColors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
        )
        content()
    }
}

@Composable
private fun StepButtons(
    primary: String,
    light: Color,
    onPrimary: () -> Unit,
    secondary: String? = null,
    onSecondary: () -> Unit = {},
) {
    GlassButton(text = primary, light = light, onClick = onPrimary)
    // The space is always reserved so the main button never moves between steps.
    Box(modifier = Modifier.height(52.dp), contentAlignment = Alignment.Center) {
        if (secondary != null) {
            Text(
                text = secondary,
                style = MaterialTheme.typography.labelMedium,
                color = MacroColors.textSecondary,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onSecondary)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            )
        }
    }
}

@Composable
private fun StepDots(current: Int, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(STEP_COUNT) { index ->
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(
                        color = if (index == current) MacroColors.textPrimary else MacroColors.controlSelected,
                        shape = CircleShape,
                    ),
            )
        }
    }
}
