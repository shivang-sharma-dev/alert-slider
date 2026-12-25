package com.alertslider.macro.ui.design.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.alertslider.macro.model.SliderPosition
import com.alertslider.macro.ui.design.MacroColors

private val SEGMENT_WIDTH = 84.dp

/**
 * Top / Middle / Bottom switch. [selected] is the position being shown, and a small dot marks
 * [hardwarePosition], where the physical slider rests. Pass null when that is unknown.
 */
@Composable
fun PositionSwitch(
    selected: SliderPosition,
    hardwarePosition: SliderPosition?,
    dotColor: Color,
    onSelect: (SliderPosition) -> Unit,
    modifier: Modifier = Modifier,
) {
    val thumbOffset by animateDpAsState(
        targetValue = SEGMENT_WIDTH * selected.ordinal,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
        label = "positionThumb",
    )
    Box(
        modifier = modifier
            .background(MacroColors.card, CircleShape)
            .border(1.dp, MacroColors.cardBorder, CircleShape)
            .padding(3.dp)
            .size(SEGMENT_WIDTH * SliderPosition.entries.size, 34.dp),
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(SEGMENT_WIDTH)
                .fillMaxHeight()
                .background(MacroColors.controlSelected, CircleShape),
        )
        Row {
            SliderPosition.entries.forEach { position ->
                val isSelected = position == selected
                val isHere = position == hardwarePosition
                Row(
                    modifier = Modifier
                        .width(SEGMENT_WIDTH)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                        ) { onSelect(position) }
                        .semantics {
                            this.selected = isSelected
                            if (isHere) stateDescription = "Slider is here"
                        },
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isHere) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(dotColor, CircleShape),
                        )
                    }
                    Text(
                        text = position.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) MacroColors.textPrimary else MacroColors.textDim,
                    )
                }
            }
        }
    }
}
