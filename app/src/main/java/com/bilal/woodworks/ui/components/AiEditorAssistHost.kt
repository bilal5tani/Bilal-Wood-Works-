package com.bilal.woodworks.ui.components

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.bilal.woodworks.R
import com.bilal.woodworks.ai.AiActionPlan
import com.bilal.woodworks.ai.AiChatMessage
import com.bilal.woodworks.ai.AiProviderKeyStore
import com.bilal.woodworks.ai.FirebaseAiEditorAssistant
import com.bilal.woodworks.data.local.prefs.AiModelPreference
import com.bilal.woodworks.data.local.prefs.AiProviderType
import com.bilal.woodworks.data.local.prefs.AiResponseLanguage
import com.bilal.woodworks.data.local.prefs.AiResponseStyle
import com.bilal.woodworks.domain.calc.MaterialRateInfo
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.model.JointType
import com.bilal.woodworks.ui.viewmodel.DesignState
import com.bilal.woodworks.ui.viewmodel.EditorUiState
import com.bilal.woodworks.ui.viewmodel.toDesignState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "AiEditorAssistHost"

@Composable
fun AiEditorAssistHost(
    visible: Boolean,
    design: DesignModel,
    uiState: EditorUiState,
    effectiveSelectedIds: Set<String>,
    ratesMap: Map<String, MaterialRateInfo>,
    currencySymbol: String,
    isUrdu: Boolean,
    responseLanguage: AiResponseLanguage = AiResponseLanguage.AUTO,
    responseStyle: AiResponseStyle = AiResponseStyle.BALANCED,
    modelPreference: AiModelPreference = AiModelPreference.SMART,
    includeFinishInPlan: Boolean = true,
    includeJointsInPlan: Boolean = true,
    providerType: AiProviderType = AiProviderType.FIREBASE_DEFAULT,
    customBaseUrl: String = "",
    customModelId: String = "",
    onApplySuggestions: (recommendedFinishId: String?, jointSuggestions: Map<String, JointType>) -> Boolean,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AiEditorAssistHost(
        visible = visible,
        design = design,
        designState = uiState.toDesignState(),
        effectiveSelectedIds = effectiveSelectedIds,
        ratesMap = ratesMap,
        currencySymbol = currencySymbol,
        isUrdu = isUrdu,
        responseLanguage = responseLanguage,
        responseStyle = responseStyle,
        modelPreference = modelPreference,
        includeFinishInPlan = includeFinishInPlan,
        includeJointsInPlan = includeJointsInPlan,
        providerType = providerType,
        customBaseUrl = customBaseUrl,
        customModelId = customModelId,
        onApplySuggestions = onApplySuggestions,
        onShowToast = onShowToast,
        onDismiss = onDismiss,
        modifier = modifier
    )
}

