package ai.opencode.feature.settings

import ai.opencode.core.experiments.ExperimentalFeature
import ai.opencode.core.experiments.key
import ai.opencode.core.sharing.SharedStore
import ai.opencode.core.store.TestStore
import ai.opencode.core.testing.TestIsolationRule
import ai.opencode.core.ui.fonts.SymbolFontClient
import ai.opencode.core.ui.fonts.SymbolFontFile
import ai.opencode.core.ui.fonts.SymbolFontImportError
import ai.opencode.core.ui.fonts.SymbolFontImportException
import ai.opencode.core.ui.fonts.SymbolFontSharedKeys
import android.net.Uri
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SymbolFontSettingsTests {
    @get:Rule val isolation = TestIsolationRule()

    private val saved = SymbolFontFile("a".repeat(64), "Saved.ttf", 100)
    private val uri get() = Uri.parse("content://test/font")

    @Test fun experimentOffDoesNotImport() = runTest {
        val shared = SettingsTestShared()
        val store = TestStore(SymbolFontSettingsFeature.State(), SymbolFontSettingsFeature(), this) {
            this[SharedStore] = shared.store
            this[SymbolFontClient] = SymbolFontClient(
                importFont = { _, _ -> error("Disabled experiment must not import") },
                load = { null }, prune = {},
            )
        }
        store.send(SymbolFontSettingsFeature.Action.Picked(uri))
        store.finish()
        assertNull(shared.get(SymbolFontSharedKeys.selection))
    }

    @Test fun invalidImportKeepsSelectionAndOptions() = runTest {
        val shared = SettingsTestShared()
        shared.set(ExperimentalFeature.symbolFonts.key, true)
        shared.set(SymbolFontSharedKeys.selection, saved)
        shared.set(SymbolFontSharedKeys.fitMonospace, false)
        val store = TestStore(SymbolFontSettingsFeature.State(), SymbolFontSettingsFeature(), this) {
            this[SharedStore] = shared.store
            this[SymbolFontClient] = SymbolFontClient(
                importFont = { _, _ -> throw SymbolFontImportException(SymbolFontImportError.InvalidFont) },
                load = { null }, prune = { error("Previous font must not be deleted") },
            )
        }
        store.send(SymbolFontSettingsFeature.Action.Picked(uri)) { it.copy(busy = true) }
        store.receive(SymbolFontSettingsFeature.Action.Failed(SymbolFontImportError.InvalidFont)) {
            it.copy(busy = false, error = SymbolFontImportError.InvalidFont)
        }
        store.finish()
        assertEquals(saved, shared.get(SymbolFontSharedKeys.selection))
        assertFalse(shared.get(SymbolFontSharedKeys.fitMonospace))
    }

    @Test fun missingSavedFontIsRecoverable() = runTest {
        val shared = SettingsTestShared()
        shared.set(SymbolFontSharedKeys.selection, saved)
        val store = TestStore(SymbolFontSettingsFeature.State(), SymbolFontSettingsFeature(), this) {
            this[SharedStore] = shared.store
            this[SymbolFontClient] = SymbolFontClient(
                importFont = { _, _ -> error("Not importing") },
                load = { null }, prune = {},
            )
        }
        store.send(SymbolFontSettingsFeature.Action.Task) { it.copy(busy = true) }
        store.receive(SymbolFontSettingsFeature.Action.Loaded(saved, null)) {
            it.copy(busy = false, previewSelection = saved, unavailable = true)
        }
        store.finish()
        assertEquals(saved, shared.get(SymbolFontSharedKeys.selection))
    }

    @Test fun optionsPersistAndResetToDefaults() = runTest {
        val shared = SettingsTestShared()
        val store = TestStore(SymbolFontSettingsFeature.State(), SymbolFontSettingsFeature(), this) {
            this[SharedStore] = shared.store
        }
        store.send(SymbolFontSettingsFeature.Action.PreferSymbols(false))
        store.send(SymbolFontSettingsFeature.Action.FitMonospace(false))
        assertFalse(shared.get(SymbolFontSharedKeys.preferSymbols))
        assertFalse(shared.get(SymbolFontSharedKeys.fitMonospace))
        store.send(SymbolFontSettingsFeature.Action.Remove) { it.copy(busy = true) }
        store.receive(SymbolFontSettingsFeature.Action.CleanupFinished) { it.copy(busy = false) }
        assertTrue(shared.get(SymbolFontSharedKeys.preferSymbols))
        assertTrue(shared.get(SymbolFontSharedKeys.fitMonospace))
        store.finish()
    }
}
