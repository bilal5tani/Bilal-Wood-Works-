package com.bilal.woodworks.ui.theme

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.LinearGradient
import android.graphics.Shader
import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import kotlin.math.roundToInt

const val DEFAULT_GLASS_OPACITY = 0.78f
const val MIN_GLASS_OPACITY = 0.48f
const val MAX_GLASS_OPACITY = 0.95f

const val DEFAULT_GLASS_BLUR_DP = 18f
const val MIN_GLASS_BLUR_DP = 0f
const val MAX_GLASS_BLUR_DP = 32f

enum class GlassTintPreset {
    WARM_CREAM,
    CLEAR_FROST,
    AMBER_WOOD,
    SMOKED_SLATE
}

enum class GlassVariant {
    /** Standard frosted glass card / container. */
    CARD,
    /** Elevated floating overlay over 3D canvas (tool trays, pills, ViewCube). */
    OVERLAY,
    /** Slightly higher-opacity glass for side drawers and reading comfort. */
    DRAWER,
    /** Modal bottom sheets & dialogs. */
    SHEET,
    /** Navigation bar & top app bar dock. */
    BAR,
    /** Compact muted pill / chip / inactive button background. */
    SUBTLE,
    /** Warm tinted glass pill (active/selected status pills). */
    ACCENT_TINT
}

@Immutable
data class GlassStyle(
    val enabled: Boolean,
    val opacity: Float,
    val blurRadiusDp: Float,
    val tintPreset: GlassTintPreset,
    val borderEnabled: Boolean,
    val shadowEnabled: Boolean,
    val isDark: Boolean,
    val cardColor: Color,
    val overlayColor: Color,
    val drawerColor: Color,
    val sheetColor: Color,
    val dialogColor: Color,
    val barColor: Color,
    val subtleColor: Color,
    val accentTintColor: Color,
    val dropdownColor: Color,
    val dividerColor: Color,
    val borderTopColor: Color,
    val borderBottomColor: Color,
    val outerContrastBorderColor: Color,
    val scrimColor: Color,
    val cardBrush: Brush,
    val overlayBrush: Brush,
    val drawerBrush: Brush,
    val sheetBrush: Brush,
    val barBrush: Brush,
    val subtleBrush: Brush,
    val accentTintBrush: Brush,
    val frostSheenBrush: Brush,
    val borderBrush: Brush,
    val subtleBorderBrush: Brush,
    val ambientBackgroundColor: Color,
    val ambientOrbPrimary: Color,
    val ambientOrbSecondary: Color,
    val ambientOrbTertiary: Color,
    val shadowTintColor: Color,
    val fallbackCardColor: Color,
    val fallbackBarColor: Color,
    val fallbackSheetColor: Color,
    val fallbackOutlineColor: Color
) {
    /** Normalized 0..1 blur strength used to scale frosted milky sheen & bokeh diffusion. */
    val blurStrength: Float
        get() = if (!enabled) 0f else (blurRadiusDp / MAX_GLASS_BLUR_DP).coerceIn(0f, 1f)

    fun brushFor(variant: GlassVariant): Brush = when (variant) {
        GlassVariant.CARD -> cardBrush
        GlassVariant.OVERLAY -> overlayBrush
        GlassVariant.DRAWER -> drawerBrush
        GlassVariant.SHEET -> sheetBrush
        GlassVariant.BAR -> barBrush
        GlassVariant.SUBTLE -> subtleBrush
        GlassVariant.ACCENT_TINT -> accentTintBrush
    }

    fun colorFor(variant: GlassVariant): Color = when (variant) {
        GlassVariant.CARD -> cardColor
        GlassVariant.OVERLAY -> overlayColor
        GlassVariant.DRAWER -> drawerColor
        GlassVariant.SHEET -> sheetColor
        GlassVariant.BAR -> barColor
        GlassVariant.SUBTLE -> subtleColor
        GlassVariant.ACCENT_TINT -> accentTintColor
    }

    fun borderStroke(
        width: Dp = 1.dp,
        subtle: Boolean = false
    ): BorderStroke = if (enabled && !borderEnabled) {
        BorderStroke(width = 0.dp, color = Color.Transparent)
    } else {
        BorderStroke(
            width = width,
            brush = if (subtle) subtleBorderBrush else borderBrush
        )
    }

    fun accentBorderStroke(
        accentColor: Color,
        width: Dp = 1.dp
    ): BorderStroke {
        if (!enabled) return BorderStroke(width, accentColor)
        return BorderStroke(
            width = width,
            brush = Brush.linearGradient(
                colors = listOf(
                    borderTopColor.copy(alpha = (borderTopColor.alpha * 0.9f).coerceAtMost(1f)),
                    accentColor.copy(alpha = 0.80f),
                    accentColor.copy(alpha = 0.55f)
                )
            )
        )
    }
}

