package com.bilal.woodworks.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R

/**
 * Canonical workspace action bar order shared across Pro 3D and Blank Canvas modes:
 * Cost, Cutting, Quote PDF, AR (only if ARCore supported), Snapshot, Assembly, Client View.
 */
enum class WorkspaceAction(
    val labelRes: Int,
    val icon: ImageVector,
    val testTag: String
) {
    COST(R.string.action_bar_cost, Icons.Default.Calculate, "action_bar_cost"),
    CUTTING(R.string.action_bar_cutting, Icons.Default.ContentCut, "action_bar_cutting"),
    QUOTE_PDF(R.string.action_bar_quote_pdf, Icons.Default.PictureAsPdf, "action_bar_quote_pdf"),
    AR(R.string.action_bar_ar, Icons.Default.ViewInAr, "action_bar_ar"),
    SNAPSHOT(R.string.action_bar_snapshot, Icons.Default.CameraAlt, "action_bar_snapshot"),
    ASSEMBLY(R.string.action_bar_assembly, Icons.Default.Build, "action_bar_assembly"),
    CLIENT_VIEW(R.string.action_bar_client_view, Icons.Default.Visibility, "action_bar_client_view")
}

/**
 * Pure Kotlin helper returning the visible [WorkspaceAction] items in strict canonical order.
 */
fun resolveWorkspaceActions(
    isArSupported: Boolean,
    hasSnapshot: Boolean = true,
    hasAssembly: Boolean = true,
    hasClientView: Boolean = true
): List<WorkspaceAction> = WorkspaceAction.entries.filter { action ->
    when (action) {
        WorkspaceAction.AR -> isArSupported
        WorkspaceAction.SNAPSHOT -> hasSnapshot
        WorkspaceAction.ASSEMBLY -> hasAssembly
        WorkspaceAction.CLIENT_VIEW -> hasClientView
        else -> true
    }
}

/**
 * Single shared Actions bar rendered in the exact same order across Editor 3D & Scratch Studio.
 * Every button reserves a minimum 48dp touch target.
 */
@Composable
fun WorkspaceActionsBar(
    isArSupported: Boolean,
    onCostClick: () -> Unit,
    onCuttingClick: () -> Unit,
    onQuotePdfClick: () -> Unit,
    onArClick: (() -> Unit)? = null,
    onSnapshotClick: (() -> Unit)? = null,
    onAssemblyClick: (() -> Unit)? = null,
    onClientViewClick: (() -> Unit)? = null,
    isAssemblyActive: Boolean = false,
    modifier: Modifier = Modifier
) {
    val actions = remember(
        isArSupported,
        onArClick != null,
        onSnapshotClick != null,
        onAssemblyClick != null,
        onClientViewClick != null
    ) {
        resolveWorkspaceActions(
            isArSupported = isArSupported && onArClick != null,
            hasSnapshot = onSnapshotClick != null,
            hasAssembly = onAssemblyClick != null,
            hasClientView = onClientViewClick != null
        )
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("workspace_actions_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            actions.forEach { action ->
                val isSelected = action == WorkspaceAction.ASSEMBLY && isAssemblyActive
                val isPrimaryCta = action == WorkspaceAction.QUOTE_PDF
                FilterChip(
                    selected = isSelected || isPrimaryCta,
                    onClick = {
                        when (action) {
                            WorkspaceAction.COST -> onCostClick()
                            WorkspaceAction.CUTTING -> onCuttingClick()
                            WorkspaceAction.QUOTE_PDF -> onQuotePdfClick()
                            WorkspaceAction.AR -> onArClick?.invoke()
                            WorkspaceAction.SNAPSHOT -> onSnapshotClick?.invoke()
                            WorkspaceAction.ASSEMBLY -> onAssemblyClick?.invoke()
                            WorkspaceAction.CLIENT_VIEW -> onClientViewClick?.invoke()
                        }
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = action.icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(action.labelRes),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isPrimaryCta || isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    colors = when {
                        isPrimaryCta -> FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                        )
                        isSelected -> FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        else -> FilterChipDefaults.filterChipColors()
                    },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag(action.testTag)
                )
            }
        }
    }
}

/**
 * Extra-rounded 3-dot overflow menu shared by Pro 3D, Free Studio, and Layout modes.
 * Consolidates workspace mode switching (Pro 3D, Free Studio, Layout) and all canonical
 * actions (Cost, Cutting, Quote PDF, AR if supported, Snapshot, Assembly, Client View).
 */
