package ai.opencode.feature.settings

import ai.opencode.core.R as CoreR
import ai.opencode.core.sharing.shared
import ai.opencode.core.store.observe
import ai.opencode.core.ui.OpenCodeFonts
import ai.opencode.core.ui.OpenCodeIcon
import ai.opencode.core.ui.SFSymbol
import ai.opencode.core.ui.OpenCodeTextStyles
import ai.opencode.core.ui.OpenCodeTheme
import ai.opencode.core.ui.fonts.SymbolFontImportError
import ai.opencode.core.ui.fonts.SymbolFontOptions
import ai.opencode.core.ui.fonts.SymbolFontSharedKeys
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp

@Composable
fun SymbolFontSettingsView(store: SettingsStore) {
    val state by store.observe { it.symbolFonts }
    val selection by remember { shared(SymbolFontSharedKeys.selection).flow }.collectAsState()
    val prefer by remember { shared(SymbolFontSharedKeys.preferSymbols).flow }.collectAsState()
    val fit by remember { shared(SymbolFontSharedKeys.fitMonospace).flow }.collectAsState()
    var advanced by rememberSaveable { mutableStateOf(false) }
    val send = { action: SymbolFontSettingsFeature.Action -> store.send(SettingsFeature.Action.SymbolFonts(action)) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) send(SymbolFontSettingsFeature.Action.Picked(uri))
    }
    LaunchedEffect(store, selection, state.busy) {
        if (!state.busy && state.previewSelection != selection) send(SymbolFontSettingsFeature.Action.Task)
    }
    val density = LocalDensity.current
    val style = OpenCodeTextStyles.body
    val monoStyle = style.copy(fontFamily = OpenCodeFonts.monospace)
    val sample = remember { AnnotatedString("ABC 123  " + listOf(0xF013, 0xEA60, 0xF0001, 0xE0B0, 0xE0B8).joinToString(" ") { String(Character.toChars(it)) }) }
    val previews = remember(state.renderer, state.previewSelection, selection, prefer, fit, density, style, monoStyle) {
        listOf(style, monoStyle).map { fontStyle ->
            state.renderer?.takeIf { state.previewSelection == selection }
                ?.decorate(sample, fontStyle, density, SymbolFontOptions(prefer, fit)) ?: sample
        }
    }
    val advancedState = stringResource(if (advanced) R.string.settings_symbol_font_expanded else R.string.settings_symbol_font_collapsed)
    val description = stringResource(R.string.settings_symbol_font_description)
    val previewTitle = stringResource(R.string.settings_symbol_font_preview)
    val error = when (state.error) {
        SymbolFontImportError.InvalidFont -> stringResource(R.string.settings_symbol_font_invalid)
        SymbolFontImportError.TooLarge -> stringResource(R.string.settings_symbol_font_too_large)
        SymbolFontImportError.Unreadable -> stringResource(R.string.settings_symbol_font_unreadable)
        null -> if (state.unavailable && state.previewSelection == selection) stringResource(R.string.settings_symbol_font_unavailable) else null
    }
    SettingsPageScaffold(title = stringResource(R.string.settings_symbol_fonts_title), store = store, contentMaxWidth = 720.dp) {
        settingsSection(key = "symbol-font", footer = footerText(description)) {
            SettingsValueRow(
                title = stringResource(R.string.settings_symbol_font_title),
                value = selection?.displayName ?: stringResource(R.string.settings_symbol_font_none),
            )
            SettingsDivider(inset = true)
            SettingsButtonRow(
                title = stringResource(if (state.busy) R.string.settings_symbol_font_loading else R.string.settings_symbol_font_choose),
                onClick = { picker.launch(arrayOf("*/*")) },
                enabled = !state.busy,
            )
            if (selection != null) {
                SettingsDivider(inset = true)
                SettingsButtonRow(
                    title = stringResource(CoreR.string.common_remove),
                    onClick = { send(SymbolFontSettingsFeature.Action.Remove) },
                    destructive = true,
                    enabled = !state.busy,
                )
            }
            if (error != null) {
                Text(error, style = SettingsText.summary, color = OpenCodeTheme.colors.danger,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).semantics { liveRegion = LiveRegionMode.Polite })
            }
        }
        settingsSection(key = "preview", header = previewTitle) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(previews[0], style = style, color = OpenCodeTheme.colors.text)
                Text(previews[1], style = monoStyle, color = OpenCodeTheme.colors.text)
            }
        }
        if (selection != null) {
            settingsSection(key = "advanced") {
                SettingsRowFrame(
                    modifier = Modifier.semantics {
                        stateDescription = advancedState
                        if (!state.busy) {
                            if (advanced) collapse { advanced = false; true }
                            else expand { advanced = true; true }
                        }
                    },
                    onClick = { advanced = !advanced },
                    enabled = !state.busy,
                ) {
                    SettingsRowText(stringResource(R.string.settings_symbol_font_advanced), null, Modifier.weight(1f))
                    OpenCodeIcon(
                        if (advanced) SFSymbol.ChevronUp else SFSymbol.ChevronDown,
                        contentDescription = null, size = 16.dp, tint = OpenCodeTheme.colors.secondaryText,
                    )
                }
                if (advanced) {
                    SettingsDivider(inset = true)
                    SettingsToggleRow(
                        title = stringResource(R.string.settings_symbol_font_prefer),
                        checked = prefer,
                        onCheckedChange = { send(SymbolFontSettingsFeature.Action.PreferSymbols(it)) },
                        enabled = !state.busy,
                    )
                    SettingsDivider(inset = true)
                    SettingsToggleRow(
                        title = stringResource(R.string.settings_symbol_font_fit),
                        checked = fit,
                        onCheckedChange = { send(SymbolFontSettingsFeature.Action.FitMonospace(it)) },
                        enabled = !state.busy,
                    )
                }
            }
        }
    }
}
