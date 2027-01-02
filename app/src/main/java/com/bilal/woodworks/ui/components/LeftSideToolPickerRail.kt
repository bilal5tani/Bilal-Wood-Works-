package com.bilal.woodworks.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bilal.woodworks.R
import com.bilal.woodworks.ui.theme.GlassVariant
import com.bilal.woodworks.ui.theme.LocalGlassStyle
import com.bilal.woodworks.ui.theme.glassLiveBackdrop
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Pure entry definition for a single tool inside the scrollable left-side picker rail.
 */
data class ViewerToolPickerEntry(
    val id: String,
    val icon: ImageVector,
    val name: String,
    val description: String,
    val category: String,
    val isActive: Boolean,
    val testTag: String,
    val hasDropdown: Boolean = false,
    val isAccent: Boolean = false,
    val onClick: () -> Unit
)

internal const val LEFT_RAIL_AUTO_HIDE_MS = 4500L
internal const val LEFT_RAIL_INFO_HIDE_MS = 2200L

/**
 * Pure opacity/scale falloff helper for the left-side drum tool picker:
 * - Centered focused tool: 100% alpha, full 1.0x scale, flat rotation.
 * - All other tools: clearly faded & inactive, progressively scaled down and tilted.
 */
internal object ToolPickerWheelMath {
    fun alphaForDistance(absOffsetItems: Float): Float = when {
        absOffsetItems <= 0.28f -> 1f
        else -> (0.64f - (absOffsetItems - 0.28f) * 0.13f).coerceIn(0.24f, 0.58f)
    }

    fun scaleForDistance(absOffsetItems: Float): Float =
        (1f - absOffsetItems * 0.095f).coerceIn(0.70f, 1f)

    fun rotationXForOffset(signedOffsetItems: Float): Float =
        (-signedOffsetItems * 14f).coerceIn(-44f, 44f)
}

/**
 * Always-left vertical Scrollable Tool Picker Wheel (Portrait & Landscape):
 * - Symmetric top/bottom padding guarantees **1st tool through last tool** can each scroll
 *   dead-center into the selection lens.
 * - Exactly **1 focused tool is 100% visible & active** inside the center lens; all other
 *   tools above and below are faded, scaled down, and inactive.
 * - Floating glass Info Card aligns right beside the center lens (never under the thumb!)
 *   showing Icon + Category + Name + 1-line description while scrolling or focused.
 * - Auto-hides cleanly after [LEFT_RAIL_AUTO_HIDE_MS] of inactivity (paused while scrolling).
 * - Sleek `</>` tap/swipe toggle handle stays docked on the left edge when collapsed.
 */
