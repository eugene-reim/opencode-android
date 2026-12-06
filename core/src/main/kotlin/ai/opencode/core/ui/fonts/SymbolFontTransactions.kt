package ai.opencode.core.ui.fonts

import ai.opencode.core.log.AppLog
import ai.opencode.core.sharing.SharedStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal class SymbolFontTransactions(
    private val storage: SymbolFontStorage,
    private val sharedStore: SharedStore,
) {
    private val mutex = Mutex()

    suspend fun <T> access(operation: suspend () -> T): T = mutex.withLock { operation() }

    suspend fun <T> importing(prepare: suspend () -> T, accept: suspend (T) -> Unit) = access {
        try {
            accept(prepare())
        } finally {
            // Cancellation can land between the file's atomic move and the reducer's selection.
            withContext(NonCancellable + Dispatchers.IO) { pruneCommitted() }
        }
    }

    suspend fun prune() = access { withContext(Dispatchers.IO) { pruneCommitted() } }

    private fun pruneCommitted() {
        if (!storage.hasFiles()) return
        try {
            val selected = sharedStore.reference(SymbolFontSharedKeys.selection).value
            if (sharedStore.isAppStoragePersisted(SymbolFontSharedKeys.selection, selected)) {
                storage.prune(selected)
            }
        } catch (error: Exception) {
            AppLog.app.error { "Couldn’t prune symbol fonts: ${error::class.java.simpleName}" }
        }
    }
}
