package pe.ecoscan.app.domain.usecase

import android.graphics.Bitmap
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.ecoscan.app.domain.model.ScanFingerprint
import pe.ecoscan.app.domain.model.User
import pe.ecoscan.app.domain.model.WasteCategory
import pe.ecoscan.app.domain.model.WasteRecord
import pe.ecoscan.app.domain.repository.AuthRepository
import pe.ecoscan.app.domain.repository.ScanFingerprintRepository
import pe.ecoscan.app.domain.repository.ScanImageHasher
import pe.ecoscan.app.domain.repository.WasteRecordRepository

class RegisterScanUseCaseTest {

    private val authRepository = mockk<AuthRepository>()
    private val wasteRecordRepository = mockk<WasteRecordRepository>()
    private val fingerprintRepository = mockk<ScanFingerprintRepository>(relaxed = true)
    private val scanImageHasher = mockk<ScanImageHasher>()
    private val checkDuplicateScan = mockk<CheckDuplicateScanUseCase>()
    private val calculateScanPoints = CalculateScanPointsUseCase()

    private val useCase = RegisterScanUseCase(
        authRepository, wasteRecordRepository, fingerprintRepository,
        scanImageHasher, checkDuplicateScan, calculateScanPoints
    )

    private val bitmap = mockk<Bitmap>(relaxed = true)
    private val pixels = IntArray(72)

    @Test
    fun `sin sesion no guarda nada`() = runTest {
        every { authRepository.currentUser } returns flowOf(null)

        val result = useCase(bitmap, WasteCategory.PLASTIC, 1.0)

        assertTrue(result is RegisterScanResult.NoSession)
        coVerify(exactly = 0) { wasteRecordRepository.insertWasteRecord(any()) }
    }

    @Test
    fun `escaneo duplicado no se guarda`() = runTest {
        every { authRepository.currentUser } returns flowOf(User("uid-1", "ana@ecoscan.pe"))
        coEvery { scanImageHasher.extractPixels(bitmap) } returns pixels
        coEvery { checkDuplicateScan(pixels, any()) } returns DuplicateCheckResult(isDuplicate = true, hash = 42L)

        val result = useCase(bitmap, WasteCategory.PLASTIC, 1.0)

        assertTrue(result is RegisterScanResult.Duplicate)
        coVerify(exactly = 0) { wasteRecordRepository.insertWasteRecord(any()) }
        coVerify(exactly = 0) { fingerprintRepository.saveFingerprint(any()) }
    }

    @Test
    fun `escaneo nuevo guarda el registro y luego su huella con el syncId`() = runTest {
        every { authRepository.currentUser } returns flowOf(User("uid-1", "ana@ecoscan.pe"))
        coEvery { scanImageHasher.extractPixels(bitmap) } returns pixels
        coEvery { checkDuplicateScan(pixels, any()) } returns DuplicateCheckResult(isDuplicate = false, hash = 42L)
        coEvery { wasteRecordRepository.insertWasteRecord(any()) } returns Result.success("sync-1")

        val result = useCase(bitmap, WasteCategory.GLASS, 2.0)

        assertTrue(result is RegisterScanResult.Saved)
        // Vidrio = 20 pts/kg x 2 kg = 40 pts
        assertEquals(40, (result as RegisterScanResult.Saved).record.points)
        coVerify {
            fingerprintRepository.saveFingerprint(
                match<ScanFingerprint> { it.uid == "uid-1" && it.hash == 42L && it.recordSyncId == "sync-1" }
            )
        }
    }

    @Test
    fun `si no se pudo guardar el registro no guarda la huella`() = runTest {
        every { authRepository.currentUser } returns flowOf(User("uid-1", "ana@ecoscan.pe"))
        coEvery { scanImageHasher.extractPixels(bitmap) } returns pixels
        coEvery { checkDuplicateScan(pixels, any()) } returns DuplicateCheckResult(isDuplicate = false, hash = 42L)
        coEvery { wasteRecordRepository.insertWasteRecord(any()) } returns
            Result.failure(IllegalStateException("fallo de Room"))

        val result = useCase(bitmap, WasteCategory.GLASS, 2.0)

        assertTrue(result is RegisterScanResult.Error)
        coVerify(exactly = 0) { fingerprintRepository.saveFingerprint(any()) }
    }
}
