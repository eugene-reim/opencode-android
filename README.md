# OpenCode Nerd Fonts (unofficial Android fork)

An experimental build of [OpenCode for Android](https://github.com/anomalyco/opencode-android)
with support for importing additional symbol fonts. This is a downstream fork, not an
official Anomaly release or a replacement for the OpenCode project.

The fork stays close to upstream and uses the same OpenCode server and pairing protocol.
It preserves Inter for ordinary text and OpenMono for code; an imported TTF or OTF
supplies supported Unicode Private Use Area (PUA) symbols, including Nerd Fonts icons.

## Install and configure

- Android 13 or later. Native device validation so far was on Android 16.
- Install a signed experimental APK from this fork's GitHub Releases when one is available.
  The package is `ai.opencode.mobilecode.nerdfonts`, separate from the official client.
- Pair with your OpenCode server using `opencode pair --remote`.
- Open Settings > Experimental and enable Additional Symbol Fonts.
- Open Settings > Appearance > Fonts, select a TTF or OTF (up to 32 MiB),
  and inspect the preview. For Nerd Fonts, use the Symbols Only Mono font from the
  [official Nerd Fonts releases](https://github.com/ryanoasis/nerd-fonts/releases).
- The advanced options control symbol priority and monospace cell fitting.

The experimental setting is off by default. Import is local to the app's private
storage; no font is uploaded to your server, and no font download is bundled with
the production application beyond upstream's existing fonts.

Updates must have the same package and signing certificate and a nondecreasing
version code; the fork uses increasing version codes for published updates.
The original client and this fork have separate settings and credentials.
Both can register OpenCode pairing/session links, so Android may ask which app to open.

## Scope and limitations

This is additional symbol coverage, not arbitrary replacement of UI or code fonts.
The normal composer and non-PUA characters retain the upstream rendering behavior.
The fork targets the upstream server contract and does not maintain a separate backend.
Translations for the new settings are generated and have not all been reviewed by
native speakers.

The native checks and the local Android 16 tests covered import, preview,
transcript/Markdown/code/tool rendering, clipboard round trips, cancellation,
durable selection and monospace alignment. Short scrolling measurements on one
device are not a guarantee of performance on all devices or long model streams.
See [native tests](core/src/androidTest/README.md).

## Development and releases

See [fork maintenance](docs/fork-maintenance.md) for branch boundaries,
upstream synchronization, testing, signing and publication. The feature-only patch
is maintained separately from this distribution branch. Upstream requests are
discussed in [upstream issues](https://github.com/anomalyco/opencode-android/issues),
including [font customisation #368](https://github.com/anomalyco/opencode-android/issues/368).

Build using JDK 17 and the required Android SDK:

```sh
scripts/check.sh
./gradlew :app:assembleRelease :app:lintRelease
```

The Gradle release output is unsigned. Do not distribute it as an installable release.

## License and attribution

Based on OpenCode Android, copyright (c) 2026 Anomaly, under the
[MIT License](LICENSE). Original license notices and bundled font licenses are
retained. This unofficial fork is not endorsed by Anomaly.
