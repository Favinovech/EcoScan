package pe.ecoscan.app.presentation.scan

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.FileNotFoundException
import pe.ecoscan.app.core.common.DefaultDispatcherProvider
import pe.ecoscan.app.core.common.DispatcherProvider
import pe.ecoscan.app.data.scanner.BarcodeDetector
import pe.ecoscan.app.domain.model.WasteCategory
import pe.ecoscan.app.domain.model.WasteDisposalInfo
import pe.ecoscan.app.domain.usecase.ClassifyWasteUseCase
import pe.ecoscan.app.domain.usecase.RegisterScanResult
import pe.ecoscan.app.domain.usecase.RegisterScanUseCase
import javax.inject.Inject

@HiltViewModel
class ScanViewModel @Inject constructor(
    private val classifyWasteUseCase: ClassifyWasteUseCase,
    private val registerScanUseCase: RegisterScanUseCase,
    private val dispatcherProvider: DispatcherProvider,
    private val barcodeDetector: BarcodeDetector = BarcodeDetector(DefaultDispatcherProvider())
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScanUiState())
    val uiState: StateFlow<ScanUiState> = _uiState.asStateFlow()

    fun onPermissionResult(isGranted: Boolean) {
        _uiState.update { it.copy(hasCameraPermission = isGranted) }
    }

    fun onImageCaptured(bitmap: Bitmap) {
        viewModelScope.launch(dispatcherProvider.main) {
            _uiState.update {
                it.copy(
                    isAnalyzing = true,
                    capturedBitmap = bitmap,
                    errorMessage = null,
                    classificationError = null,
                    detectedBarcode = null
                )
            }
            val result = classifyWasteUseCase(bitmap)
            result.onSuccess { classification ->
                _uiState.update {
                    it.copy(
                        isAnalyzing = false,
                        classification = classification,
                        selectedCategory = classification.category
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isAnalyzing = false,
                        classificationError = mapClassificationError(error)
                    )
                }
            }

            barcodeDetector.detect(bitmap).onSuccess { barcode ->
                if (barcode != null) {
                    _uiState.update { it.copy(detectedBarcode = barcode) }
                }
            }
        }
    }

    fun onCategoryCorrected(newCategory: WasteCategory) {
        val currentClassification = _uiState.value.classification ?: return
        val updatedClassification = currentClassification.copy(
            category = newCategory,
            instructions = WasteDisposalInfo.getInstructions(newCategory),
            recommendedContainerColor = WasteDisposalInfo.getContainerColorName(newCategory)
        )
        _uiState.update {
            it.copy(
                selectedCategory = newCategory,
                classification = updatedClassification
            )
        }
    }

    fun onWeightChanged(weight: Double) {
        _uiState.update { it.copy(estimatedWeightKg = weight) }
    }

    fun saveToHistory() {
        val bitmap = _uiState.value.capturedBitmap ?: return
        val category = _uiState.value.selectedCategory ?: return
        val weight = _uiState.value.estimatedWeightKg

        viewModelScope.launch(dispatcherProvider.main) {
            _uiState.update { it.copy(isSaving = true) }
            when (registerScanUseCase(bitmap, category, weight)) {
                is RegisterScanResult.Saved ->
                    _uiState.update { it.copy(isSaving = false, isSavedSuccess = true) }
                is RegisterScanResult.Duplicate ->
                    _uiState.update { it.copy(isSaving = false, duplicateScanWarning = true) }
                is RegisterScanResult.Error ->
                    _uiState.update { it.copy(isSaving = false, saveErrorWarning = true) }
                is RegisterScanResult.NoSession ->
                    _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    fun clearDuplicateWarning() {
        _uiState.update { it.copy(duplicateScanWarning = false) }
    }

    fun clearSaveErrorWarning() {
        _uiState.update { it.copy(saveErrorWarning = false) }
    }

    fun resetScan() {
        _uiState.update {
            it.copy(
                capturedBitmap = null,
                classification = null,
                selectedCategory = null,
                isSavedSuccess = false,
                errorMessage = null,
                classificationError = null,
                detectedBarcode = null
            )
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun mapClassificationError(error: Throwable): String {
        return if (error is FileNotFoundException) {
            "Modelo de clasificación no disponible"
        } else {
            error.localizedMessage ?: "Error al clasificar residuo"
        }
    }
}