package ai.opencode.feature.settings

import ai.opencode.core.dependencies.Dependency
import ai.opencode.core.experiments.ExperimentalFeature
import ai.opencode.core.experiments.key
import ai.opencode.core.sharing.SharedStore
import ai.opencode.core.sharing.shared
import ai.opencode.core.store.Effect
import ai.opencode.core.store.Reduced
import ai.opencode.core.store.Reducer
import ai.opencode.core.ui.fonts.SymbolFontClient
import ai.opencode.core.ui.fonts.SymbolFontFile
import ai.opencode.core.ui.fonts.SymbolFontImportError
import ai.opencode.core.ui.fonts.SymbolFontImportException
import ai.opencode.core.ui.fonts.SymbolFontRenderer
import ai.opencode.core.ui.fonts.SymbolFontSharedKeys
import android.net.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SymbolFontSettingsFeature : Reducer<SymbolFontSettingsFeature.State, SymbolFontSettingsFeature.Action> {
    data class State(
        val busy: Boolean = false,
        val renderer: SymbolFontRenderer? = null,
        val error: SymbolFontImportError? = null,
        val unavailable: Boolean = false,
    )

    sealed interface Action {
        data object Task : Action
        data class Picked(val uri: Uri) : Action
        data class Loaded(val selection: SymbolFontFile, val renderer: SymbolFontRenderer?) : Action
        data class Imported(val selection: SymbolFontFile, val renderer: SymbolFontRenderer) : Action
        data class Failed(val error: SymbolFontImportError) : Action
        data object Remove : Action
        data object CleanupFinished : Action
        data class PreferSymbols(val enabled: Boolean) : Action
        data class FitMonospace(val enabled: Boolean) : Action
    }

    private val client by Dependency(SymbolFontClient)
    private val storage by Dependency(SharedStore)

    override fun reduce(state: State, action: Action): Reduced<State, Action> {
        val selection = shared(SymbolFontSharedKeys.selection)
        when (action) {
            Action.Task -> {
                if (state.busy) return Reduced(state)
                val saved = selection.value ?: return Reduced(State())
                return Reduced(state.copy(busy = true, error = null), Effect.run { send ->
                    val renderer = try {
                        client.load(saved)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        null
                    }
                    send(Action.Loaded(saved, renderer))
                })
            }
            is Action.Picked -> {
                if (state.busy || !shared(ExperimentalFeature.symbolFonts.key).value) return Reduced(state)
                return Reduced(state.copy(busy = true, error = null), Effect.run { send ->
                    try {
                        val imported = client.importFont(action.uri)
                        val renderer = client.load(imported)
                        if (renderer == null) {
                            if (shared(SymbolFontSharedKeys.selection).value?.digest != imported.digest) client.remove(imported)
                            send(Action.Failed(SymbolFontImportError.InvalidFont))
                        } else {
                            send(Action.Imported(imported, renderer))
                        }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: SymbolFontImportException) {
                        send(Action.Failed(error.reason))
                    } catch (_: Exception) {
                        send(Action.Failed(SymbolFontImportError.Unreadable))
                    }
                })
            }
            is Action.Loaded -> {
                if (selection.value != action.selection) return Reduced(state.copy(busy = false))
                return Reduced(state.copy(busy = false, renderer = action.renderer, unavailable = action.renderer == null))
            }
            is Action.Imported -> {
                val previous = selection.value
                selection.set(action.selection)
                val next = State(renderer = action.renderer)
                return cleanup(next, previous?.takeUnless { it.digest == action.selection.digest })
            }
            is Action.Failed -> return Reduced(state.copy(busy = false, error = action.error))
            Action.Remove -> {
                if (state.busy) return Reduced(state)
                val previous = selection.value
                selection.set(null)
                shared(SymbolFontSharedKeys.preferSymbols).set(true)
                shared(SymbolFontSharedKeys.fitMonospace).set(true)
                return cleanup(State(), previous)
            }
            Action.CleanupFinished -> return Reduced(state.copy(busy = false))
            is Action.PreferSymbols -> shared(SymbolFontSharedKeys.preferSymbols).set(action.enabled)
            is Action.FitMonospace -> shared(SymbolFontSharedKeys.fitMonospace).set(action.enabled)
        }
        return Reduced(state)
    }

    private fun cleanup(state: State, previous: SymbolFontFile?): Reduced<State, Action> {
        if (previous == null) return Reduced(state)
        return Reduced(state.copy(busy = true), Effect.run { send ->
            withContext(Dispatchers.IO) { storage.flush() }
            if (shared(SymbolFontSharedKeys.selection).value?.digest != previous.digest) {
                try {
                    client.remove(previous)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // A cleanup failure must not invalidate the current selection.
                }
            }
            send(Action.CleanupFinished)
        })
    }
}
