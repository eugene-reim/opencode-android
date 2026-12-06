# Additional symbol fonts

The first experimental feature in the OpenCode Android fork adds support for symbols from imported TTF and OTF fonts, including Nerd Fonts icons. Inter remains the normal UI font and OpenMono remains the normal code font. The imported font supplies supported Unicode Private Use Area (PUA) glyphs.

## Configure

1. Open Settings > Experimental and enable Additional Symbol Fonts.
2. Open Settings > Appearance > Fonts and select a TTF or OTF file (up to 32 MiB).
3. Inspect the preview. For Nerd Fonts, the Symbols Only Mono font from the [official Nerd Fonts releases](https://github.com/ryanoasis/nerd-fonts/releases) is recommended.
4. Optionally adjust symbol priority and monospace cell fitting in the advanced options.

The experiment is off by default. Imported fonts stay in private application storage and are not uploaded to the server. Nerd Fonts are not bundled in the production APK.

## Scope

This provides additional symbol coverage in supported transcript text, Markdown, code, tool output and previews. It does not replace the ordinary UI or code fonts. The normal composer and non-PUA characters retain upstream rendering behavior.

## Validation and limitations

Local checks and Android 16 native tests covered import, preview, transcript/Markdown/code/tool rendering, clipboard round trips, cancellation, durable selection and monospace alignment. Short scrolling measurements on one device do not establish performance across all devices or long model streams. Generated translations have not all been reviewed by native speakers.

See [native tests](../../core/src/androidTest/README.md) and the related upstream [font customisation issue #368](https://github.com/anomalyco/opencode-android/issues/368).