private data class TintPalette(
    val sheenTop: Color,
    val cardBase: Color,
    val cardBottom: Color,
    val subtleBase: Color,
    val accentTop: Color,
    val accentBottom: Color,
    val rimTop: Color,
    val rimMid: Color,
    val rimBottom: Color,
    val outerContrast: Color,
    val divider: Color,
    val ambientBg: Color,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val orbTertiary: Color
)

private fun paletteFor(preset: GlassTintPreset, isDark: Boolean, opacity: Float): TintPalette {
    return when (preset) {
        GlassTintPreset.WARM_CREAM -> if (isDark) {
            TintPalette(
                sheenTop = Color(0xFF4C3927),
                cardBase = Color(0xFF281F16),
                cardBottom = Color(0xFF1E160F),
                subtleBase = Color(0xFF392B1E),
                accentTop = Color(0xFF5A3D21),
                accentBottom = Color(0xFF3C2816),
                rimTop = Color(0xFFFFE9CC).copy(alpha = (0.50f + (1f - opacity) * 0.18f).coerceIn(0.44f, 0.68f)),
                rimMid = Color(0xFFD9BA95).copy(alpha = 0.34f),
                rimBottom = Color(0xFF9C7956).copy(alpha = 0.56f),
                outerContrast = Color(0xFF0A0705).copy(alpha = 0.62f),
                divider = Color(0xFFEED7B8).copy(alpha = 0.22f),
                ambientBg = Color(0xFF15100B),
                orbPrimary = Color(0x52D98F36),
                orbSecondary = Color(0x467A4A25),
                orbTertiary = Color(0x365E442C)
            )
        } else {
            TintPalette(
                sheenTop = Color(0xFFFFFDF9),
                cardBase = Color(0xFFFBF5EC),
                cardBottom = Color(0xFFF1E4D2),
                subtleBase = Color(0xFFEBDBC6),
                accentTop = Color(0xFFFAE6CC),
                accentBottom = Color(0xFFF2D4AF),
                rimTop = Color(0xFFFFFFFF).copy(alpha = (0.88f + (1f - opacity) * 0.10f).coerceIn(0.82f, 0.98f)),
                rimMid = Color(0xFFD5BE9E).copy(alpha = 0.72f),
                rimBottom = Color(0xFFA68968).copy(alpha = 0.76f),
                outerContrast = Color(0xFF4A3420).copy(alpha = 0.28f),
                divider = Color(0xFF7A5A3C).copy(alpha = 0.24f),
                ambientBg = Color(0xFFF6EDE0),
                orbPrimary = Color(0x5CF0B45B),
                orbSecondary = Color(0x5ED5AC81),
                orbTertiary = Color(0x88FFFDF9)
            )
        }

        GlassTintPreset.CLEAR_FROST -> if (isDark) {
            TintPalette(
                sheenTop = Color(0xFF3E444B),
                cardBase = Color(0xFF21262B),
                cardBottom = Color(0xFF171B1F),
                subtleBase = Color(0xFF323940),
                accentTop = Color(0xFF4F3E28),
                accentBottom = Color(0xFF362A1B),
                rimTop = Color(0xFFFFFFFF).copy(alpha = (0.52f + (1f - opacity) * 0.18f).coerceIn(0.46f, 0.70f)),
                rimMid = Color(0xFFCBD4DE).copy(alpha = 0.34f),
                rimBottom = Color(0xFF8392A3).copy(alpha = 0.56f),
                outerContrast = Color(0xFF070A0D).copy(alpha = 0.62f),
                divider = Color(0xFFE4EBF2).copy(alpha = 0.22f),
                ambientBg = Color(0xFF101317),
                orbPrimary = Color(0x4A9BB8D4),
                orbSecondary = Color(0x3CD99C52),
                orbTertiary = Color(0x38586878)
            )
        } else {
            TintPalette(
                sheenTop = Color(0xFFFFFFFF),
                cardBase = Color(0xFFF5F7FA),
                cardBottom = Color(0xFFE9EEF3),
                subtleBase = Color(0xFFDFE6EE),
                accentTop = Color(0xFFFBE9D0),
                accentBottom = Color(0xFFF2D6B0),
                rimTop = Color(0xFFFFFFFF).copy(alpha = (0.90f + (1f - opacity) * 0.10f).coerceIn(0.84f, 1.0f)),
                rimMid = Color(0xFFC0CAD6).copy(alpha = 0.72f),
                rimBottom = Color(0xFF8B99A8).copy(alpha = 0.74f),
                outerContrast = Color(0xFF253240).copy(alpha = 0.26f),
                divider = Color(0xFF435364).copy(alpha = 0.22f),
                ambientBg = Color(0xFFECF0F5),
                orbPrimary = Color(0x52B8CDE4),
                orbSecondary = Color(0x44E8BA84),
                orbTertiary = Color(0x90FFFFFF)
            )
        }

        GlassTintPreset.AMBER_WOOD -> if (isDark) {
            TintPalette(
                sheenTop = Color(0xFF5B3A1E),
                cardBase = Color(0xFF331F10),
                cardBottom = Color(0xFF23150B),
                subtleBase = Color(0xFF492E18),
                accentTop = Color(0xFF75471D),
                accentBottom = Color(0xFF4F2E12),
                rimTop = Color(0xFFFFD8A6).copy(alpha = (0.54f + (1f - opacity) * 0.18f).coerceIn(0.46f, 0.70f)),
                rimMid = Color(0xFFDE9F56).copy(alpha = 0.38f),
                rimBottom = Color(0xFFA86F35).copy(alpha = 0.60f),
                outerContrast = Color(0xFF0E0703).copy(alpha = 0.66f),
                divider = Color(0xFFFFD39B).copy(alpha = 0.24f),
                ambientBg = Color(0xFF1A0F07),
                orbPrimary = Color(0x5CE08B2B),
                orbSecondary = Color(0x528A4C1E),
                orbTertiary = Color(0x3D6A3B17)
            )
        } else {
            TintPalette(
                sheenTop = Color(0xFFFFF8EE),
                cardBase = Color(0xFFF9EAD4),
                cardBottom = Color(0xFFEED3B0),
                subtleBase = Color(0xFFE6C8A0),
                accentTop = Color(0xFFF7D7AA),
                accentBottom = Color(0xFFEBBE81),
                rimTop = Color(0xFFFFF5E6).copy(alpha = (0.88f + (1f - opacity) * 0.10f).coerceIn(0.80f, 0.96f)),
                rimMid = Color(0xFFD6A76F).copy(alpha = 0.72f),
                rimBottom = Color(0xFF9F703E).copy(alpha = 0.76f),
                outerContrast = Color(0xFF4D2F14).copy(alpha = 0.30f),
                divider = Color(0xFF7A4B1E).copy(alpha = 0.24f),
                ambientBg = Color(0xFFF5E3CA),
                orbPrimary = Color(0x64EA9C38),
                orbSecondary = Color(0x58B9783E),
                orbTertiary = Color(0x88FFF6E8)
            )
        }

        GlassTintPreset.SMOKED_SLATE -> if (isDark) {
            TintPalette(
                sheenTop = Color(0xFF3E3B39),
                cardBase = Color(0xFF211F1E),
                cardBottom = Color(0xFF171615),
                subtleBase = Color(0xFF332F2D),
                accentTop = Color(0xFF523C24),
                accentBottom = Color(0xFF372818),
                rimTop = Color(0xFFF2ECE6).copy(alpha = (0.48f + (1f - opacity) * 0.18f).coerceIn(0.42f, 0.66f)),
                rimMid = Color(0xFFABA39D).copy(alpha = 0.32f),
                rimBottom = Color(0xFF7A726D).copy(alpha = 0.56f),
                outerContrast = Color(0xFF080707).copy(alpha = 0.62f),
                divider = Color(0xFFE8E2DC).copy(alpha = 0.21f),
                ambientBg = Color(0xFF11100F),
                orbPrimary = Color(0x46B89A74),
                orbSecondary = Color(0x40544F4B),
                orbTertiary = Color(0x30706760)
            )
        } else {
            TintPalette(
                sheenTop = Color(0xFFFCFAF8),
                cardBase = Color(0xFFEEECE9),
                cardBottom = Color(0xFFE1DDD8),
                subtleBase = Color(0xFFD7D1CA),
                accentTop = Color(0xFFF6E3CA),
                accentBottom = Color(0xFFEACDA8),
                rimTop = Color(0xFFFFFFFF).copy(alpha = (0.88f + (1f - opacity) * 0.10f).coerceIn(0.82f, 0.98f)),
                rimMid = Color(0xFFBEB7B0).copy(alpha = 0.72f),
                rimBottom = Color(0xFF8C847B).copy(alpha = 0.76f),
                outerContrast = Color(0xFF332D28).copy(alpha = 0.28f),
                divider = Color(0xFF4B433B).copy(alpha = 0.22f),
                ambientBg = Color(0xFFE7E3DE),
                orbPrimary = Color(0x4CBDA07E),
                orbSecondary = Color(0x4EA3998F),
                orbTertiary = Color(0x8AFFFFFF)
            )
        }
    }
}

