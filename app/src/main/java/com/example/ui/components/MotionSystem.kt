package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

val LocalReducedMotion = compositionLocalOf { false }

/** 1. HAMBURGER TO X: Smooth 3-bar to X animated navigation toggle */
@Composable
fun HamburgerToXButton(
    isOpen: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduced = LocalReducedMotion.current
    val progress by animateFloatAsState(
        targetValue = if (isOpen) 1f else 0f,
        animationSpec = if (reduced) tween(0) else spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.72f),
        label = "hamburger_to_x"
    )
    IconButton(
        onClick = onClick,
        modifier = modifier.testTag("hamburger_toggle_button")
    ) {
        Box(modifier = Modifier.size(22.dp), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height(2.dp)
                    .graphicsLayer {
                        translationY = (-6f + 6f * progress).dp.toPx()
                        rotationZ = 45f * progress
                    }
                    .clip(RoundedCornerShape(1.dp))
                    .background(MaterialTheme.colorScheme.onSurface)
            )
            Box(
                modifier = Modifier
                    .width((20f * (1f - progress * 0.85f)).dp)
                    .height(2.dp)
                    .graphicsLayer { alpha = 1f - progress }
                    .clip(RoundedCornerShape(1.dp))
                    .background(MaterialTheme.colorScheme.onSurface)
            )
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height(2.dp)
                    .graphicsLayer {
                        translationY = (6f - 6f * progress).dp.toPx()
                        rotationZ = -45f * progress
                    }
                    .clip(RoundedCornerShape(1.dp))
                    .background(MaterialTheme.colorScheme.onSurface)
            )
        }
    }
}

/** 2. BUBBLE TO BAR: Active nav indicator morphs from compact bubble into wide active bar */
@Composable
fun BubbleToBarIndicator(
    active: Boolean,
    color: Color = MaterialTheme.colorScheme.secondary,
    modifier: Modifier = Modifier
) {
    val reduced = LocalReducedMotion.current
    val width by animateDpAsState(
        targetValue = if (active) 28.dp else 6.dp,
        animationSpec = if (reduced) tween(0) else spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
        label = "bubble_bar_w"
    )
    val height by animateDpAsState(
        targetValue = if (active) 3.5.dp else 6.dp,
        animationSpec = if (reduced) tween(0) else spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "bubble_bar_h"
    )
    val alpha by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(if (reduced) 0 else 160),
        label = "bubble_bar_alpha"
    )
    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .graphicsLayer { this.alpha = alpha }
            .clip(RoundedCornerShape(50))
            .background(color)
    )
}

/** 12. BOUNCY TAB ICON: Subtle spring scale bounce when tab becomes active */
@Composable
fun BouncyTabIcon(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    tint: Color,
    size: Dp = 22.dp
) {
    val reduced = LocalReducedMotion.current
    val bounce = remember { Animatable(1f) }
    LaunchedEffect(active, reduced) {
        if (active && !reduced) {
            bounce.snapTo(0.84f)
            bounce.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow)
            )
        } else {
            bounce.snapTo(1f)
        }
    }
    Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = tint,
        modifier = Modifier
            .size(size)
            .scale(bounce.value)
    )
}

/** 13. SIDE RAIL MARKER: Gliding vertical marker indicating active navigation item */
@Composable
fun SideRailMarker(
    activeIndex: Int,
    itemHeight: Dp = 52.dp,
    modifier: Modifier = Modifier
) {
    val reduced = LocalReducedMotion.current
    val offsetY by animateDpAsState(
        targetValue = itemHeight * activeIndex + 12.dp,
        animationSpec = if (reduced) tween(0) else spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "side_rail_marker"
    )
    Box(
        modifier = modifier
            .offset(y = offsetY)
            .width(3.5.dp)
            .height(28.dp)
            .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
            .background(MaterialTheme.colorScheme.secondary)
    )
}

/** 4. RADIAL MENU: Circular arc fanning quick action buttons outward from FAB */
data class RadialAction(
    val label: String,
    val icon: ImageVector,
    val color: Color,
    val onClick: () -> Unit
)

