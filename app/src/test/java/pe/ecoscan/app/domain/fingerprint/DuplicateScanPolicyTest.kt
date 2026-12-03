package pe.ecoscan.app.domain.fingerprint

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.ecoscan.app.domain.model.ScanFingerprint

class DuplicateScanPolicyTest {

    private val uid = "uid-1"
    private val now = 1_000_000L
    private val candidateHash = 0b1010L

    private fun fingerprint(
        uid: String = this.uid,
        hash: Long = candidateHash,
        recordedAt: Long = now - 1_000L,
        isRecordDeleted: Boolean = false
    ) = ScanFingerprint(uid, hash, recordedAt, recordSyncId = "sync-1", isRecordDeleted = isRecordDeleted)

    @Test
    fun `es duplicado dentro de la ventana y el umbral`() {
        val previous = fingerprint(hash = 0b1011L)

        val result = DuplicateScanPolicy.isDuplicate(uid, candidateHash, now, listOf(previous))

        assertTrue(result)
    }

    @Test
    fun `no es duplicado fuera de la ventana`() {
        val previous = fingerprint(recordedAt = now - DuplicateScanPolicy.DUPLICATE_WINDOW_MS - 1)

        val result = DuplicateScanPolicy.isDuplicate(uid, candidateHash, now, listOf(previous))

        assertFalse(result)
    }

    @Test
    fun `no es duplicado por encima del umbral`() {
        val previous = fingerprint(hash = candidateHash.inv())

        val result = DuplicateScanPolicy.isDuplicate(uid, candidateHash, now, listOf(previous))

        assertFalse(result)
    }

    @Test
    fun `no es duplicado si es de otro usuario`() {
        val previous = fingerprint(uid = "otro-uid")

        val result = DuplicateScanPolicy.isDuplicate(uid, candidateHash, now, listOf(previous))

        assertFalse(result)
    }

    @Test
    fun `no es duplicado si el registro que genero la huella se elimino`() {
        val previous = fingerprint(isRecordDeleted = true)

        val result = DuplicateScanPolicy.isDuplicate(uid, candidateHash, now, listOf(previous))

        assertFalse(result)
    }
}