fun buildGlassStyle(
    colorScheme: ColorScheme,
    isDark: Boolean,
    enabled: Boolean,
    opacity: Float,
    blurRadiusDp: Float = DEFAULT_GLASS_BLUR_DP,
    tintPreset: GlassTintPreset = GlassTintPreset.WARM_CREAM,
    borderEnabled: Boolean = true,
    shadowEnabled: Boolean = true
): GlassStyle {
    val clampedOpacity = opacity.coerceIn(MIN_GLASS_OPACITY, MAX_GLASS_OPACITY)
    val clampedBlur = blurRadiusDp.coerceIn(MIN_GLASS_BLUR_DP, MAX_GLASS_BLUR_DP)

    if (!enabled) {
        val solidCard = colorScheme.surface
        val solidSubtle = colorScheme.surfaceVariant.copy(alpha = 0.65f)
        val solidOutline = colorScheme.outline.copy(alpha = 0.50f)
        val solidDivider = colorScheme.outline.copy(alpha = 0.35f)
        val solidAccent = colorScheme.primaryContainer.copy(alpha = 0.95f)
        val solidBorderBrush = SolidColor(solidOutline)
        val subtleBorder = SolidColor(colorScheme.outline.copy(alpha = 0.32f))
        return GlassStyle(
            enabled = false,
            opacity = clampedOpacity,
            blurRadiusDp = clampedBlur,
            tintPreset = tintPreset,
            borderEnabled = borderEnabled,
            shadowEnabled = shadowEnabled,
            isDark = isDark,
            cardColor = solidCard,
            overlayColor = solidCard.copy(alpha = 0.96f),
            drawerColor = solidCard,
            sheetColor = solidCard,
            dialogColor = solidCard,
            barColor = solidCard,
            subtleColor = solidSubtle,
            accentTintColor = solidAccent,
            dropdownColor = solidCard,
            dividerColor = solidDivider,
            borderTopColor = solidOutline,
            borderBottomColor = solidOutline,
            outerContrastBorderColor = solidOutline,
            scrimColor = Color(0x66000000),
            cardBrush = SolidColor(solidCard),
            overlayBrush = SolidColor(solidCard.copy(alpha = 0.96f)),
            drawerBrush = SolidColor(solidCard),
            sheetBrush = SolidColor(solidCard),
            barBrush = SolidColor(solidCard),
            subtleBrush = SolidColor(solidSubtle),
            accentTintBrush = SolidColor(solidAccent),
            frostSheenBrush = SolidColor(Color.Transparent),
            borderBrush = solidBorderBrush,
            subtleBorderBrush = subtleBorder,
            ambientBackgroundColor = colorScheme.background,
            ambientOrbPrimary = Color.Transparent,
            ambientOrbSecondary = Color.Transparent,
            ambientOrbTertiary = Color.Transparent,
            shadowTintColor = Color.Transparent,
            fallbackCardColor = solidCard,
            fallbackBarColor = solidCard,
            fallbackSheetColor = solidCard,
            fallbackOutlineColor = solidOutline
        )
    }

    val p = paletteFor(tintPreset, isDark, clampedOpacity)
    val blurNorm = (clampedBlur / MAX_GLASS_BLUR_DP).coerceIn(0f, 1f)

    // Higher blur adds a soft milky frosted veil inside glass panels while keeping text crisp
    val frostBoost = blurNorm * 0.08f
    val cardAlpha = (clampedOpacity + 0.04f + frostBoost * 0.45f).coerceIn(0.50f, 0.97f)
    val overlayAlpha = (clampedOpacity + 0.06f + frostBoost * 0.40f).coerceIn(0.54f, 0.97f)
    val drawerAlpha = (clampedOpacity + 0.14f + frostBoost * 0.30f).coerceIn(0.68f, 0.98f)
    val sheetAlpha = (clampedOpacity + 0.16f + frostBoost * 0.30f).coerceIn(0.72f, 0.98f)
    val barAlpha = (clampedOpacity + 0.08f + frostBoost * 0.40f).coerceIn(0.56f, 0.97f)
    val subtleAlpha = (clampedOpacity + 0.02f).coerceIn(0.58f, 0.92f)
    val accentAlpha = (clampedOpacity + 0.10f).coerceIn(0.64f, 0.96f)

    val borderBrush = if (borderEnabled) {
        Brush.linearGradient(colors = listOf(p.rimTop, p.rimMid, p.rimBottom))
    } else {
        SolidColor(Color.Transparent)
    }
    val subtleBorderBrush = if (borderEnabled) {
        Brush.linearGradient(
            colors = listOf(
                p.rimTop.copy(alpha = (p.rimTop.alpha * 0.80f).coerceAtMost(0.95f)),
                p.rimBottom.copy(alpha = (p.rimBottom.alpha * 0.82f).coerceAtMost(0.95f))
            )
        )
    } else {
        SolidColor(Color.Transparent)
    }

    val sheenHighlightColor = if (isDark) Color(0xFFFFF4E6) else Color.White
    val frostSheenAlpha = (0.03f + blurNorm * (if (isDark) 0.09f else 0.15f)).coerceIn(0f, 0.18f)
    val frostSheenBrush = Brush.linearGradient(
        colors = listOf(
            sheenHighlightColor.copy(alpha = frostSheenAlpha),
            sheenHighlightColor.copy(alpha = frostSheenAlpha * 0.20f),
            Color.Transparent,
            sheenHighlightColor.copy(alpha = frostSheenAlpha * 0.32f)
        )
    )

    val cardBrush = Brush.linearGradient(
        colors = listOf(
            p.sheenTop.copy(alpha = (cardAlpha + 0.09f).coerceAtMost(0.98f)),
            p.cardBase.copy(alpha = cardAlpha),
            p.cardBottom.copy(alpha = (cardAlpha - 0.04f).coerceAtLeast(0.26f))
        )
    )
    val overlayBrush = Brush.linearGradient(
        colors = listOf(
            p.sheenTop.copy(alpha = (overlayAlpha + 0.09f).coerceAtMost(0.98f)),
            p.cardBase.copy(alpha = overlayAlpha),
            p.cardBottom.copy(alpha = (overlayAlpha - 0.03f).coerceAtLeast(0.30f))
        )
    )
    val drawerBrush = Brush.linearGradient(
        colors = listOf(
            p.sheenTop.copy(alpha = (drawerAlpha + 0.05f).coerceAtMost(0.98f)),
            p.cardBase.copy(alpha = drawerAlpha),
            p.cardBottom.copy(alpha = drawerAlpha)
        )
    )
    val sheetBrush = Brush.verticalGradient(
        colors = listOf(
            p.sheenTop.copy(alpha = (sheetAlpha + 0.04f).coerceAtMost(0.98f)),
            p.cardBase.copy(alpha = sheetAlpha)
        )
    )
    val barBrush = Brush.verticalGradient(
        colors = listOf(
            p.sheenTop.copy(alpha = (barAlpha + 0.09f).coerceAtMost(0.96f)),
            p.cardBase.copy(alpha = barAlpha)
        )
    )
    val subtleBrush = Brush.linearGradient(
        colors = listOf(
            p.sheenTop.copy(alpha = (subtleAlpha + 0.08f).coerceAtMost(0.88f)),
            p.subtleBase.copy(alpha = subtleAlpha)
        )
    )
    val accentTintBrush = Brush.linearGradient(
        colors = listOf(
            p.accentTop.copy(alpha = (accentAlpha + 0.06f).coerceAtMost(0.97f)),
            p.accentBottom.copy(alpha = accentAlpha)
        )
    )

    return GlassStyle(
        enabled = true,
        opacity = clampedOpacity,
        blurRadiusDp = clampedBlur,
        tintPreset = tintPreset,
        borderEnabled = borderEnabled,
        shadowEnabled = shadowEnabled,
        isDark = isDark,
        cardColor = p.cardBase.copy(alpha = cardAlpha),
        overlayColor = p.cardBase.copy(alpha = overlayAlpha),
        drawerColor = p.cardBase.copy(alpha = drawerAlpha),
        sheetColor = p.cardBase.copy(alpha = sheetAlpha),
        dialogColor = p.cardBase.copy(alpha = (sheetAlpha + 0.03f).coerceAtMost(0.98f)),
        barColor = p.cardBase.copy(alpha = barAlpha),
        subtleColor = p.subtleBase.copy(alpha = subtleAlpha),
        accentTintColor = p.accentTop.copy(alpha = accentAlpha),
        dropdownColor = p.cardBase.copy(alpha = (drawerAlpha + 0.04f).coerceAtMost(0.97f)),
        dividerColor = p.divider,
        borderTopColor = p.rimTop,
        borderBottomColor = p.rimBottom,
        outerContrastBorderColor = p.outerContrast,
        scrimColor = if (isDark) Color(0x880B0704) else Color(0x552E1F14),
        cardBrush = cardBrush,
        overlayBrush = overlayBrush,
        drawerBrush = drawerBrush,
        sheetBrush = sheetBrush,
        barBrush = barBrush,
        subtleBrush = subtleBrush,
        accentTintBrush = accentTintBrush,
        frostSheenBrush = frostSheenBrush,
        borderBrush = borderBrush,
        subtleBorderBrush = subtleBorderBrush,
        ambientBackgroundColor = p.ambientBg,
        ambientOrbPrimary = p.orbPrimary,
        ambientOrbSecondary = p.orbSecondary,
        ambientOrbTertiary = p.orbTertiary,
        shadowTintColor = if (isDark) Color(0x88000000) else Color(0x2E5C4026),
        fallbackCardColor = colorScheme.surface,
        fallbackBarColor = colorScheme.surface,
        fallbackSheetColor = colorScheme.surface,
        fallbackOutlineColor = colorScheme.outline.copy(alpha = 0.50f)
    )
}

