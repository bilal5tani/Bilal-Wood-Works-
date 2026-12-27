package com.bilal.woodworks.feature.workspace

/**
 * Unified tabs inside the single [WorkspaceScreen] route:
 * - [PRO_3D]: template/parametric 3D editor (`Editor3DScreen`)
 * - [BLANK_CANVAS]: Free Studio / Scratch Studio including Simple Carpenter (`ScratchStudioScreen`)
 * - [LAYOUT]: 2D Section / Compartment Editor (`SectionEditScreen`)
 */
enum class WorkspaceMode(val routeArg: String) {
    PRO_3D("pro_3d"),
    BLANK_CANVAS("blank_canvas"),
    LAYOUT("layout");

    companion object {
        fun fromRouteArg(raw: String?, isFreeDesign: Boolean): WorkspaceMode =
            when (raw?.lowercase()) {
                PRO_3D.routeArg -> PRO_3D
                BLANK_CANVAS.routeArg, "scratch", "free" -> BLANK_CANVAS
                LAYOUT.routeArg, "section_edit" -> LAYOUT
                else -> if (isFreeDesign) BLANK_CANVAS else PRO_3D
            }
    }
}
