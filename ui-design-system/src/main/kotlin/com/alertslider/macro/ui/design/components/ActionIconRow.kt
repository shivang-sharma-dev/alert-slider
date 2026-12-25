package com.alertslider.macro.ui.design.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.alertslider.macro.ui.design.MacroColors

private val SLOT_WIDTH = 60.dp
private val ROW_HEIGHT = 56.dp

/**
 * Swipeable row that keeps the selected icon centred. [onSelect] fires as icons pass the centre
 * during a swipe, and when an icon is tapped. It never fires for scrolls started by [selected]
 * changing from outside.
 */
@Composable
fun ActionIconRow(
    selected: ActionItem,
    onSelect: (ActionItem) -> Unit,
    appIconFor: (ActionItem) -> ImageBitmap?,
    modifier: Modifier = Modifier,
) {
    val items = ActionItem.entries
    val pagerState = rememberPagerState(initialPage = selected.ordinal, pageCount = { items.size })
    val currentOnSelect by rememberUpdatedState(onSelect)
    var userScrolling by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState) {
        pagerState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) userScrolling = true
        }
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage to pagerState.isScrollInProgress }
            .collect { (page, scrolling) ->
                if (userScrolling) {
                    currentOnSelect(items[page])
                    if (!scrolling) userScrolling = false
                }
            }
    }
    LaunchedEffect(selected) {
        if (!userScrolling && pagerState.currentPage != selected.ordinal) {
            pagerState.animateScrollToPage(selected.ordinal)
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pagerState,
            pageSize = PageSize.Fixed(SLOT_WIDTH),
            contentPadding = PaddingValues(horizontal = (maxWidth - SLOT_WIDTH) / 2),
            flingBehavior = PagerDefaults.flingBehavior(
                state = pagerState,
                pagerSnapDistance = PagerSnapDistance.atMost(items.size),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(ROW_HEIGHT),
        ) { page ->
            val item = items[page]
            ActionRowIcon(
                item = item,
                appIcon = appIconFor(item),
                isSelected = item == selected,
                onClick = {
                    userScrolling = false
                    onSelect(item)
                },
            )
        }
    }
}

@Composable
private fun ActionRowIcon(
    item: ActionItem,
    appIcon: ImageBitmap?,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val tint by animateColorAsState(
        targetValue = if (isSelected) MacroColors.iconSelected else MacroColors.iconIdle,
        label = "rowIconTint",
    )
    val scale by animateFloatAsState(if (isSelected) 1.15f else 1f, label = "rowIconScale")

    Box(
        modifier = Modifier
            .size(SLOT_WIDTH, ROW_HEIGHT)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .semantics {
                contentDescription = item.title
                this.selected = isSelected
            },
        contentAlignment = Alignment.Center,
    ) {
        if (appIcon != null) {
            Image(
                bitmap = appIcon,
                contentDescription = null,
                modifier = Modifier
                    .scale(scale)
                    .size(27.dp)
                    .alpha(if (isSelected) 1f else 0.55f)
                    .clip(RoundedCornerShape(7.dp)),
            )
        } else {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier
                    .scale(scale)
                    .size(26.dp),
            )
        }
    }
}