private val DefaultFallbackLightGlass = buildGlassStyle(
    colorScheme = androidx.compose.material3.lightColorScheme(
        primary = LightPrimary,
        onPrimary = LightOnPrimary,
        primaryContainer = LightPrimaryContainer,
        onPrimaryContainer = LightOnPrimaryContainer,
        background = LightBackground,
        surface = LightSurface,
        surfaceVariant = LightSurfaceVariant,
        outline = LightOutline
    ),
    isDark = false,
    enabled = true,
    opacity = DEFAULT_GLASS_OPACITY,
    blurRadiusDp = DEFAULT_GLASS_BLUR_DP,
    tintPreset = GlassTintPreset.WARM_CREAM,
    borderEnabled = true,
    shadowEnabled = true
)

val LocalGlassStyle = compositionLocalOf { DefaultFallbackLightGlass }

val MaterialTheme.glass: GlassStyle
    @Composable get() = LocalGlassStyle.current

/**
 * Applies frosted glass fill, milky inner diffusion sheen scaled by blur radius, optional
 * soft depth shadow, and crisp specular rim border without altering layout or hit-test bounds.
 */
@Composable
fun Modifier.glassSurface(
    shape: Shape = RoundedCornerShape(14.dp),
    variant: GlassVariant = GlassVariant.CARD,
    borderWidth: Dp = 1.dp,
    subtleBorder: Boolean = false
): Modifier {
    val style = LocalGlassStyle.current
    val fillBrush = style.brushFor(variant)
    val strokeBrush = if (subtleBorder) style.subtleBorderBrush else style.borderBrush
    val showShadow = style.enabled && style.shadowEnabled && variant != GlassVariant.SUBTLE
    val showBorder = borderWidth > 0.dp && (!style.enabled || style.borderEnabled)
    val elevationDp = when (variant) {
        GlassVariant.OVERLAY, GlassVariant.BAR -> 10.dp
        GlassVariant.SHEET, GlassVariant.DRAWER -> 14.dp
        GlassVariant.CARD -> 6.dp
        GlassVariant.ACCENT_TINT -> 4.dp
        GlassVariant.SUBTLE -> 0.dp
    }
    return this
        .then(
            if (showShadow) {
                Modifier.shadow(
                    elevation = elevationDp,
                    shape = shape,
                    clip = false,
                    ambientColor = style.shadowTintColor,
                    spotColor = style.shadowTintColor
                )
            } else {
                Modifier
            }
        )
        .clip(shape)
        .background(brush = fillBrush, shape = shape)
        .then(
            if (style.enabled && style.blurRadiusDp > 0.5f) {
                Modifier.background(brush = style.frostSheenBrush, shape = shape)
            } else {
                Modifier
            }
        )
        .then(
            if (showBorder) {
                Modifier
                    .border(width = borderWidth, brush = strokeBrush, shape = shape)
                    .border(width = 0.75.dp, color = style.outerContrastBorderColor, shape = shape)
            } else {
                Modifier
            }
        )
}

