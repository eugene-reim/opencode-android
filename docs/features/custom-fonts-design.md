# Custom UI and code fonts: discovery proposal

Status: proposed, not implemented. Tracking: [OCX #5](https://github.com/eugene-reim/opencode-android/issues/5).
Reviewed against release b71b4f45 (2026-12-06). Related upstream request:
[font customisation #368](https://github.com/anomalyco/opencode-android/issues/368).
The upstream request mentions UI fonts, code fonts and importing TTF files. Do not
represent existing additional symbol fonts as fulfillment of that request.

## Scope and user experience

Introduce a separate, default-off Custom Fonts experiment. Keep Additional Symbol
Fonts independent, including its existing preferences, file and persisted keys.
In Settings > Appearance > Fonts, offer independently configurable roles:

- Interface and conversation text: Inter by default.
- Code and terminal-style text: OpenMono by default.
- Additional symbols: existing optional PUA font and options.

Each new role has an import action, sample preview (including ordinary text,
Cyrillic, digits, punctuation, weight samples and available symbols), and reset
to its original font. A selected file remains inactive until validation and
explicit Apply succeed. Cancel leaves the previous selection intact. Disabling
the new experiment restores both bundled fonts without deleting imported files.
Keep a legible default-font reset control reachable regardless of the choice.

For the first increment support one upright static TTF/OTF face per role; allow
the same physical font to be used independently in both roles. Do not promise
arbitrary variable-font axes, multiple imported weight files, TTC, WOFF,
downloadable catalogs, system-wide fonts, or font-size customization initially.
Weight/style synthesis and fallback must be tested before a role is enabled.
Do not replace Android system UI, web content, icon fonts, mathematical rendering,
or third-party provider/project logos.

## Findings from the current source

- core/ui/OpenCodeTypography.kt defines immutable bundled OpenCodeFonts.system
  and monospace families and OpenCodeTextStyles; OpenCodeTheme passes a static
  Material Typography. The design system has 545 references in 108 main-source
  Kotlin files (git grep count, including imports). Explicit families occur
  outside the theme as well: 53 monospace references in 34 files.
- MarkdownStyle constructs its own body/code TextStyle; MarkdownPresentation
  applies inline-code SpanStyle. MarkdownBlockView remembers rendered inline
  presentation. AgentCodeView measures character width and line height and has
  top-level cached code styles. RowModifiers, SettingsRows, QuoteViews and
  TranscriptUserBubble also have static styles. ComposerTextInput uses
  BasicTextField. Changing only Material Typography will miss these surfaces.
- SymbolFontRenderer maps known Compose families to PrimaryFont.Inter,
  MonoRegular and MonoBold. AndroidSymbolFont supplies owned PUA coverage and
  native cell width measurement for those bundled fonts. A custom family would
  currently be skipped by the renderer. Preserve the existing default path.
- SymbolFontStorage already implements bounded streaming (32 MiB), SFNT table
  bounds checks, Android native validation, SHA-256, fsync, atomic move and
  sanitized display names. SymbolFontTransactions serializes load/import/prune
  and only prunes against persisted selection. Its one-selection lifecycle and
  PUA-only validation cannot be directly reused for multiple text roles.
- AppSymbolFontProvider observes selection and experiment state and requests
  reducer-owned loading. Settings has a dedicated SymbolFontSettingsFeature.
  Follow these boundaries; no file IO or persistent mutation in composables.

## Proposed architecture

Keep bundled constants for default behavior and JVM tests. Introduce an
immutable, window-scoped font-role presentation with stable family identity,
effective face/weight/style and a revision or equivalent cache identity.
Provide it through a CompositionLocal at the theme root, resolved from
reducer-owned state. Explicitly pass the presentation to non-composable style
builders and layout functions. Build Material typography from the active UI
family; migrate explicit styles and spans in small groups. Do not make global
mutable FontFamily values or make all existing style getters composable.

Use native Android Font/Typeface APIs and Compose FontFamily/Resolver.
Evaluate actual weight synthesis, custom fallback chain and Compose shaping
on the installed version before choosing a loader. Android system fallback
must retain Unicode coverage (including Cyrillic, CJK, RTL, combining marks
and emoji). Prefer the existing bundled family as the next fallback if the
native spike confirms consistent metrics and shaping. A missing, invalid or
unreadable selection must restore the bundled default without startup failure.
Font import, coverage inspection and verification run off the main thread.
Use bounded caches keyed by resolved font identity, effective style and
measurement parameters. No new dependency or module edge is planned.

Keep new files in a separate private no-backup directory initially, with
separate durable selections for UI and code. Reuse proven low-level storage
and validation where practical, but do not change the existing symbol key,
directory or file schema. For shared files, prune only after all referenced
selections are durably committed, with serialized cancellation-safe cleanup.
Never prune a file referenced by either role; preserve the prior valid
selection on failure. Reject non-content input URIs, oversized and malformed
fonts, and fonts without a useful ordinary-text repertoire for that role.
Check actual owned glyph coverage, not fallback glyphs. Do not treat metadata
such as isFixedPitch alone as proof of monospace: measure Latin letters,
digits, punctuation and spaces across relevant effective weights. Reject
incompatible code fonts with an explanatory error. Fallback characters outside
the tested repertoire are not guaranteed to occupy a single column.

Extend the symbol renderer with explicit primary-face descriptors rather
than guessing whether arbitrary FontFamily instances are monospace. Derive
coverage and code cell metrics from the same effective native face used by
Compose. Keep symbol-priority behavior and the existing per-PUA decoration.
If the selected code font itself is a patched Nerd Font, allow its own PUA
glyphs when the additional symbol preference is disabled or not selected;
with the additional symbol layer enabled, retain its existing preference
semantics. No transformation of the actual text or clipboard content.

## Implementation stages (review separately)

1. Native spike on a dedicated feature branch: prove static file font loading,
   actual fallback/weight resolution, monospace measurement and coexistence
   with PUA spans using synthetic test fonts. No production UI change.
2. Code role vertical slice: transactional import/preview/apply/reset, runtime
   role provider, Markdown inline/code, tool output, shell output, diff and
   file viewer. Ensure measurements, cached styles and rendered spans use
   the same selected family. Preserve defaults with experiment off.
3. UI role: Material typography, explicit UI styles, Markdown prose, user
   bubbles, composer text fields, settings and navigation. Audit other
   application-owned text; keep recovery controls on default typography.
4. Integration and verification: all supported surfaces, restart, update
   retention, localization, accessibility and performance comparison. Only
   after acceptance consider a reviewed release candidate.

Each stage uses a dedicated feature branch based on a current upstream
mirror plus the existing symbol-font feature where required. Keep branding
and distribution changes on release, not the feature branch.

## Acceptance and test gates

- Defaults and existing symbol-only behavior match the current build when
  Custom Fonts is off; no existing setting or file is migrated destructively.
- UI/code selections work independently, including simultaneous selection
  of the same file, and reset independently. Verify cancellation, failed
  import, invalid files, concurrent selection changes, cold launch and
  in-place update with pairing and all three font roles retained.
- Real Android tests: static TTF and OTF, weight/style handling, actual
  selected-face ownership, fallback, RTL/CJK/combining text, PUA conflict
  priority, supplementary PUA, clipboard and span preservation. Verify
  monospace advances and column alignment with bold/italic and symbol fitting.
- Layout: phone, 1280x800 dp landscape, enlarged system font scale, dark/light,
  readable reset path and no clipped essential controls. Check composer
  cursor, selection, wrapping and IME behavior.
- Compare default/custom/symbol combinations for long transcripts and code
  viewer scroll, controlled streaming, memory and cold launch. Cache keys
  must include effective font identity; no per-row file IO or per-frame
  native font construction. Record measurements, not assumed speedups.
- Run the repository checks, release lint, native instrumentation, relevant
  API 33 and Android 16 checks, and translation checks. A successful JVM
  build alone does not establish native font correctness.

## References

- [Compose fonts](https://developer.android.com/develop/ui/compose/text/fonts)
- [Compose FontFamily.Resolver](https://developer.android.com/reference/kotlin/androidx/compose/ui/text/font/FontFamily.Resolver)
- [Android Typeface.CustomFallbackBuilder](https://developer.android.com/reference/android/graphics/Typeface.CustomFallbackBuilder)
- [Existing symbol font scope](symbol-fonts.md)
- [Native regression checks](../../core/src/androidTest/README.md)

Discovery conclusion: feasible with existing APIs, but the native spike
must establish behavior before the production design is finalized.
