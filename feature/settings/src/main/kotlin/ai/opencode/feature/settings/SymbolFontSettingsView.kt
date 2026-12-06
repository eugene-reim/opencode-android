package ai.opencode.feature.settings

import ai.opencode.core.R as CoreR
import ai.opencode.core.sharing.shared
import ai.opencode.core.store.observe
import ai.opencode.core.ui.OpenCodeFonts
import ai.opencode.core.ui.OpenCodeTextStyles
import ai.opencode.core.ui.OpenCodeTheme
import ai.opencode.core.ui.fonts.SymbolFontImportError
import ai.opencode.core.ui.fonts.SymbolFontOptions
import ai.opencode.core.ui.fonts.SymbolFontSharedKeys
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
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
    LaunchedEffect(store) { send(SymbolFontSettingsFeature.Action.Task) }
    val density = LocalDensity.current
    val style = OpenCodeTextStyles.body.copy(fontFamily = OpenCodeFonts.monospace)
    val sample = remember { AnnotatedString("ABC 123  " + listOf(0xF013, 0xEA60, 0xF0001, 0xE0B0, 0xE0B8).joinToString(" ") { String(Character.toChars(it)) }) }
    val preview = remember(state.renderer, prefer, fit, density, style) {
        state.renderer?.decorate(sample, style, density, SymbolFontOptions(prefer, fit)) ?: sample
    }
    val description = stringResource(R.string.settings_symbol_font_description)
    val previewTitle = stringResource(R.string.settings_symbol_font_preview)
    val error = when (state.error) {
        SymbolFontImportError.InvalidFont -> stringResource(R.string.settings_symbol_font_invalid)
        SymbolFontImportError.TooLarge -> stringResource(R.string.settings_symbol_font_too_large)
        SymbolFontImportError.Unreadable -> stringResource(R.string.settings_symbol_font_unreadable)
        null -> if (state.unavailable) stringResource(R.string.settings_symbol_font_unavailable) else null
    }
    SettingsPageScaffold(title = stringResource(R.string.settings_symbol_fonts_title), store = store) {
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
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            }
        }
        settingsSection(key = "preview", header = previewTitle) {
            Column(Modifier.padding(16.dp)) {
                Text(preview, style = style, color = OpenCodeTheme.colors.text)
            }
        }
        if (selection != null) {
            settingsSection(key = "advanced") {
                SettingsButtonRow(
                    title = stringResource(R.string.settings_symbol_font_advanced),
                    onClick = { advanced = !advanced },
                    enabled = !state.busy,
                )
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
