package ai.opencode.core.ui.fonts

import ai.opencode.core.ui.OpenCodeFonts
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import org.junit.Assert.*
import org.junit.Test

class SymbolFontRendererTests {
    private val density = Density(1f, 1f)
    private val base = TextStyle(fontFamily = OpenCodeFonts.system, fontSize = 32.sp)
    private val mono = base.copy(fontFamily = OpenCodeFonts.monospace)
    private val symbolFamily = FontFamily.Cursive

    private fun renderer(
        supported: Set<Int> = setOf(0xF013, 0xE0B0, 0xF0001, 0x100001),
        primary: Set<Int> = setOf(0xE0B0),
        onLookup: (Int) -> Unit = {},
    ) = SymbolFontRenderer(
        symbols = symbolFamily,
        hasSymbol = { onLookup(it); it in supported },
        primaryHasGlyph = { _, point -> point in primary },
        symbolAdvance = { _, pixels -> pixels },
        monoAdvance = { _, _, _, _, pixels -> pixels * (19f / 32f) },
    )

    @Test fun recognizesOnlyTheThreePrivateUseRanges() {
        for (p in listOf(0xE000, 0xF8FF, 0xF0000, 0xFFFFD, 0x100000, 0x10FFFD)) assertTrue(isPrivateUse(p))
        for (p in listOf(0xDFFF, 0xF900, 0xEFFFF, 0xFFFFE, 0xFFFFF, 0x10FFFE, 0x10FFFF, 0x1F600)) assertFalse(isPrivateUse(p))
    }

    @Test fun ordinaryTextReturnsOriginalWithoutFontLookup() {
        val text = AnnotatedString("OpenCode ABC xyz Кириллица " + String(Character.toChars(0x1F600)))
        val result = renderer(onLookup = { fail("Unexpected glyph lookup") }).decorate(text, base, density)
        assertSame(text, result)
    }

    @Test fun supplementaryPairsAreStyledAsWholeCodePoints() {
        val text = AnnotatedString("A\uF013" + String(Character.toChars(0xF0001)) + String(Character.toChars(0x100001)) + "Z")
        val result = renderer().decorate(text, base, density)
        assertEquals(text.text, result.text)
        assertEquals(listOf(1 to 2, 2 to 4, 4 to 6), result.spanStyles.map { it.start to it.end })
        assertTrue(result.spanStyles.all { it.item.fontFamily == symbolFamily })
    }

    @Test fun missingGlyphsAndUnpairedSurrogatesAreUntouched() {
        val text = AnnotatedString("A\uD800\uEFFF\uDC00" + String(Character.toChars(0x100002)))
        assertSame(text, renderer().decorate(text, base, density))
    }

    @Test fun fallbackOnlyPreservesExistingPrimaryGlyph() {
        val text = AnnotatedString("\uE0B0\uF013")
        val renderer = renderer()
        val override = renderer.decorate(text, base, density)
        val fallback = renderer.decorate(text, base, density, SymbolFontOptions(preferSymbols = false))
        assertEquals(2, override.spanStyles.size)
        assertEquals(listOf(1 to 2), fallback.spanStyles.map { it.start to it.end })
    }

    @Test fun inlineCodeUsesEffectiveFontSizeAndRetainsAnnotations() {
        val text = AnnotatedString.Builder("A\uF013B\uF013").apply {
            addStyle(SpanStyle(color = Color.Red), 0, 4)
            addStyle(SpanStyle(fontFamily = OpenCodeFonts.monospace, fontSize = 16.sp), 2, 4)
            addStringAnnotation("test", "value", 0, 4)
        }.toAnnotatedString()
        val result = renderer().decorate(text, base, density)
        assertEquals(text.text, result.text)
        assertEquals(text.getStringAnnotations(0, text.length), result.getStringAnnotations(0, text.length))
        assertEquals(text.spanStyles, result.spanStyles.take(2))
        val additions = result.spanStyles.drop(2)
        assertEquals(2, additions.size)
        assertEquals(SpanStyle(fontFamily = symbolFamily, fontStyle = FontStyle.Normal, fontWeight = FontWeight.Normal, fontSynthesis = FontSynthesis.None), additions.first().item)
        assertEquals(9.5.sp, additions.last().item.fontSize)
    }

