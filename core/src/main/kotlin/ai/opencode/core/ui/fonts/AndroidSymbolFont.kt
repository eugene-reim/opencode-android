package ai.opencode.core.ui.fonts

import ai.opencode.core.R
import android.content.res.Resources
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.fonts.Font
import android.graphics.fonts.FontFamily as NativeFontFamily
import android.graphics.text.TextRunShaper
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight

internal fun createSymbolFontRenderer(resources: Resources, imported: Font): SymbolFontRenderer {
    val symbols = NativeFace(imported)
    val inter = NativeFace(Font.Builder(resources, R.font.inter).build())
    val monoRegular = NativeFace(Font.Builder(resources, R.font.openmono_regular).build())
    val monoBold = NativeFace(Font.Builder(resources, R.font.openmono_bold).build())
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

private data class GlyphSize(val point: Int, val pixels: Float)

private class NativeFace(private val font: Font) {
    val typeface: Typeface = Typeface.CustomFallbackBuilder(NativeFontFamily.Builder(font).build()).build()
    private val coverage = BoundedCache<Int, Boolean>(4096)
    private val advances = BoundedCache<GlyphSize, Float>(2048)

    fun hasOwnGlyph(point: Int): Boolean = coverage.getOrPut(point) {
        val text = String(Character.toChars(point))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = this@NativeFace.typeface; textSize = 32f }
        if (!paint.hasGlyph(text)) return@getOrPut false
        val shaped = TextRunShaper.shapeTextRun(text, 0, text.length, 0, text.length, 0f, 0f, false, paint)
        shaped.glyphCount() == 1 && shaped.getGlyphId(0) != 0 && shaped.getFont(0).let { resolved ->
            resolved.ttcIndex == font.ttcIndex &&
                (resolved.sourceIdentifier == font.sourceIdentifier || resolved.buffer == font.buffer)
        }
    }

    fun advance(point: Int, pixels: Float): Float = advances.getOrPut(GlyphSize(point, pixels)) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = this@NativeFace.typeface; textSize = pixels }
            .measureText(String(Character.toChars(point)))
    }
}

private class BoundedCache<K, V : Any>(private val capacity: Int) {
    private val values = object : LinkedHashMap<K, V>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>?): Boolean = size > capacity
    }

    @Synchronized
    fun getOrPut(key: K, create: () -> V): V = values.getOrPut(key, create)
}
