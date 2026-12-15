package com.alertslider.macro.ui.design.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alertslider.macro.ui.design.StudioTheme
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
 * Crisp Studio Glass pill bottom navigation bar with clean Light/Dark contrast
 * and zero muddy edge tinting.
 */
@Composable
fun FloatingPillNavBar(
    destinations: List<PillNavDestination>,
    currentRoute: String?,
    hazeState: HazeState,
    onSelectRoute: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = StudioTheme.colors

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
                .height(64.dp),
            shape = CircleShape,
            color = colors.navBg.copy(alpha = if (colors.isDark) 0.90f else 0.96f),
            shadowElevation = if (colors.isDark) 14.dp else 10.dp,
            border = BorderStroke(1.dp, colors.navBorder),
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .hazeEffect(
                        state = hazeState,
                        style = HazeStyle(
                            backgroundColor = colors.navBg.copy(alpha = 0.85f),
                            tint = HazeTint(colors.navBg.copy(alpha = 0.80f)),
                            blurRadius = 20.dp,
                        ),
                    ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    destinations.forEach { dest ->
                        val selected = currentRoute == dest.route
                        val itemBg by animateColorAsState(
                            targetValue = if (selected) colors.navActivePill else Color.Transparent,
                            animationSpec = spring(stiffness = 460f),
                            label = "navPillBg",
                        )
                        val contentColor by animateColorAsState(
                            targetValue = if (selected) colors.inkPrimary else colors.inkTertiary,
                            animationSpec = spring(stiffness = 460f),
                            label = "navPillInk",
                        )

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { onSelectRoute(dest.route) },
                            shape = CircleShape,
                            color = itemBg,
                        ) {
                            Column(
                                modifier = Modifier.fillMaxHeight(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = dest.icon,
                                    contentDescription = dest.label,
                                    tint = contentColor,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = dest.label,
                                    color = contentColor,
                                    fontSize = 11.sp,
                                    lineHeight = 13.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
