package com.bilal.woodworks.ui.screens.settings.viewer

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bilal.woodworks.ui.theme.LocalGlassStyle

/**
 * Dynamic theme-reactive color tokens for flat Settings & Viewer Settings screens.
 * Reads directly from [MaterialTheme.colorScheme] and [LocalGlassStyle] so Light, Dark,
 * System themes and Warm Cream Glassmorphism apply seamlessly everywhere.
 */
object ViewerSettingsColors {
    val screenBg: Color
        @Composable get() = MaterialTheme.colorScheme.background

    val surface: Color
        @Composable get() = LocalGlassStyle.current.cardColor

    val surfaceSubtle: Color
        @Composable get() = LocalGlassStyle.current.subtleColor

    val divider: Color
        @Composable get() = LocalGlassStyle.current.dividerColor

    val border: Color
        @Composable get() = if (LocalGlassStyle.current.enabled) {
            LocalGlassStyle.current.borderTopColor
        } else {
            MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
        }

    val accent: Color
        @Composable get() = MaterialTheme.colorScheme.primary

    val onAccent: Color
        @Composable get() = MaterialTheme.colorScheme.onPrimary

    val textPrimary: Color
        @Composable get() = MaterialTheme.colorScheme.onBackground

    val textSecondary: Color
        @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant

    val textValue: Color
        @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant

    val switchOff: Color
        @Composable get() = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)

    val switchThumb: Color
        @Composable get() = MaterialTheme.colorScheme.onPrimary

    val switchThumbOff: Color
        @Composable get() = MaterialTheme.colorScheme.surface

    // Viewport preview theme palette (intentionally fixed to accurately preview each 3D studio theme)
    val warmBg = Color(0xFF3A2E23)
    val warmBgBottom = Color(0xFF281F17)
    val warmGrid = Color(0xFF6B5642)
    val warmBoxTop = Color(0xFFC89B6E)
    val warmBoxLeft = Color(0xFF9B6E46)
    val warmBoxRight = Color(0xFF7D5635)
    val warmBoxEdge = Color(0xFFE8C8A0)

    val cadBg = Color(0xFFEBF2F8)
    val cadBgBottom = Color(0xFFD9E6F2)
    val cadGrid = Color(0xFFAABCCF)
    val cadBoxTop = Color(0xFFC59B70)
    val cadBoxLeft = Color(0xFFA1764C)
    val cadBoxRight = Color(0xFF835E3A)
    val cadBoxEdge = Color(0xFF1E293B)

    val darkBg = Color(0xFF1E2228)
    val darkBgBottom = Color(0xFF14171C)
    val darkGrid = Color(0xFF3A424D)
    val darkBoxTop = Color(0xFFB88B60)
    val darkBoxLeft = Color(0xFF8E633D)
    val darkBoxRight = Color(0xFF6B482B)
    val darkBoxEdge = Color(0xFFCBD5E1)

    // Axis indicators (X = red, Y = green, Z = blue)
    val axisX = Color(0xFFE5534B)
    val axisY = Color(0xFF4CAF6A)
    val axisZ = Color(0xFF4E9AE6)

    // Theme tile mini swatches
    val tileWarmBg = Color(0xFFEFE6D8)
    val tileWarmGrid = Color(0xFFC4B39D)
    val tileWarmWire = Color(0xFF3A2C22)

    val tileCadBg = Color(0xFFF0F6FC)
    val tileCadGrid = Color(0xFFC4D3E1)
    val tileCadWire = Color(0xFF1E293B)

    val tileDarkBg = Color(0xFF20252C)
    val tileDarkGrid = Color(0xFF475569)
    val tileDarkWire = Color(0xFFE2E8F0)

    val previewChipBg = Color(0xCC16110C)
    val previewChipText = Color(0xFFF1E9DF)
    val scrim = Color(0x73000000)
}

/**
 * Centralized spacing, sizing, and typography tokens for Settings & Viewer Settings on an 8dp grid.
 */
object ViewerSettingsDimens {
    val none = 0.dp
    val grid = 8.dp
    val halfGrid = 4.dp
    val sidePadding = 16.dp
    val rowMinHeight = 48.dp
    val touchTarget = 48.dp
    val dividerThickness = 1.dp
    val borderWidth = 1.dp
    val selectedBorderWidth = 1.5.dp
    val subRowIndent = 24.dp

    val searchHeight = 52.dp
    val searchRadius = 26.dp
    val previewHeight = 132.dp
    val previewRadius = 24.dp
    val segmentedRadius = 24.dp
    val segmentedInnerRadius = 20.dp
    val segmentedHeight = 40.dp
    val segmentedPadding = 4.dp
    val sheetTopRadius = 28.dp
    val tileRadius = 20.dp
    val tileSwatchHeight = 52.dp
    val tileSwatchRadius = 14.dp
    val tileCheckBadgeSize = 22.dp
    val tileCheckIconSize = 14.dp
    val buttonRadius = 24.dp
    val buttonHeight = 50.dp
    val chipRadius = 18.dp
    val iconSize = 20.dp
    val smallIconSize = 18.dp
    val chevronSize = 18.dp
    val switchWidth = 52.dp
    val switchHeight = 30.dp
    val switchThumbSize = 22.dp
    val switchThumbPadding = 4.dp
    val topBarHeight = 64.dp
    val sheetHandleWidth = 40.dp
    val sheetHandleHeight = 4.dp
    val sheetHandleRadius = 2.dp
    val sheetMaxBottomPadding = 20.dp
    val previewChipStroke = 1.dp
    val listBottomPadding = 32.dp
    val resetSlotMinWidth = 48.dp
    val rateSwatchSize = 24.dp

    val topBarTitleSize = 22.sp
    val titleSize = 15.sp
    val subtitleSize = 12.sp
    val valueSize = 13.sp
    val captionSize = 11.sp
}
