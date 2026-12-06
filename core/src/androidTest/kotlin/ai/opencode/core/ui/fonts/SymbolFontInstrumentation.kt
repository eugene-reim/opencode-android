package ai.opencode.core.ui.fonts

import ai.opencode.core.ui.OpenCodeFonts
import android.app.Activity
import android.app.Instrumentation
import android.graphics.fonts.Font
import android.os.Bundle
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import java.io.File
import kotlinx.coroutines.runBlocking
import kotlin.math.abs

class SymbolFontInstrumentation : Instrumentation() {
    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        start()
    }

    override fun onStart() {
        val report = StringBuilder()
        val result = try {
            runBlocking { checkFonts(report) }
            report.appendLine("PASS")
            Activity.RESULT_OK
        } catch (error: Throwable) {
            report.appendLine(error.stackTraceToString())
            Activity.RESULT_CANCELED
        }
        finish(result, Bundle().apply { putString("stream", report.toString()) })
    }

    private suspend fun checkFonts(report: StringBuilder) {
        val directory = File(context.cacheDir, "symbol-font-instrumentation").apply { mkdirs() }
        try {
            fun font(name: String): Font {
                val file = File(directory, "$name.ttf")
                context.assets.open("symbol-fonts/$name.ttf").use { input ->
                    file.outputStream().use { output -> input.copyTo(output) }
                }
                return Font.Builder(file).build()
            }
            val resources = targetContext.resources
            val symbols = font("SymbolFixture")
            val renderer = createSymbolFontRenderer(resources, symbols)
            val density = Density(1f)
            val base = TextStyle(fontFamily = OpenCodeFonts.system, fontSize = 18.sp)
            val mono = base.copy(fontFamily = OpenCodeFonts.monospace, fontWeight = FontWeight.Bold)
            val points = intArrayOf(0xF013, 0xE0B8, 0xF0001, 0x100001)
            fun glyph(point: Int) = String(Character.toChars(point))
            val text = AnnotatedString(points.joinToString("") { glyph(it) })
            val decorated = renderer.decorate(text, base, density)
            check(decorated.text == text.text)
            check(decorated.spanStyles.map { it.start to it.end } == listOf(0 to 1, 1 to 2, 2 to 4, 4 to 6))
            check(renderer.decorate(AnnotatedString(glyph(0x100002)), base, density).spanStyles.isEmpty())
            val fallback = renderer.decorate(AnnotatedString(glyph(0xE0B8)), base, density, SymbolFontOptions(preferSymbols = false))
            check(fallback.spanStyles.isEmpty()) { "Existing Inter glyph was replaced in fallback-only mode" }
            report.appendLine("Native glyph ownership: all three PUA ranges, conflict and missing glyph")

            val invalidStart = System.nanoTime()
            val rejection = try {
                createSymbolFontRenderer(resources, font("LatinFixture"))
                null
            } catch (error: SymbolFontImportException) {
                error.reason
            }
            check(rejection == SymbolFontImportError.InvalidFont)
            report.appendLine("Latin-only font rejected in ${(System.nanoTime() - invalidStart) / 1e6} ms")

            val resolver = createFontFamilyResolver(targetContext)
            var measurements = 0
            var maxDelta = 0f
            for (scale in listOf(Density(1f, 1f), Density(2.5f, 1f), Density(2.5f, 1.4f))) {
                val measurer = TextMeasurer(resolver, LocaleList("en"), scale, LayoutDirection.Ltr, 0)
                for (size in listOf(12, 16, 20)) {
                    val style = mono.copy(fontSize = size.sp)
                    val plain = measurer.measure("AAA", style, softWrap = false)
                    val cell = plain.getHorizontalPosition(1, true) - plain.getHorizontalPosition(0, true)
                    for (point in points) {
                        val symbol = glyph(point)
                        val input = AnnotatedString("A" + symbol + "A")
                        val output = renderer.decorate(input, style, scale)
                        check(output.text == input.text && output.spanStyles.size == 1)
                        val layout = measurer.measure(output, style, softWrap = false)
                        val advance = layout.getHorizontalPosition(1 + symbol.length, true) - layout.getHorizontalPosition(1, true)
                        maxDelta = maxOf(maxDelta, abs(advance - cell))
                        check(abs(advance - cell) <= 1f) { "Cell width differs at ${point.toString(16)}: $advance vs $cell" }
                        measurements++
                    }
                }
            }
            report.appendLine("Compose monospace layout: $measurements samples, max delta $maxDelta px")

            val cold = AnnotatedString((0xE200 until 0xE600).joinToString("") { glyph(it) })
            val fresh = createSymbolFontRenderer(resources, symbols)
            val before = System.nanoTime()
            val output = fresh.decorate(cold, mono, density)
            val coldMs = (System.nanoTime() - before) / 1e6
            check(output.text == cold.text && output.spanStyles.size == 1024)
            val warmBefore = System.nanoTime()
            check(fresh.decorate(cold, mono, density) == output)
            val warmMs = (System.nanoTime() - warmBefore) / 1e6
            report.appendLine("Cold/warm 1024 distinct glyphs: $coldMs / $warmMs ms (renderer only)")

            val realFile = File(context.cacheDir, "symbol-font-real.ttf")
            if (realFile.isFile) {
                val started = System.nanoTime()
                val real = createSymbolFontRenderer(resources, Font.Builder(realFile).build())
                report.appendLine("Real font load: ${(System.nanoTime() - started) / 1e6} ms")
                var checked = 0
                var worst = 0f
                for (scale in listOf(Density(1f, 1f), Density(2.5f, 1f), Density(2.5f, 1.4f))) {
                    val measurer = TextMeasurer(resolver, LocaleList("en"), scale, LayoutDirection.Ltr, 0)
                    for (size in listOf(12, 16, 20)) {
                        val style = mono.copy(fontSize = size.sp)
                        val plain = measurer.measure("AAA", style, softWrap = false)
                        val cell = plain.getHorizontalPosition(1, true) - plain.getHorizontalPosition(0, true)
                        for (point in intArrayOf(0xF013, 0xEA60, 0xF0001, 0xE0B0, 0xE0B8)) {
                            val symbol = glyph(point)
                            val text = AnnotatedString("A" + symbol + "A")
                            val decorated = real.decorate(text, style, scale)
                            check(decorated.spanStyles.size == 1 && decorated.text == text.text)
                            val layout = measurer.measure(decorated, style, softWrap = false)
                            val delta = abs(layout.getHorizontalPosition(1 + symbol.length, true) - layout.getHorizontalPosition(1, true) - cell)
                            check(delta <= 1f) { "Real font width mismatch: $delta" }
                            worst = maxOf(worst, delta)
                            checked++
                        }
                    }
                }
                report.appendLine("Real font monospace layout: $checked samples, max delta $worst px")
            }
        } finally {
            directory.deleteRecursively()
        }
    }
}
