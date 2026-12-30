package com.bilal.woodworks.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bilal.woodworks.R
import com.bilal.woodworks.core.joinery.JointFilterLogic
import com.bilal.woodworks.domain.calc.FrameChoolJoint
import com.bilal.woodworks.domain.calc.FrameJoineryEngine
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.JointGroup
import com.bilal.woodworks.domain.model.JointType
import com.bilal.woodworks.domain.model.JoineryConnectMode
import com.bilal.woodworks.domain.units.UnitConverter
import com.bilal.woodworks.domain.units.UnitSystem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JointsWorkbenchFullScreenDialog(
    design: DesignModel,
    selectedPartIds: Set<String>,
    activeUnit: UnitSystem,
    joineryConnectMode: JoineryConnectMode,
    defaultJointType: JointType? = null,
    contactToleranceMm: Double = FrameJoineryEngine.DEFAULT_CONTACT_TOLERANCE_MM,
    onEditJoint: (FrameChoolJoint) -> Unit,
    onSwapJoint: (tenonPartId: String, mortisePartId: String) -> Unit,
    onSetPlainButt: (partIdA: String, partIdB: String) -> Unit,
    onFocusJoint3D: (FrameChoolJoint) -> Unit,
    onConnectAllTouching: () -> Unit,
    onDismiss: () -> Unit
) {
    val isCustomSpec = design.spec is com.bilal.woodworks.domain.model.ProductSpec.CustomSpec
    val allJoints = remember(
        design.parts,
        design.choolJointAssignments,
        isCustomSpec,
        joineryConnectMode,
        defaultJointType,
        contactToleranceMm
    ) {
        FrameJoineryEngine.extractFrameJoints(design, joineryConnectMode, defaultJointType, contactToleranceMm)
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf<JointGroup?>(null) }
    var highlightedJointId by remember { mutableStateOf<String?>(null) }

    val availableGroups = remember(allJoints) {
        JointFilterLogic.availableGroupsInJoints(allJoints)
    }
    val filteredJoints = remember(allJoints, searchQuery, selectedGroup) {
        JointFilterLogic.filterJointsForSheet(
            joints = allJoints,
            searchQuery = searchQuery,
            selectedGroup = selectedGroup
        )
    }
    val jointNumberMap = remember(allJoints) {
        allJoints.mapIndexed { idx, j -> j.id to (idx + 1) }.toMap()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = stringResource(R.string.joinery_workbench_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.joinery_workbench_subtitle, design.parts.size, allJoints.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("joints_workbench_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.action_close)
                            )
                        }
                    },
                    actions = {
                        FilledTonalButton(
                            onClick = onConnectAllTouching,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .height(36.dp)
                                .testTag("joints_workbench_connect_all_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Link,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.joinery_connect_all_short),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .testTag("joints_workbench_fullscreen_dialog")
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                val isWide = maxWidth >= 700.dp

                val blueprintPane: @Composable (Modifier) -> Unit = { paneMod ->
                    JoineryBlueprint2D(
                        parts = design.parts,
                        selectedPartIds = selectedPartIds,
                        joints = allJoints,
                        activeUnit = activeUnit,
                        selectedJointId = highlightedJointId,
                        onJointTap = { joint ->
                            highlightedJointId = joint.id
                            onEditJoint(joint)
                        },
                        enableZoomPan = true,
                        canvasHeight = if (isWide) 360.dp else 230.dp,
                        modifier = paneMod
                    )
                }

                val listPane: @Composable (Modifier) -> Unit = { paneMod ->
                    Column(
                        modifier = paneMod,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.joint_picker_search_hint),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = stringResource(android.R.string.cancel)
                                        )
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("joints_workbench_search_input")
                        )

                        if (availableGroups.size > 1) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = selectedGroup == null,
                                    onClick = { selectedGroup = null },
                                    label = {
                                        Text(
                                            stringResource(R.string.joinery_filter_all),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    modifier = Modifier.height(32.dp)
                                )
                                availableGroups.forEach { grp ->
                                    FilterChip(
                                        selected = selectedGroup == grp,
                                        onClick = { selectedGroup = if (selectedGroup == grp) null else grp },
                                        label = {
                                            Text(
                                                jointGroupLabel(grp),
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1
                                            )
                                        },
                                        modifier = Modifier.height(32.dp)
                                    )
                                }
                            }
                        }

                        if (filteredJoints.isEmpty()) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            ) {
                                Text(
                                    text = stringResource(R.string.joinery_blueprint_no_joints),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(bottom = 16.dp)
                            ) {
                                itemsIndexed(filteredJoints, key = { _, j -> j.id }) { _, joint ->
                                    val num = jointNumberMap[joint.id] ?: 0
                                    val isHighlighted = highlightedJointId == joint.id
                                    WorkbenchJointCard(
                                        number = num,
                                        joint = joint,
                                        activeUnit = activeUnit,
                                        isHighlighted = isHighlighted,
                                        onSelect = { highlightedJointId = joint.id },
                                        onEdit = {
                                            highlightedJointId = joint.id
                                            onEditJoint(joint)
                                        },
                                        onSwap = { onSwapJoint(joint.tenonPartId, joint.mortisePartId) },
                                        onPlainButt = { onSetPlainButt(joint.tenonPartId, joint.mortisePartId) },
                                        onFocus3D = {
                                            onFocusJoint3D(joint)
                                            onDismiss()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        blueprintPane(Modifier.weight(1.1f).fillMaxHeight())
                        listPane(Modifier.weight(1f).fillMaxHeight())
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        blueprintPane(Modifier.fillMaxWidth())
                        listPane(Modifier.fillMaxWidth().weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkbenchJointCard(
    number: Int,
    joint: FrameChoolJoint,
    activeUnit: UnitSystem,
    isHighlighted: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onSwap: () -> Unit,
    onPlainButt: () -> Unit,
    onFocus3D: () -> Unit
) {
    val badgeColor = if (isHighlighted) Color(0xFFEA580C) else Color(0xFFD97706)
    val depthStr = UnitConverter.format(joint.tenonDepthMm, activeUnit)
    val wStr = UnitConverter.format(joint.tenonWidthMm, activeUnit)
    val tStr = UnitConverter.format(joint.tenonThicknessMm, activeUnit)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isHighlighted) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (isHighlighted) 1.5.dp else 1.dp,
            color = if (isHighlighted) badgeColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .testTag("workbench_joint_card_$number")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = badgeColor,
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = "J$number",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${joint.tenonPartName} → ${joint.mortisePartName}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${woodJointLabel(joint.jointType)} • ${stringResource(R.string.joinery_dims_summary, depthStr, wStr, tStr)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onEdit,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.chool_setup_btn), style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = onSwap,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                ) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.chool_swap_btn), style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = onPlainButt,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                ) {
                    Text(woodJointLabel(JointType.BUTT), style = MaterialTheme.typography.labelSmall)
                }
                TextButton(
                    onClick = onFocus3D,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                ) {
                    Icon(Icons.Default.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.joinery_focus_3d_btn), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
