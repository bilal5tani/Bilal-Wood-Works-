package com.bilal.woodworks.domain

import com.bilal.woodworks.domain.calc.CostCalculator
import com.bilal.woodworks.domain.calc.CuttingOptimizationResult
import com.bilal.woodworks.domain.calc.HardwareCalculator
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.model.AttachedHardwareCategory
import com.bilal.woodworks.domain.model.HardwareAttachmentEdge
import com.bilal.woodworks.domain.model.HardwareJoineryCatalog
import com.bilal.woodworks.domain.model.HardwareType
import com.bilal.woodworks.domain.model.MaterialCategory
import com.bilal.woodworks.domain.model.PartHardwareAttachment
import com.bilal.woodworks.domain.model.PartRole
import com.bilal.woodworks.domain.model.Vector3Mm
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.templates.DesignTemplateGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HardwareJoineryCatalogTest {

    @Test
    fun catalogCoversHingesDrawerSlidesAndCamLocks() {
        val hinges = HardwareJoineryCatalog.itemsForCategory(AttachedHardwareCategory.HINGE)
        val slides = HardwareJoineryCatalog.itemsForCategory(AttachedHardwareCategory.DRAWER_SLIDE)
        val cams = HardwareJoineryCatalog.itemsForCategory(AttachedHardwareCategory.CAM_LOCK)

        assertTrue(hinges.size >= 4)
        assertTrue(slides.size >= 3)
        assertTrue(cams.size >= 3)
        assertEquals(
            HardwareJoineryCatalog.allItems.size,
            hinges.size + slides.size + cams.size
        )
    }

    @Test
    fun smartEdgeAndQuantityResolveSensiblyForCabinetParts() {
        val tallDoorLeft = WoodPart(
            id = "door_left",
            name = "Left Door",
            role = PartRole.DOOR,
            lengthMm = 1950.0,
            widthMm = 550.0,
            thicknessMm = 19.0,
            positionMm = Vector3Mm(0.0, 1000.0, 200.0),
            materialId = "sheet_laminate_19",
            materialCategory = MaterialCategory.SHEET,
            openHingeLeft = true
        )
        val rightDoor = tallDoorLeft.copy(id = "door_right", lengthMm = 900.0, openHingeLeft = false)
        val drawerBox = tallDoorLeft.copy(id = "drawer_1", role = PartRole.DRAWER_FRONT, lengthMm = 500.0)
        val shelf = tallDoorLeft.copy(id = "shelf_1", role = PartRole.SHELF, lengthMm = 900.0)

        val hingeSpec = HardwareJoineryCatalog.findById("hinge_soft_full_110")!!
        val slideSpec = HardwareJoineryCatalog.findById("slide_telescopic_450")!!
        val camSpec = HardwareJoineryCatalog.findById("cam_minifix_15")!!

        assertEquals(
            HardwareAttachmentEdge.LEFT_EDGE,
            HardwareJoineryCatalog.resolveEffectiveEdge(tallDoorLeft, HardwareAttachmentEdge.AUTO_SMART, AttachedHardwareCategory.HINGE)
        )
        assertEquals(
            HardwareAttachmentEdge.RIGHT_EDGE,
            HardwareJoineryCatalog.resolveEffectiveEdge(rightDoor, HardwareAttachmentEdge.AUTO_SMART, AttachedHardwareCategory.HINGE)
        )
        assertEquals(4, HardwareJoineryCatalog.recommendedQuantity(hingeSpec, tallDoorLeft))
        assertEquals(2, HardwareJoineryCatalog.recommendedQuantity(hingeSpec, rightDoor))

        assertEquals(
            HardwareAttachmentEdge.BOTH_SIDES,
            HardwareJoineryCatalog.resolveEffectiveEdge(drawerBox, HardwareAttachmentEdge.AUTO_SMART, AttachedHardwareCategory.DRAWER_SLIDE)
        )
        assertEquals(1, HardwareJoineryCatalog.recommendedQuantity(slideSpec, drawerBox))

        assertEquals(
            HardwareAttachmentEdge.BOTH_SIDES,
            HardwareJoineryCatalog.resolveEffectiveEdge(shelf, HardwareAttachmentEdge.AUTO_SMART, AttachedHardwareCategory.CAM_LOCK)
        )
        assertEquals(3, HardwareJoineryCatalog.recommendedQuantity(camSpec, shelf))
    }

    @Test
    fun attachedHardwareIntegratesIntoBomCostAndPrunesOrphanedParts() {
        val baseAlmari = DesignTemplateGenerator.createDefaultAlmari()
        val firstDoor = baseAlmari.parts.first { it.role == PartRole.DOOR }
        val firstShelf = baseAlmari.parts.first { it.role == PartRole.SHELF }

        val camSpec = HardwareJoineryCatalog.findById("cam_minifix_15")!!
        val hingeSpec = HardwareJoineryCatalog.findById("hinge_soft_full_110")!!

        val attachments = listOf(
            PartHardwareAttachment(
                id = "att_1",
                partId = firstDoor.id,
                catalogItemId = hingeSpec.id,
                category = hingeSpec.category,
                name = hingeSpec.name,
                edge = HardwareAttachmentEdge.LEFT_EDGE,
                quantity = 4,
                linkedRateId = hingeSpec.linkedRateId
            ),
            PartHardwareAttachment(
                id = "att_2",
                partId = firstShelf.id,
                catalogItemId = camSpec.id,
                category = camSpec.category,
                name = camSpec.name,
                edge = HardwareAttachmentEdge.BOTH_SIDES,
                quantity = 4,
                linkedRateId = camSpec.linkedRateId
            ),
            PartHardwareAttachment(
                id = "att_orphan",
                partId = "non_existent_part_id",
                catalogItemId = camSpec.id,
                category = camSpec.category,
                name = camSpec.name,
                edge = HardwareAttachmentEdge.TOP_EDGE,
                quantity = 2,
                linkedRateId = camSpec.linkedRateId
            )
        )

        val rebuilt = DesignTemplateGenerator.rebuildDesign(
            baseAlmari.copy(hardwareAttachments = attachments)
        )

        // Orphaned attachment is pruned
        assertEquals(2, rebuilt.hardwareAttachments.size)
        assertFalse(rebuilt.hardwareAttachments.any { it.id == "att_orphan" })

        // Attached hardware appears in BOM items
        val camBomItem = rebuilt.hardwareItems.firstOrNull { it.type == HardwareType.CAM_LOCK }
        assertNotNull(camBomItem)
        assertEquals(4, camBomItem!!.quantity)

        val rates = mapOf(
            "hw_hinge" to MaterialRateInfo("hw_hinge", "Hinge", "قبضہ", MaterialCategory.HARDWARE, "PIECE", 220.0, 0.0),
            "hw_cam_lock" to MaterialRateInfo("hw_cam_lock", "Cam Lock", "کیم لاک", MaterialCategory.HARDWARE, "PIECE", 110.0, 0.0)
        )
        val baseCost = CostCalculator.calculate(baseAlmari, rates, CuttingOptimizationResult(emptyList()))
        val attachedCost = CostCalculator.calculate(rebuilt, rates, CuttingOptimizationResult(emptyList()))
        assertTrue(attachedCost.hardwareTotalCost > baseCost.hardwareTotalCost)

        // Verify HardwareCalculator directly aggregates identical catalog items across multiple parts
        val multiCam = listOf(
            attachments[1],
            attachments[1].copy(id = "att_3", partId = firstDoor.id, quantity = 2)
        )
        val computed = HardwareCalculator.calculateHardware(rebuilt.spec, rebuilt.parts, emptyList(), multiCam)
        val totalCamLine = computed.firstOrNull { it.id == "hw_attached_${camSpec.id}" }
        assertNotNull(totalCamLine)
        assertEquals(6, totalCamLine!!.quantity)
    }

    @Test
    fun explicitDoorHingesAndSlidesDoNotDoubleCountAndFallbackRatePricesQuotation() {
        val baseAlmari = DesignTemplateGenerator.createDefaultAlmari()
        val doors = baseAlmari.parts.filter { it.role == PartRole.DOOR && !it.isSlidingDoor }
        val drawer = baseAlmari.parts.firstOrNull { it.role == PartRole.DRAWER_FRONT }

        val hingeSpec = HardwareJoineryCatalog.findById("hinge_corner_165")!!
        val slideSpec = HardwareJoineryCatalog.findById("slide_undermount_soft")!!
        val camSpec = HardwareJoineryCatalog.findById("cam_heavy_18")!!

        val explicitAttachments = buildList {
            doors.forEachIndexed { index, door ->
                add(
                    PartHardwareAttachment(
                        id = "att_hinge_$index",
                        partId = door.id,
                        catalogItemId = hingeSpec.id,
                        category = hingeSpec.category,
                        name = hingeSpec.name,
                        edge = HardwareAttachmentEdge.LEFT_EDGE,
                        quantity = 3,
                        linkedRateId = hingeSpec.linkedRateId
                    )
                )
            }
            if (drawer != null) {
                add(
                    PartHardwareAttachment(
                        id = "att_slide_0",
                        partId = drawer.id,
                        catalogItemId = slideSpec.id,
                        category = slideSpec.category,
                        name = slideSpec.name,
                        edge = HardwareAttachmentEdge.BOTTOM_EDGE,
                        quantity = 1,
                        linkedRateId = slideSpec.linkedRateId
                    )
                )
            }
            add(
                PartHardwareAttachment(
                    id = "att_cam_0",
                    partId = baseAlmari.parts.first().id,
                    catalogItemId = camSpec.id,
                    category = camSpec.category,
                    name = camSpec.name,
                    edge = HardwareAttachmentEdge.BOTH_SIDES,
                    quantity = 4,
                    linkedRateId = camSpec.linkedRateId
                )
            )
        }

        val rebuilt = DesignTemplateGenerator.rebuildDesign(
            baseAlmari.copy(hardwareAttachments = explicitAttachments)
        )

        // All hinged doors have explicit hinges attached -> auto "hw_hinges" must not double-count
        if (doors.isNotEmpty()) {
            assertFalse(rebuilt.hardwareItems.any { it.id == "hw_hinges" })
            val attachedHinge = rebuilt.hardwareItems.firstOrNull { it.id == "hw_attached_${hingeSpec.id}" }
            assertNotNull(attachedHinge)
            assertEquals(doors.size * 3, attachedHinge!!.quantity)
        }

        // Empty DB rate map -> CostCalculator still factors in catalog defaultUnitRate accurately
        val breakdown = CostCalculator.calculate(
            design = rebuilt,
            rates = emptyMap(),
            cuttingResult = CuttingOptimizationResult(emptyList())
        )
        val hingeCostLine = breakdown.hardwareLines.firstOrNull { it.item.id == "hw_attached_${hingeSpec.id}" }
        val camCostLine = breakdown.hardwareLines.firstOrNull { it.item.id == "hw_attached_${camSpec.id}" }
        assertNotNull(hingeCostLine)
        assertNotNull(camCostLine)
        assertEquals(hingeSpec.defaultUnitRate, hingeCostLine!!.unitRate, 0.01)
        assertEquals(camSpec.defaultUnitRate, camCostLine!!.unitRate, 0.01)
        assertTrue(breakdown.hardwareTotalCost > 0.0)
        assertTrue(breakdown.finalTotal >= breakdown.hardwareTotalCost)
    }
}
