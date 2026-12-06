package ai.opencode.core.ui.fonts

import ai.opencode.core.ui.OpenCodeFonts
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt
import java.util.TreeMap

data class SymbolFontOptions(
    val preferSymbols: Boolean = true,
    val fitMonospace: Boolean = true,
)

internal enum class PrimaryFont { Inter, MonoRegular, MonoBold }

internal fun isPrivateUse(codePoint: Int): Boolean =
    codePoint in 0xE000..0xF8FF || codePoint in 0xF0000..0xFFFFD || codePoint in 0x100000..0x10FFFD

internal fun String.hasPrivateUseCandidate(): Boolean =
    any { it.code in 0xE000..0xF8FF || it.code in 0xDB80..0xDBFF }

class SymbolFontRenderer internal constructor(
    private val symbols: FontFamily,
    private val hasSymbol: (Int) -> Boolean,
    private val primaryHasGlyph: (PrimaryFont, Int) -> Boolean,
    private val symbolAdvance: (Int, Float) -> Float,
    private val monoAdvance: (PrimaryFont, FontWeight, FontStyle, FontSynthesis, Float) -> Float,
) {
    fun decorate(
        text: AnnotatedString,
        style: TextStyle,
        density: Density,
        options: SymbolFontOptions = SymbolFontOptions(),
    ): AnnotatedString {
        if (!text.text.hasPrivateUseCandidate()) return text
        var builder: AnnotatedString.Builder? = null
        val base = style.toSpanStyle()
        val spans by lazy { text.spanStyles.withIndex().sortedBy { it.value.start } }
        val active = TreeMap<Int, AnnotatedString.Range<SpanStyle>>()
        var next = 0
        var effective = base
        // Repeated icons in one style need not re-resolve coverage, font size or native advances.
        // Keep this cache local to one decoration: no retained text, density or style across frames.
        val styles = HashMap<Int, SpanStyle?>()

        fun updateStyle(offset: Int) {
            var changed = false
            while (next < spans.size && spans[next].value.start <= offset) {
                val span = spans[next++]
                if (span.value.end > offset) {
                    active[span.index] = span.value
                    changed = true
                }
            }
            if (active.entries.removeAll { it.value.end <= offset }) changed = true
            if (changed) {
                val updated = active.values.fold(base) { result, span -> result.merge(span.item) }
                if (effective != updated) {
                    effective = updated
                    styles.clear()
                }
            }
        }

        fun symbolStyle(point: Int): SpanStyle? {
            if (!hasSymbol(point)) return null
            val primary = when (effective.fontFamily) {
                OpenCodeFonts.system, null -> PrimaryFont.Inter
                OpenCodeFonts.monospace -> if ((effective.fontWeight ?: FontWeight.Normal) > FontWeight.Medium) {
                    PrimaryFont.MonoBold
                } else PrimaryFont.MonoRegular
                else -> return null
            }
            if (!options.preferSymbols && primaryHasGlyph(primary, point)) return null
            val size = if (options.fitMonospace && primary != PrimaryFont.Inter) {
                fittedSize(point, primary, base, effective, density)
            } else TextUnit.Unspecified
            return SpanStyle(
                fontFamily = symbols,
                fontWeight = FontWeight.Normal,
                fontStyle = FontStyle.Normal,
                fontSynthesis = FontSynthesis.None,
                fontSize = size,
            )
        }

        var start = 0
        while (start < text.length) {
            val point = Character.codePointAt(text.text, start)
            val end = start + Character.charCount(point)
            if (isPrivateUse(point)) {
                updateStyle(start)
                val span = if (styles.containsKey(point)) styles[point] else {
                    symbolStyle(point).also {
                        if (styles.size < 256) styles[point] = it
                    }
                }
                if (span != null) {
                    val target = builder ?: AnnotatedString.Builder(text).also { builder = it }
                    target.addStyle(span, start, end)
                }
            }
            start = end
        }
        return builder?.toAnnotatedString() ?: text
    }

    private fun fittedSize(
        point: Int,
        primary: PrimaryFont,
        base: SpanStyle,
        effective: SpanStyle,
        density: Density,
    ): TextUnit = with(density) {
        val size = effective.fontSize
        val pixels = when {
            size.isSp -> size.toPx()
            size.isEm && base.fontSize.isSp -> base.fontSize.toPx() * size.value
            else -> return TextUnit.Unspecified
        }
        if (!pixels.isFinite() || pixels <= 0f) return TextUnit.Unspecified
        val advance = symbolAdvance(point, pixels)
        val cell = monoAdvance(primary, effective.fontWeight ?: FontWeight.Normal,
            effective.fontStyle ?: FontStyle.Normal, effective.fontSynthesis ?: FontSynthesis.All, pixels)
        if (!advance.isFinite() || !cell.isFinite() || advance <= 0f || cell <= 0f) return TextUnit.Unspecified
        val ratio = cell / advance
        if (ratio !in 0.125f..4f) return TextUnit.Unspecified
        var candidate = (pixels * ratio).toSp()
        var best = candidate
        var bestError = Float.POSITIVE_INFINITY
        repeat(4) {
            // Compose applies absolute span sizes in whole pixels on Android.
            val measured = symbolAdvance(point, candidate.toPx().roundToInt().toFloat())
            if (!measured.isFinite() || measured <= 0f) return best
            val error = abs(measured - cell)
            if (error < bestError) {
                best = candidate
                bestError = error
            }
            if (error < 0.01f) return candidate
            val correction = cell / measured
            val corrected = candidate.value * correction
            if (!corrected.isFinite() || corrected <= 0f || corrected == candidate.value) return best
            candidate = corrected.sp
        }
        best
    }
}
