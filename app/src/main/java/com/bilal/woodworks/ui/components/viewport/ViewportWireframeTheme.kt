package com.bilal.woodworks.ui.components.viewport

import androidx.compose.ui.graphics.Color
import com.bilal.woodworks.data.local.prefs.ViewportTheme
import com.google.android.filament.MaterialInstance

internal data class WireframeThemePalette(
    val defaultEdge: Color,
    val partFill: Color,
    val compEdge: Color,
    val selectedEdge: Color,
    val selectedFill: Color,
    val choolSelected: Color,
    val choolMortise: Color,
    val choolHalfLap: Color,
    val choolDovetail: Color,
    val choolDado: Color,
    val choolShoulder: Color,
    val gridMinor: Color,
    val gridMajor: Color,
    val pillBg: Color,
    val pillText: Color
)

internal class WireframeMaterialSet(
    val selected: MaterialInstance,
    val comp: MaterialInstance,
    val default: MaterialInstance,
    val choolSelected: MaterialInstance,
    val choolMortise: MaterialInstance,
    val choolHalfLap: MaterialInstance,
    val choolDovetail: MaterialInstance,
    val choolDado: MaterialInstance,
    val choolShoulder: MaterialInstance
) {
    fun all(): List<MaterialInstance> = listOf(
        selected, comp, default, choolSelected, choolMortise,
        choolHalfLap, choolDovetail, choolDado, choolShoulder
    )
}

internal fun wireframeThemePalette(theme: ViewportTheme): WireframeThemePalette = when (theme) {
    ViewportTheme.WARM_STUDIO -> WireframeThemePalette(
        defaultEdge = Color(0xFF3A2C22),
        partFill = Color(0xFF8C6239).copy(alpha = 0.08f),
        compEdge = Color(0xFF0369A1),
        selectedEdge = Color(0xFFB45309),
        selectedFill = Color(0xFFF59E0B).copy(alpha = 0.14f),
        choolSelected = Color(0xFFC2410C),
        choolMortise = Color(0xFFC2410C),
        choolHalfLap = Color(0xFF047857),
        choolDovetail = Color(0xFF6D28D9),
        choolDado = Color(0xFF0369A1),
        choolShoulder = Color(0xFFB91C1C),
        gridMinor = Color(0xFFD9CEBC),
        gridMajor = Color(0xFFB8A68E),
        pillBg = Color(0xFF2B211A),
        pillText = Color(0xFFFFFBF5)
    )
    ViewportTheme.LIGHT_CAD -> WireframeThemePalette(
        defaultEdge = Color(0xFF1E293B),
        partFill = Color(0xFF2563EB).copy(alpha = 0.05f),
        compEdge = Color(0xFF0284C7),
        selectedEdge = Color(0xFFD97706),
        selectedFill = Color(0xFFF59E0B).copy(alpha = 0.12f),
        choolSelected = Color(0xFFEA580C),
        choolMortise = Color(0xFFEA580C),
        choolHalfLap = Color(0xFF059669),
        choolDovetail = Color(0xFF7C3AED),
        choolDado = Color(0xFF0284C7),
        choolShoulder = Color(0xFFDC2626),
        gridMinor = Color(0xFFDCE5EF),
        gridMajor = Color(0xFFB2C2D4),
        pillBg = Color(0xFF0F172A),
        pillText = Color(0xFFF8FAFC)
    )
    ViewportTheme.DARK_STUDIO -> WireframeThemePalette(
        defaultEdge = Color(0xFFE2E8F0),
        partFill = Color(0xFF94A3B8).copy(alpha = 0.09f),
        compEdge = Color(0xFF38BDF8),
        selectedEdge = Color(0xFFFBBF24),
        selectedFill = Color(0xFFFBBF24).copy(alpha = 0.14f),
        choolSelected = Color(0xFFFB923C),
        choolMortise = Color(0xFFFB923C),
        choolHalfLap = Color(0xFF34D399),
        choolDovetail = Color(0xFFA78BFA),
        choolDado = Color(0xFF38BDF8),
        choolShoulder = Color(0xFFF87171),
        gridMinor = Color(0xFF303846),
        gridMajor = Color(0xFF475569),
        pillBg = Color(0xFF0F172A),
        pillText = Color(0xFFF8FAFC)
    )
}