@Composable
fun WorkspaceOverflowMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    activeMode: com.bilal.woodworks.feature.workspace.WorkspaceMode? = null,
    onSwitchMode: ((com.bilal.woodworks.feature.workspace.WorkspaceMode) -> Unit)? = null,
    isArSupported: Boolean,
    onCostClick: () -> Unit,
    onCuttingClick: () -> Unit,
    onQuotePdfClick: () -> Unit,
    onArClick: (() -> Unit)? = null,
    onSnapshotClick: (() -> Unit)? = null,
    onAssemblyClick: (() -> Unit)? = null,
    onClientViewClick: (() -> Unit)? = null,
    isAssemblyActive: Boolean = false,
    extraItems: (@Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit)? = null
) {
    val glass = com.bilal.woodworks.ui.theme.LocalGlassStyle.current
    val actions = remember(
        isArSupported,
        onArClick != null,
        onSnapshotClick != null,
        onAssemblyClick != null,
        onClientViewClick != null,
        onSwitchMode != null
    ) {
        resolveWorkspaceActions(
            isArSupported = isArSupported && onArClick != null,
            hasSnapshot = onSnapshotClick != null,
            hasAssembly = onAssemblyClick != null,
            hasClientView = onClientViewClick != null && onSwitchMode == null
        )
    }

    androidx.compose.material3.DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(22.dp),
        containerColor = glass.dropdownColor,
        tonalElevation = 6.dp,
        border = glass.borderStroke(0.75.dp, subtle = true),
        modifier = Modifier.testTag("workspace_overflow_menu")
    ) {
        if (onSwitchMode != null) {
            Text(
                text = stringResource(R.string.workspace_menu_modes_label),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
            val modes = listOf(
                Triple(
                    com.bilal.woodworks.feature.workspace.WorkspaceMode.PRO_3D,
                    R.string.workspace_mode_pro_3d,
                    Icons.Default.ViewInAr
                ),
                Triple(
                    com.bilal.woodworks.feature.workspace.WorkspaceMode.BLANK_CANVAS,
                    R.string.workspace_mode_blank_canvas,
                    androidx.compose.material.icons.Icons.Default.Brush
                ),
                Triple(
                    com.bilal.woodworks.feature.workspace.WorkspaceMode.LAYOUT,
                    R.string.workspace_mode_layout,
                    androidx.compose.material.icons.Icons.Default.Dashboard
                ),
                Triple(
                    com.bilal.woodworks.feature.workspace.WorkspaceMode.SIMPLE_STUDIO,
                    R.string.workspace_mode_simple_studio,
                    Icons.Default.Visibility
                )
            )
            modes.forEach { (mode, labelRes, icon) ->
                val isCurrent = activeMode == mode
                androidx.compose.material3.DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(labelRes),
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = if (isCurrent) {
                        {
                            Icon(
                                imageVector = androidx.compose.material.icons.Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else null,
                    onClick = {
                        onDismissRequest()
                        onSwitchMode(mode)
                    },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("workspace_menu_mode_${mode.name.lowercase()}")
                )
            }
            androidx.compose.material3.HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }

        if (extraItems != null) {
            extraItems()
            androidx.compose.material3.HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }

        Text(
            text = stringResource(R.string.workspace_menu_actions_label),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
        )

        actions.forEach { action ->
            val isSelected = action == WorkspaceAction.ASSEMBLY && isAssemblyActive
            val isPrimaryCta = action == WorkspaceAction.QUOTE_PDF
            androidx.compose.material3.DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(action.labelRes),
                        fontWeight = if (isPrimaryCta || isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = when {
                            isPrimaryCta || isSelected -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = action.icon,
                        contentDescription = null,
                        tint = when {
                            isPrimaryCta || isSelected -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                },
                trailingIcon = if (isSelected) {
                    {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else null,
                onClick = {
                    onDismissRequest()
                    when (action) {
                        WorkspaceAction.COST -> onCostClick()
                        WorkspaceAction.CUTTING -> onCuttingClick()
                        WorkspaceAction.QUOTE_PDF -> onQuotePdfClick()
                        WorkspaceAction.AR -> onArClick?.invoke()
                        WorkspaceAction.SNAPSHOT -> onSnapshotClick?.invoke()
                        WorkspaceAction.ASSEMBLY -> onAssemblyClick?.invoke()
                        WorkspaceAction.CLIENT_VIEW -> onClientViewClick?.invoke()
                    }
                },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("workspace_menu_${action.testTag}")
            )
        }
    }
}

