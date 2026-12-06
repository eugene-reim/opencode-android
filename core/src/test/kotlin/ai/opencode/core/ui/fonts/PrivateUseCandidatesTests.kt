package ai.opencode.core.ui.fonts

import java.nio.ByteBuffer
import org.junit.Assert.*
import org.junit.Test

class PrivateUseCandidatesTests {
    private fun sfnt(vararg subtables: Pair<Int, ByteBuffer>): ByteBuffer {
        val cmapSize = 4 + 8 * subtables.size + subtables.sumOf { it.second.capacity() }
        val table = ByteBuffer.allocate(28 + cmapSize)
        table.putInt(0x00010000).putShort(1)
        table.position(12)
        table.putInt(0x636D6170).putInt(0).putInt(28).putInt(cmapSize)
        table.putShort(0).putShort(subtables.size.toShort())
        var offset = 4 + 8 * subtables.size
        for ((encoding, sub) in subtables) {
            table.putShort(3).putShort(encoding.toShort()).putInt(offset)
            offset += sub.capacity()
        }
        for ((_, sub) in subtables) table.put(sub.array())
        table.position(0)
        return table
    }

    private fun format4(first: Int, last: Int): ByteBuffer = ByteBuffer.allocate(32).apply {
        putShort(4).putShort(32).putShort(0).putShort(4)
        putShort(4).putShort(1).putShort(0)
        putShort(last.toShort()).putShort(0xFFFF.toShort()).putShort(0)
        putShort(first.toShort()).putShort(0xFFFF.toShort())
        putShort(1).putShort(1).putShort(0).putShort(0)
    }

    private fun format12(vararg ranges: IntRange, format: Int = 12): ByteBuffer =
        ByteBuffer.allocate(16 + 12 * ranges.size).apply {
            putShort(format.toShort()).putShort(0).putInt(capacity()).putInt(0).putInt(ranges.size)
            for (range in ranges) putInt(range.first).putInt(range.last).putInt(1)
        }

    @Test fun combinesBmpAndSupplementaryCandidateRangesWithoutChangingBufferPosition() {
        val font = sfnt(1 to format4(0xDFFF, 0xE001), 10 to format12(0xEFFFF..0xF0001, 0x10FFFC..0x10FFFF))
        font.position(6)
        val points = checkNotNull(privateUseCandidates(font))
        assertEquals(6, points.cardinality())
        for (point in listOf(0xE000, 0xE001, 0xF0000, 0xF0001, 0x10FFFC, 0x10FFFD)) assertTrue(points[point])
        for (point in listOf(0xDFFF, 0xE002, 0xEFFFF, 0x10FFFE, 0x10FFFF)) assertFalse(points[point])
        assertEquals(6, font.position())
    }

    @Test fun recognizesConstantGlyphMappingsAndEmptyCoverage() {
        val points = checkNotNull(privateUseCandidates(sfnt(10 to format12(0x100001..0x100005, format = 13))))
        assertEquals(5, points.cardinality())
        assertTrue(checkNotNull(privateUseCandidates(sfnt(1 to format4(65, 90)))).isEmpty)
    }

    @Test fun invalidOffsetsAndUnsupportedMappingsFallBackToNativeScan() {
        val malformed = sfnt(10 to format12(0xF0000..0xF0001)).apply { putInt(20, Int.MAX_VALUE) }
        assertNull(privateUseCandidates(malformed))
        assertNull(privateUseCandidates(sfnt(0 to format4(0x41, 0x5A))))
        assertNull(privateUseCandidates(sfnt(10 to format12(0xF0001..0xF0002, 0xF0000..0xF0001))))
        assertNull(privateUseCandidates(sfnt(1 to ByteBuffer.allocate(4).apply { putShort(2) })))
        assertNull(privateUseCandidates(ByteBuffer.allocate(8)))
    }
}
