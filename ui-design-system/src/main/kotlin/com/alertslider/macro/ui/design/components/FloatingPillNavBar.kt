package com.alertslider.macro.ui.design.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alertslider.macro.ui.design.ObsidianDark

data class PillNavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

/**
 * Floating dark obsidian pill bottom navigation bar with an expanding pure-white pill
 * for the active tab and a detached circular action button on the right.
 */
@Composable
fun FloatingPillNavBar(
    destinations: List<PillNavDestination>,
    currentRoute: String?,
    onSelectRoute: (String) -> Unit,
    actionIcon: ImageVector,
    actionDescription: String,
    onActionClick: () -> Unit,
    actionEnabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Main floating obsidian pill
        Surface(
            modifier = Modifier
                .weight(1f)
                .height(62.dp),
            shape = CircleShape,
            color = ObsidianDark,
            shadowElevation = 10.dp,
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
                    Surface(
                        modifier = Modifier
                            .height(50.dp)
                            .animateContentSize(animationSpec = spring(stiffness = 500f))
                            .clip(CircleShape)
                            .clickable { onSelectRoute(dest.route) },
                        shape = CircleShape,
                        color = if (selected) Color.White else Color.Transparent,
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = if (selected) 18.dp else 14.dp,
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = dest.icon,
                                contentDescription = dest.label,
                                tint = if (selected) ObsidianDark else Color(0xFFE2E8F0),
                                modifier = Modifier.size(21.dp),
                            )
                            if (selected) {
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    text = dest.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ObsidianDark,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Detached circular obsidian quick-action button
        Surface(
            modifier = Modifier.size(62.dp),
            shape = CircleShape,
            color = if (actionEnabled) ObsidianDark else ObsidianDark.copy(alpha = 0.45f),
            shadowElevation = 10.dp,
            onClick = { if (actionEnabled) onActionClick() },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = actionIcon,
                    contentDescription = actionDescription,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}
