package ai.opencode.core.ui.fonts

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.RandomAccessFile
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.Serializable

@Serializable
data class SymbolFontFile(val digest: String, val displayName: String, val sizeBytes: Long)

enum class SymbolFontImportError { TooLarge, InvalidFont, Unreadable }

class SymbolFontImportException(val reason: SymbolFontImportError, cause: Throwable? = null) : IOException(reason.name, cause)

internal class SymbolFontStorage(
    private val directory: File,
    private val validate: (File) -> Unit,
    private val maxBytes: Long = 32L * 1024 * 1024,
) {
    suspend fun importFont(name: String, input: InputStream): SymbolFontFile {
        if (!directory.isDirectory && !directory.mkdirs()) throw SymbolFontImportException(SymbolFontImportError.Unreadable)
        val temporary = File.createTempFile("import-", ".tmp", directory)
        try {
            val digest = MessageDigest.getInstance("SHA-256")
            var size = 0L
            val buffer = ByteArray(64 * 1024)
            temporary.outputStream().use { output ->
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val count = input.read(buffer)
                    if (count < 0) break
                    size += count
                    if (size > maxBytes) throw SymbolFontImportException(SymbolFontImportError.TooLarge)
                    digest.update(buffer, 0, count)
                    output.write(buffer, 0, count)
                }
                output.fd.sync()
            }
            validateFont(temporary)
            val id = digest.digest().toHexString()
            val destination = fileFor(id) ?: error("Invalid SHA-256")
            currentCoroutineContext().ensureActive()
            Files.move(temporary.toPath(), destination.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            return SymbolFontFile(id, displayName(name), size)
        } finally {
            temporary.delete()
        }
    }

    fun verifiedFile(selection: SymbolFontFile): File? {
        val file = fileFor(selection.digest) ?: return null
        if (!file.isFile || file.length() != selection.sizeBytes || file.length() !in 1..maxBytes) return null
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    digest.update(buffer, 0, count)
                }
            }
            if (digest.digest().toHexString() != selection.digest) return null
            validateFont(file)
            file
        } catch (_: IOException) {
            null
        }
    }

    fun prune(keep: SymbolFontFile?) {
        val retained = keep?.let { fileFor(it.digest) }
        directory.listFiles()?.forEach { file ->
            if (file != retained && (file.name.matches(Regex("[0-9a-f]{64}\\.font")) ||
                    file.name.startsWith("import-") && file.name.endsWith(".tmp"))) {
                file.delete()
            }
        }
    }

    fun hasFiles(): Boolean = directory.isDirectory

    private fun fileFor(digest: String): File? =
        if (digest.matches(Regex("[0-9a-f]{64}"))) File(directory, "$digest.font") else null

    private fun validateFont(file: File) {
        try {
            RandomAccessFile(file, "r").use { input ->
                val length = input.length()
                require(length >= 12)
                require(input.readInt() in setOf(0x00010000, 0x4F54544F))
                val tables = input.readUnsignedShort()
                require(tables > 0 && 12L + 16L * tables <= length)
                input.seek(12)
                repeat(tables) {
                    input.readInt()
                    input.readInt()
                    val offset = input.readInt().toLong() and 0xffffffffL
                    val count = input.readInt().toLong() and 0xffffffffL
                    require(offset <= length && count <= length - offset)
                }
            }
            validate(file)
        } catch (error: IOException) {
            throw SymbolFontImportException(SymbolFontImportError.InvalidFont, error)
        } catch (error: IllegalArgumentException) {
            throw SymbolFontImportException(SymbolFontImportError.InvalidFont, error)
        }
    }

    private fun displayName(name: String) = name.substringAfterLast('/').substringAfterLast('\\')
        .filterNot(Char::isISOControl).trim().take(200).ifBlank { "Font" }
}