@Composable
fun RadialQuickMenu(
    actions: List<RadialAction>,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduced = LocalReducedMotion.current
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 45f else 0f,
        animationSpec = if (reduced) tween(0) else spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "radial_fab_rot"
    )
    Box(modifier = modifier, contentAlignment = Alignment.BottomEnd) {
        actions.forEachIndexed { idx, action ->
            val progress by animateFloatAsState(
                targetValue = if (expanded) 1f else 0f,
                animationSpec = if (reduced) tween(0) else spring(
                    dampingRatio = 0.68f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "radial_item_$idx"
            )
            if (progress > 0.02f) {
                val count = actions.size.coerceAtLeast(2)
                val angleDeg = 180.0 - (idx.toDouble() / (count - 1).coerceAtLeast(1)) * 90.0
                val rad = angleDeg * PI / 180.0
                val radiusPx = 104.dp
                val xDp = (cos(rad) * radiusPx.value * progress).dp
                val yDp = (-sin(rad) * radiusPx.value * progress).dp
                Row(
                    modifier = Modifier
                        .offset(x = xDp, y = yDp)
                        .graphicsLayer {
                            alpha = progress
                            scaleX = 0.6f + 0.4f * progress
                            scaleY = 0.6f + 0.4f * progress
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = {
                            onToggle()
                            action.onClick()
                        },
                        shape = CircleShape,
                        color = action.color,
                        shadowElevation = 4.dp,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Box(
                            modifier = Modifier.size(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = action.icon,
                                contentDescription = action.label,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
        Surface(
            onClick = onToggle,
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.secondary,
            shadowElevation = 6.dp,
            modifier = Modifier
                .size(56.dp)
                .testTag("radial_menu_fab")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = if (expanded) "Close quick actions" else "Open quick actions",
                    tint = Color.White,
                    modifier = Modifier
                        .size(26.dp)
                        .rotate(rotation)
                )
            }
        }
    }
}

/** 5. CASCADE DROPDOWN: Nested cascading selector with click-outside dismiss */
@Composable
fun CascadeDropdownSelector(
    label: String,
    selectedText: String,
    groups: Map<String, List<String>>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    var activeGroup by remember { mutableStateOf<String?>(null) }

    Box(modifier = modifier) {
        Surface(
            onClick = { expanded = true },
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("cascade_dropdown_${label.lowercase().replace(" ", "_")}")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "$label: $selectedText",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(18.dp)
                        .rotate(if (expanded) 180f else 0f)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = {
                expanded = false
                activeGroup = null
            },
            modifier = Modifier.background(MaterialTheme.colorScheme.surface)
        ) {
            if (activeGroup == null) {
                groups.keys.forEach { groupName ->
                    val items = groups[groupName].orEmpty()
                    DropdownMenuItem(
                        text = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(groupName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                if (items.size > 1) {
                                    Icon(Icons.Rounded.ChevronRight, null, Modifier.size(16.dp))
                                }
                            }
                        },
                        onClick = {
                            if (items.size == 1) {
                                onSelect(items.first())
                                expanded = false
                            } else {
                                activeGroup = groupName
                            }
                        }
                    )
                }
            } else {
                DropdownMenuItem(
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, Modifier.size(16.dp)) },
                    text = { Text("Back to categories", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary) },
                    onClick = { activeGroup = null }
                )
                groups[activeGroup].orEmpty().forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = option,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (option == selectedText) FontWeight.Bold else FontWeight.Normal,
                                color = if (option == selectedText) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                            )
                        },
                        onClick = {
                            onSelect(option)
                            expanded = false
                            activeGroup = null
                        }
                    )
                }
            }
        }
    }
}