    @Test fun linkRangesAndStreamingSurrogateBoundariesStayIntact() {
        val point = String(Character.toChars(0xF0001))
        val partial = AnnotatedString("prefix " + point.first())
        assertSame(partial, renderer().decorate(partial, base, density))
        val complete = AnnotatedString.Builder("prefix " + point + " suffix").apply {
            addLink(LinkAnnotation.Url("https://example.test"), 7, 9)
        }.toAnnotatedString()
        val result = renderer().decorate(complete, base, density)
        assertEquals(complete.text, result.text)
        assertEquals(complete.getLinkAnnotations(0, complete.length), result.getLinkAnnotations(0, result.length))
        assertEquals(7 to 9, result.spanStyles.single().let { it.start to it.end })
    }

    @Test fun monoFitIsProportionalAndCanBeDisabled() {
        val text = AnnotatedString("\uF013")
        val fitted = renderer().decorate(text, mono, density)
        val natural = renderer().decorate(text, mono, density, SymbolFontOptions(fitMonospace = false))
        assertEquals(19.sp, fitted.spanStyles.single().item.fontSize)
        assertFalse(natural.spanStyles.single().item.fontSize.isSp)
    }

    @Test fun monoFitAccountsForAbsoluteSpanPixelRounding() {
        val renderer = SymbolFontRenderer(
            symbols = symbolFamily,
            hasSymbol = { true },
            primaryHasGlyph = { _, _ -> false },
            symbolAdvance = { _, px -> if (px >= 50f) 53f else kotlin.math.floor(px) },
            monoAdvance = { _, _, _, _, _ -> 32f },
        )
        val result = renderer.decorate(AnnotatedString("\uF013"), mono.copy(fontSize = 54.sp), density)
        val fitted = result.spanStyles.single().item.fontSize.value
        assertTrue(fitted >= 31.5f && fitted < 32.5f)
    }

    @Test fun explicitUnrelatedFamiliesAreNotReplaced() {
        val text = AnnotatedString("\uF013", SpanStyle(fontFamily = FontFamily.Serif))
        assertSame(text, renderer().decorate(text, base, density))
    }

    @Test fun repeatedGlyphsReuseStylesButRespectStyleChanges() {
        var lookups = 0
        val text = AnnotatedString.Builder("\uF013".repeat(12)).apply {
            addStyle(SpanStyle(fontFamily = OpenCodeFonts.monospace, fontSize = 16.sp), 4, 8)
        }.toAnnotatedString()
        val result = renderer(onLookup = { lookups++ }).decorate(text, base, density)
        assertEquals(text.text, result.text)
        assertEquals(3, lookups)
        val added = result.spanStyles.drop(1)
        assertEquals(12, added.size)
        assertEquals(9.5.sp, added[4].item.fontSize)
        assertFalse(added[8].item.fontSize.isSp)
    }

    @Test fun repeatedMissingGlyphsAreCachedWithinOneDecoration() {
        var lookups = 0
        val renderer = renderer(onLookup = { lookups++ })
        val text = AnnotatedString("\uEFFF".repeat(100))
        assertSame(text, renderer.decorate(text, base, density))
        assertEquals(1, lookups)
        assertSame(text, renderer.decorate(text, base, density))
        assertEquals(2, lookups)
    }

    @Test fun existingSpanOrderAndEndBoundariesAreRespected() {
        val text = AnnotatedString.Builder("\uF013\uF013\uF013").apply {
            addStyle(SpanStyle(fontFamily = OpenCodeFonts.monospace, fontSize = 16.sp), 0, 2)
            addStyle(SpanStyle(fontFamily = OpenCodeFonts.system), 1, 2)
        }.toAnnotatedString()
        val result = renderer().decorate(text, base, density)
        val added = result.spanStyles.drop(2)
        assertEquals(9.5.sp, added[0].item.fontSize)
        assertFalse(added[1].item.fontSize.isSp)
        assertFalse(added[2].item.fontSize.isSp)
    }
}
