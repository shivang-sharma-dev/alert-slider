package com.alertslider.macro.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alertslider.macro.model.DiagnosticStatus
import com.alertslider.macro.model.EngineLiveState
import com.alertslider.macro.model.RecordingState
import com.alertslider.macro.model.RecordingTriggerMode
import com.alertslider.macro.model.ShizukuStatus
import com.alertslider.macro.model.SliderAction
import com.alertslider.macro.model.SliderConfiguration
import com.alertslider.macro.model.SliderPosition
import com.alertslider.macro.model.SlotConfig
import com.alertslider.macro.model.SystemToggleType
import com.alertslider.macro.ui.design.StudioTheme
import com.alertslider.macro.ui.design.components.HorizontalHardwareRail
import com.alertslider.macro.ui.design.components.RecordingActiveBanner
import com.alertslider.macro.ui.design.components.StudioActionAccent
import com.alertslider.macro.ui.design.components.StudioChoiceChip
import com.alertslider.macro.ui.design.components.StudioSpotlightHeroIcon
import com.alertslider.macro.ui.design.components.StudioStatusPill
import com.alertslider.macro.ui.design.components.StudioSwitch
import com.alertslider.macro.ui.design.components.actionIcon
import com.alertslider.macro.ui.design.components.heroTitle
import com.alertslider.macro.ui.design.components.shortSummary
import com.alertslider.macro.ui.design.components.toggleIcon
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Composable
fun HomeDashboardScreen(
    config: SliderConfiguration,
    liveState: EngineLiveState,
    diagnostics: DiagnosticStatus,
    onToggleService: (Boolean) -> Unit,
    onToggleStockBehavior: (Boolean) -> Unit,
    onUpdateSlot: (SlotConfig) -> Unit,
    onEditSlot: (SliderPosition) -> Unit,
    onOpenPickerForSlot: (position: SliderPosition, shortcutsOnly: Boolean) -> Unit,
    onTestSlot: (SliderPosition) -> Unit,
    onStopRecording: () -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = StudioTheme.colors
    val positions = SliderPosition.entries
    val scope = rememberCoroutineScope()

    val pagerState = rememberPagerState(
        initialPage = positions.indexOf(liveState.currentPosition).coerceIn(0, 2),
        pageCount = { positions.size },
    )

    // Keep horizontal rail + carousel synced when physical hardware slider moves
    LaunchedEffect(liveState.currentPosition) {
        val target = positions.indexOf(liveState.currentPosition).coerceIn(0, 2)
        if (pagerState.currentPage != target) {
            pagerState.animateScrollToPage(target)
        }
    }

    var elapsedSec by remember { mutableLongStateOf(0L) }
    val recState = liveState.recordingState
    LaunchedEffect(recState) {
        if (recState is RecordingState.Recording) {
            while (isActive) {
                elapsedSec = ((System.currentTimeMillis() - recState.startedAtEpochMs) / 1000L)
                    .coerceAtLeast(0L)
                delay(500L)
            }
        } else {
            elapsedSec = 0L
        }
    }

    val selectedPosition = positions[pagerState.currentPage]
    val isReady = diagnostics.shizukuStatus == ShizukuStatus.READY && liveState.isServiceRunning
    val statusDotColor = if (isReady) colors.studioGreen else colors.amber

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = 8.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Top minimal status + master ON/OFF pill bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            StudioStatusPill(
                text = if (isReady) {
                    "Active • ${liveState.currentPosition.nativeRingerLabel}"
                } else {
                    "Setup Needed • ${liveState.currentPosition.nativeRingerLabel}"
                },
                dotColor = statusDotColor,
                isPositive = isReady,
            )

            Surface(
                shape = CircleShape,
                color = colors.card,
                border = BorderStroke(1.dp, colors.border),
                shadowElevation = if (colors.isDark) 0.dp else 1.dp,
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (config.serviceEnabled) "ON" else "OFF",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (config.serviceEnabled) colors.studioGreenText else colors.inkSecondary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    StudioSwitch(
                        checked = config.serviceEnabled,
                        onCheckedChange = onToggleService,
                    )
                }
            }
        }

        if (recState is RecordingState.Recording) {
            RecordingActiveBanner(
                state = recState,
                elapsedSeconds = elapsedSec,
                onStop = onStopRecording,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }

        liveState.lastError?.let { errorMsg ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(16.dp),
                color = colors.onePlusRedBg,
                border = BorderStroke(1.dp, colors.onePlusRed.copy(alpha = 0.35f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = errorMsg,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onePlusRed,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    TextButton(onClick = onClearError) {
                        Text("Dismiss", color = colors.onePlusRed)
                    }
                }
            }
        }

        StockSliderBehaviorRow(
            enabled = config.stockSliderBehaviorEnabled,
            onToggle = onToggleStockBehavior,
            modifier = Modifier.padding(horizontal = 20.dp),
        )

        // Focal Horizontal 3-Position Metallic Hardware Rail
        HorizontalHardwareRail(
            selectedPosition = selectedPosition,
            hardwareLivePosition = liveState.currentPosition,
            isServiceActive = liveState.isServiceRunning,
            onSelectPosition = { pos ->
                val page = positions.indexOf(pos).coerceIn(0, 2)
                scope.launch { pagerState.animateScrollToPage(page) }
            },
            modifier = Modifier.padding(horizontal = 20.dp),
        )

        // Apple Action-Button Style Swipeable Position Carousel
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 20.dp),
            pageSpacing = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) { page ->
            val pos = positions[page]
            val slot = config.slotFor(pos)
            HeroSlotCard(
                slot = slot,
                stockBehaviorEnabled = config.stockSliderBehaviorEnabled,
                isHardwareActive = pos == liveState.currentPosition && liveState.isServiceRunning,
                onUpdateSlot = onUpdateSlot,
                onChangeAction = { onEditSlot(pos) },
                onPickAppOrShortcut = { shortcutsOnly -> onOpenPickerForSlot(pos, shortcutsOnly) },
                onTest = { onTestSlot(pos) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroSlotCard(
    slot: SlotConfig,
    stockBehaviorEnabled: Boolean,
    isHardwareActive: Boolean,
    onUpdateSlot: (SlotConfig) -> Unit,
    onChangeAction: () -> Unit,
    onPickAppOrShortcut: (shortcutsOnly: Boolean) -> Unit,
    onTest: () -> Unit,
) {
    val colors = StudioTheme.colors
    val action = slot.action
    val accentColor = StudioActionAccent(action)

    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(28.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = if (colors.isDark) 0.dp else 3.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
            // Card top row: Position tag + Test trigger
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "${slot.position.displayName.uppercase()} · ${slot.position.nativeRingerLabel.uppercase()}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = colors.inkTertiary,
                    )
                    if (isHardwareActive) {
                        Surface(
                            shape = CircleShape,
                            color = colors.onePlusRedBg,
                            border = BorderStroke(1.dp, colors.onePlusRed.copy(alpha = 0.35f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(colors.onePlusRed),
                                )
                                Text(
                                    text = "LIVE",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onePlusRed,
                                )
                            }
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onTest() },
                    shape = CircleShape,
                    color = colors.surfaceSubtle,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Test ${slot.position.displayName}",
                            tint = colors.inkPrimary,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "Test",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.inkPrimary,
                        )
                    }
                }
            }

            // Centered Studio Spotlight Hero Stage + inline contextual chips
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                StudioSpotlightHeroIcon(
                    icon = action.actionIcon(),
                    accentColor = accentColor,
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = action.heroTitle(),
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.inkPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = action.shortSummary(),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Contextual inline quick-controls right on the Hero card
                when (action) {
                    is SliderAction.VoiceRecording -> {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            StudioChoiceChip(
                                text = "Hold in Slot",
                                selected = action.triggerMode == RecordingTriggerMode.HOLD_IN_POSITION,
                                onClick = {
                                    onUpdateSlot(
                                        slot.copy(
                                            action = SliderAction.VoiceRecording(
                                                RecordingTriggerMode.HOLD_IN_POSITION,
                                            ),
                                        ),
                                    )
                                },
                            )
                            StudioChoiceChip(
                                text = "Toggle",
                                selected = action.triggerMode == RecordingTriggerMode.TOGGLE,
                                onClick = {
                                    onUpdateSlot(
                                        slot.copy(
                                            action = SliderAction.VoiceRecording(
                                                RecordingTriggerMode.TOGGLE,
                                            ),
                                        ),
                                    )
                                },
                            )
                        }
                    }

                    is SliderAction.SystemToggle -> {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SystemToggleType.entries.forEach { toggle ->
                                val shortLabel = when (toggle) {
                                    SystemToggleType.AUTO_ROTATION -> "Rotate"
                                    SystemToggleType.DND -> "DND"
                                    else -> toggle.displayName
                                }
                                StudioChoiceChip(
                                    text = shortLabel,
                                    leadingIcon = toggle.toggleIcon(),
                                    accentColor = colors.actionBlue,
                                    selected = action.toggleType == toggle,
                                    onClick = {
                                        onUpdateSlot(
                                            slot.copy(action = SliderAction.SystemToggle(toggle)),
                                        )
                                    },
                                )
                            }
                        }
                    }

                    is SliderAction.LaunchApp, is SliderAction.LaunchShortcut -> {
                        val shortcutsOnly = action is SliderAction.LaunchShortcut
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onPickAppOrShortcut(shortcutsOnly) },
                            shape = CircleShape,
                            color = colors.surfaceSubtle,
                            border = BorderStroke(1.dp, colors.border),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = if (shortcutsOnly) "Pick Another Shortcut" else "Pick Another App",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.inkPrimary,
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = colors.inkSecondary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }

                    is SliderAction.LaunchDeepLink -> {
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onChangeAction() },
                            shape = CircleShape,
                            color = colors.surfaceSubtle,
                        ) {
                            Text(
                                text = "Edit URI in Action Sheet",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.inkSecondary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }

                    SliderAction.None -> {
                        Text(
                            text = "Optional: tap Configure below to bind a macro",
                            fontSize = 12.sp,
                            color = colors.inkTertiary,
                        )
                    }
                }
            }

            HorizontalDivider(color = colors.divider, thickness = 1.dp)

            Spacer(modifier = Modifier.height(10.dp))

            // What the ringer does in this position (global stock behaviour)
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Ringer",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.inkPrimary,
                )
                Text(
                    text = slotRingerSummary(slot, stockBehaviorEnabled),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Primary Configure Action button
            Button(
                onClick = onChangeAction,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.inkPrimary,
                    contentColor = if (colors.isDark) colors.canvas else Color.White,
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Configure ${slot.position.displayName}",
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }
    }
}

private fun slotRingerSummary(slot: SlotConfig, stockBehaviorEnabled: Boolean): String = when {
    stockBehaviorEnabled -> "Switches to ${slot.position.nativeRingerLabel}, like normal"
    slot.action is SliderAction.None -> "Stays as you set it · nothing happens here"
    else -> "Stays as you set it · only the macro runs"
}

@Composable
private fun StockSliderBehaviorRow(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = StudioTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = if (colors.isDark) 0.dp else 1.dp,
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = "Ring / Vibrate / Silent",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.inkPrimary,
                )
                Text(
                    text = if (enabled) {
                        "On · slider changes modes like normal"
                    } else {
                        "Off · slider only runs your macros"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            StudioSwitch(checked = enabled, onCheckedChange = onToggle)
        }
    }
}
