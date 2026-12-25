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
import com.bilal.woodworks.domain.model.JointType
import com.bilal.woodworks.domain.model.JoineryConnectMode
import com.bilal.woodworks.domain.model.WorkshopTool
import com.bilal.woodworks.domain.units.UnitSystem
import com.bilal.woodworks.ui.theme.DEFAULT_GLASS_BLUR_DP
import com.bilal.woodworks.ui.theme.DEFAULT_GLASS_OPACITY
import com.bilal.woodworks.ui.theme.GlassTintPreset
import com.bilal.woodworks.ui.theme.MAX_GLASS_BLUR_DP
import com.bilal.woodworks.ui.theme.MAX_GLASS_OPACITY
import com.bilal.woodworks.ui.theme.MIN_GLASS_BLUR_DP
import com.bilal.woodworks.ui.theme.MIN_GLASS_OPACITY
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
enum class LightingPreset {
    STUDIO,
    DAYLIGHT,
    WORKSHOP,
    SOFT,
    DRAMATIC
}

@Serializable
enum class AiResponseLanguage {
    AUTO,
    ENGLISH,
    ROMAN_URDU,
    URDU
}

@Serializable
enum class AiResponseStyle {
    CONCISE,
    BALANCED,
    DETAILED
}

@Serializable
enum class AiModelPreference {
    SMART,
    FAST
}

