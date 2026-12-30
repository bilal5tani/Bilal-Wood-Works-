package com.bilal.woodworks.feature.workspace

import org.junit.Assert.assertEquals
import org.junit.Test

class WorkspaceModelsTest {

    @Test
    fun `fromRouteArg resolves explicit workspace modes accurately`() {
        assertEquals(WorkspaceMode.PRO_3D, WorkspaceMode.fromRouteArg("pro_3d", isFreeDesign = true))
        assertEquals(WorkspaceMode.BLANK_CANVAS, WorkspaceMode.fromRouteArg("blank_canvas", isFreeDesign = false))
        assertEquals(WorkspaceMode.BLANK_CANVAS, WorkspaceMode.fromRouteArg("scratch", isFreeDesign = false))
        assertEquals(WorkspaceMode.LAYOUT, WorkspaceMode.fromRouteArg("layout", isFreeDesign = false))
        assertEquals(WorkspaceMode.LAYOUT, WorkspaceMode.fromRouteArg("section_edit", isFreeDesign = true))
        assertEquals(WorkspaceMode.SIMPLE_STUDIO, WorkspaceMode.fromRouteArg("simple_studio", isFreeDesign = false))
        assertEquals(WorkspaceMode.SIMPLE_STUDIO, WorkspaceMode.fromRouteArg("client_view", isFreeDesign = true))
        assertEquals(WorkspaceMode.SIMPLE_STUDIO, WorkspaceMode.fromRouteArg("simple", isFreeDesign = false))
        assertEquals(WorkspaceMode.SIMPLE_STUDIO, WorkspaceMode.fromRouteArg("client", isFreeDesign = true))
    }

    @Test
    fun `fromRouteArg falls back based on isFreeDesign when arg is null or unknown`() {
        assertEquals(WorkspaceMode.PRO_3D, WorkspaceMode.fromRouteArg(null, isFreeDesign = false))
        assertEquals(WorkspaceMode.BLANK_CANVAS, WorkspaceMode.fromRouteArg(null, isFreeDesign = true))
        assertEquals(WorkspaceMode.PRO_3D, WorkspaceMode.fromRouteArg("unknown", isFreeDesign = false))
        assertEquals(WorkspaceMode.BLANK_CANVAS, WorkspaceMode.fromRouteArg("unknown", isFreeDesign = true))
    }

    @Test
    fun `routeArg round-trips cleanly through fromRouteArg`() {
        WorkspaceMode.entries.forEach { mode ->
            assertEquals(mode, WorkspaceMode.fromRouteArg(mode.routeArg, isFreeDesign = false))
        }
    }
}
