package ai.opencode.app

import ai.opencode.core.testing.TestIsolationRule
import ai.opencode.core.ui.fonts.SymbolFontClient
import ai.opencode.core.ui.fonts.SymbolFontFile
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class SymbolFontRuntimeTests {
    @get:Rule val isolation = TestIsolationRule()

    private val first = SymbolFontFile("a".repeat(64), "First.ttf", 100)
    private val second = SymbolFontFile("b".repeat(64), "Second.ttf", 100)

    @Test fun failedLoadLeavesDefaultRendering() = runTest {
        val shared = AppTestShared()
        val store = shared.appStore(shared.appState(), this)
        store.send(AppFeature.Action.SymbolFontRequested(first)) { it.copy(symbolFontSelection = first) }
        store.receive(AppFeature.Action.SymbolFontLoaded(first, null))
        assertNull(store.state.symbolFontRenderer)
        store.send(AppFeature.Action.SymbolFontRequested(null)) { it.copy(symbolFontSelection = null) }
        store.finish()
    }

    @Test fun replacementCancelsPreviousLoadAndIgnoresStaleResults() = runTest {
        val shared = AppTestShared()
        var cancelled = false
        val store = shared.appStore(shared.appState(), this) {
            this[SymbolFontClient] = SymbolFontClient(
                importFont = { _, _ -> error("Not importing") },
                load = { selection ->
                    if (selection == first) {
                        try {
                            awaitCancellation()
                        } finally {
                            cancelled = true
                        }
                    } else null
                },
                prune = {},
            )
        }
        store.send(AppFeature.Action.SymbolFontRequested(first)) { it.copy(symbolFontSelection = first) }
        store.send(AppFeature.Action.SymbolFontRequested(second)) { it.copy(symbolFontSelection = second) }
        store.receive(AppFeature.Action.SymbolFontLoaded(second, null))
        store.send(AppFeature.Action.SymbolFontLoaded(first, null))
        assertEquals(second, store.state.symbolFontSelection)
        assertTrue(cancelled)
        store.finish()
    }
}
