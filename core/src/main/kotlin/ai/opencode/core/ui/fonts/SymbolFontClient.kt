package ai.opencode.core.ui.fonts

import ai.opencode.core.dependencies.AppContext
import ai.opencode.core.dependencies.DependencyKey
import ai.opencode.core.dependencies.dependency
import ai.opencode.core.sharing.SharedKey
import android.graphics.fonts.Font
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object SymbolFontSharedKeys {
    val selection = SharedKey.appStorage<SymbolFontFile?>("appearance-symbol-font", null)
    val preferSymbols = SharedKey.appStorage("appearance-symbol-font-prefer-symbols", true)
    val fitMonospace = SharedKey.appStorage("appearance-symbol-font-fit-monospace", true)
}

class SymbolFontClient(
    val importFont: suspend (Uri) -> SymbolFontFile,
    val load: suspend (SymbolFontFile) -> SymbolFontRenderer?,
    val remove: suspend (SymbolFontFile) -> Unit,
) {
    companion object Key : DependencyKey<SymbolFontClient> {
        override val liveValue: SymbolFontClient by lazy {
            val context = dependency(AppContext)
            val resolver = context.contentResolver
            val storage = SymbolFontStorage(File(context.noBackupFilesDir, "symbol-fonts"), validate = { Font.Builder(it).build() })
            SymbolFontClient(
                importFont = { uri ->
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
                            input.use { storage.importFont(name.orEmpty(), it) }
                        } catch (error: SymbolFontImportException) {
                            throw error
                        } catch (error: IOException) {
                            throw SymbolFontImportException(SymbolFontImportError.Unreadable, error)
                        } catch (error: SecurityException) {
                            throw SymbolFontImportException(SymbolFontImportError.Unreadable, error)
                        } catch (error: IllegalArgumentException) {
                            throw SymbolFontImportException(SymbolFontImportError.Unreadable, error)
                        }
                    }
                },
                load = { selection ->
                    withContext(Dispatchers.IO) {
                        val file = storage.verifiedFile(selection)
                        if (file == null) null else try {
                            createSymbolFontRenderer(context.resources, Font.Builder(file).build())
                        } catch (_: IOException) {
                            null
                        } catch (_: IllegalArgumentException) {
                            null
                        }
                    }
                },
                remove = { selection -> withContext(Dispatchers.IO) { storage.remove(selection) } },
            )
        }

        override val testValue = SymbolFontClient(
            importFont = { throw SymbolFontImportException(SymbolFontImportError.Unreadable) },
            load = { null },
            remove = {},
        )
    }
}
