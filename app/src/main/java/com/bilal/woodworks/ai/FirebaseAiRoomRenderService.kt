package com.bilal.woodworks.ai

import android.graphics.Bitmap
import android.util.Log
import androidx.annotation.StringRes
import com.bilal.woodworks.R
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.MaterialFinishCatalog
import com.bilal.woodworks.domain.units.UnitConverter
import com.bilal.woodworks.domain.units.UnitSystem
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "AiRoomRenderService"
private const val RENDER_TIMEOUT_MS = 60_000L
private const val MAX_INPUT_EDGE_PX = 1024

enum class RoomRenderPreset(
    @StringRes val labelRes: Int,
    val environmentPrompt: String
) {
    MODERN_BEDROOM(
        labelRes = R.string.render_room_bedroom,
        environmentPrompt = "a calm modern minimalist bedroom with warm wide-plank oak flooring, soft off-white lime-plaster wall, gentle morning daylight coming from a linen-curtained side window, subtle bedside plant, realistic floor contact shadows"
    ),
    LUXURY_LIVING(
        labelRes = R.string.render_room_living,
        environmentPrompt = "a luxury contemporary living room with warm beige architectural plaster walls, polished cream travertine or marble floor with delicate reflections, soft natural daylight, a subtle indoor olive plant out of focus, editorial interior photography lighting"
    ),
    MODULAR_KITCHEN(
        labelRes = R.string.render_room_kitchen,
        environmentPrompt = "a bright modern kitchen interior with matte neutral stone backsplash, warm natural tile flooring, crisp recessed ceiling lights, subtle ceramic accessories on counters, natural daylight from the side"
    ),
    EXECUTIVE_STUDY(
        labelRes = R.string.render_room_office,
        environmentPrompt = "a refined architectural home office and study with warm muted walls, engineered walnut wood floor, soft golden afternoon window shadows across the floor, clean minimalist styling"
    ),
    DAYLIGHT_SHOWROOM(
        labelRes = R.string.render_room_showroom,
        environmentPrompt = "a high-end minimalist furniture gallery showroom with smooth warm terrazzo flooring, soft architectural skylight diffusion, clean seamless matte wall backdrop, museum-grade soft floor shadows"
    )
}

/**
 * Generates photorealistic client presentation renders from a clean 3D viewport capture
 * using Firebase AI Logic (`gemini-nano-banana-2.1`).
 * Never returns mock/procedural images on error — real errors are propagated to the UI.
 */
class FirebaseAiRoomRenderService {

    private val imageModel: GenerativeModel by lazy {
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(AspectRatio.LANDSCAPE_16x9)
                .setImageSize(ImageSize.SIZE_1K)
                .build()
        }
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = config
        )
    }

    suspend fun renderRealisticScene(
        cleanViewportBitmap: Bitmap,
        design: DesignModel,
        activeUnit: UnitSystem,
        preset: RoomRenderPreset,
        customStyleNote: String
    ): Bitmap {
        val scaledInput = withContext(Dispatchers.Default) {
            scaleDownIfNeeded(cleanViewportBitmap, MAX_INPUT_EDGE_PX)
        }
        val promptText = buildPrompt(design, activeUnit, preset, customStyleNote)

        try {
            val generated = withTimeout(RENDER_TIMEOUT_MS) {
                val response = imageModel.generateContent(
                    content {
                        image(scaledInput)
                        text(promptText)
                    }
                )
                val imagePart = response.candidates
                    .firstOrNull()
                    ?.content
                    ?.parts
                    ?.filterIsInstance<ImagePart>()
                    ?.firstOrNull()
                imagePart?.image
            }
            return generated
                ?: error("AI model returned no rendered image. Please try again.")
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI room render timed out after ${RENDER_TIMEOUT_MS}ms", e)
            throw IllegalStateException("AI render timed out after 60 seconds. Please retry.", e)
        } catch (e: QuotaExceededException) {
            Log.e(TAG, "AI room render quota exceeded", e)
            throw IllegalStateException("AI render quota reached. Please try again later or check Firebase billing plan.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI room render failed", e)
            throw e
        }
    }

    private fun buildPrompt(
        design: DesignModel,
        activeUnit: UnitSystem,
        preset: RoomRenderPreset,
        customStyleNote: String
    ): String {
        val wStr = UnitConverter.format(design.spec.overallWidthMm, activeUnit)
        val hStr = UnitConverter.format(design.spec.overallHeightMm, activeUnit)
        val dStr = UnitConverter.format(design.spec.overallDepthMm, activeUnit)
        val productLabel = design.title.ifBlank { design.productType.name.replace('_', ' ').lowercase() }

        val materials = design.parts
            .mapNotNull { part ->
                val finishName = part.surfaceFinishId?.let { id ->
                    MaterialFinishCatalog.quickWoodFinishes.firstOrNull { it.second.id == id }?.second?.name
                }
                val matName = part.materialId
                    .replace("sheet_", "")
                    .replace("wood_", "")
                    .replace('_', ' ')
                    .trim()
                val label = finishName?.takeIf { it.isNotBlank() } ?: matName
                label.takeIf { it.isNotBlank() }
            }
            .distinct()
            .take(4)
            .joinToString(", ")
            .ifBlank { "natural wood grain" }

        val customClause = customStyleNote.trim()
            .takeIf { it.isNotEmpty() }
            ?.let { "Additional client styling requests: $it." }
            .orEmpty()

        return """
            Turn this plain 3D CAD furniture draft into an indistinguishable, photorealistic DSLR interior photograph for a luxury carpentry client presentation.
            CRITICAL RULES:
            - Remove ALL flat 3D/CGI appearance, plain solid backgrounds, and studio-void edges completely.
            - Keep the EXACT furniture design from the reference: identical shape, camera angle, proportions, doors/drawers/panels/shelves count, handles, joints, wood grain direction, and color family. Do NOT redesign or invent extra furniture parts.
            - Product details: $productLabel, real-world dimensions $wStr W × $hStr H × $dStr D, materials: $materials.
            - Render real physical materials: fine tactile wood pores, natural matte/satin varnish reflections from the room window, crisp bevel highlights, realistic dark ambient occlusion inside grooves/corners, soft floor contact shadows, and bounced warm interior light.
            - Build a complete realistic room around the furniture: ${preset.environmentPrompt}. Include real architectural details like wall plaster texture, skirting baseboards, realistic flooring planks/tile joints, subtle natural window light streaks, and tasteful minimal props nearby without blocking the furniture.
            - Zero text, zero dimensions, zero watermarks, zero grid lines, zero UI labels, zero card borders.
            $customClause
            Captured on Sony A7R IV, 35mm architectural lens, natural HDR dynamic range, realistic warm shadows, tack-sharp interior photography.
        """.trimIndent()
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxEdgePx: Int): Bitmap {
        val maxEdge = max(bitmap.width, bitmap.height)
        if (maxEdge <= maxEdgePx) return bitmap
        val ratio = maxEdgePx.toFloat() / maxEdge.toFloat()
        val tw = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val th = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, tw, th, true)
    }
}