@Composable
fun BoxScope.LeftSideToolPickerRail(
    tools: List<ViewerToolPickerEntry>,
    isExpanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    topPadding: Dp = 8.dp,
    bottomSafeMargin: Dp = 68.dp
) {
    val activeInitialIndex = remember(tools.size) {
        tools.indexOfFirst { it.isActive }.coerceAtLeast(0)
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = activeInitialIndex)
    val snapBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val glass = LocalGlassStyle.current

    var interactionNonce by remember { mutableIntStateOf(0) }
    var showInfoCard by remember { mutableStateOf(false) }

    val centerToolIndex by remember {
        derivedStateOf {
            val layout = listState.layoutInfo
            val items = layout.visibleItemsInfo
            if (items.isEmpty() || tools.isEmpty()) 0
            else {
                val viewportCenter = (layout.viewportStartOffset + layout.viewportEndOffset) / 2f
                items.minByOrNull { abs((it.offset + it.size / 2f) - viewportCenter) }
                    ?.index
                    ?.coerceIn(0, tools.lastIndex)
                    ?: 0
            }
        }
    }

    val centeredTool: ViewerToolPickerEntry? = tools.getOrNull(centerToolIndex)

    // When rail is opened via </> toggle, snap right onto the currently active tool & show its card briefly
    LaunchedEffect(isExpanded) {
        if (isExpanded && tools.isNotEmpty()) {
            val activeIdx = tools.indexOfFirst { it.isActive }.coerceAtLeast(0)
            listState.scrollToItem(activeIdx)
            showInfoCard = true
            interactionNonce++
        } else {
            showInfoCard = false
        }
    }

    // Keep floating info card visible & fire crisp haptic ticks as the user spins through tools
    LaunchedEffect(listState, tools.size) {
        var prevIdx = -1
        snapshotFlow { listState.isScrollInProgress to centerToolIndex }
            .distinctUntilChanged()
            .collect { (scrolling, idx) ->
                if (scrolling && tools.isNotEmpty()) {
                    showInfoCard = true
                    interactionNonce++
                    if (prevIdx != -1 && prevIdx != idx) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    prevIdx = idx
                }
            }
    }

    // Auto-hide the floating info card shortly after scrolling/tapping stops
    LaunchedEffect(showInfoCard, listState.isScrollInProgress, interactionNonce, isExpanded) {
        if (!isExpanded) {
            showInfoCard = false
            return@LaunchedEffect
        }
        if (showInfoCard && !listState.isScrollInProgress) {
            delay(LEFT_RAIL_INFO_HIDE_MS)
            showInfoCard = false
        }
    }

    // Auto-hide the left rail after idle time (paused while scrolling)
    LaunchedEffect(isExpanded, listState.isScrollInProgress, interactionNonce) {
        if (isExpanded && !listState.isScrollInProgress) {
            delay(LEFT_RAIL_AUTO_HIDE_MS)
            onExpandedChange(false)
        }
    }

    val railShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)
    val handleShape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp)

    BoxWithConstraints(
        modifier = modifier
            .align(Alignment.TopStart)
            .padding(top = topPadding, bottom = bottomSafeMargin)
            .fillMaxHeight()
    ) {
        // Bigger, easier-to-scroll 7-row wheel (3 grayed above + 1 active center + 3 grayed below).
        // Gracefully steps down on compact viewports while keeping at least 2 grayed tools per side.
        val availH = maxHeight
        val (itemHeight, visibleRows) = when {
            availH >= 364.dp -> 52.dp to 7 // 364.dp tall (3 grayed above + 1 center + 3 grayed below)
            availH >= 322.dp -> 46.dp to 7 // 322.dp tall (still 3 grayed per side!)
            availH >= 280.dp -> 40.dp to 7 // 280.dp tall (still 3 grayed per side!)
            availH >= 230.dp -> 46.dp to 5 // 230.dp tall (2 grayed per side)
            else -> 38.dp to 5             // 190.dp tall on tiny panes (still 2 grayed per side)
        }
        val railHeight = itemHeight * visibleRows
        val centerPadding = itemHeight * ((visibleRows - 1) / 2) // 1st & last tools center perfectly!
        val railWidth = 78.dp
        val handleWidth = 28.dp
        val handleHeight = 72.dp

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.TopStart)
                .height(railHeight)
        ) {
            // Collapsible left cylindrical tool picker wheel; expands/shrinks from left edge so the
            // attached < / > pull-tab stays fused to the tray edge throughout the entire animation.
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandHorizontally(
                    expandFrom = Alignment.Start,
                    animationSpec = ExpressiveMotion.spatialSpring()
                ) + fadeIn(animationSpec = ExpressiveMotion.effectsSpring()),
                exit = shrinkHorizontally(
                    shrinkTowards = Alignment.Start,
                    animationSpec = ExpressiveMotion.spatialSpring()
                ) + fadeOut(animationSpec = ExpressiveMotion.effectsSpring())
            ) {
                Surface(
                    color = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shape = railShape,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    border = null,
                    modifier = Modifier
                        .width(railWidth)
                        .height(railHeight)
                        .glassLiveBackdrop(shape = railShape, variant = GlassVariant.OVERLAY, elevationOverride = 6.dp)
                        .testTag("viewer_top_tools_tray")
                ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    // Fixed M3 Expressive Center Selection Lens (100% active focus slot)
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 5.dp)
                            .fillMaxWidth()
                            .height(itemHeight)
                            .clip(RoundedCornerShape(15.dp))
                            .background(
                                if (centeredTool?.isActive == true) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                                }
                            )
                    ) {
                        // Subtle left/right mechanical drum focus ticks
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = 2.dp)
                                .width(2.5.dp)
                                .height(16.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (centeredTool?.isActive == true) {
                                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                                    } else {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                                    }
                                )
                        )
                    }

                    // Full-range snapping wheel: 1st tool through last tool BOTH center cleanly!
                    LazyColumn(
                        state = listState,
                        flingBehavior = snapBehavior,
                        contentPadding = PaddingValues(vertical = centerPadding),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(
                            items = tools,
                            key = { _, item -> item.id }
                        ) { index, tool ->
                            val isCentered = index == centerToolIndex
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(itemHeight)
                                    .graphicsLayer {
                                        val layout = listState.layoutInfo
                                        val info = layout.visibleItemsInfo.firstOrNull { it.index == index }
                                        if (info != null) {
                                            val offset = DrumWheelMath.signedItemOffset(
                                                itemOffsetPx = info.offset,
                                                itemSizePx = info.size,
                                                viewportStartOffsetPx = layout.viewportStartOffset,
                                                viewportEndOffsetPx = layout.viewportEndOffset
                                            )
                                            val dist = abs(offset)
                                            val scale = ToolPickerWheelMath.scaleForDistance(dist)
                                            scaleX = scale
                                            scaleY = scale
                                            alpha = ToolPickerWheelMath.alphaForDistance(dist)
                                            rotationX = ToolPickerWheelMath.rotationXForOffset(offset)
                                            cameraDistance = 12f * density.density
                                        } else {
                                            val rough = (index - centerToolIndex).toFloat().coerceIn(-2.5f, 2.5f)
                                            val dist = abs(rough)
                                            val scale = ToolPickerWheelMath.scaleForDistance(dist)
                                            scaleX = scale
                                            scaleY = scale
                                            alpha = ToolPickerWheelMath.alphaForDistance(dist)
                                            rotationX = ToolPickerWheelMath.rotationXForOffset(rough)
                                            cameraDistance = 12f * density.density
                                        }
                                    }
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        interactionNonce++
                                        showInfoCard = true
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (isCentered) {
                                            // Execute centered 100%-focused tool immediately
                                            tool.onClick()
                                        } else {
                                            // Roll faded tool smoothly into the center focus lens
                                            scope.launch {
                                                listState.animateScrollToItem(index)
                                            }
                                        }
                                    }
                                    .testTag(tool.testTag)
                            ) {
                                val iconTint = when {
                                    isCentered && tool.isActive -> MaterialTheme.colorScheme.onPrimary
                                    isCentered && tool.isAccent -> MaterialTheme.colorScheme.primary
                                    isCentered -> MaterialTheme.colorScheme.onPrimaryContainer
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Icon(
                                    imageVector = tool.icon,
                                    contentDescription = tool.name,
                                    tint = iconTint,
                                    modifier = Modifier.size(if (isCentered) 28.dp else 22.dp)
                                )
                                if (tool.hasDropdown && isCentered) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = null,
                                        tint = iconTint,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(end = 6.dp, bottom = 5.dp)
                                            .size(12.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Gentle rim fade masks so all 3 grayed tools on BOTH sides stay clearly visible
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(itemHeight * 0.55f)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(glass.overlayColor.copy(alpha = 0.36f), Color.Transparent)
                                )
                            )
                    )

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(itemHeight * 0.55f)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, glass.overlayColor.copy(alpha = 0.36f))
                                )
                            )
                    )
                }
            }
        }

        // Attached flush pull-tab (< when shown, > when hidden) right on the tray edge (0dp gap)
        var dragAccX by remember { mutableFloatStateOf(0f) }
        val toggleDesc = stringResource(R.string.tray_toggle_tools_cd)
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .width(handleWidth)
                .height(handleHeight)
        ) {
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier
                    .wrapContentWidth(align = Alignment.Start, unbounded = true)
                    .width(48.dp)
                    .height(handleHeight)
                    .pointerInput(isExpanded) {
                        detectHorizontalDragGestures(
                            onDragStart = { dragAccX = 0f },
                            onDragEnd = {
                                if (dragAccX < -24f) {
                                    onExpandedChange(false)
                                } else if (dragAccX > 24f) {
                                    interactionNonce++
                                    onExpandedChange(true)
                                }
                                dragAccX = 0f
                            },
                            onHorizontalDrag = { _, dragAmount -> dragAccX += dragAmount }
                        )
                    }
                    .clip(handleShape)
                    .clickable {
                        val next = !isExpanded
                        if (next) interactionNonce++
                        onExpandedChange(next)
                    }
                    .semantics { contentDescription = toggleDesc }
                    .testTag("viewer_main_tray_toggle")
            ) {
                Surface(
                    color = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shape = handleShape,
                    modifier = Modifier
                        .width(handleWidth)
                        .height(handleHeight)
                        .glassLiveBackdrop(
                            shape = handleShape,
                            variant = GlassVariant.OVERLAY,
                            elevationOverride = 6.dp
                        )
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        if (isExpanded) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .width(1.dp)
                                    .height(42.dp)
                                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            )
                        }
                        Icon(
                            imageVector = if (isExpanded) {
                                Icons.Default.ChevronLeft
                            } else {
                                Icons.Default.ChevronRight
                            },
                            contentDescription = null,
                            tint = if (isExpanded) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }

        // Floating Tool Info Card aligned straight with the CENTER 100%-visible selected tool!
        androidx.compose.animation.AnimatedVisibility(
            visible = isExpanded && showInfoCard && centeredTool != null,
            enter = slideInHorizontally(
                initialOffsetX = { -it / 3 },
                animationSpec = ExpressiveMotion.spatialSpring()
            ) + fadeIn(animationSpec = ExpressiveMotion.effectsSpring()),
            exit = slideOutHorizontally(
                targetOffsetX = { -it / 3 },
                animationSpec = ExpressiveMotion.effectsSpring()
            ) + fadeOut(animationSpec = ExpressiveMotion.effectsSpring()),
            modifier = Modifier.padding(start = 6.dp)
        ) {
            if (centeredTool != null) {
                FloatingToolInfoCard(
                    entry = centeredTool,
                    positionLabel = "${centerToolIndex + 1}/${tools.size}",
                    onTap = {
                        interactionNonce++
                        centeredTool.onClick()
                    }
                )
            }
        }
        }
    }
}

@Composable
private fun FloatingToolInfoCard(
    entry: ViewerToolPickerEntry,
    positionLabel: String,
    onTap: () -> Unit
) {
    val cardShape = RoundedCornerShape(18.dp)
    Surface(
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = cardShape,
        border = BorderStroke(
            width = 1.dp,
            color = if (entry.isActive) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            }
        ),
        modifier = Modifier
            .widthIn(min = 184.dp, max = 240.dp)
            .clip(cardShape)
            .clickable(onClick = onTap)
            .glassLiveBackdrop(shape = cardShape, variant = GlassVariant.OVERLAY, elevationOverride = 8.dp)
            .testTag("viewer_tool_info_card")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (entry.isActive) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.primaryContainer
                    )
            ) {
                Icon(
                    imageVector = entry.icon,
                    contentDescription = null,
                    tint = if (entry.isActive) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    },
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = entry.category.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                    Text(
                        text = positionLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        maxLines = 1
                    )
                }
                Text(
                    text = entry.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 15.sp
                )
            }
        }
    }
}
