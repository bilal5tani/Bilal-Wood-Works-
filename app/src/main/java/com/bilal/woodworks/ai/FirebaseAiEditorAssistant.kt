package com.bilal.woodworks.ai

import android.util.Log
import com.bilal.woodworks.data.local.prefs.AiModelPreference
import com.bilal.woodworks.data.local.prefs.AiProviderType
import com.bilal.woodworks.data.local.prefs.AiResponseLanguage
import com.bilal.woodworks.data.local.prefs.AiResponseStyle
import com.bilal.woodworks.domain.calc.CostBreakdown
import com.bilal.woodworks.domain.calc.CuttingOptimizationResult
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.JointCatalog
import com.bilal.woodworks.domain.model.JointType
import com.bilal.woodworks.domain.model.MaterialFinishCatalog
import com.bilal.woodworks.domain.model.WoodPart
import com.bilal.woodworks.domain.units.UnitConverter
import com.bilal.woodworks.domain.units.UnitSystem
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import kotlin.math.roundToInt

private const val TAG = "AiEditorAssistant"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_CONTEXT_PARTS = 28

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

data class AiJointSuggestion(
    val partId: String,
    val partName: String,
    val jointType: JointType,
    val reason: String
)

data class AiActionPlan(
    val summary: String,
    val recommendedFinishId: String? = null,
    val recommendedFinishReason: String? = null,
    val jointSuggestions: List<AiJointSuggestion> = emptyList()
) {
    val hasApplicableChanges: Boolean
        get() = recommendedFinishId != null || jointSuggestions.isNotEmpty()
}

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false,
    val actionPlan: AiActionPlan? = null,
    val isApplied: Boolean = false,
    val errorText: String? = null
)

class FirebaseAiEditorAssistant {

    private val systemPrompt by lazy {
        content {
            text(SYSTEM_PROMPT_TEXT)
        }
    }

