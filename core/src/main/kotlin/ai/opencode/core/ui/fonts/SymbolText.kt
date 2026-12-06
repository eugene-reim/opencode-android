package ai.opencode.core.ui.fonts

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow

data class SymbolFontPresentation(
    val renderer: SymbolFontRenderer,
    val options: SymbolFontOptions,
)

val LocalSymbolFonts = compositionLocalOf<SymbolFontPresentation?> { null }

@Composable
fun rememberSymbolText(text: AnnotatedString, style: TextStyle): AnnotatedString {
    val presentation = LocalSymbolFonts.current ?: return text
    if (!text.text.hasPrivateUseCandidate()) return text
    val density = LocalDensity.current
    return remember(presentation, text, style, density) {
        presentation.renderer.decorate(text, style, density, presentation.options)
    }
}

@Composable
fun SymbolText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
) {
    val presentation = LocalSymbolFonts.current
    if (presentation == null || !text.hasPrivateUseCandidate()) {
        Text(text, modifier, color = color, style = style, overflow = overflow, softWrap = softWrap,
            maxLines = maxLines, onTextLayout = onTextLayout)
    } else {
        val annotated = remember(text) { AnnotatedString(text) }
        SymbolText(annotated, modifier, color, style, overflow, softWrap, maxLines, onTextLayout)
    }
}

@Composable
fun SymbolText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
) {
    Text(rememberSymbolText(text, style), modifier, color = color, style = style, overflow = overflow,
        softWrap = softWrap, maxLines = maxLines, onTextLayout = onTextLayout ?: {})
}