/** 6. BREADCRUMB EXPAND: Collapsed breadcrumb segment smoothly reveals parent trail */
@Composable
fun ExpandableBreadcrumb(
    trail: List<String>,
    onNavigateIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember(trail) { mutableStateOf(trail.size <= 2) }
    val reduced = LocalReducedMotion.current
    Row(
        modifier = modifier
            .animateContentSize(if (reduced) tween(0) else spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow))
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!expanded && trail.size > 2) {
            Surface(
                onClick = { expanded = true },
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("breadcrumb_expand_button")
            ) {
                Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = "Expand breadcrumb path",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = trail.last(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        } else {
            trail.forEachIndexed { idx, segment ->
                val isLast = idx == trail.lastIndex
                Text(
                    text = segment,
                    style = if (isLast) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodySmall,
                    color = if (isLast) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(enabled = !isLast) { onNavigateIndex(idx) }
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    maxLines = 1
                )
                if (!isLast) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

/** 7. 3D FLIP CARD: Perspective Y-axis flip with anti-flicker front/back swap */
@Composable
fun FlipCard3D(
    flipped: Boolean,
    onFlip: () -> Unit,
    modifier: Modifier = Modifier,
    front: @Composable () -> Unit,
    back: @Composable () -> Unit
) {
    val reduced = LocalReducedMotion.current
    val rotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = if (reduced) tween(0) else tween(durationMillis = 380, easing = FastOutSlowInEasing),
        label = "flip_card_rot"
    )
    Box(
        modifier = modifier
            .graphicsLayer {
                rotationY = if (reduced) 0f else rotation
                cameraDistance = 12f * density
            }
            .clickable(onClick = onFlip)
    ) {
        if (rotation <= 90f) {
            front()
        } else {
            Box(modifier = Modifier.graphicsLayer { rotationY = if (reduced) 0f else 180f }) {
                back()
            }
        }
    }
}

/** 9. DOCK MAGNIFY BAR: Interactive floating dock scaling nearby icons smoothly */
data class DockItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val active: Boolean,
    val onClick: () -> Unit
)

@Composable
fun DockMagnifyBar(
    items: List<DockItem>,
    modifier: Modifier = Modifier
) {
    val reduced = LocalReducedMotion.current
    var focusedIdx by remember { mutableIntStateOf(-1) }
    val activeIdx = items.indexOfFirst { it.active }
    val highlightIdx = if (focusedIdx >= 0) focusedIdx else activeIdx

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            items.forEachIndexed { idx, item ->
                val dist = if (highlightIdx < 0) 3 else kotlin.math.abs(idx - highlightIdx)
                val targetScale = when {
                    reduced -> 1f
                    dist == 0 -> 1.24f
                    dist == 1 -> 1.1f
                    else -> 0.96f
                }
                val scale by animateFloatAsState(
                    targetValue = targetScale,
                    animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
                    label = "dock_scale_$idx"
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            focusedIdx = idx
                            item.onClick()
                        }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .scale(scale)
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (item.active) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.surfaceVariant
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = if (item.active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/** 10. DRILL-DOWN MENU: Hierarchical animated navigation stack with back transition */
@Composable
fun <T> DrillDownContainer(
    depth: Int,
    stateKey: T,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit
) {
    val reduced = LocalReducedMotion.current
    var prevDepth by remember { mutableIntStateOf(depth) }
    val forward = depth >= prevDepth
    LaunchedEffect(depth) { prevDepth = depth }

    AnimatedContent(
        targetState = stateKey,
        modifier = modifier,
        transitionSpec = {
            if (reduced) {
                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
            } else {
                val enterOffset: (Int) -> Int = { if (forward) it / 4 else -it / 4 }
                val exitOffset: (Int) -> Int = { if (forward) -it / 4 else it / 4 }
                (slideInHorizontally(tween(240), enterOffset) + fadeIn(tween(200))) togetherWith
                    (slideOutHorizontally(tween(220), exitOffset) + fadeOut(tween(180))) using
                    SizeTransform(clip = false)
            }
        },
        label = "drill_down"
    ) { target ->
        content(target)
    }
}

/** 11. WORM PAGINATION: Elastic sliding capsule indicator across page buttons */
@Composable
fun WormPagination(
    currentPage: Int,
    totalPages: Int,
    onPageChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val safeTotal = totalPages.coerceAtLeast(1)
    val safeCurrent = currentPage.coerceIn(0, safeTotal - 1)
    val reduced = LocalReducedMotion.current
    val itemWidth = 48.dp
    val indicatorOffset by animateDpAsState(
        targetValue = itemWidth * safeCurrent,
        animationSpec = if (reduced) tween(0) else spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "worm_pagination_offset"
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                // Elastic active capsule
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(itemWidth)
                        .height(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.secondary)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    repeat(safeTotal) { pageIdx ->
                        val active = pageIdx == safeCurrent
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .width(itemWidth)
                                .height(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onPageChange(pageIdx) }
                                .testTag("pagination_page_${pageIdx + 1}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${pageIdx + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 14. KEBAB POP: Three-dot contextual action menu */
data class ContextAction(
    val label: String,
    val icon: ImageVector,
    val destructive: Boolean = false,
    val onClick: () -> Unit
)

@Composable
fun KebabPopMenu(
    actions: List<ContextAction>,
    modifier: Modifier = Modifier,
    contentDescription: String = "More actions"
) {
    var expanded by remember { mutableStateOf(false) }
    val reduced = LocalReducedMotion.current
    val rot by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = if (reduced) tween(0) else spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "kebab_rot"
    )
    Box(modifier = modifier) {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.testTag("kebab_menu_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(rot)
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(MaterialTheme.colorScheme.surface)
        ) {
            actions.forEach { action ->
                DropdownMenuItem(
                    leadingIcon = {
                        Icon(
                            imageVector = action.icon,
                            contentDescription = null,
                            tint = if (action.destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    text = {
                        Text(
                            text = action.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (action.destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                        )
                    },
                    onClick = {
                        expanded = false
                        action.onClick()
                    }
                )
            }
        }
    }
}

/** 16. CHIP SCROLLER: Horizontally scrollable category filter chips with animated active fill */
@Composable
fun ChipScroller(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val reduced = LocalReducedMotion.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val bg by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                animationSpec = tween(if (reduced) 0 else 180),
                label = "chip_bg"
            )
            val fg by animateColorAsState(
                targetValue = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = tween(if (reduced) 0 else 180),
                label = "chip_fg"
            )
            Surface(
                onClick = { onSelect(option) },
                shape = RoundedCornerShape(10.dp),
                color = bg,
                border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("filter_chip_${option.lowercase().replace(" ", "_")}")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = option,
                        style = MaterialTheme.typography.labelLarge,
                        color = fg,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