    private val actionPlanSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "summary" to Schema.string(
                    description = "Short workshop summary of recommended upgrades (2-3 sentences max)"
                ),
                "recommendedFinishId" to Schema.enumeration(
                    values = listOf(
                        "KEEP",
                        "oak_white",
                        "walnut_american",
                        "teak_burmese",
                        "maple_hard",
                        "mahogany_honduran"
                    ),
                    description = "Best matching wood texture finish for this piece, or KEEP to leave unchanged"
                ),
                "recommendedFinishReason" to Schema.string(
                    description = "Short reason why this wood finish fits the furniture"
                ),
                "jointSuggestions" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "partId" to Schema.string(description = "Exact partId from the provided design context"),
                            "jointType" to Schema.enumeration(
                                values = JointCatalog.allTypes.filter { it.isSpecified }.map { it.name },
                                description = "Best woodworking joint type for this part from the unified 24-type catalog"
                            ),
                            "reason" to Schema.string(description = "Brief 3-8 word workshop reason")
                        )
                    ),
                    description = "Concrete joint specifications to apply directly to parts in the 3D design (max 10 key structural parts)"
                )
            ),
            optionalProperties = listOf("recommendedFinishId", "recommendedFinishReason")
        )
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun createPlanModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = actionPlanSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryChatModel by lazy {
        createChatModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createChatModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val primaryPlanModel by lazy {
        createPlanModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackPlanModel by lazy {
        createPlanModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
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

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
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
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamReply(
        history: List<AiChatMessage>,
        userQuestion: String,
        designContext: String,
        responseLanguage: AiResponseLanguage = AiResponseLanguage.AUTO,
        responseStyle: AiResponseStyle = AiResponseStyle.BALANCED,
        modelPreference: AiModelPreference = AiModelPreference.SMART,
        isAppUrdu: Boolean = false,
        providerType: AiProviderType = AiProviderType.FIREBASE_DEFAULT,
        customApiKey: String? = null,
        customBaseUrl: String = "",
        customModelId: String = "",
        onPartialText: (String) -> Unit
    ): String {
        val languageInstruction = buildLanguageDirective(responseLanguage, isAppUrdu)
        val styleInstruction = buildStyleDirective(responseStyle)

        val composedPrompt = """
            Live 3D Design Context:
            $designContext

            Response Preferences:
            - $languageInstruction
            - $styleInstruction

            Carpenter Question:
            $userQuestion
        """.trimIndent()

        if (providerType != AiProviderType.FIREBASE_DEFAULT) {
            val apiKey = customApiKey?.trim().orEmpty()
            require(apiKey.isNotEmpty()) { "API key is missing for this provider." }
            return withTimeout(FALLBACK_TIMEOUT_MS) {
                CustomAiProviderClient.streamChatReply(
                    provider = providerType,
                    apiKey = apiKey,
                    customBaseUrl = customBaseUrl,
                    customModelId = customModelId,
                    modelPreference = modelPreference,
                    systemInstruction = SYSTEM_PROMPT_TEXT,
                    history = history,
                    userPrompt = composedPrompt,
                    onPartialText = onPartialText
                )
            }
        }

        val chatHistory: List<Content> = history
            .filter { !it.isStreaming && it.errorText == null && it.text.isNotBlank() }
            .takeLast(8)
            .map { msg ->
                val role = if (msg.isUser) "user" else "model"
                content(role) { text(msg.text) }
            }

        val streamingCollect: suspend (GenerativeModel) -> String = { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(composedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialText(buffer.toString())
                }
            }
            buffer.toString()
        }

        return if (modelPreference == AiModelPreference.FAST) {
            withTimeout(FALLBACK_TIMEOUT_MS) { streamingCollect(fallbackChatModel) }
        } else {
            runWithFallback(primaryChatModel, fallbackChatModel, streamingCollect)
        }
    }

    suspend fun generateActionPlan(
        design: DesignModel,
        designContext: String,
        userGoal: String,
        isUrdu: Boolean,
        responseLanguage: AiResponseLanguage = AiResponseLanguage.AUTO,
        modelPreference: AiModelPreference = AiModelPreference.SMART,
        includeFinish: Boolean = true,
        includeJoints: Boolean = true,
        providerType: AiProviderType = AiProviderType.FIREBASE_DEFAULT,
        customApiKey: String? = null,
        customBaseUrl: String = "",
        customModelId: String = ""
    ): AiActionPlan {
        val langNote = buildPlanLanguageDirective(responseLanguage, isUrdu)
        val scopeNote = buildString {
            if (!includeFinish) {
                appendLine("Set recommendedFinishId to \"KEEP\".")
            }
            if (!includeJoints) {
                appendLine("Return an empty array [] for jointSuggestions.")
            }
        }.trim()

        val prompt = """
            Live 3D Design Context:
            $designContext

            Goal: $userGoal
            $langNote
            $scopeNote
            Use ONLY exact partId values from the context above for jointSuggestions.
            Skip GLASS, MIRROR, and HARDWARE parts.
            Only suggest realistic carpentry joints: use CONFIRMAT_SCREW, SCREW_AND_GLUE, NAIL_AND_GLUE, CAM_LOCK, DOWEL, or BISCUIT for SHEET parts (NEVER MORTISE_TENON on sheets); use MORTISE_TENON, DOWEL, or POCKET_HOLE for SOLID_WOOD.
        """.trimIndent()

        val jsonText = if (providerType != AiProviderType.FIREBASE_DEFAULT) {
            val apiKey = customApiKey?.trim().orEmpty()
            require(apiKey.isNotEmpty()) { "API key is missing for this provider." }
            val jsonSchemaHint = """
                Return ONLY a valid JSON object matching this exact structure:
                {
                  "summary": "2-3 sentence workshop summary",
                  "recommendedFinishId": "KEEP|oak_white|walnut_american|teak_burmese|maple_hard|mahogany_honduran",
                  "recommendedFinishReason": "short reason",
                  "jointSuggestions": [
                    { "partId": "exact_id", "jointType": "CONFIRMAT_SCREW|SCREW_AND_GLUE|NAIL_AND_GLUE|CAM_LOCK|DOWEL|MORTISE_TENON|BISCUIT|POCKET_HOLE", "reason": "3-8 word reason" }
                  ]
                }
            """.trimIndent()
            withTimeout(FALLBACK_TIMEOUT_MS) {
                CustomAiProviderClient.generateJsonPlan(
                    provider = providerType,
                    apiKey = apiKey,
                    customBaseUrl = customBaseUrl,
                    customModelId = customModelId,
                    modelPreference = modelPreference,
                    systemInstruction = SYSTEM_PROMPT_TEXT,
                    userPrompt = "$prompt\n\n$jsonSchemaHint"
                )
            }
        } else {
            val collectPlan: suspend (GenerativeModel) -> String = { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (modelPreference == AiModelPreference.FAST) {
                withTimeout(FALLBACK_TIMEOUT_MS) { collectPlan(fallbackPlanModel) }
            } else {
                runWithFallback(primaryPlanModel, fallbackPlanModel, collectPlan)
            }
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("Model returned an empty plan response.")
        }

        val cleanedJson = stripJsonCodeFence(jsonText)
        val json = JSONObject(cleanedJson)
        val summary = json.optString("summary", "").trim()
        val rawFinishId = json.optString("recommendedFinishId", "KEEP").trim()
        val validFinishId = if (!includeFinish) {
            null
        } else {
            rawFinishId.takeIf { id ->
                id != "KEEP" && MaterialFinishCatalog.quickWoodFinishes.any { it.second.id == id }
            }
        }
        val finishReason = if (!includeFinish) {
            null
        } else {
            json.optString("recommendedFinishReason", "").trim().ifBlank { null }
        }

        val validPartsById = design.parts.associateBy { it.id }
        val suggestions = mutableListOf<AiJointSuggestion>()
        if (includeJoints) {
            val arr = json.optJSONArray("jointSuggestions")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val pid = obj.optString("partId", "").trim()
                    val part = validPartsById[pid] ?: continue
                    val jointName = obj.optString("jointType", "").trim()
                    val joint = JointType.fromLegacyName(jointName) ?: continue
                    if (!joint.isSpecified) continue
                    val reason = obj.optString("reason", joint.specNote).trim()
                    suggestions += AiJointSuggestion(
                        partId = part.id,
                        partName = part.name,
                        jointType = joint,
                        reason = reason
                    )
                }
            }
        }

        return AiActionPlan(
            summary = summary,
            recommendedFinishId = validFinishId,
            recommendedFinishReason = finishReason,
            jointSuggestions = suggestions.distinctBy { it.partId }
        )
    }

    private fun buildLanguageDirective(lang: AiResponseLanguage, isAppUrdu: Boolean): String = when (lang) {
        AiResponseLanguage.AUTO -> if (isAppUrdu) {
            "Reply in clear Urdu or Roman Urdu matching the user's message."
        } else {
            "Match the user's language (English, Urdu, or Roman Urdu)."
        }
        AiResponseLanguage.ENGLISH -> "Reply strictly in clear, practical English."
        AiResponseLanguage.ROMAN_URDU -> "Reply strictly in friendly, concise Roman Urdu (Latin script)."
        AiResponseLanguage.URDU -> "Reply strictly in clear Urdu script (اردو)."
    }

    private fun buildPlanLanguageDirective(lang: AiResponseLanguage, isAppUrdu: Boolean): String = when (lang) {
        AiResponseLanguage.AUTO -> if (isAppUrdu) {
            "Write 'summary', 'recommendedFinishReason', and each 'reason' in concise Urdu or Roman Urdu."
        } else {
            "Write 'summary', 'recommendedFinishReason', and each 'reason' in concise English."
        }
        AiResponseLanguage.ENGLISH -> "Write 'summary', 'recommendedFinishReason', and each 'reason' in concise English."
        AiResponseLanguage.ROMAN_URDU -> "Write 'summary', 'recommendedFinishReason', and each 'reason' in concise Roman Urdu."
        AiResponseLanguage.URDU -> "Write 'summary', 'recommendedFinishReason', and each 'reason' in concise Urdu script (اردو)."
    }

    private fun buildStyleDirective(style: AiResponseStyle): String = when (style) {
        AiResponseStyle.CONCISE -> "Keep the answer ultra-short: 2-4 crisp bullet points max, no long paragraphs."
        AiResponseStyle.BALANCED -> "Give practical, concise workshop-ready bullets referencing key dimensions and parts."
        AiResponseStyle.DETAILED -> "Give a thorough carpentry breakdown covering structural strength, joinery details, dimensions, cost impact, and cut waste tips."
    }

    private fun stripJsonCodeFence(raw: String): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("```")) return trimmed
        val firstNewline = trimmed.indexOf('\n')
        val withoutStart = if (firstNewline >= 0) trimmed.substring(firstNewline + 1) else trimmed.removePrefix("```")
        return withoutStart.removeSuffix("```").trim()
    }

    companion object {
        private const val SYSTEM_PROMPT_TEXT =
            "You are an expert master carpenter, joinery specialist, and 3D furniture design assistant inside the WoodCraft 3D editor.\n" +
                "You help carpenters review their live 3D design, choose strong woodworking joints (Dowel, Mortise & Tenon, Biscuit, Pocket Hole), optimize sheet/timber cut waste, pick realistic wood finishes (Oak, Walnut, Teak, Maple, Mahogany), and spot structural or measurement issues.\n" +
                "Rules:\n" +
                "- Give practical, concise, workshop-ready answers (short bullet points, no fluff, no code blocks).\n" +
                "- Match the user's language (English, Urdu, or Roman Urdu). If the prompt requests Urdu, reply cleanly in Urdu/Roman Urdu.\n" +
                "- Reference actual part names, dimensions, materials, and costs from the provided 3D design context.\n" +
                "- Do not invent missing parts or claim you already modified the model—give advice or propose changes clearly."

        fun buildDesignContext(
            design: DesignModel,
            selectedParts: List<WoodPart>,
            activeUnit: UnitSystem,
            costBreakdown: CostBreakdown?,
            cuttingResult: CuttingOptimizationResult,
            ratesMap: Map<String, MaterialRateInfo>,
            currencySymbol: String
        ): String {
            val sb = StringBuilder()
            val w = UnitConverter.format(design.spec.overallWidthMm, activeUnit)
            val h = UnitConverter.format(design.spec.overallHeightMm, activeUnit)
            val d = UnitConverter.format(design.spec.overallDepthMm, activeUnit)
            sb.appendLine("Title: ${design.title} (${design.productType.name})")
            sb.appendLine("Overall Size: $w W × $h H × $d D (thickness ${design.spec.primaryThicknessMm.roundToInt()}mm)")
            sb.appendLine("Total Parts: ${design.parts.size} (total pieces: ${design.parts.sumOf { it.quantity.coerceAtLeast(1) }})")
            costBreakdown?.let { cb ->
                sb.appendLine(
                    "Estimated Total Cost: $currencySymbol ${cb.finalTotal.roundToInt()} " +
                        "(Edge banding: ${String.format("%.2f", cb.edgeBandingMeters)}m)"
                )
            }
            val totalSheets = cuttingResult.groups.sumOf { it.totalSheets }
            val totalStocks = cuttingResult.lengthGroups.sumOf { it.totalStocks }
            if (totalSheets > 0 || totalStocks > 0) {
                val avgSheetEff = cuttingResult.groups
                    .flatMap { it.sheets }
                    .takeIf { it.isNotEmpty() }
                    ?.map { it.efficiencyPercent }
                    ?.average()
                    ?.roundToInt()
                sb.appendLine(
                    "Cut List: $totalSheets sheet(s)" +
                        (avgSheetEff?.let { " (avg $it% used)" } ?: "") +
                        ", $totalStocks solid wood stock bar(s)"
                )
            }

            if (selectedParts.isNotEmpty()) {
                sb.appendLine("Currently Selected:")
                selectedParts.take(5).forEach { sp ->
                    sb.appendLine(
                        "  * [partId=${sp.id}] ${sp.name} (${sp.role.name}) " +
                            "${sp.lengthMm.roundToInt()}×${sp.widthMm.roundToInt()}×${sp.thicknessMm.roundToInt()}mm " +
                            "qty=${sp.quantity} mat=${ratesMap[sp.materialId]?.name ?: sp.materialId} " +
                            "grain=${sp.grainDirection.name} joint=${sp.jointType.name} finish=${sp.surfaceFinishId ?: "default"}"
                    )
                }
            }

            sb.appendLine("Parts List:")
            design.parts.take(MAX_CONTEXT_PARTS).forEach { p ->
                val matName = ratesMap[p.materialId]?.name ?: p.materialId
                sb.appendLine(
                    "- [partId=${p.id}] ${p.name} (${p.role.name}, ${p.materialCategory.name}) " +
                        "${p.lengthMm.roundToInt()}×${p.widthMm.roundToInt()}×${p.thicknessMm.roundToInt()}mm " +
                        "qty=${p.quantity} mat=$matName grain=${p.grainDirection.name} " +
                        "joint=${p.jointType.name} edge=${p.edgeBanding.shortEdgesCode()}"
                )
            }
            if (design.parts.size > MAX_CONTEXT_PARTS) {
                sb.appendLine("...and ${design.parts.size - MAX_CONTEXT_PARTS} more parts.")
            }
            return sb.toString().trim()
        }
    }
}