/**
 * Renders subtle warm studio radial washes behind scrollable screens so frosted glass cards,
 * top bars, and the floating bottom dock display genuine tonal depth through their translucency.
 */
@Composable
fun Modifier.glassAmbientBackground(): Modifier {
    val style = LocalGlassStyle.current
    if (!style.enabled) {
        return this.background(style.ambientBackgroundColor)
    }
    val baseBg = style.ambientBackgroundColor
    val orb1 = style.ambientOrbPrimary
    val orb2 = style.ambientOrbSecondary
    val orb3 = style.ambientOrbTertiary
    val spreadBoost = 0.72f + style.blurStrength * 0.55f
    return this
        .background(baseBg)
        .drawBehind {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@drawBehind
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(orb1, Color.Transparent),
                    center = Offset(w * 0.14f, h * 0.08f),
                    radius = w * 0.90f * spreadBoost
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(orb3, Color.Transparent),
                    center = Offset(w * 0.86f, h * 0.24f),
                    radius = w * 0.76f * spreadBoost
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(orb2, Color.Transparent),
                    center = Offset(w * 0.80f, h * 0.80f),
                    radius = w * 0.98f * spreadBoost
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(orb1.copy(alpha = orb1.alpha * 0.68f), Color.Transparent),
                    center = Offset(w * 0.18f, h * 0.70f),
                    radius = w * 0.82f * spreadBoost
                )
            )
        }
}