@Composable
fun AiEditorAssistHost(
    visible: Boolean,
    design: DesignModel,
    designState: DesignState,
    effectiveSelectedIds: Set<String>,
    ratesMap: Map<String, MaterialRateInfo>,
    currencySymbol: String,
    isUrdu: Boolean,
    responseLanguage: AiResponseLanguage = AiResponseLanguage.AUTO,
    responseStyle: AiResponseStyle = AiResponseStyle.BALANCED,
    modelPreference: AiModelPreference = AiModelPreference.SMART,
    includeFinishInPlan: Boolean = true,
    includeJointsInPlan: Boolean = true,
    providerType: AiProviderType = AiProviderType.FIREBASE_DEFAULT,
    customBaseUrl: String = "",
    customModelId: String = "",
    onApplySuggestions: (recommendedFinishId: String?, jointSuggestions: Map<String, JointType>) -> Boolean,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val keyStore = remember(context) { AiProviderKeyStore(context) }
    val scope = rememberCoroutineScope()
    val assistant = remember { FirebaseAiEditorAssistant() }
    val messages = remember(design.id) { mutableStateListOf<AiChatMessage>() }
    var isBusy by remember(design.id) { mutableStateOf(false) }
    var activeJob by remember(design.id) { mutableStateOf<Job?>(null) }
    var lastFailedAction by remember(design.id) { mutableStateOf<(() -> Unit)?>(null) }

    val smartApplyGoal = stringResource(R.string.ai_assist_smart_apply_goal)
    val smartApplyLabel = stringResource(R.string.ai_assist_chip_smart_apply)
    val appliedToast = stringResource(R.string.ai_assist_applied_toast)
    val missingKeyError = stringResource(R.string.ai_set_missing_key_error)

    DisposableEffect(design.id) {
        onDispose {
            activeJob?.cancel()
            activeJob = null
        }
    }

    val selectedParts = remember(design.parts, effectiveSelectedIds) {
        design.parts.filter { it.id in effectiveSelectedIds }
    }
    val contextLabel = when {
        selectedParts.size == 1 -> selectedParts.first().name
        selectedParts.size > 1 -> stringResource(R.string.multi_selected_count, selectedParts.size)
        else -> stringResource(R.string.ai_assist_parts_context, design.parts.size)
    }

    fun updateMessage(id: String, transform: (AiChatMessage) -> AiChatMessage) {
        val idx = messages.indexOfFirst { it.id == id }
        if (idx >= 0) {
            messages[idx] = transform(messages[idx])
        }
    }

    fun runSendPrompt(question: String) {
        if (isBusy || question.isBlank()) return
        val designContext = FirebaseAiEditorAssistant.buildDesignContext(
            design = design,
            selectedParts = selectedParts,
            activeUnit = designState.activeUnit,
            costBreakdown = designState.costBreakdown,
            cuttingResult = designState.cuttingResult,
            ratesMap = ratesMap,
            currencySymbol = currencySymbol
        )
        val historySnapshot = messages.toList()
        val userMsgId = UUID.randomUUID().toString()
        val replyMsgId = UUID.randomUUID().toString()

        val resolvedApiKey = if (providerType != AiProviderType.FIREBASE_DEFAULT) {
            keyStore.getKey(providerType)?.trim().orEmpty()
        } else {
            ""
        }
        if (providerType != AiProviderType.FIREBASE_DEFAULT && resolvedApiKey.isEmpty()) {
            messages.add(AiChatMessage(id = userMsgId, isUser = true, text = question))
            messages.add(
                AiChatMessage(
                    id = replyMsgId,
                    isUser = false,
                    text = "",
                    isStreaming = false,
                    errorText = missingKeyError
                )
            )
            return
        }

        messages.add(AiChatMessage(id = userMsgId, isUser = true, text = question))
        messages.add(AiChatMessage(id = replyMsgId, isUser = false, text = "", isStreaming = true))
        isBusy = true
        lastFailedAction = {
            messages.removeAll { it.id == replyMsgId || it.id == userMsgId }
            runSendPrompt(question)
        }

        activeJob?.cancel()
        activeJob = scope.launch {
            try {
                val finalText = assistant.streamReply(
                    history = historySnapshot,
                    userQuestion = question,
                    designContext = designContext,
                    responseLanguage = responseLanguage,
                    responseStyle = responseStyle,
                    modelPreference = modelPreference,
                    isAppUrdu = isUrdu,
                    providerType = providerType,
                    customApiKey = resolvedApiKey.ifEmpty { null },
                    customBaseUrl = customBaseUrl,
                    customModelId = customModelId,
                    onPartialText = { partial ->
                        updateMessage(replyMsgId) { it.copy(text = partial, isStreaming = true) }
                    }
                )
                updateMessage(replyMsgId) {
                    it.copy(
                        text = finalText.ifBlank { it.text },
                        isStreaming = false,
                        errorText = if (finalText.isBlank() && it.text.isBlank()) {
                            "AI returned an empty response. Please try again."
                        } else {
                            null
                        }
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.w(TAG, "AI chat reply timed out", e)
                updateMessage(replyMsgId) {
                    it.copy(
                        isStreaming = false,
                        errorText = "Request timed out. Check your connection and retry."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI chat reply failed", e)
                updateMessage(replyMsgId) {
                    it.copy(
                        isStreaming = false,
                        errorText = e.localizedMessage?.takeIf { m -> m.isNotBlank() }
                            ?: "Unable to reach AI Assist. Please retry."
                    )
                }
            } finally {
                isBusy = false
            }
        }
    }

    fun runSmartApply() {
        if (isBusy) return
        val designContext = FirebaseAiEditorAssistant.buildDesignContext(
            design = design,
            selectedParts = selectedParts,
            activeUnit = designState.activeUnit,
            costBreakdown = designState.costBreakdown,
            cuttingResult = designState.cuttingResult,
            ratesMap = ratesMap,
            currencySymbol = currencySymbol
        )
        val userMsgId = UUID.randomUUID().toString()
        val replyMsgId = UUID.randomUUID().toString()

        val resolvedApiKey = if (providerType != AiProviderType.FIREBASE_DEFAULT) {
            keyStore.getKey(providerType)?.trim().orEmpty()
        } else {
            ""
        }
        if (providerType != AiProviderType.FIREBASE_DEFAULT && resolvedApiKey.isEmpty()) {
            messages.add(AiChatMessage(id = userMsgId, isUser = true, text = smartApplyLabel))
            messages.add(
                AiChatMessage(
                    id = replyMsgId,
                    isUser = false,
                    text = "",
                    isStreaming = false,
                    errorText = missingKeyError
                )
            )
            return
        }

        messages.add(AiChatMessage(id = userMsgId, isUser = true, text = smartApplyLabel))
        messages.add(AiChatMessage(id = replyMsgId, isUser = false, text = "", isStreaming = true))
        isBusy = true
        lastFailedAction = {
            messages.removeAll { it.id == replyMsgId || it.id == userMsgId }
            runSmartApply()
        }

        activeJob?.cancel()
        activeJob = scope.launch {
            try {
                val plan = assistant.generateActionPlan(
                    design = design,
                    designContext = designContext,
                    userGoal = smartApplyGoal,
                    isUrdu = isUrdu,
                    responseLanguage = responseLanguage,
                    modelPreference = modelPreference,
                    includeFinish = includeFinishInPlan,
                    includeJoints = includeJointsInPlan,
                    providerType = providerType,
                    customApiKey = resolvedApiKey.ifEmpty { null },
                    customBaseUrl = customBaseUrl,
                    customModelId = customModelId
                )
                updateMessage(replyMsgId) {
                    it.copy(
                        text = plan.summary,
                        isStreaming = false,
                        actionPlan = plan,
                        errorText = null
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.w(TAG, "AI Smart Apply timed out", e)
                updateMessage(replyMsgId) {
                    it.copy(
                        isStreaming = false,
                        text = "",
                        errorText = "Plan request timed out. Check your connection and retry."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Smart Apply failed", e)
                updateMessage(replyMsgId) {
                    it.copy(
                        isStreaming = false,
                        text = "",
                        errorText = e.localizedMessage?.takeIf { m -> m.isNotBlank() }
                            ?: "Could not build upgrade plan. Please retry."
                    )
                }
            } finally {
                isBusy = false
            }
        }
    }

    AiEditorAssistSheet(
        visible = visible,
        messages = messages,
        isBusy = isBusy,
        contextLabel = contextLabel,
        onSendPrompt = ::runSendPrompt,
        onRequestSmartApply = ::runSmartApply,
        onApplyPlan = { messageId, plan: AiActionPlan ->
            val jointMap = plan.jointSuggestions.associate { it.partId to it.jointType }
            val applied = onApplySuggestions(plan.recommendedFinishId, jointMap)
            if (applied) {
                updateMessage(messageId) { it.copy(isApplied = true) }
                onShowToast(appliedToast)
            }
        },
        onRetryLast = { lastFailedAction?.invoke() },
        onClearChat = {
            activeJob?.cancel()
            isBusy = false
            lastFailedAction = null
            messages.clear()
        },
        onDismiss = onDismiss,
        modifier = modifier
    )
}