@Serializable
enum class AiProviderType(
    val defaultBaseUrl: String,
    val defaultSmartModel: String,
    val defaultFastModel: String
) {
    FIREBASE_DEFAULT(
        defaultBaseUrl = "",
        defaultSmartModel = "gemini-4-hydrogen",
        defaultFastModel = "gemini-3.5-flash-lite"
    ),
    GEMINI_API_KEY(
        defaultBaseUrl = "https://generativelanguage.googleapis.com",
        defaultSmartModel = "gemini-2.5-flash",
        defaultFastModel = "gemini-2.5-flash-lite"
    ),
    OPENAI(
        defaultBaseUrl = "https://api.openai.com/v1",
        defaultSmartModel = "gpt-4o-mini",
        defaultFastModel = "gpt-4o-mini"
    ),
    OPENROUTER(
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        defaultSmartModel = "openai/gpt-4o-mini",
        defaultFastModel = "google/gemini-2.0-flash-lite-001"
    ),
    GROQ(
        defaultBaseUrl = "https://api.groq.com/openai/v1",
        defaultSmartModel = "llama-3.3-70b-versatile",
        defaultFastModel = "llama-3.1-8b-instant"
    ),
    CUSTOM_OPENAI_COMPATIBLE(
        defaultBaseUrl = "",
        defaultSmartModel = "",
        defaultFastModel = ""
    )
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
    val viewerLightingPreset: LightingPreset = LightingPreset.STUDIO,
    val viewerShadowsEnabled: Boolean = true,
    val viewerLightAzimuthDeg: Float = 38f,
    val viewerLightElevationDeg: Float = 52f,
    val viewerShadowIntensity: Float = 0.65f,
    val viewerCameraSensitivity: Float = 1.0f,
    val viewerSmartGuidesEnabled: Boolean = true,
    val viewerGizmoSize: GizmoSize = GizmoSize.MEDIUM,
    val viewerGizmoToolMode: GizmoToolMode = GizmoToolMode.ALL_IN_ONE,
    val viewerGizmoFlipSensitivity: Float = 1.0f,
    val viewerGizmoRotationSensitivity: Float = 1.0f,
    val viewerGizmoScalingSensitivity: Float = 1.0f,
    val joineryConnectMode: JoineryConnectMode = JoineryConnectMode.AUTO_SMART,
    /** Unified default joint type for new/auto joints; null means Auto Smart chooses best valid joint. */
    val defaultJointType: JointType? = null,
    val jointContactToleranceMm: Float = 4.0f,
    val showJointsInViewer: Boolean = false,
    val showAdvancedJoints: Boolean = false,
    val myWorkshopTools: Set<WorkshopTool> = WorkshopTool.defaultAll,
    val aiAssistEnabled: Boolean = true,
    val aiResponseLanguage: AiResponseLanguage = AiResponseLanguage.AUTO,
    val aiResponseStyle: AiResponseStyle = AiResponseStyle.BALANCED,
    val aiModelPreference: AiModelPreference = AiModelPreference.SMART,
    val aiIncludeFinishInPlan: Boolean = true,
    val aiIncludeJointsInPlan: Boolean = true,
    val aiProviderType: AiProviderType = AiProviderType.FIREBASE_DEFAULT,
    val aiCustomBaseUrl: String = "",
    val aiCustomModelId: String = "",
    val glassmorphismEnabled: Boolean = true,
    val glassOpacity: Float = DEFAULT_GLASS_OPACITY,
    val glassBlurRadiusDp: Float = DEFAULT_GLASS_BLUR_DP,
    val glassTintPreset: GlassTintPreset = GlassTintPreset.WARM_CREAM,
    val glassBorderEnabled: Boolean = true,
    val glassShadowEnabled: Boolean = true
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
        val VIEWER_LIGHTING_PRESET = stringPreferencesKey("viewer_lighting_preset")
        val VIEWER_SHADOWS_ENABLED = booleanPreferencesKey("viewer_shadows_enabled")
        val VIEWER_LIGHT_AZIMUTH_DEG = floatPreferencesKey("viewer_light_azimuth_deg")
        val VIEWER_LIGHT_ELEVATION_DEG = floatPreferencesKey("viewer_light_elevation_deg")
        val VIEWER_SHADOW_INTENSITY = floatPreferencesKey("viewer_shadow_intensity")
        val VIEWER_CAMERA_SENSITIVITY = floatPreferencesKey("viewer_camera_sensitivity")
        val VIEWER_SMART_GUIDES = booleanPreferencesKey("viewer_smart_guides")
        val VIEWER_GIZMO_SIZE = stringPreferencesKey("viewer_gizmo_size")
        val VIEWER_GIZMO_TOOL_MODE = stringPreferencesKey("viewer_gizmo_tool_mode")
        val VIEWER_GIZMO_FLIP_SENS = floatPreferencesKey("viewer_gizmo_flip_sensitivity")
        val VIEWER_GIZMO_ROT_SENS = floatPreferencesKey("viewer_gizmo_rotation_sensitivity")
        val VIEWER_GIZMO_SCALE_SENS = floatPreferencesKey("viewer_gizmo_scaling_sensitivity")
        val JOINERY_CONNECT_MODE = stringPreferencesKey("joinery_connect_mode")
        val DEFAULT_JOINERY_TEMPLATE = stringPreferencesKey("default_joinery_template")
        val JOINT_CONTACT_TOLERANCE_MM = floatPreferencesKey("joint_contact_tolerance_mm")
        val SHOW_JOINTS_IN_VIEWER = booleanPreferencesKey("show_joints_in_viewer")
        val SHOW_ADVANCED_JOINTS = booleanPreferencesKey("show_advanced_joints")
        val MY_WORKSHOP_TOOLS = stringPreferencesKey("my_workshop_tools")
        val AI_ASSIST_ENABLED = booleanPreferencesKey("ai_assist_enabled")
        val AI_RESPONSE_LANGUAGE = stringPreferencesKey("ai_response_language")
        val AI_RESPONSE_STYLE = stringPreferencesKey("ai_response_style")
        val AI_MODEL_PREFERENCE = stringPreferencesKey("ai_model_preference")
        val AI_INCLUDE_FINISH_IN_PLAN = booleanPreferencesKey("ai_include_finish_in_plan")
        val AI_INCLUDE_JOINTS_IN_PLAN = booleanPreferencesKey("ai_include_joints_in_plan")
        val AI_PROVIDER_TYPE = stringPreferencesKey("ai_provider_type")
        val AI_CUSTOM_BASE_URL = stringPreferencesKey("ai_custom_base_url")
        val AI_CUSTOM_MODEL_ID = stringPreferencesKey("ai_custom_model_id")
        val GLASSMORPHISM_ENABLED = booleanPreferencesKey("glassmorphism_enabled")
        val GLASS_OPACITY = floatPreferencesKey("glass_opacity")
        val GLASS_BLUR_RADIUS_DP = floatPreferencesKey("glass_blur_radius_dp")
        val GLASS_TINT_PRESET = stringPreferencesKey("glass_tint_preset")
        val GLASS_BORDER_ENABLED = booleanPreferencesKey("glass_border_enabled")
        val GLASS_SHADOW_ENABLED = booleanPreferencesKey("glass_shadow_enabled")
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
            viewerLightingPreset = prefs[Keys.VIEWER_LIGHTING_PRESET]?.let {
                runCatching { LightingPreset.valueOf(it) }.getOrNull()
            } ?: LightingPreset.STUDIO,
            viewerShadowsEnabled = prefs[Keys.VIEWER_SHADOWS_ENABLED] ?: true,
            viewerLightAzimuthDeg = (prefs[Keys.VIEWER_LIGHT_AZIMUTH_DEG] ?: 38f).coerceIn(0f, 360f),
            viewerLightElevationDeg = (prefs[Keys.VIEWER_LIGHT_ELEVATION_DEG] ?: 52f).coerceIn(15f, 85f),
            viewerShadowIntensity = (prefs[Keys.VIEWER_SHADOW_INTENSITY] ?: 0.65f).coerceIn(0.15f, 1.0f),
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
            defaultJointType = prefs[Keys.DEFAULT_JOINERY_TEMPLATE]?.let { JointType.fromLegacyName(it) },
            jointContactToleranceMm = (prefs[Keys.JOINT_CONTACT_TOLERANCE_MM] ?: 4.0f).coerceIn(0.5f, 15.0f),
            showJointsInViewer = prefs[Keys.SHOW_JOINTS_IN_VIEWER] ?: false,
            showAdvancedJoints = prefs[Keys.SHOW_ADVANCED_JOINTS] ?: false,
            myWorkshopTools = prefs[Keys.MY_WORKSHOP_TOOLS]
                ?.split(",")
                ?.mapNotNull { token -> runCatching { WorkshopTool.valueOf(token.trim()) }.getOrNull() }
                ?.toSet()
                ?.takeIf { it.isNotEmpty() }
                ?: WorkshopTool.defaultAll,
            aiAssistEnabled = prefs[Keys.AI_ASSIST_ENABLED] ?: true,
            aiResponseLanguage = prefs[Keys.AI_RESPONSE_LANGUAGE]?.let {
                runCatching { AiResponseLanguage.valueOf(it) }.getOrNull()
            } ?: AiResponseLanguage.AUTO,
            aiResponseStyle = prefs[Keys.AI_RESPONSE_STYLE]?.let {
                runCatching { AiResponseStyle.valueOf(it) }.getOrNull()
            } ?: AiResponseStyle.BALANCED,
            aiModelPreference = prefs[Keys.AI_MODEL_PREFERENCE]?.let {
                runCatching { AiModelPreference.valueOf(it) }.getOrNull()
            } ?: AiModelPreference.SMART,
            aiIncludeFinishInPlan = prefs[Keys.AI_INCLUDE_FINISH_IN_PLAN] ?: true,
            aiIncludeJointsInPlan = prefs[Keys.AI_INCLUDE_JOINTS_IN_PLAN] ?: true,
            aiProviderType = prefs[Keys.AI_PROVIDER_TYPE]?.let {
                runCatching { AiProviderType.valueOf(it) }.getOrNull()
            } ?: AiProviderType.FIREBASE_DEFAULT,
            aiCustomBaseUrl = prefs[Keys.AI_CUSTOM_BASE_URL] ?: "",
            aiCustomModelId = prefs[Keys.AI_CUSTOM_MODEL_ID] ?: "",
            glassmorphismEnabled = prefs[Keys.GLASSMORPHISM_ENABLED] ?: true,
            glassOpacity = (prefs[Keys.GLASS_OPACITY] ?: DEFAULT_GLASS_OPACITY).coerceIn(MIN_GLASS_OPACITY, MAX_GLASS_OPACITY),
            glassBlurRadiusDp = (prefs[Keys.GLASS_BLUR_RADIUS_DP] ?: DEFAULT_GLASS_BLUR_DP).coerceIn(MIN_GLASS_BLUR_DP, MAX_GLASS_BLUR_DP),
            glassTintPreset = prefs[Keys.GLASS_TINT_PRESET]?.let {
                runCatching { GlassTintPreset.valueOf(it) }.getOrNull()
            } ?: GlassTintPreset.WARM_CREAM,
            glassBorderEnabled = prefs[Keys.GLASS_BORDER_ENABLED] ?: true,
            glassShadowEnabled = prefs[Keys.GLASS_SHADOW_ENABLED] ?: true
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

    suspend fun setGlassmorphismEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.GLASSMORPHISM_ENABLED] = enabled }
    }

    suspend fun setGlassOpacity(opacity: Float) {
        context.dataStore.edit { it[Keys.GLASS_OPACITY] = opacity.coerceIn(MIN_GLASS_OPACITY, MAX_GLASS_OPACITY) }
    }

    suspend fun setGlassBlurRadiusDp(radiusDp: Float) {
        context.dataStore.edit { it[Keys.GLASS_BLUR_RADIUS_DP] = radiusDp.coerceIn(MIN_GLASS_BLUR_DP, MAX_GLASS_BLUR_DP) }
    }

    suspend fun setGlassTintPreset(preset: GlassTintPreset) {
        context.dataStore.edit { it[Keys.GLASS_TINT_PRESET] = preset.name }
    }

    suspend fun setGlassBorderEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.GLASS_BORDER_ENABLED] = enabled }
    }

    suspend fun setGlassShadowEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.GLASS_SHADOW_ENABLED] = enabled }
    }

    suspend fun applyGlassPreset(
        enabled: Boolean = true,
        opacity: Float,
        blurRadiusDp: Float,
        tintPreset: GlassTintPreset? = null,
        borderEnabled: Boolean = true,
        shadowEnabled: Boolean = true
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.GLASSMORPHISM_ENABLED] = enabled
            prefs[Keys.GLASS_OPACITY] = opacity.coerceIn(MIN_GLASS_OPACITY, MAX_GLASS_OPACITY)
            prefs[Keys.GLASS_BLUR_RADIUS_DP] = blurRadiusDp.coerceIn(MIN_GLASS_BLUR_DP, MAX_GLASS_BLUR_DP)
            if (tintPreset != null) prefs[Keys.GLASS_TINT_PRESET] = tintPreset.name
            prefs[Keys.GLASS_BORDER_ENABLED] = borderEnabled
            prefs[Keys.GLASS_SHADOW_ENABLED] = shadowEnabled
        }
    }

    suspend fun updateViewerSettings(
        showGrid: Boolean? = null,
        gridSpacingMm: Int? = null,
        showAxes: Boolean? = null,
        showDimensions: Boolean? = null,
        showAllDimensions: Boolean? = null,
        viewportTheme: ViewportTheme? = null,
        lightingBrightness: Float? = null,
        lightingPreset: LightingPreset? = null,
        shadowsEnabled: Boolean? = null,
        lightAzimuthDeg: Float? = null,
        lightElevationDeg: Float? = null,
        shadowIntensity: Float? = null,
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
            lightingPreset?.let { prefs[Keys.VIEWER_LIGHTING_PRESET] = it.name }
            shadowsEnabled?.let { prefs[Keys.VIEWER_SHADOWS_ENABLED] = it }
            lightAzimuthDeg?.let { prefs[Keys.VIEWER_LIGHT_AZIMUTH_DEG] = it.coerceIn(0f, 360f) }
            lightElevationDeg?.let { prefs[Keys.VIEWER_LIGHT_ELEVATION_DEG] = it.coerceIn(15f, 85f) }
            shadowIntensity?.let { prefs[Keys.VIEWER_SHADOW_INTENSITY] = it.coerceIn(0.15f, 1.0f) }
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

    suspend fun setDefaultJointType(jointType: JointType?) {
        context.dataStore.edit { it[Keys.DEFAULT_JOINERY_TEMPLATE] = jointType?.name ?: "AUTO_SMART" }
    }

    suspend fun setJointContactToleranceMm(toleranceMm: Float) {
        context.dataStore.edit { it[Keys.JOINT_CONTACT_TOLERANCE_MM] = toleranceMm.coerceIn(0.5f, 15.0f) }
    }

    suspend fun setShowJointsInViewer(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_JOINTS_IN_VIEWER] = show }
    }

    suspend fun setShowAdvancedJoints(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_ADVANCED_JOINTS] = show }
    }

    suspend fun setMyWorkshopTools(tools: Set<WorkshopTool>) {
        val serialized = tools.ifEmpty { setOf(WorkshopTool.HAND_TOOLS) }.joinToString(",") { it.name }
        context.dataStore.edit { it[Keys.MY_WORKSHOP_TOOLS] = serialized }
    }

    suspend fun updateAiSettings(
        assistEnabled: Boolean? = null,
        responseLanguage: AiResponseLanguage? = null,
        responseStyle: AiResponseStyle? = null,
        modelPreference: AiModelPreference? = null,
        includeFinishInPlan: Boolean? = null,
        includeJointsInPlan: Boolean? = null,
        providerType: AiProviderType? = null,
        customBaseUrl: String? = null,
        customModelId: String? = null
    ) {
        context.dataStore.edit { prefs ->
            assistEnabled?.let { prefs[Keys.AI_ASSIST_ENABLED] = it }
            responseLanguage?.let { prefs[Keys.AI_RESPONSE_LANGUAGE] = it.name }
            responseStyle?.let { prefs[Keys.AI_RESPONSE_STYLE] = it.name }
            modelPreference?.let { prefs[Keys.AI_MODEL_PREFERENCE] = it.name }
            includeFinishInPlan?.let { prefs[Keys.AI_INCLUDE_FINISH_IN_PLAN] = it }
            includeJointsInPlan?.let { prefs[Keys.AI_INCLUDE_JOINTS_IN_PLAN] = it }
            providerType?.let { prefs[Keys.AI_PROVIDER_TYPE] = it.name }
            customBaseUrl?.let { prefs[Keys.AI_CUSTOM_BASE_URL] = it.trim() }
            customModelId?.let { prefs[Keys.AI_CUSTOM_MODEL_ID] = it.trim() }
        }
    }

    suspend fun resetAiSettings() {
        updateAiSettings(
            assistEnabled = true,
            responseLanguage = AiResponseLanguage.AUTO,
            responseStyle = AiResponseStyle.BALANCED,
            modelPreference = AiModelPreference.SMART,
            includeFinishInPlan = true,
            includeJointsInPlan = true,
            providerType = AiProviderType.FIREBASE_DEFAULT,
            customBaseUrl = "",
            customModelId = ""
        )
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
            prefs[Keys.VIEWER_LIGHTING_PRESET] = settings.viewerLightingPreset.name
            prefs[Keys.VIEWER_SHADOWS_ENABLED] = settings.viewerShadowsEnabled
            prefs[Keys.VIEWER_LIGHT_AZIMUTH_DEG] = settings.viewerLightAzimuthDeg
            prefs[Keys.VIEWER_LIGHT_ELEVATION_DEG] = settings.viewerLightElevationDeg
            prefs[Keys.VIEWER_SHADOW_INTENSITY] = settings.viewerShadowIntensity
            prefs[Keys.VIEWER_CAMERA_SENSITIVITY] = settings.viewerCameraSensitivity
            prefs[Keys.VIEWER_SMART_GUIDES] = settings.viewerSmartGuidesEnabled
            prefs[Keys.VIEWER_GIZMO_SIZE] = settings.viewerGizmoSize.name
            prefs[Keys.VIEWER_GIZMO_TOOL_MODE] = settings.viewerGizmoToolMode.name
            prefs[Keys.VIEWER_GIZMO_FLIP_SENS] = settings.viewerGizmoFlipSensitivity
            prefs[Keys.VIEWER_GIZMO_ROT_SENS] = settings.viewerGizmoRotationSensitivity
            prefs[Keys.VIEWER_GIZMO_SCALE_SENS] = settings.viewerGizmoScalingSensitivity
            prefs[Keys.JOINERY_CONNECT_MODE] = settings.joineryConnectMode.name
            prefs[Keys.DEFAULT_JOINERY_TEMPLATE] = settings.defaultJointType?.name ?: "AUTO_SMART"
            prefs[Keys.JOINT_CONTACT_TOLERANCE_MM] = settings.jointContactToleranceMm.coerceIn(0.5f, 15.0f)
            prefs[Keys.SHOW_JOINTS_IN_VIEWER] = settings.showJointsInViewer
            prefs[Keys.SHOW_ADVANCED_JOINTS] = settings.showAdvancedJoints
            prefs[Keys.MY_WORKSHOP_TOOLS] = settings.myWorkshopTools
                .ifEmpty { setOf(WorkshopTool.HAND_TOOLS) }
                .joinToString(",") { it.name }
            prefs[Keys.AI_ASSIST_ENABLED] = settings.aiAssistEnabled
            prefs[Keys.AI_RESPONSE_LANGUAGE] = settings.aiResponseLanguage.name
            prefs[Keys.AI_RESPONSE_STYLE] = settings.aiResponseStyle.name
            prefs[Keys.AI_MODEL_PREFERENCE] = settings.aiModelPreference.name
            prefs[Keys.AI_INCLUDE_FINISH_IN_PLAN] = settings.aiIncludeFinishInPlan
            prefs[Keys.AI_INCLUDE_JOINTS_IN_PLAN] = settings.aiIncludeJointsInPlan
            prefs[Keys.AI_PROVIDER_TYPE] = settings.aiProviderType.name
            prefs[Keys.AI_CUSTOM_BASE_URL] = settings.aiCustomBaseUrl
            prefs[Keys.AI_CUSTOM_MODEL_ID] = settings.aiCustomModelId
            prefs[Keys.GLASSMORPHISM_ENABLED] = settings.glassmorphismEnabled
            prefs[Keys.GLASS_OPACITY] = settings.glassOpacity.coerceIn(MIN_GLASS_OPACITY, MAX_GLASS_OPACITY)
            prefs[Keys.GLASS_BLUR_RADIUS_DP] = settings.glassBlurRadiusDp.coerceIn(MIN_GLASS_BLUR_DP, MAX_GLASS_BLUR_DP)
            prefs[Keys.GLASS_TINT_PRESET] = settings.glassTintPreset.name
            prefs[Keys.GLASS_BORDER_ENABLED] = settings.glassBorderEnabled
            prefs[Keys.GLASS_SHADOW_ENABLED] = settings.glassShadowEnabled
        }
    }
}
