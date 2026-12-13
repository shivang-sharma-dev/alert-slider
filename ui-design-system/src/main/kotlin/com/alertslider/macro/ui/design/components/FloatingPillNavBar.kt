package com.alertslider.macro.ui.design.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alertslider.macro.ui.design.PhantomLavender
import com.alertslider.macro.ui.design.PhantomLavenderBright
import com.alertslider.macro.ui.design.TextMutedDark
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
 * Unified iOS Liquid Glass floating pill bottom navigation bar with live dynamic backdrop blur.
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
        backgroundColor = Color(0xFF14141B),
        tint = HazeTint(color = Color(0xFF1A1926).copy(alpha = 0.58f)),
        blurRadius = 24.dp,
        noiseFactor = 0.04f,
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(CircleShape)
                .hazeEffect(state = hazeState, style = glassStyle)
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.24f),
                            Color.White.copy(alpha = 0.07f),
                        ),
                    ),
                    shape = CircleShape,
                ),
            shape = CircleShape,
            color = Color.Transparent,
            shadowElevation = 14.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                destinations.forEach { dest ->
                    val selected = dest.route == currentRoute
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) {
                            PhantomLavender.copy(alpha = 0.22f)
                        } else {
                            Color.Transparent
                        },
                        label = "glassTabBg",
                    )

                    Surface(
                        modifier = Modifier
                            .height(50.dp)
                            .animateContentSize(animationSpec = spring(stiffness = 460f))
                            .clip(CircleShape)
                            .clickable { onSelectRoute(dest.route) },
                        shape = CircleShape,
                        color = pillColor,
                        border = if (selected) {
                            BorderStroke(1.dp, PhantomLavender.copy(alpha = 0.48f))
                        } else {
                            null
                        },
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = if (selected) 20.dp else 18.dp,
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = dest.icon,
                                contentDescription = dest.label,
                                tint = if (selected) PhantomLavenderBright else TextMutedDark,
                                modifier = Modifier.size(21.dp),
                            )
                            if (selected) {
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = dest.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PhantomLavenderBright,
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
