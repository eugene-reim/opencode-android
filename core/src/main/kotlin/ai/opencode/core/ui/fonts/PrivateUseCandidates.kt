package ai.opencode.core.ui.fonts

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.BitSet

internal val privateUseRanges = listOf(0xE000..0xF8FF, 0xF0000..0xFFFFD, 0x100000..0x10FFFD)

/** Candidate ranges only; Android's shaper verifies the actual glyph and owning face. */
internal fun privateUseCandidates(font: ByteBuffer): BitSet? = try {
    val data = font.duplicate().order(ByteOrder.BIG_ENDIAN).apply { position(0) }
    require(data.limit() >= 12)
    require(data.getInt(0) in setOf(0x00010000, 0x4F54544F))
    val count = data.u16(4)
    require(12L + count * 16L <= data.limit())
    val table = (0 until count).map { 12 + it * 16 }.firstOrNull { data.getInt(it) == 0x636D6170 }
        ?: error("No cmap")
    val cmap = data.boundedSlice(data.u32(table + 8), data.u32(table + 12))
    require(cmap.limit() >= 4 && cmap.u16(0) == 0)
    val records = cmap.u16(2)
    require(records <= 256 && 4L + records * 8L <= cmap.limit())
    val points = BitSet()
    val seen = HashSet<Long>()
    var recognized = false
    var rangeBudget = 262144

    fun add(start: Long, end: Long) {
        require(rangeBudget-- > 0)
        require(start in 0..0x10FFFF && end in start..0x10FFFF)
        for (range in privateUseRanges) {
            val first = maxOf(start, range.first.toLong())
            val last = minOf(end, range.last.toLong())
            if (first <= last) points.set(first.toInt(), last.toInt() + 1)
        }
    }

    repeat(records) { index ->
        val record = 4 + index * 8
        val platform = cmap.u16(record)
        val encoding = cmap.u16(record + 2)
        // Microsoft symbol encodings can alias byte values into U+F000.
        if (platform == 3 && encoding == 0) error("Symbol cmap")
        if (platform != 0 && !(platform == 3 && encoding in setOf(1, 10))) return@repeat
        val offset = cmap.u32(record + 4)
        if (!seen.add(offset)) return@repeat
        require(offset <= cmap.limit() - 2L)
        val start = offset.toInt()
        when (val format = cmap.u16(start)) {
            0 -> recognized = true
            4 -> {
                val sub = cmap.boundedSlice(offset, cmap.u16(start + 2).toLong())
                require(sub.limit() >= 16)
                val segments = sub.u16(6) / 2
                require(segments > 0 && 16L + segments * 8L <= sub.limit())
                repeat(segments) { segment ->
                    add(sub.u16(16 + segments * 2 + segment * 2).toLong(), sub.u16(14 + segment * 2).toLong())
                }
                recognized = true
            }
            6 -> {
                val sub = cmap.boundedSlice(offset, cmap.u16(start + 2).toLong())
                require(sub.limit() >= 10)
                val first = sub.u16(6).toLong()
                val entries = sub.u16(8)
                require(10L + entries * 2L <= sub.limit())
                if (entries > 0) add(first, first + entries - 1)
                recognized = true
            }
            10 -> {
                val sub = cmap.boundedSlice(offset, cmap.u32(start + 4))
                require(sub.limit() >= 20)
                val first = sub.u32(12)
                val entries = sub.u32(16)
                require(20L + entries * 2L <= sub.limit())
                if (entries > 0) add(first, first + entries - 1)
                recognized = true
            }
            12, 13 -> {
                val sub = cmap.boundedSlice(offset, cmap.u32(start + 4))
                require(sub.limit() >= 16)
                val groups = sub.u32(12)
                require(16L + groups * 12L <= sub.limit())
                var previousEnd = -1L
                repeat(groups.toInt()) { group ->
                    val at = 16 + group * 12
                    val first = sub.u32(at)
                    val last = sub.u32(at + 4)
                    require(first > previousEnd)
                    add(first, last)
                    previousEnd = last
                }
                recognized = true
            }
            14 -> Unit
            else -> error("Unsupported cmap format $format")
        }
    }
    points.takeIf { recognized }
} catch (_: IllegalArgumentException) {
    null
} catch (_: IndexOutOfBoundsException) {
    null
} catch (_: IllegalStateException) {
    null
}

private fun ByteBuffer.u16(offset: Int) = getShort(offset).toInt() and 0xFFFF
private fun ByteBuffer.u32(offset: Int) = getInt(offset).toLong() and 0xFFFFFFFFL

private fun ByteBuffer.boundedSlice(offset: Long, length: Long): ByteBuffer {
    require(offset >= 0 && length >= 0 && offset <= limit() && length <= limit() - offset)
    return duplicate().apply {
        position(offset.toInt())
        limit((offset + length).toInt())
    }.slice().order(ByteOrder.BIG_ENDIAN)
}
