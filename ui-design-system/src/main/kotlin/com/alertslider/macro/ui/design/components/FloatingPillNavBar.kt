package com.alertslider.macro.ui.design.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alertslider.macro.ui.design.IosLabelPrimary
import com.alertslider.macro.ui.design.IosLabelSecondary
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

data class PillNavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

/**
 * Apple iOS Liquid Glass dark floating pill bottom navigation bar with dynamic backdrop blur.
 */
@Composable
fun FloatingGlassPillNavBar(
    destinations: List<PillNavDestination>,
    currentRoute: String?,
    hazeState: HazeState,
    onSelectRoute: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val glassStyle = HazeStyle(
        backgroundColor = Color(0xFF1C1C1E),
        tint = HazeTint(color = Color(0xFF1C1C1E).copy(alpha = 0.70f)),
        blurRadius = 28.dp,
        noiseFactor = 0.02f,
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .clip(CircleShape)
                .hazeEffect(state = hazeState, style = glassStyle)
                .border(
                    width = 0.75.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.18f),
                            Color.White.copy(alpha = 0.05f),
                        ),
                    ),
                    shape = CircleShape,
                ),
            shape = CircleShape,
            color = Color.Transparent,
            shadowElevation = 12.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                destinations.forEach { dest ->
                    val selected = dest.route == currentRoute
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) {
                            Color.White.copy(alpha = 0.13f)
                        } else {
                            Color.Transparent
                        },
                        label = "glassTabBg",
                    )

                    Surface(
                        modifier = Modifier
                            .height(48.dp)
                            .animateContentSize(animationSpec = spring(stiffness = 480f))
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { onSelectRoute(dest.route) },
                        shape = CircleShape,
                        color = pillColor,
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = if (selected) 18.dp else 18.dp,
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = dest.icon,
                                contentDescription = dest.label,
                                tint = if (selected) IosLabelPrimary else IosLabelSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                            if (selected) {
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    text = dest.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = IosLabelPrimary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
