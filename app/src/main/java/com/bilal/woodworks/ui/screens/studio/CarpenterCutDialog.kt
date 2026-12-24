package com.bilal.woodworks.ui.screens.studio

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bilal.woodworks.R
import com.bilal.woodworks.domain.model.*
import com.bilal.woodworks.domain.templates.FreeDesignEngine
import com.bilal.woodworks.domain.units.UnitSystem
import com.bilal.woodworks.ui.components.UnitDimensionInput
import com.bilal.woodworks.ui.components.UnitSelectorRow

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CarpenterCutPlaceDialog(
    primitive: FreePrimitiveType,
    existingParts: List<WoodPart>,
    selectedAnchorPartId: String?,
    activeUnit: UnitSystem,
    onSelectUnit: (UnitSystem) -> Unit,
    onDismiss: () -> Unit,
    onConfirmCutAndPlace: (
        lengthMm: Double,
        widthMm: Double,
        thicknessMm: Double,
        orientation: BoardOrientation,
        joinSide: CarpenterJoinSide,
        anchorPartId: String?
    ) -> Unit
) {
    val tool = studioPrimitiveTools.firstOrNull { it.primitive == primitive }
    val defaults = remember(primitive) { FreeDesignEngine.defaultSpecsForPrimitive(primitive) }

    var lengthMm by remember(primitive) { mutableDoubleStateOf(defaults.lengthMm) }
    var widthMm by remember(primitive) { mutableDoubleStateOf(defaults.widthMm) }
    var thicknessMm by remember(primitive) { mutableDoubleStateOf(defaults.thicknessMm) }
    var orientation by remember(primitive) { mutableStateOf(defaults.orientation) }

    val initialAnchor = remember(existingParts, selectedAnchorPartId) {
        selectedAnchorPartId?.takeIf { id -> existingParts.any { it.id == id } }
            ?: existingParts.lastOrNull()?.id
    }
    var anchorId by remember(primitive) { mutableStateOf(initialAnchor) }
    var joinSide by remember(primitive, existingParts.isNotEmpty()) {
        mutableStateOf(
            if (existingParts.isEmpty()) CarpenterJoinSide.ON_FLOOR
            else if (primitive == FreePrimitiveType.PVC_GOLA || primitive == FreePrimitiveType.PVC_TRIM_STRIP) CarpenterJoinSide.FRONT_FACE
            else if (primitive == FreePrimitiveType.PLYWOOD_SHEET && existingParts.any { it.role == PartRole.SIDE }) CarpenterJoinSide.FIT_INSIDE
            else CarpenterJoinSide.ON_TOP
        )
    }
    var anchorMenuOpen by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = tool?.icon ?: Icons.Default.ContentCut,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = tool?.let { stringResource(it.labelRes) } ?: stringResource(R.string.cut_dialog_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.cut_dialog_title),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Unit Selector
                UnitSelectorRow(selectedUnit = activeUnit, onSelectUnit = onSelectUnit)

                // Step 1: Piece Size (L x W x T)
                Text(
                    text = stringResource(R.string.cut_dialog_step_size),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                UnitDimensionInput(
                    label = stringResource(R.string.dim_length),
                    valueMm = lengthMm,
                    unitSystem = activeUnit,
                    onValueMmChange = { lengthMm = it },
                    testTagPrefix = "cut_len"
                )
                UnitDimensionInput(
                    label = stringResource(R.string.dim_width),
                    valueMm = widthMm,
                    unitSystem = activeUnit,
                    onValueMmChange = { widthMm = it },
                    testTagPrefix = "cut_wid"
                )
                UnitDimensionInput(
                    label = stringResource(R.string.dim_thickness),
                    valueMm = thicknessMm,
                    unitSystem = activeUnit,
                    onValueMmChange = { thicknessMm = it },
                    testTagPrefix = "cut_thk"
                )

                HorizontalDivider()

                // Step 2: Posture (Flat / Stand Side / Stand Front / Rail)
                Text(
                    text = stringResource(R.string.cut_dialog_step_posture),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        Triple(BoardOrientation.FLAT_HORIZONTAL, R.string.posture_flat, Icons.Default.HorizontalSplit),
                        Triple(BoardOrientation.UPRIGHT_SIDE, R.string.posture_stand_side, Icons.Default.ViewSidebar),
                        Triple(BoardOrientation.UPRIGHT_FRONT, R.string.posture_stand_front, Icons.Default.CropPortrait),
                        Triple(BoardOrientation.RAIL_X, R.string.posture_rail, Icons.Default.Straighten)
                    ).forEach { (ori, labelRes, icon) ->
                        FilterChip(
                            selected = orientation == ori,
                            onClick = { orientation = ori },
                            leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(stringResource(labelRes), maxLines = 1, softWrap = false) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }

                HorizontalDivider()

                // Step 3: Where to Place / Join
                Text(
                    text = stringResource(R.string.cut_dialog_step_join),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                if (existingParts.isNotEmpty()) {
                    val anchorPart = existingParts.firstOrNull { it.id == anchorId } ?: existingParts.last()
                    Box {
                        OutlinedButton(
                            onClick = { anchorMenuOpen = true },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "${stringResource(R.string.cut_dialog_join_with)} ${anchorPart.name}",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                        DropdownMenu(expanded = anchorMenuOpen, onDismissRequest = { anchorMenuOpen = false }) {
                            existingParts.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text(p.name) },
                                    onClick = {
                                        anchorId = p.id
                                        anchorMenuOpen = false
                                    }
                                )
                            }
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val options = buildList {
                        add(Triple(CarpenterJoinSide.ON_FLOOR, R.string.join_on_floor, Icons.Default.VerticalAlignBottom))
                        if (existingParts.isNotEmpty()) {
                            add(Triple(CarpenterJoinSide.ON_TOP, R.string.join_on_top, Icons.Default.VerticalAlignTop))
                            add(Triple(CarpenterJoinSide.LEFT_SIDE, R.string.join_left_side, Icons.Default.West))
                            add(Triple(CarpenterJoinSide.RIGHT_SIDE, R.string.join_right_side, Icons.Default.East))
                            add(Triple(CarpenterJoinSide.FRONT_FACE, R.string.join_front_face, Icons.Default.SouthWest))
                            add(Triple(CarpenterJoinSide.BACK_FACE, R.string.join_back_face, Icons.Default.NorthEast))
                            add(Triple(CarpenterJoinSide.FIT_INSIDE, R.string.join_fit_inside, Icons.Default.FitScreen))
                        }
                    }
                    options.forEach { (side, labelRes, icon) ->
                        FilterChip(
                            selected = joinSide == side,
                            onClick = { joinSide = side },
                            leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(stringResource(labelRes), maxLines = 1, softWrap = false) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("cut_join_${side.name.lowercase()}")
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirmCutAndPlace(
                        lengthMm.coerceAtLeast(10.0),
                        widthMm.coerceAtLeast(10.0),
                        thicknessMm.coerceAtLeast(2.0),
                        orientation,
                        joinSide,
                        anchorId
                    )
                },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("cut_dialog_place_btn")
            ) {
                Icon(Icons.Default.ContentCut, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.cut_dialog_confirm))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
