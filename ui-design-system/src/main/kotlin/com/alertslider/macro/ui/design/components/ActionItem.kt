package com.alertslider.macro.ui.design.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.alertslider.macro.model.SliderAction
import com.alertslider.macro.model.SystemToggleType

/** Every choice in the icon row, in display order. */
enum class ActionItem(
    val title: String,
    val icon: ImageVector,
    val iconTint: Color,
    val palette: RingPalette,
    val needsShizuku: Boolean = false,
) {
    VOICE_RECORDING(
        title = "Voice Recording",
        icon = Icons.Rounded.Mic,
        iconTint = Color(0xFFEF4B3E),
        palette = RingPalette.of(Color(0xFFEA4A3C), Color(0xFF954534)),
    ),
    TORCH(
        title = "Torch",
        icon = Icons.Rounded.FlashlightOn,
        iconTint = Color(0xFFFFDB94),
        palette = RingPalette.of(Color(0xFFDCD08F), Color(0xFF8E8D80)),
    ),
    DO_NOT_DISTURB(
        title = "Do Not Disturb",
        icon = Icons.Rounded.Bedtime,
        iconTint = Color(0xFF8E86FF),
        palette = RingPalette.of(Color(0xFF7A70F2), Color(0xFF4F4A92)),
    ),
    WIFI(
        title = "Wi-Fi",
        icon = Icons.Rounded.Wifi,
        iconTint = Color(0xFF3D8BFF),
        palette = RingPalette.of(Color(0xFF3B82F6), Color(0xFF34568F)),
        needsShizuku = true,
    ),
    BLUETOOTH(
        title = "Bluetooth",
        icon = Icons.Rounded.Bluetooth,
        iconTint = Color(0xFF63BDEB),
        palette = RingPalette.of(Color(0xFF6CBCE2), Color(0xFF66808C)),
        needsShizuku = true,
    ),
    AUTO_ROTATE(
        title = "Auto-rotate",
        icon = Icons.Rounded.ScreenRotation,
        iconTint = Color(0xFF4FD67E),
        palette = RingPalette.of(Color(0xFF45C774), Color(0xFF3C7350)),
    ),
    OPEN_APP(
        title = "Open App",
        icon = Icons.Rounded.Apps,
        iconTint = Color(0xFFF58A25),
        palette = RingPalette.of(Color(0xFFE0A02E), Color(0xFFA66C37)),
    ),
    APP_SHORTCUT(
        title = "App Shortcut",
        icon = Icons.Rounded.Bolt,
        iconTint = Color(0xFFC08BFF),
        palette = RingPalette.of(Color(0xFFB277F5), Color(0xFF6D4C92)),
        needsShizuku = true,
    ),
    NO_ACTION(
        title = "No action",
        icon = Icons.Rounded.Block,
        iconTint = Color(0xFFF2F2F2),
        palette = RingPalette.of(Color(0xFF747474), Color(0xFF484848), glow = 0f),
    ),
    ;

    companion object {
        fun of(action: SliderAction): ActionItem = when (action) {
            SliderAction.None -> NO_ACTION
            is SliderAction.VoiceRecording -> VOICE_RECORDING
            is SliderAction.LaunchApp -> OPEN_APP
            is SliderAction.LaunchShortcut -> APP_SHORTCUT
            is SliderAction.SystemToggle -> when (action.toggleType) {
                SystemToggleType.FLASHLIGHT -> TORCH
                SystemToggleType.DND -> DO_NOT_DISTURB
                SystemToggleType.WIFI -> WIFI
                SystemToggleType.BLUETOOTH -> BLUETOOTH
                SystemToggleType.AUTO_ROTATION -> AUTO_ROTATE
            }
        }
    }
}