/**
 * Cross-version software-blurred studio bokeh backdrop (works identically on Android 7–16,
 * all OEM skins, and with Battery Saver ON — zero dependency on Android 12+ RenderEffect blur).
 */
@Composable
fun GlassBlurredBackdrop(
    modifier: Modifier = Modifier
) {
    val style = LocalGlassStyle.current
    if (!style.enabled) {
        Box(modifier = modifier.fillMaxSize().background(style.ambientBackgroundColor))
        return
    }
    val baseBg = style.ambientBackgroundColor
    val orb1 = style.ambientOrbPrimary
    val orb2 = style.ambientOrbSecondary
    val orb3 = style.ambientOrbTertiary
    val blurStep = (style.blurRadiusDp / 2f).roundToInt().coerceIn(0, 16)

    val blurredBokeh = remember(baseBg, orb1, orb2, orb3, blurStep) {
        val bw = 96
        val bh = 160
        val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bmp)
        canvas.drawColor(baseBg.toArgb())
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.style = Paint.Style.FILL }

        paint.color = orb1.copy(alpha = (orb1.alpha * 1.45f).coerceAtMost(0.90f)).toArgb()
        canvas.drawCircle(bw * 0.18f, bh * 0.14f, bw * 0.42f, paint)

        paint.color = orb2.copy(alpha = (orb2.alpha * 1.35f).coerceAtMost(0.85f)).toArgb()
        canvas.drawCircle(bw * 0.84f, bh * 0.38f, bw * 0.38f, paint)

        paint.color = orb3.copy(alpha = (orb3.alpha * 1.25f).coerceAtMost(0.88f)).toArgb()
        canvas.drawCircle(bw * 0.25f, bh * 0.68f, bw * 0.35f, paint)

        paint.color = orb1.copy(alpha = (orb1.alpha * 1.20f).coerceAtMost(0.80f)).toArgb()
        canvas.drawCircle(bw * 0.78f, bh * 0.86f, bw * 0.44f, paint)

        val finalBmp = if (blurStep > 0) {
            blurBitmapFast(bmp, radius = (blurStep * 0.85f).roundToInt().coerceIn(1, 14))
        } else {
            bmp
        }
        finalBmp.asImageBitmap()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawImage(
                    image = blurredBokeh,
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1)),
                    filterQuality = FilterQuality.Medium
                )
            }
    )
}

