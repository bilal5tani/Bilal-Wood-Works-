package com.bilal.woodworks.data.local.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.bilal.woodworks.domain.calc.GizmoSize
import com.bilal.woodworks.domain.calc.GizmoToolMode
import com.bilal.woodworks.domain.model.JoineryConnectMode
import com.bilal.woodworks.domain.model.JoineryPresetTemplate
import com.bilal.woodworks.domain.units.UnitSystem
import com.bilal.woodworks.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "woodcraft_prefs")

@Serializable
enum class ViewportTheme {
    WARM_STUDIO,
    LIGHT_CAD,
    DARK_STUDIO
}

@Serializable
data class AppSettings(
    val isUrdu: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val defaultUnit: UnitSystem = UnitSystem.FEET_INCHES_SUTAR,
    val shopName: String = "Al-Noor Woodworks",
    val shopPhone: String = "+92 300 0000000",
    val shopAddress: String = "Furniture Market, Main Road",
    val shopLogoPath: String? = null,
    val currencySymbol: String = "Rs.",
    val defaultTerms: String = "50% advance to start work. Balance on delivery. Delivery timeline 12-15 working days.",
    val viewerShowGrid: Boolean = true,
    val viewerGridSpacingMm: Int = 150,
    val viewerShowAxes: Boolean = true,
    val viewerShowDimensions: Boolean = true,
    val viewerShowAllDimensions: Boolean = true,
    val viewerTheme: ViewportTheme = ViewportTheme.WARM_STUDIO,
    val viewerLightingBrightness: Float = 1.0f,
    val viewerCameraSensitivity: Float = 1.0f,
    val viewerSmartGuidesEnabled: Boolean = true,
    val viewerGizmoSize: GizmoSize = GizmoSize.MEDIUM,
    val viewerGizmoToolMode: GizmoToolMode = GizmoToolMode.ALL_IN_ONE,
    val viewerGizmoFlipSensitivity: Float = 1.0f,
    val viewerGizmoRotationSensitivity: Float = 1.0f,
    val viewerGizmoScalingSensitivity: Float = 1.0f,
    val joineryConnectMode: JoineryConnectMode = JoineryConnectMode.AUTO_SMART,
    val defaultJoineryTemplate: JoineryPresetTemplate = JoineryPresetTemplate.AUTO_SMART
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val IS_URDU = booleanPreferencesKey("is_urdu")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEFAULT_UNIT = stringPreferencesKey("default_unit")
        val SHOP_NAME = stringPreferencesKey("shop_name")
        val SHOP_PHONE = stringPreferencesKey("shop_phone")
        val SHOP_ADDRESS = stringPreferencesKey("shop_address")
        val SHOP_LOGO_PATH = stringPreferencesKey("shop_logo_path")
        val CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
        val DEFAULT_TERMS = stringPreferencesKey("default_terms")
        val VIEWER_SHOW_GRID = booleanPreferencesKey("viewer_show_grid")
        val VIEWER_GRID_SPACING_MM = intPreferencesKey("viewer_grid_spacing_mm")
        val VIEWER_SHOW_AXES = booleanPreferencesKey("viewer_show_axes")
        val VIEWER_SHOW_DIMENSIONS = booleanPreferencesKey("viewer_show_dimensions")
        val VIEWER_SHOW_ALL_DIMENSIONS = booleanPreferencesKey("viewer_show_all_dimensions")
        val VIEWER_THEME = stringPreferencesKey("viewer_theme")
        val VIEWER_LIGHTING_BRIGHTNESS = floatPreferencesKey("viewer_lighting_brightness")
        val VIEWER_CAMERA_SENSITIVITY = floatPreferencesKey("viewer_camera_sensitivity")
        val VIEWER_SMART_GUIDES = booleanPreferencesKey("viewer_smart_guides")
        val VIEWER_GIZMO_SIZE = stringPreferencesKey("viewer_gizmo_size")
        val VIEWER_GIZMO_TOOL_MODE = stringPreferencesKey("viewer_gizmo_tool_mode")
        val VIEWER_GIZMO_FLIP_SENS = floatPreferencesKey("viewer_gizmo_flip_sensitivity")
        val VIEWER_GIZMO_ROT_SENS = floatPreferencesKey("viewer_gizmo_rotation_sensitivity")
        val VIEWER_GIZMO_SCALE_SENS = floatPreferencesKey("viewer_gizmo_scaling_sensitivity")
        val JOINERY_CONNECT_MODE = stringPreferencesKey("joinery_connect_mode")
        val DEFAULT_JOINERY_TEMPLATE = stringPreferencesKey("default_joinery_template")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            isUrdu = prefs[Keys.IS_URDU] ?: false,
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.LIGHT,
            defaultUnit = prefs[Keys.DEFAULT_UNIT]?.let { runCatching { UnitSystem.valueOf(it) }.getOrNull() }
                ?: UnitSystem.FEET_INCHES_SUTAR,
            shopName = prefs[Keys.SHOP_NAME] ?: "Al-Noor Woodworks",
            shopPhone = prefs[Keys.SHOP_PHONE] ?: "+92 300 0000000",
            shopAddress = prefs[Keys.SHOP_ADDRESS] ?: "Furniture Market, Main Road",
            shopLogoPath = prefs[Keys.SHOP_LOGO_PATH],
            currencySymbol = prefs[Keys.CURRENCY_SYMBOL] ?: "Rs.",
            defaultTerms = prefs[Keys.DEFAULT_TERMS]
                ?: "50% advance to start work. Balance on delivery. Delivery timeline 12-15 working days.",
            viewerShowGrid = prefs[Keys.VIEWER_SHOW_GRID] ?: true,
            viewerGridSpacingMm = (prefs[Keys.VIEWER_GRID_SPACING_MM] ?: 150).coerceIn(25, 600),
            viewerShowAxes = prefs[Keys.VIEWER_SHOW_AXES] ?: true,
            viewerShowDimensions = prefs[Keys.VIEWER_SHOW_DIMENSIONS] ?: true,
            viewerShowAllDimensions = prefs[Keys.VIEWER_SHOW_ALL_DIMENSIONS] ?: true,
            viewerTheme = prefs[Keys.VIEWER_THEME]?.let { runCatching { ViewportTheme.valueOf(it) }.getOrNull() }
                ?: ViewportTheme.WARM_STUDIO,
            viewerLightingBrightness = (prefs[Keys.VIEWER_LIGHTING_BRIGHTNESS] ?: 1.0f).coerceIn(0.6f, 1.5f),
            viewerCameraSensitivity = (prefs[Keys.VIEWER_CAMERA_SENSITIVITY] ?: 1.0f).coerceIn(0.5f, 1.8f),
            viewerSmartGuidesEnabled = prefs[Keys.VIEWER_SMART_GUIDES] ?: true,
            viewerGizmoSize = prefs[Keys.VIEWER_GIZMO_SIZE]?.let {
                runCatching { GizmoSize.valueOf(it) }.getOrNull()
            } ?: GizmoSize.MEDIUM,
            viewerGizmoToolMode = prefs[Keys.VIEWER_GIZMO_TOOL_MODE]?.let {
                runCatching { GizmoToolMode.valueOf(it) }.getOrNull()
            } ?: GizmoToolMode.ALL_IN_ONE,
            viewerGizmoFlipSensitivity = (prefs[Keys.VIEWER_GIZMO_FLIP_SENS] ?: 1.0f).coerceIn(0.2f, 2.0f),
            viewerGizmoRotationSensitivity = (prefs[Keys.VIEWER_GIZMO_ROT_SENS] ?: 1.0f).coerceIn(0.3f, 2.5f),
            viewerGizmoScalingSensitivity = (prefs[Keys.VIEWER_GIZMO_SCALE_SENS] ?: 1.0f).coerceIn(0.3f, 2.5f),
            joineryConnectMode = prefs[Keys.JOINERY_CONNECT_MODE]?.let {
                runCatching { JoineryConnectMode.valueOf(it) }.getOrNull()
            } ?: JoineryConnectMode.AUTO_SMART,
            defaultJoineryTemplate = prefs[Keys.DEFAULT_JOINERY_TEMPLATE]?.let {
                runCatching { JoineryPresetTemplate.valueOf(it) }.getOrNull()
            } ?: JoineryPresetTemplate.AUTO_SMART
        )
    }

    suspend fun getCurrent(): AppSettings = settingsFlow.first()

    suspend fun setLanguage(isUrdu: Boolean) {
        context.dataStore.edit { it[Keys.IS_URDU] = isUrdu }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDefaultUnit(unit: UnitSystem) {
        context.dataStore.edit { it[Keys.DEFAULT_UNIT] = unit.name }
    }

    suspend fun updateViewerSettings(
        showGrid: Boolean? = null,
        gridSpacingMm: Int? = null,
        showAxes: Boolean? = null,
        showDimensions: Boolean? = null,
        showAllDimensions: Boolean? = null,
        viewportTheme: ViewportTheme? = null,
        lightingBrightness: Float? = null,
        cameraSensitivity: Float? = null,
        smartGuidesEnabled: Boolean? = null,
        gizmoSize: GizmoSize? = null,
        gizmoToolMode: GizmoToolMode? = null,
        gizmoFlipSensitivity: Float? = null,
        gizmoRotationSensitivity: Float? = null,
        gizmoScalingSensitivity: Float? = null
    ) {
        context.dataStore.edit { prefs ->
            showGrid?.let { prefs[Keys.VIEWER_SHOW_GRID] = it }
            gridSpacingMm?.let { prefs[Keys.VIEWER_GRID_SPACING_MM] = it.coerceIn(25, 600) }
            showAxes?.let { prefs[Keys.VIEWER_SHOW_AXES] = it }
            showDimensions?.let { prefs[Keys.VIEWER_SHOW_DIMENSIONS] = it }
            showAllDimensions?.let { prefs[Keys.VIEWER_SHOW_ALL_DIMENSIONS] = it }
            viewportTheme?.let { prefs[Keys.VIEWER_THEME] = it.name }
            lightingBrightness?.let { prefs[Keys.VIEWER_LIGHTING_BRIGHTNESS] = it.coerceIn(0.6f, 1.5f) }
            cameraSensitivity?.let { prefs[Keys.VIEWER_CAMERA_SENSITIVITY] = it.coerceIn(0.5f, 1.8f) }
            smartGuidesEnabled?.let { prefs[Keys.VIEWER_SMART_GUIDES] = it }
            gizmoSize?.let { prefs[Keys.VIEWER_GIZMO_SIZE] = it.name }
            gizmoToolMode?.let { prefs[Keys.VIEWER_GIZMO_TOOL_MODE] = it.name }
            gizmoFlipSensitivity?.let { prefs[Keys.VIEWER_GIZMO_FLIP_SENS] = it.coerceIn(0.2f, 2.0f) }
            gizmoRotationSensitivity?.let { prefs[Keys.VIEWER_GIZMO_ROT_SENS] = it.coerceIn(0.3f, 2.5f) }
            gizmoScalingSensitivity?.let { prefs[Keys.VIEWER_GIZMO_SCALE_SENS] = it.coerceIn(0.3f, 2.5f) }
        }
    }

    suspend fun setJoineryConnectMode(mode: JoineryConnectMode) {
        context.dataStore.edit { it[Keys.JOINERY_CONNECT_MODE] = mode.name }
    }

    suspend fun setDefaultJoineryTemplate(template: JoineryPresetTemplate) {
        context.dataStore.edit { it[Keys.DEFAULT_JOINERY_TEMPLATE] = template.name }
    }

    suspend fun updateShopProfile(
        shopName: String,
        shopPhone: String,
        shopAddress: String,
        currencySymbol: String,
        defaultTerms: String,
        logoPath: String? = null
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SHOP_NAME] = shopName
            prefs[Keys.SHOP_PHONE] = shopPhone
            prefs[Keys.SHOP_ADDRESS] = shopAddress
            prefs[Keys.CURRENCY_SYMBOL] = currencySymbol
            prefs[Keys.DEFAULT_TERMS] = defaultTerms
            if (logoPath != null) prefs[Keys.SHOP_LOGO_PATH] = logoPath
        }
    }

    suspend fun restoreAll(settings: AppSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.IS_URDU] = settings.isUrdu
            prefs[Keys.THEME_MODE] = settings.themeMode.name
            prefs[Keys.DEFAULT_UNIT] = settings.defaultUnit.name
            prefs[Keys.SHOP_NAME] = settings.shopName
            prefs[Keys.SHOP_PHONE] = settings.shopPhone
            prefs[Keys.SHOP_ADDRESS] = settings.shopAddress
            prefs[Keys.CURRENCY_SYMBOL] = settings.currencySymbol
            prefs[Keys.DEFAULT_TERMS] = settings.defaultTerms
            if (settings.shopLogoPath != null) prefs[Keys.SHOP_LOGO_PATH] = settings.shopLogoPath
            prefs[Keys.VIEWER_SHOW_GRID] = settings.viewerShowGrid
            prefs[Keys.VIEWER_GRID_SPACING_MM] = settings.viewerGridSpacingMm
            prefs[Keys.VIEWER_SHOW_AXES] = settings.viewerShowAxes
            prefs[Keys.VIEWER_SHOW_DIMENSIONS] = settings.viewerShowDimensions
            prefs[Keys.VIEWER_SHOW_ALL_DIMENSIONS] = settings.viewerShowAllDimensions
            prefs[Keys.VIEWER_THEME] = settings.viewerTheme.name
            prefs[Keys.VIEWER_LIGHTING_BRIGHTNESS] = settings.viewerLightingBrightness
            prefs[Keys.VIEWER_CAMERA_SENSITIVITY] = settings.viewerCameraSensitivity
            prefs[Keys.VIEWER_SMART_GUIDES] = settings.viewerSmartGuidesEnabled
            prefs[Keys.VIEWER_GIZMO_SIZE] = settings.viewerGizmoSize.name
            prefs[Keys.VIEWER_GIZMO_TOOL_MODE] = settings.viewerGizmoToolMode.name
            prefs[Keys.VIEWER_GIZMO_FLIP_SENS] = settings.viewerGizmoFlipSensitivity
            prefs[Keys.VIEWER_GIZMO_ROT_SENS] = settings.viewerGizmoRotationSensitivity
            prefs[Keys.VIEWER_GIZMO_SCALE_SENS] = settings.viewerGizmoScalingSensitivity
            prefs[Keys.JOINERY_CONNECT_MODE] = settings.joineryConnectMode.name
            prefs[Keys.DEFAULT_JOINERY_TEMPLATE] = settings.defaultJoineryTemplate.name
        }
    }
}
