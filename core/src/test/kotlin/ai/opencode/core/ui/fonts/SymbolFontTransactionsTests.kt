package ai.opencode.core.ui.fonts

import ai.opencode.core.sharing.SharedBytes
import ai.opencode.core.sharing.SharedStorageKind
import ai.opencode.core.sharing.SharedStore
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SymbolFontTransactionsTests {
    @get:Rule val folder = TemporaryFolder()

    private val bytes = FailingBytes()
    private val sharedStore = SharedStore(bytes)
    private val selection = sharedStore.reference(SymbolFontSharedKeys.selection)
    private val storage by lazy { SymbolFontStorage(folder.root, validate = {}) }
    private val transactions by lazy { SymbolFontTransactions(storage, sharedStore) }

    private fun fixture(value: Int): ByteArray = ByteArrayOutputStream().also { bytes ->
        DataOutputStream(bytes).use {
            it.writeInt(0x00010000)
            it.writeShort(1)
            repeat(3) { _ -> it.writeShort(0) }
            it.writeInt(0x636D6170)
            it.writeInt(0)
            it.writeInt(28)
            it.writeInt(4)
            it.writeInt(value)
        }
    }.toByteArray()

    private suspend fun font(value: Int) = storage.importFont("Font$value.ttf", fixture(value).inputStream())

    @Test fun cancelAfterAtomicMovePreservesSelectedFontAndPrunesCandidate() = runTest {
        val old = font(1)
        selection.set(old)
        val moved = CompletableDeferred<SymbolFontFile>()
        val job = launch {
            transactions.importing(
                prepare = {
                    val candidate = font(2)
                    moved.complete(candidate)
                    awaitCancellation()
                },
                accept = { error("Cancelled import must not be accepted") },
            )
        }
        val candidate = moved.await()
        assertNotNull(storage.verifiedFile(candidate))
        job.cancelAndJoin()
        assertEquals(old, selection.value)
        assertNotNull(storage.verifiedFile(old))
        assertNull(storage.verifiedFile(candidate))
    }

    @Test fun failedPreferenceWriteRetainsBothFontsUntilCommitIsConfirmed() = runTest {
        val old = font(1)
        selection.set(old)
        bytes.rejectWrites = true
        var replacement: SymbolFontFile? = null
        transactions.importing(prepare = { font(2) }, accept = {
            replacement = it
            selection.set(it)
        })
        val new = checkNotNull(replacement)
        assertEquals(new, selection.value)
        assertNotNull(storage.verifiedFile(old))
        assertNotNull(storage.verifiedFile(new))
        val restoredStore = SharedStore(bytes)
        assertEquals(old, restoredStore.reference(SymbolFontSharedKeys.selection).value)
        SymbolFontTransactions(storage, restoredStore).prune()
        assertNotNull(storage.verifiedFile(old))
        assertNull(storage.verifiedFile(new))
    }

    @Test fun cleanupWaitsForImportAcceptanceAcrossWindows() = runTest {
        val candidate = CompletableDeferred<SymbolFontFile>()
        val resume = CompletableDeferred<Unit>()
        val job = launch {
            transactions.importing(
                prepare = { font(2) },
                accept = {
                    candidate.complete(it)
                    resume.await()
                    selection.set(it)
                },
            )
        }
        val new = candidate.await()
        val cleanup = launch { transactions.prune() }
        testScheduler.runCurrent()
        assertFalse(cleanup.isCompleted)
        assertNotNull(storage.verifiedFile(new))
        resume.complete(Unit)
        job.join()
        cleanup.join()
        assertEquals(new, selection.value)
        assertNotNull(storage.verifiedFile(new))
    }

    @Test fun startupPrunesOnlyOwnedOrphansAndResetRemovesCommittedSelection() = runTest {
        val old = font(1)
        val retained = font(2)
        selection.set(retained)
        val temporary = folder.newFile("import-interrupted.tmp")
        val unrelated = folder.newFile("unrelated.txt")
        transactions.prune()
        assertNull(storage.verifiedFile(old))
        assertNotNull(storage.verifiedFile(retained))
        assertFalse(temporary.exists())
        assertTrue(unrelated.exists())
        selection.set(null)
        transactions.prune()
        assertNull(storage.verifiedFile(retained))
        assertTrue(unrelated.exists())
    }

    private class FailingBytes : SharedBytes {
        @Volatile var rejectWrites = false
        @Volatile private var value: ByteArray? = null
        override fun read(kind: SharedStorageKind, id: String): ByteArray? = value
        override fun write(kind: SharedStorageKind, id: String, data: ByteArray?) {
            if (!rejectWrites) value = data
        }
    }
}