/**
 * Cross-version wood-grain & bokeh live preview backdrop used in Glassmorphism settings cards.
 * Uses [blurBitmapFast] so dragging the Blur slider visibly blurs the preview on EVERY Android
 * version (API 24–36+) instead of silently doing nothing on Android 11 and below.
 */
@Composable
fun GlassLivePreviewBackdrop(
    enabled: Boolean,
    blurRadiusDp: Float,
    modifier: Modifier = Modifier
) {
    val blurStep = if (enabled && blurRadiusDp > 0.5f) {
        (blurRadiusDp * 0.45f).roundToInt().coerceIn(1, 14)
    } else {
        0
    }
    val previewBitmap = remember(blurStep) {
        val bw = 180
        val bh = 90
        val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bmp)
        val gradPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, bw.toFloat(), bh.toFloat(),
                intArrayOf(
                    android.graphics.Color.parseColor("#4F2B13"),
                    android.graphics.Color.parseColor("#9C602D"),
                    android.graphics.Color.parseColor("#E8A33D"),
                    android.graphics.Color.parseColor("#331C0D")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, bw.toFloat(), bh.toFloat(), gradPaint)

        val shapePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        shapePaint.color = android.graphics.Color.parseColor("#CCFFE0A3")
        canvas.drawCircle(bw * 0.20f, bh * 0.34f, bh * 0.36f, shapePaint)

        shapePaint.color = android.graphics.Color.parseColor("#BB3B1F0F")
        canvas.drawCircle(bw * 0.80f, bh * 0.68f, bh * 0.40f, shapePaint)

        shapePaint.color = android.graphics.Color.parseColor("#99FFF3DF")
        canvas.drawRoundRect(bw * 0.14f, bh * 0.43f, bw * 0.86f, bh * 0.58f, 8f, 8f, shapePaint)

        val out = if (blurStep > 0) blurBitmapFast(bmp, blurStep) else bmp
        out.asImageBitmap()
    }

    Box(
        modifier = modifier.drawBehind {
            drawImage(
                image = previewBitmap,
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1)),
                filterQuality = FilterQuality.Medium
            )
        }
    )
}

