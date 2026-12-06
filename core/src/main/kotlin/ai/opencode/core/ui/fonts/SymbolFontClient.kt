package ai.opencode.core.ui.fonts

import ai.opencode.core.dependencies.AppContext
import ai.opencode.core.dependencies.DependencyKey
import ai.opencode.core.dependencies.dependency
import ai.opencode.core.sharing.SharedKey
import ai.opencode.core.sharing.SharedStore
import android.graphics.fonts.Font
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.IOException
import java.lang.ref.WeakReference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object SymbolFontSharedKeys {
    val selection = SharedKey.appStorage<SymbolFontFile?>("appearance-symbol-font", null)
    val preferSymbols = SharedKey.appStorage("appearance-symbol-font-prefer-symbols", true)
    val fitMonospace = SharedKey.appStorage("appearance-symbol-font-fit-monospace", true)
}

class SymbolFontClient(
    val importFont: suspend (Uri, suspend (SymbolFontFile, SymbolFontRenderer) -> Unit) -> Unit,
    val load: suspend (SymbolFontFile) -> SymbolFontRenderer?,
    val prune: suspend () -> Unit,
) {
    companion object Key : DependencyKey<SymbolFontClient> {
        override val liveValue: SymbolFontClient by lazy {
            val context = dependency(AppContext)
            val resolver = context.contentResolver
            val sharedStore = dependency(SharedStore)
            val storage = SymbolFontStorage(File(context.noBackupFilesDir, "symbol-fonts"), validate = { Font.Builder(it).build() })
            val transactions = SymbolFontTransactions(storage, sharedStore)
            var cachedSelection: SymbolFontFile? = null
            var cachedRenderer: WeakReference<SymbolFontRenderer>? = null

            suspend fun loadVerified(selection: SymbolFontFile): SymbolFontRenderer? {
                val file = storage.verifiedFile(selection) ?: return null
                if (cachedSelection?.digest == selection.digest) {
                    cachedRenderer?.get()?.let { return it }
                }
                val renderer = createSymbolFontRenderer(context.resources, Font.Builder(file).build())
                cachedSelection = selection
                cachedRenderer = WeakReference(renderer)
                return renderer
            }

            SymbolFontClient(
                importFont = { uri, accept ->
                    transactions.importing(
                        prepare = {
                            withContext(Dispatchers.IO) {
                                try {
                                    require(uri.scheme == "content")
                                    val name = try {
                                        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                                            if (it.moveToFirst()) it.getString(0) else null
                                        }
                                    } catch (_: IllegalArgumentException) {
                                        null
                                    }
                                    val input = resolver.openInputStream(uri)
                                        ?: throw SymbolFontImportException(SymbolFontImportError.Unreadable)
                                    val imported = input.use { storage.importFont(name.orEmpty(), it) }
                                    val loaded = loadVerified(imported)
                                        ?: throw SymbolFontImportException(SymbolFontImportError.InvalidFont)
                                    imported to loaded
                                } catch (error: SymbolFontImportException) {
                                    throw error
                                } catch (error: IOException) {
                                    throw SymbolFontImportException(SymbolFontImportError.Unreadable, error)
                                } catch (error: SecurityException) {
                                    throw SymbolFontImportException(SymbolFontImportError.Unreadable, error)
                                } catch (error: IllegalArgumentException) {
                                    throw SymbolFontImportException(SymbolFontImportError.InvalidFont, error)
                                }
                            }
                        },
                        accept = { (selection, renderer) -> accept(selection, renderer) },
                    )
                },
                load = { selection ->
                    transactions.access {
                        withContext(Dispatchers.IO) {
                            try {
                                loadVerified(selection)
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: IOException) {
                                null
                            } catch (_: IllegalArgumentException) {
                                null
                            }
                        }
                    }
                },
                prune = transactions::prune,
            )
        }

        override val testValue = SymbolFontClient(
            importFont = { _, _ -> throw SymbolFontImportException(SymbolFontImportError.Unreadable) },
            load = { null },
            prune = {},
        )
    }
}
