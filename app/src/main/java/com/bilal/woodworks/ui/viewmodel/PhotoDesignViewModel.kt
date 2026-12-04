package com.bilal.woodworks.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bilal.woodworks.ai.AiPhotoDesignService
import com.bilal.woodworks.data.repository.WoodCraftRepository
import com.bilal.woodworks.domain.ai.AiDesignMapper
import com.bilal.woodworks.domain.ai.AiPhotoDesignEstimate
import com.bilal.woodworks.domain.model.DesignModel
import com.bilal.woodworks.domain.units.UnitSystem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "PhotoDesignViewModel"

sealed interface PhotoAnalysisUiState {
    data object Idle : PhotoAnalysisUiState
    data class Loading(val streamedChars: Int = 0) : PhotoAnalysisUiState
    data class Success(
        val estimate: AiPhotoDesignEstimate,
        val previewDesign: DesignModel
    ) : PhotoAnalysisUiState
    data class Error(val message: String) : PhotoAnalysisUiState
}

data class PhotoDesignScreenState(
    val selectedBitmap: Bitmap? = null,
    val selectedImageUri: Uri? = null,
    val carpenterHint: String = "",
    val selectedOrderId: String? = null,
    val activeUnit: UnitSystem = UnitSystem.FEET_INCHES_SUTAR,
    val editableTitle: String = "",
    val editableWidthMm: Double = 1500.0,
    val editableHeightMm: Double = 2000.0,
    val editableDepthMm: Double = 550.0,
    val editableThicknessMm: Double = 19.0,
    val analysisState: PhotoAnalysisUiState = PhotoAnalysisUiState.Idle,
    val isSavingDesign: Boolean = false
)

class PhotoDesignViewModel(
    private val aiService: AiPhotoDesignService,
    private val repository: WoodCraftRepository,
    initialOrderId: String?,
    defaultUnit: UnitSystem
) : ViewModel() {

    private val _state = MutableStateFlow(
        PhotoDesignScreenState(
            selectedOrderId = initialOrderId,
            activeUnit = defaultUnit
        )
    )
    val state: StateFlow<PhotoDesignScreenState> = _state.asStateFlow()

    fun setUnit(unit: UnitSystem) {
        _state.update { it.copy(activeUnit = unit) }
    }

    fun setHint(hint: String) {
        _state.update { it.copy(carpenterHint = hint) }
    }

    fun setOrderId(orderId: String?) {
        _state.update { it.copy(selectedOrderId = orderId) }
    }

    fun updateEditableTitle(title: String) {
        _state.update { it.copy(editableTitle = title) }
    }

    fun updateEditableDimensions(
        widthMm: Double = _state.value.editableWidthMm,
        heightMm: Double = _state.value.editableHeightMm,
        depthMm: Double = _state.value.editableDepthMm,
        thicknessMm: Double = _state.value.editableThicknessMm
    ) {
        _state.update {
            it.copy(
                editableWidthMm = widthMm,
                editableHeightMm = heightMm,
                editableDepthMm = depthMm,
                editableThicknessMm = thicknessMm
            )
        }
    }

    fun onPhotoSelected(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val bmp = aiService.loadScaledBitmap(context, uri)
                _state.update {
                    it.copy(
                        selectedBitmap = bmp,
                        selectedImageUri = uri,
                        analysisState = PhotoAnalysisUiState.Idle
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load selected photo", e)
                _state.update {
                    it.copy(
                        analysisState = PhotoAnalysisUiState.Error(
                            e.localizedMessage ?: "Failed to read selected photo."
                        )
                    )
                }
            }
        }
    }

    fun analyzeSelectedPhoto(isUrdu: Boolean) {
        val current = _state.value
        val bitmap = current.selectedBitmap ?: return

        viewModelScope.launch {
            _state.update { it.copy(analysisState = PhotoAnalysisUiState.Loading(0)) }
            try {
                val estimate = aiService.analyzePhoto(
                    bitmap = bitmap,
                    carpenterHint = current.carpenterHint,
                    isUrdu = isUrdu,
                    onStreamChars = { count ->
                        _state.update { st ->
                            if (st.analysisState is PhotoAnalysisUiState.Loading) {
                                st.copy(analysisState = PhotoAnalysisUiState.Loading(count))
                            } else st
                        }
                    }
                )
                val mapped = AiDesignMapper.mapToDesignModel(estimate)
                _state.update {
                    it.copy(
                        editableTitle = mapped.title,
                        editableWidthMm = mapped.spec.overallWidthMm,
                        editableHeightMm = mapped.spec.overallHeightMm,
                        editableDepthMm = mapped.spec.overallDepthMm,
                        editableThicknessMm = mapped.spec.primaryThicknessMm,
                        analysisState = PhotoAnalysisUiState.Success(
                            estimate = estimate,
                            previewDesign = mapped
                        )
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI photo analysis timed out after fallback", e)
                _state.update {
                    it.copy(
                        analysisState = PhotoAnalysisUiState.Error(
                            "AI analysis timed out. Check internet connection and try again."
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI photo analysis failed", e)
                _state.update {
                    it.copy(
                        analysisState = PhotoAnalysisUiState.Error(
                            e.localizedMessage ?: "Unable to analyze photo right now."
                        )
                    )
                }
            }
        }
    }

    suspend fun saveEditedAiDesign(): String? {
        val current = _state.value
        val success = current.analysisState as? PhotoAnalysisUiState.Success ?: return null
        _state.update { it.copy(isSavingDesign = true) }
        return try {
            val tweakedEstimate = success.estimate.copy(
                title = current.editableTitle.trim().ifBlank { success.estimate.title },
                overallWidthMm = current.editableWidthMm,
                overallHeightMm = current.editableHeightMm,
                overallDepthMm = current.editableDepthMm,
                primaryThicknessMm = current.editableThicknessMm
            )
            val finalModel = AiDesignMapper.mapToDesignModel(tweakedEstimate)
            val savedEntity = repository.saveNewDesign(finalModel, current.selectedOrderId)
            savedEntity.id
        } finally {
            _state.update { it.copy(isSavingDesign = false) }
        }
    }

    class Factory(
        private val aiService: AiPhotoDesignService,
        private val repository: WoodCraftRepository,
        private val initialOrderId: String?,
        private val defaultUnit: UnitSystem
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PhotoDesignViewModel(aiService, repository, initialOrderId, defaultUnit) as T
        }
    }
}
