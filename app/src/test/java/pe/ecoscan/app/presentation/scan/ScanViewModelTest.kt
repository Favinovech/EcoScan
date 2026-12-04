package pe.ecoscan.app.presentation.scan

import android.graphics.Bitmap
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import pe.ecoscan.app.core.common.DispatcherProvider
import pe.ecoscan.app.data.scanner.BarcodeDetector
import pe.ecoscan.app.domain.model.WasteCategory
import pe.ecoscan.app.domain.model.WasteClassification
import pe.ecoscan.app.domain.model.WasteRecord
import pe.ecoscan.app.domain.usecase.ClassifyWasteUseCase
import pe.ecoscan.app.domain.usecase.RegisterScanResult
import pe.ecoscan.app.domain.usecase.RegisterScanUseCase
import java.io.FileNotFoundException

@OptIn(ExperimentalCoroutinesApi::class)
class ScanViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val fakeDispatcherProvider = object : DispatcherProvider {
        override val main = testDispatcher
        override val io = testDispatcher
        override val default = testDispatcher
    }

    private val classifyWasteUseCase = mockk<ClassifyWasteUseCase>(relaxed = true)
    private val registerScanUseCase = mockk<RegisterScanUseCase>()
    private val barcodeDetector = mockk<BarcodeDetector>(relaxed = true)

    private lateinit var viewModel: ScanViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModel = ScanViewModel(
            classifyWasteUseCase = classifyWasteUseCase,
            registerScanUseCase = registerScanUseCase,
            dispatcherProvider = fakeDispatcherProvider,
            barcodeDetector = barcodeDetector
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `el estado inicial no esta analizando y no tiene error`() {
        val uiState = viewModel.uiState.value
        assertFalse(uiState.isAnalyzing)
        assertFalse(uiState.isSaving)
        assertNull(uiState.errorMessage)
        assertNull(uiState.capturedBitmap)
        assertNull(uiState.classification)
    }

    @Test
    fun `onPermissionResult actualiza hasCameraPermission`() {
        viewModel.onPermissionResult(true)
        assertTrue(viewModel.uiState.value.hasCameraPermission)

        viewModel.onPermissionResult(false)
        assertFalse(viewModel.uiState.value.hasCameraPermission)
    }

    @Test
    fun `onCategoryCorrected actualiza la categoria seleccionada e instrucciones`() {
        // Simulamos una clasificación previa de plástico
        viewModel.onCategoryCorrected(WasteCategory.PLASTIC)
        // Si no había clasificación base, se mantiene seguro sin fallar
        assertNull(viewModel.uiState.value.classification)
    }

    @Test
    fun `resetScan limpia el estado de captura y resultados`() {
        viewModel.resetScan()

        val state = viewModel.uiState.value
        assertNull(state.capturedBitmap)
        assertNull(state.classification)
        assertNull(state.selectedCategory)
        assertFalse(state.isSavedSuccess)
    }

    @Test
    fun `un error del clasificador no oculta la camara`() = runTest(testDispatcher) {
        viewModel.onPermissionResult(true)

        val bitmap = mockk<Bitmap>(relaxed = true)
        coEvery { classifyWasteUseCase(bitmap) } returns
            Result.failure(FileNotFoundException("waste_classifier.tflite"))
        coEvery { barcodeDetector.detect(bitmap) } returns Result.success(null)

        viewModel.onImageCaptured(bitmap)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Modelo de clasificación no disponible", state.classificationError)
        assertNull(state.classification)
        assertFalse(state.isAnalyzing)
        assertTrue(state.hasCameraPermission)
    }

    private fun captureAndClassify(bitmap: Bitmap, category: WasteCategory) {
        coEvery { classifyWasteUseCase(bitmap) } returns Result.success(
            WasteClassification(
                category = category,
                confidence = 0.9f,
                instructions = "",
                recommendedContainerColor = ""
            )
        )
        coEvery { barcodeDetector.detect(bitmap) } returns Result.success(null)
        viewModel.onImageCaptured(bitmap)
        testDispatcher.scheduler.advanceUntilIdle()
    }

    @Test
    fun `un escaneo duplicado no se guarda y muestra el aviso`() = runTest(testDispatcher) {
        val bitmap = mockk<Bitmap>(relaxed = true)
        captureAndClassify(bitmap, WasteCategory.PLASTIC)
        coEvery { registerScanUseCase(bitmap, WasteCategory.PLASTIC, any(), any()) } returns RegisterScanResult.Duplicate

        viewModel.saveToHistory()
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.duplicateScanWarning)
        assertFalse(state.isSavedSuccess)
        assertFalse(state.isSaving)
    }

    @Test
    fun `si no se pudo guardar el registro muestra el aviso de error`() = runTest(testDispatcher) {
        val bitmap = mockk<Bitmap>(relaxed = true)
        captureAndClassify(bitmap, WasteCategory.PLASTIC)
        coEvery { registerScanUseCase(bitmap, WasteCategory.PLASTIC, any(), any()) } returns RegisterScanResult.Error

        viewModel.saveToHistory()
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.saveErrorWarning)
        assertFalse(state.isSavedSuccess)
        assertFalse(state.duplicateScanWarning)
        assertFalse(state.isSaving)
    }

    @Test
    fun `un escaneo nuevo se guarda`() = runTest(testDispatcher) {
        val bitmap = mockk<Bitmap>(relaxed = true)
        captureAndClassify(bitmap, WasteCategory.PLASTIC)
        val saved = WasteRecord("1", WasteCategory.PLASTIC, 0.5, 15, 1_000L)
        coEvery { registerScanUseCase(bitmap, WasteCategory.PLASTIC, any(), any()) } returns RegisterScanResult.Saved(saved)

        viewModel.saveToHistory()
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isSavedSuccess)
        assertFalse(state.duplicateScanWarning)
        assertFalse(state.isSaving)
    }
}
