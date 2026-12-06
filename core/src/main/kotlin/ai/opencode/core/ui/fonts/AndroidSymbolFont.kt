package ai.opencode.core.ui.fonts

import ai.opencode.core.R
import android.content.res.Resources
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.fonts.Font
import android.graphics.fonts.FontFamily as NativeFontFamily
import android.graphics.text.TextRunShaper
import android.util.SparseIntArray
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal suspend fun createSymbolFontRenderer(resources: Resources, imported: Font): SymbolFontRenderer {
    val symbols = NativeFace(imported)
    symbols.prepareCoverage()
    if (!symbols.hasPrivateUseGlyph()) throw SymbolFontImportException(SymbolFontImportError.InvalidFont)
    val inter = NativeFace(Font.Builder(resources, R.font.inter).build())
    val monoRegular = NativeFace(Font.Builder(resources, R.font.openmono_regular).build())
    val monoBold = NativeFace(Font.Builder(resources, R.font.openmono_bold).build())
    for (face in listOf(inter, monoRegular, monoBold)) face.prepareCoverage()
    val regularTypeface = resources.getFont(R.font.openmono_regular)
    val boldTypeface = resources.getFont(R.font.openmono_bold)

    val faces = mapOf(PrimaryFont.Inter to inter, PrimaryFont.MonoRegular to monoRegular, PrimaryFont.MonoBold to monoBold)
    val cellCache = BoundedCache<MonoCell, Float>(128)
    return SymbolFontRenderer(
        symbols = FontFamily(symbols.typeface),
        hasSymbol = symbols::hasOwnGlyph,
        primaryHasGlyph = { primary, point -> faces.getValue(primary).hasOwnGlyph(point) },
        symbolAdvance = symbols::advance,
        monoAdvance = { primary, weight, style, synthesis, size ->
            cellCache.getOrPut(MonoCell(primary, weight, style, synthesis, size)) {
                val base = if (primary == PrimaryFont.MonoBold) boldTypeface else regularTypeface
                val italic = style == FontStyle.Italic && (synthesis == FontSynthesis.All || synthesis == FontSynthesis.Style)
                val typeface = if (italic) Typeface.create(base, weight.weight, true) else base
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.typeface = typeface
                    textSize = size
                }.measureText("A")
            }
        },
    )
}

private data class MonoCell(
    val primary: PrimaryFont,
    val weight: FontWeight,
    val style: FontStyle,
    val synthesis: FontSynthesis,
    val size: Float,
)

private data class GlyphSize(val glyph: Int, val pixels: Float)

private class NativeFace(private val font: Font) {
    val typeface: Typeface = Typeface.CustomFallbackBuilder(NativeFontFamily.Builder(font).build()).build()
    private val glyphs = SparseIntArray()
    private val advances = BoundedCache<GlyphSize, Float>(2048)

    suspend fun prepareCoverage() {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = this@NativeFace.typeface
            textSize = 32f
        }
        suspend fun record(point: Int) {
            if (point and 255 == 0) currentCoroutineContext().ensureActive()
            val glyph = ownGlyph(point, paint)
            if (glyph != 0) glyphs.append(point, glyph)
        }
        val candidates = privateUseCandidates(font.buffer)
        if (candidates == null) {
            for (range in privateUseRanges) for (point in range) record(point)
        } else {
            var point = candidates.nextSetBit(0)
            var visited = 0
            while (point >= 0) {
                if (visited++ and 255 == 0) currentCoroutineContext().ensureActive()
                record(point)
                point = candidates.nextSetBit(point + 1)
            }
        }
    }

    fun hasPrivateUseGlyph(): Boolean = glyphs.size() != 0

    fun hasOwnGlyph(point: Int): Boolean = glyphs.get(point) != 0

    private fun ownGlyph(point: Int, paint: Paint): Int {
        val text = String(Character.toChars(point))
        if (!paint.hasGlyph(text)) return 0
        val shaped = TextRunShaper.shapeTextRun(text, 0, text.length, 0, text.length, 0f, 0f, false, paint)
        if (shaped.glyphCount() != 1) return 0
        val resolved = shaped.getFont(0)
        return if (resolved.ttcIndex == font.ttcIndex && resolved.sourceIdentifier == font.sourceIdentifier) {
            shaped.getGlyphId(0)
        } else 0
    }

    fun advance(point: Int, pixels: Float): Float {
        val glyph = glyphs.get(point)
        if (glyph == 0) return 0f
        return advances.getOrPut(GlyphSize(glyph, pixels)) {
            // Some Android implementations require a non-null bounds object.
            font.getGlyphBounds(glyph, Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = pixels }, RectF())
        }
    }

}

private class BoundedCache<K, V : Any>(private val capacity: Int) {
    private val values = object : LinkedHashMap<K, V>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>?): Boolean = size > capacity
    }

    @Synchronized
    fun getOrPut(key: K, create: () -> V): V = values.getOrPut(key, create)
}