/**
 * True while inside a live 3D viewer screen so 3D overlays and dialogs opened over
 * Filament SurfaceView skip backdrop blur for zero lag and lower battery usage.
 */
val LocalIsIn3DViewer = compositionLocalOf { false }

/**
 * Tracks how many non-3D popup dialogs are currently visible so the root app container
 * can smoothly blur the screen behind them without affecting 3D viewer screens.
 */
@Stable
class DialogBlurController {
    private var activeCount by mutableIntStateOf(0)
    val isAnyDialogOpen: Boolean get() = activeCount > 0

    fun acquire() {
        activeCount++
    }

    fun release() {
        if (activeCount > 0) activeCount--
    }
}

val LocalDialogBlurController = compositionLocalOf<DialogBlurController?> { null }

/**
 * Registers an open popup dialog with [LocalDialogBlurController] and applies Android 12+
 * window blur-behind when supported — skipped automatically inside 3D viewer screens.
 */
@Composable
fun RegisterDialogBackdropBlur() {
    val isIn3DViewer = LocalIsIn3DViewer.current
    val controller = LocalDialogBlurController.current
    DisposableEffect(isIn3DViewer, controller) {
        if (!isIn3DViewer && controller != null) {
            controller.acquire()
            onDispose { controller.release() }
        } else {
            onDispose { }
        }
    }
    if (!isIn3DViewer) {
        ApplyGlassDialogWindowBlur()
    }
}

/**
 * Applies real Android 12+ cross-window background blur behind Compose Dialogs and
 * modal overlays when the device enables window blur (skipped inside 3D viewer screens).
 */
@Composable
fun ApplyGlassDialogWindowBlur() {
    val style = LocalGlassStyle.current
    val isIn3DViewer = LocalIsIn3DViewer.current
    val view = LocalView.current
    val density = LocalDensity.current
    val blurPx = with(density) {
        if (!isIn3DViewer && style.enabled) style.blurRadiusDp.dp.roundToPx().coerceIn(0, 120) else 0
    }
    DisposableEffect(view, blurPx, style.enabled, isIn3DViewer) {
        val window = (view.parent as? DialogWindowProvider)?.window
        if (window != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                if (!isIn3DViewer && style.enabled && blurPx > 0) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    val lp = window.attributes
                    lp.blurBehindRadius = blurPx
                    window.attributes = lp
                    window.setBackgroundBlurRadius(blurPx)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    val lp = window.attributes
                    lp.blurBehindRadius = 0
                    window.attributes = lp
                    window.setBackgroundBlurRadius(0)
                }
            }
        }
        onDispose { }
    }
}
