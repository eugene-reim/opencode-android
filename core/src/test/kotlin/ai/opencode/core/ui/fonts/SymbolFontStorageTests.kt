package ai.opencode.core.ui.fonts

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SymbolFontStorageTests {
    @get:Rule val folder = TemporaryFolder()

    private fun fixture(magic: Int = 0x00010000, offset: Int = 28, data: Int = 0x12345678): ByteArray =
        ByteArrayOutputStream().also { bytes ->
            DataOutputStream(bytes).use {
                it.writeInt(magic)
                it.writeShort(1)
                repeat(3) { _ -> it.writeShort(0) }
                it.writeInt(0x636D6170)
                it.writeInt(0)
                it.writeInt(offset)
                it.writeInt(4)
                it.writeInt(data)
            }
        }.toByteArray()

    @Test fun validImportUsesContentIdentityAndSanitizedName() = runTest {
        val storage = SymbolFontStorage(folder.root, validate = {})
        val bytes = fixture()
        val a = storage.importFont("../../Example.ttf", bytes.inputStream())
        val b = storage.importFont("Renamed.ttf", bytes.inputStream())
        assertEquals("Example.ttf", a.displayName)
        assertEquals(a.digest, b.digest)
        assertEquals(bytes.size.toLong(), a.sizeBytes)
        assertArrayEquals(bytes, storage.verifiedFile(a)?.readBytes())
        assertEquals(1, folder.root.listFiles()!!.size)
    }

    @Test fun openTypeSignatureIsAcceptedForNativeValidation() = runTest {
        val storage = SymbolFontStorage(folder.root, validate = {})
        val saved = storage.importFont("Symbols.otf", fixture(magic = 0x4F54544F).inputStream())
        assertNotNull(storage.verifiedFile(saved))
    }

    @Test fun invalidInputAndNativeRejectionLeavePreviousFontUntouched() = runTest {
        val storage = SymbolFontStorage(folder.root, validate = {})
        val saved = storage.importFont("Good.ttf", fixture().inputStream())
        val rejecting = SymbolFontStorage(folder.root, validate = { throw IllegalArgumentException("Invalid") })
        for (bytes in listOf(byteArrayOf(1, 2), fixture(offset = Int.MAX_VALUE), fixture(magic = 0x74746366))) {
            try {
                storage.importFont("Invalid.ttf", bytes.inputStream())
                fail("Expected invalid font")
            } catch (error: SymbolFontImportException) {
                assertEquals(SymbolFontImportError.InvalidFont, error.reason)
            }
        }
        try {
            rejecting.importFont("Invalid.ttf", fixture(data = 1).inputStream())
            fail("Expected native rejection")
        } catch (error: SymbolFontImportException) {
            assertEquals(SymbolFontImportError.InvalidFont, error.reason)
        }
        assertNotNull(storage.verifiedFile(saved))
        assertEquals(1, folder.root.listFiles()!!.size)
    }

    @Test fun oversizedInputLeavesNoTemporaryFile() = runTest {
        val storage = SymbolFontStorage(folder.root, validate = {}, maxBytes = 16)
        try {
            storage.importFont("Large.ttf", fixture().inputStream())
            fail("Expected size rejection")
        } catch (error: SymbolFontImportException) {
            assertEquals(SymbolFontImportError.TooLarge, error.reason)
        }
        assertTrue(folder.root.listFiles()!!.isEmpty())
    }

    @Test fun restoredMetadataCannotEscapeDirectoryOrLoadCorruptBytes() = runTest {
        val storage = SymbolFontStorage(folder.root, validate = {})
        val saved = storage.importFont("Good.ttf", fixture().inputStream())
        assertNull(storage.verifiedFile(saved.copy(digest = "../outside")))
        val file = storage.verifiedFile(saved)!!
        file.writeBytes(fixture(data = 0))
        assertNull(storage.verifiedFile(saved))
        storage.remove(saved)
        assertNull(storage.verifiedFile(saved))
    }
}
