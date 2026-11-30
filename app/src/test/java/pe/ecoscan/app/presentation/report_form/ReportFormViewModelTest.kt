package pe.ecoscan.app.presentation.report_form

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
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
import pe.ecoscan.app.domain.model.GeoPoint
import pe.ecoscan.app.domain.repository.CommunityReportRepository
import pe.ecoscan.app.domain.repository.LocationRepository

@OptIn(ExperimentalCoroutinesApi::class)
class ReportFormViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val repository = mockk<CommunityReportRepository>()
    private val locationRepository = mockk<LocationRepository>()
    private val auth = mockk<FirebaseAuth>()
    private val user = mockk<FirebaseUser> {
        every { uid } returns "u1"
    }

    private val userLocation = GeoPoint(-12.1, -77.0)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = ReportFormViewModel(
        repository = repository,
        locationRepository = locationRepository,
        auth = auth
    )

    @Test
    fun `titulo vacio muestra error y no envia el reporte`() = runTest(testDispatcher) {
        every { auth.currentUser } returns user
        coEvery { locationRepository.getCurrentLocation() } returns Result.success(userLocation)
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onEvent(ReportFormUiEvent.SubmitReport)
        advanceUntilIdle()

        assertEquals(
            "El título o nombre del punto es obligatorio",
            viewModel.uiState.value.errorMessage
        )
        coVerify(exactly = 0) { repository.createReport(any(), any()) }
    }

    @Test
    fun `sin ubicacion muestra error y no envia el reporte`() = runTest(testDispatcher) {
        every { auth.currentUser } returns user
        coEvery { locationRepository.getCurrentLocation() } returns Result.failure(Exception("Sin GPS"))
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onEvent(ReportFormUiEvent.TitleChanged("Punto nuevo"))

        viewModel.onEvent(ReportFormUiEvent.SubmitReport)
        advanceUntilIdle()

        assertEquals(
            "La ubicación GPS es requerida. Pulsa en actualizar ubicación.",
            viewModel.uiState.value.errorMessage
        )
        coVerify(exactly = 0) { repository.createReport(any(), any()) }
    }

    @Test
    fun `sin sesion muestra error y no envia el reporte`() = runTest(testDispatcher) {
        every { auth.currentUser } returns null
        coEvery { locationRepository.getCurrentLocation() } returns Result.success(userLocation)
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onEvent(ReportFormUiEvent.TitleChanged("Punto nuevo"))

        viewModel.onEvent(ReportFormUiEvent.SubmitReport)
        advanceUntilIdle()

        assertEquals(
            "Debes iniciar sesión para enviar un reporte",
            viewModel.uiState.value.errorMessage
        )
        coVerify(exactly = 0) { repository.createReport(any(), any()) }
    }

    @Test
    fun `envio exitoso actualiza isSuccess y limpia el error`() = runTest(testDispatcher) {
        every { auth.currentUser } returns user
        coEvery { locationRepository.getCurrentLocation() } returns Result.success(userLocation)
        coEvery { repository.createReport(any(), any()) } returns Result.success(Unit)
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onEvent(ReportFormUiEvent.TitleChanged("Punto nuevo"))

        viewModel.onEvent(ReportFormUiEvent.SubmitReport)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isSuccess)
        assertFalse(state.isLoading)
        assertNull(state.errorMessage)
        coVerify {
            repository.createReport(
                match { it.userId == "u1" && it.title == "Punto nuevo" },
                null
            )
        }
    }

    @Test
    fun `error del repositorio muestra el mensaje y no marca isSuccess`() = runTest(testDispatcher) {
        every { auth.currentUser } returns user
        coEvery { locationRepository.getCurrentLocation() } returns Result.success(userLocation)
        coEvery { repository.createReport(any(), any()) } returns Result.failure(Exception("Fallo de red"))
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onEvent(ReportFormUiEvent.TitleChanged("Punto nuevo"))

        viewModel.onEvent(ReportFormUiEvent.SubmitReport)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isSuccess)
        assertFalse(state.isLoading)
        assertEquals("Fallo de red", state.errorMessage)
    }
}
