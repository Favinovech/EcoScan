package pe.ecoscan.app.domain.usecase

import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.ecoscan.app.domain.fingerprint.PerceptualHash
import pe.ecoscan.app.domain.model.ScanFingerprint
import pe.ecoscan.app.domain.model.User
import pe.ecoscan.app.domain.repository.AuthRepository
import pe.ecoscan.app.domain.repository.ScanFingerprintRepository

class CheckDuplicateScanUseCaseTest {

    private val fingerprintRepository = mockk<ScanFingerprintRepository>()
    private val authRepository = mockk<AuthRepository>()
    private val useCase = CheckDuplicateScanUseCase(fingerprintRepository, authRepository)

    private val pixels = IntArray(72) { it * 3 }
    private val now = 1_000_000L

    @Test
    fun `sin sesion no es duplicado y no consulta huellas`() = runTest {
        every { authRepository.currentUser } returns flowOf(null)

        val result = useCase(pixels, now)

        assertFalse(result.isDuplicate)
        assertEquals(PerceptualHash.hash(pixels), result.hash)
    }

    @Test
    fun `sin huellas recientes no es duplicado`() = runTest {
        every { authRepository.currentUser } returns flowOf(User("uid-1", "ana@ecoscan.pe"))
        coEvery { fingerprintRepository.getRecentFingerprints(any(), any()) } returns emptyList()

        val result = useCase(pixels, now)

        assertFalse(result.isDuplicate)
    }

    @Test
    fun `con una huella reciente casi igual es duplicado`() = runTest {
        every { authRepository.currentUser } returns flowOf(User("uid-1", "ana@ecoscan.pe"))
        val sameHash = PerceptualHash.hash(pixels)
        coEvery { fingerprintRepository.getRecentFingerprints(any(), any()) } returns listOf(
            ScanFingerprint("uid-1", sameHash, now - 1_000L, recordSyncId = "sync-1")
        )

        val result = useCase(pixels, now)

        assertTrue(result.isDuplicate)
        assertEquals(sameHash, result.hash)
    }
}
