package com.bilal.woodworks.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Log
import com.bilal.woodworks.domain.ai.AiCompartmentHint
import com.bilal.woodworks.domain.ai.AiCustomPartHint
import com.bilal.woodworks.domain.ai.AiPhotoDesignEstimate
import com.bilal.woodworks.domain.model.AlmariDoorType
import com.bilal.woodworks.domain.model.DoorLeafType
import com.bilal.woodworks.domain.model.DoorStyle
import com.bilal.woodworks.domain.model.FinishType
import com.bilal.woodworks.domain.model.ProductType
import com.bilal.woodworks.domain.model.TableTopShape
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "AiPhotoDesignService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_IMAGE_EDGE_PX = 1024

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

interface AiPhotoDesignService {
    suspend fun loadScaledBitmap(context: Context, uri: Uri): Bitmap
    suspend fun analyzePhoto(
        bitmap: Bitmap,
        carpenterHint: String,
        isUrdu: Boolean,
        onStreamChars: (Int) -> Unit = {}
    ): AiPhotoDesignEstimate
}

class FirebaseAiPhotoDesignService : AiPhotoDesignService {

    private val designEstimateSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "productType" to Schema.enumeration(
                    values = ProductType.entries.map { it.name },
                    description = "Closest matching furniture/woodwork category"
                ),
                "title" to Schema.string(description = "Short descriptive woodwork title, max 40 chars"),
                "confidence" to Schema.enumeration(
                    values = listOf("HIGH", "MEDIUM", "LOW"),
                    description = "Confidence level of visual structure and dimension estimation"
                ),
                "overallWidthMm" to Schema.double(description = "Estimated overall width left-to-right in millimeters"),
                "overallHeightMm" to Schema.double(description = "Estimated overall height floor-to-top in millimeters"),
                "overallDepthMm" to Schema.double(description = "Estimated overall depth front-to-back in millimeters"),
                "primaryThicknessMm" to Schema.double(description = "Primary board or timber thickness in mm (e.g. 19.0 for sheet, 25.4 or 38.1 for solid wood)"),
                "primaryMaterialId" to Schema.enumeration(
                    values = listOf(
                        "sheet_plywood_19",
                        "sheet_laminate_19",
                        "sheet_mdf_16",
                        "sheet_lasani_16",
                        "wood_diyar",
                        "wood_sheesham",
                        "wood_kail",
                        "wood_partal"
                    ),
                    description = "Best matching primary structural material ID"
                ),
                "doorMaterialId" to Schema.enumeration(
                    values = listOf(
                        "sheet_laminate_19",
                        "sheet_plywood_19",
                        "sheet_mdf_16",
                        "sheet_lasani_16",
                        "wood_diyar",
                        "wood_sheesham"
                    ),
                    description = "Best matching door or front panel material ID"
                ),
                "finishType" to Schema.enumeration(
                    values = FinishType.entries.map { it.name },
                    description = "Estimated surface finish"
                ),
                "compartmentCount" to Schema.integer(description = "Number of vertical bays/compartments/panes/units (1 to 6)"),
                "doorType" to Schema.enumeration(
                    values = AlmariDoorType.entries.map { it.name },
                    description = "Door opening style for almari or cabinet"
                ),
                "doorStyle" to Schema.enumeration(
                    values = DoorStyle.entries.map { it.name },
                    description = "Door leaf style when productType is DOOR_CHOWKHAT"
                ),
                "doorLeafType" to Schema.enumeration(
                    values = DoorLeafType.entries.map { it.name },
                    description = "Single or double door leaf"
                ),
                "doorPanelCount" to Schema.integer(description = "Vertical panel count for panel doors (1 to 5)"),
                "drawersCount" to Schema.integer(description = "Visible drawers count"),
                "shelvesCount" to Schema.integer(description = "Visible shelves or backrest slats count"),
                "hasHangerRod" to Schema.boolean(description = "True if hanging coat/clothes compartment is visible or typical"),
                "rackRowsCount" to Schema.integer(description = "Row count when productType is SHELF_RACK (2 to 7)"),
                "rackColsCount" to Schema.integer(description = "Column count when productType is SHELF_RACK (1 to 6)"),
                "hasGlass" to Schema.boolean(description = "True if clear/frosted glass panels are visible"),
                "hasJali" to Schema.boolean(description = "True if wire mesh/jali or CNC screen is visible"),
                "hasGrill" to Schema.boolean(description = "True if metal MS security grill bars are visible"),
                "tableTopShape" to Schema.enumeration(
                    values = TableTopShape.entries.map { it.name },
                    description = "Top/seat silhouette shape"
                ),
                "chairHasArms" to Schema.boolean(description = "True if chair has armrests"),
                "compartments" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "label" to Schema.string(description = "Bay label e.g. Khana 1"),
                            "widthRatio" to Schema.double(description = "Relative width ratio compared to sibling bays (e.g. 1.0)"),
                            "shelvesCount" to Schema.integer(description = "Estimated internal shelves in this bay"),
                            "drawersCount" to Schema.integer(description = "Drawers in this bay"),
                            "hasHangerRod" to Schema.boolean(description = "Whether this bay has a hanging rod"),
                            "doorType" to Schema.enumeration(values = AlmariDoorType.entries.map { it.name }),
                            "doorCount" to Schema.integer(description = "Door count covering this bay (0, 1, or 2)")
                        )
                    ),
                    description = "Compartment or cabinet unit breakdown left-to-right for ALMARI or KITCHEN_CABINET"
                ),
                "customParts" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "name" to Schema.string(),
                            "preset" to Schema.enumeration(
                                values = listOf(
                                    "SHELF_BOARD",
                                    "VERTICAL_PARTITION",
                                    "BACK_PANEL",
                                    "LEG_POST",
                                    "RAIL_X",
                                    "RAIL_Z",
                                    "DOOR_HINGED",
                                    "DOOR_SLIDING",
                                    "DRAWER",
                                    "HANGER_ROD",
                                    "GLASS_PANEL",
                                    "MIRROR_PANEL",
                                    "JALI_PANEL"
                                )
                            ),
                            "orientation" to Schema.enumeration(
                                values = listOf(
                                    "FLAT_HORIZONTAL",
                                    "UPRIGHT_SIDE",
                                    "UPRIGHT_FRONT",
                                    "RAIL_X",
                                    "RAIL_Z",
                                    "FLAT_Z"
                                )
                            ),
                            "lengthMm" to Schema.double(),
                            "widthMm" to Schema.double(),
                            "thicknessMm" to Schema.double(),
                            "xMm" to Schema.double(description = "X center in mm (0 is horizontal center)"),
                            "yMm" to Schema.double(description = "Y center in mm above floor (0 is floor)"),
                            "zMm" to Schema.double(description = "Z center in mm (0 is center, +Z is front)"),
                            "materialId" to Schema.string()
                        )
                    ),
                    description = "Populate only when productType is CUSTOM for non-standard bespoke furniture"
                ),
                "assumptionsSummary" to Schema.string(
                    description = "Brief note explaining estimated proportions, visible features, and what measurements to verify on site"
                )
            ),
            optionalProperties = listOf(
                "doorMaterialId",
                "doorStyle",
                "doorLeafType",
                "doorPanelCount",
                "rackRowsCount",
                "rackColsCount",
                "hasGlass",
                "hasJali",
                "hasGrill",
                "tableTopShape",
                "chairHasArms",
                "compartments",
                "customParts"
            )
        )
    }

    private val systemPrompt by lazy {
        content {
            text(
                """
                You are an expert master carpenter and 3D CAD estimator.
                Inspect the uploaded furniture or woodwork photo (plus any carpenter notes) and estimate a parametric 3D woodwork specification in millimeters.
                Standard carpentry conventions to help estimate proportions accurately:
                - Sheet board furniture (Almari/Wardrobe, Kitchen Cabinet, Shelf Rack): 19mm board thickness (or 16mm MDF/Lasani). Typical wardrobe height 2133mm (7 ft), depth 550-610mm, bay width 450-650mm.
                - Base Kitchen Cabinet height ~863mm (34 in), depth ~610mm (24 in).
                - Standard Door with Chowkhat height ~2133mm (7 ft), width ~915-1067mm (3-3.5 ft), leaf thickness ~38mm, solid timber (wood_diyar or wood_sheesham).
                - Dining/Study Table height ~762mm (30 in), solid wood thickness ~25.4mm.
                - Chair total height ~914mm (seat ~457mm); Stool height ~457-610mm; Bed length ~2032mm (6.67ft).
                If the item clearly fits one of the 9 standard product types (ALMARI, TABLE, DOOR_CHOWKHAT, CHAIR, STOOL, BED, WINDOW_FRAME, KITCHEN_CABINET, SHELF_RACK), choose that exact productType and fill compartment/structure fields cleanly.
                Only choose CUSTOM when the structure is a unique bespoke piece (e.g., TV console with staggered boxes, study wall unit with desk, vanity with mirror) and provide clean customParts coordinates where yMm >= 0 is floor and xMm = 0 is horizontal center.
                """.trimIndent()
            )
        }
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = designEstimateSchema
                // Shared with internal thinking tokens; 4096 avoids ResponseStoppedException.
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    override suspend fun loadScaledBitmap(context: Context, uri: Uri): Bitmap = withContext(Dispatchers.IO) {
        val rawBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width.coerceAtLeast(1)
                val h = info.size.height.coerceAtLeast(1)
                val maxEdge = max(w, h)
                if (maxEdge > MAX_IMAGE_EDGE_PX) {
                    val scale = MAX_IMAGE_EDGE_PX.toFloat() / maxEdge.toFloat()
                    decoder.setTargetSize(
                        (w * scale).roundToInt().coerceAtLeast(1),
                        (h * scale).roundToInt().coerceAtLeast(1)
                    )
                }
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            var sampleSize = 1
            val maxEdge = max(bounds.outWidth, bounds.outHeight)
            while (maxEdge / sampleSize > MAX_IMAGE_EDGE_PX * 2) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            } ?: error("Unable to decode selected image")
            scaleDownIfNeeded(decoded)
        }
        scaleDownIfNeeded(rawBitmap)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap): Bitmap {
        val maxEdge = max(bitmap.width, bitmap.height)
        if (maxEdge <= MAX_IMAGE_EDGE_PX) return bitmap
        val ratio = MAX_IMAGE_EDGE_PX.toFloat() / maxEdge.toFloat()
        val targetW = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    override suspend fun analyzePhoto(
        bitmap: Bitmap,
        carpenterHint: String,
        isUrdu: Boolean,
        onStreamChars: (Int) -> Unit
    ): AiPhotoDesignEstimate {
        val hintSection = carpenterHint.trim().takeIf { it.isNotEmpty() }
            ?: "None provided; infer standard furniture dimensions from proportions."
        val summaryLanguage = if (isUrdu) {
            "Write assumptionsSummary in clear, simple Urdu (or Roman-friendly carpentry terms in Urdu script)."
        } else {
            "Write assumptionsSummary in clear, concise English for a carpenter."
        }

        val prompt = content {
            image(bitmap)
            text(
                """
                Analyze this woodwork/furniture photo and estimate a structured 3D build specification.
                Carpenter notes / known dimensions: $hintSection
                $summaryLanguage
                """.trimIndent()
            )
        }

        val jsonText = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamChars(buffer.length)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            error("AI model returned an empty response.")
        }
        return parseEstimateJson(jsonText)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private fun parseEstimateJson(rawJson: String): AiPhotoDesignEstimate {
        val obj = JSONObject(rawJson)

        val productType = enumOrDefault(obj.optString("productType"), ProductType.ALMARI)
        val title = obj.optString("title", "AI Woodwork Design")
        val confidence = obj.optString("confidence", "MEDIUM")
        val widthMm = obj.optDouble("overallWidthMm", 1500.0).takeIf { it.isFinite() && it > 0.0 } ?: 1500.0
        val heightMm = obj.optDouble("overallHeightMm", 1800.0).takeIf { it.isFinite() && it > 0.0 } ?: 1800.0
        val depthMm = obj.optDouble("overallDepthMm", 550.0).takeIf { it.isFinite() && it > 0.0 } ?: 550.0
        val thicknessMm = obj.optDouble("primaryThicknessMm", 19.0).takeIf { it.isFinite() && it > 0.0 } ?: 19.0

        val compartmentsJson = obj.optJSONArray("compartments")
        val compartments = if (compartmentsJson != null) {
            (0 until compartmentsJson.length()).map { i ->
                val c = compartmentsJson.getJSONObject(i)
                AiCompartmentHint(
                    label = c.optString("label", "Khana ${i + 1}"),
                    widthRatio = c.optDouble("widthRatio", 1.0).takeIf { it.isFinite() && it > 0.0 } ?: 1.0,
                    shelvesCount = c.optInt("shelvesCount", 2),
                    drawersCount = c.optInt("drawersCount", 0),
                    hasHangerRod = c.optBoolean("hasHangerRod", false),
                    doorType = enumOrDefault(c.optString("doorType"), AlmariDoorType.HINGED),
                    doorCount = c.optInt("doorCount", 1)
                )
            }
        } else {
            emptyList()
        }

        val customPartsJson = obj.optJSONArray("customParts")
        val customParts = if (customPartsJson != null) {
            (0 until customPartsJson.length()).map { i ->
                val p = customPartsJson.getJSONObject(i)
                AiCustomPartHint(
                    name = p.optString("name", "Part ${i + 1}"),
                    preset = p.optString("preset", "SHELF_BOARD"),
                    orientation = p.optString("orientation", "FLAT_HORIZONTAL"),
                    lengthMm = p.optDouble("lengthMm", 600.0).takeIf { it.isFinite() && it > 0.0 } ?: 600.0,
                    widthMm = p.optDouble("widthMm", 300.0).takeIf { it.isFinite() && it > 0.0 } ?: 300.0,
                    thicknessMm = p.optDouble("thicknessMm", 19.0).takeIf { it.isFinite() && it > 0.0 } ?: 19.0,
                    xMm = p.optDouble("xMm", 0.0).takeIf { it.isFinite() } ?: 0.0,
                    yMm = p.optDouble("yMm", 400.0).takeIf { it.isFinite() } ?: 400.0,
                    zMm = p.optDouble("zMm", 0.0).takeIf { it.isFinite() } ?: 0.0,
                    materialId = p.optString("materialId", "sheet_plywood_19")
                )
            }
        } else {
            emptyList()
        }

        return AiPhotoDesignEstimate(
            productType = productType,
            title = title,
            confidence = confidence,
            overallWidthMm = widthMm,
            overallHeightMm = heightMm,
            overallDepthMm = depthMm,
            primaryThicknessMm = thicknessMm,
            primaryMaterialId = obj.optString("primaryMaterialId", "sheet_plywood_19"),
            doorMaterialId = obj.optString("doorMaterialId", "sheet_laminate_19"),
            finishType = enumOrDefault(obj.optString("finishType"), FinishType.POLISH),
            compartmentCount = obj.optInt("compartmentCount", 3),
            doorType = enumOrDefault(obj.optString("doorType"), AlmariDoorType.HINGED),
            doorStyle = enumOrDefault(obj.optString("doorStyle"), DoorStyle.PANEL),
            doorLeafType = enumOrDefault(obj.optString("doorLeafType"), DoorLeafType.SINGLE),
            doorPanelCount = obj.optInt("doorPanelCount", 3),
            drawersCount = obj.optInt("drawersCount", 0),
            shelvesCount = obj.optInt("shelvesCount", 3),
            hasHangerRod = obj.optBoolean("hasHangerRod", false),
            rackRowsCount = obj.optInt("rackRowsCount", 4),
            rackColsCount = obj.optInt("rackColsCount", 3),
            hasGlass = obj.optBoolean("hasGlass", false),
            hasJali = obj.optBoolean("hasJali", false),
            hasGrill = obj.optBoolean("hasGrill", false),
            tableTopShape = enumOrDefault(obj.optString("tableTopShape"), TableTopShape.RECTANGLE),
            chairHasArms = obj.optBoolean("chairHasArms", false),
            compartments = compartments,
            customParts = customParts,
            assumptionsSummary = obj.optString("assumptionsSummary", "")
        )
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, fallback: T): T {
        if (raw.isNullOrBlank()) return fallback
        return runCatching { enumValueOf<T>(raw.trim().uppercase()) }.getOrDefault(fallback)
    }
}
