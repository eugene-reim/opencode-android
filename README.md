# OpenCode Extended

<img src="docs/assets/ocx-icon.svg" alt="OpenCode Extended" width="96">

OpenCode Extended (OCX) is an unofficial, independently maintained fork of [OpenCode for Android](https://github.com/anomalyco/opencode-android), focused on practical improvements to the mobile OpenCode experience.

The goal is to extend the original client with useful features while staying close to upstream. This fork uses the same OpenCode server and pairing protocol and preserves the original architecture, Android-native design and typography unless a specific improvement requires a change. It is not a replacement backend or an official Anomaly release.

## What is different?

| Feature | Status |
| --- | --- |
| [Additional symbol fonts (Nerd Fonts and compatible TTF/OTF)](docs/features/symbol-fonts.md) | Available, experimental |

Additional symbol fonts are the first improvement, not the scope of the whole project. Future improvements will be documented here when implemented. New features should be independently reviewable, tested and suitable for upstream adoption where practical.

## Install

1. Download a signed APK from this fork's [GitHub Releases](https://github.com/eugene-reim/opencode-android/releases) or choose the [first experimental release](https://github.com/eugene-reim/opencode-android/releases/tag/fork-build-1008). Builds require Android 13 or later.
2. Open the APK and install it. The fork can coexist with the official client because it uses a separate application ID.
3. Launch the client and pair it with your OpenCode server using `opencode pair --remote`.
4. Enable and configure optional experimental features as needed.

The application ID is `io.github.eugenereim.opencode`. See the [symbol font guide](docs/features/symbol-fonts.md) for configuration. A separate application ID also means separate settings and credentials; Android may ask which client should open shared pairing/session links. Earlier private Nerd Fonts test builds used a different application ID and require a fresh OCX installation, pairing and configuration.

For updates, install a newer signed APK from the same fork over the existing installation. Published updates retain the package and signing certificate and use increasing version codes.

## Project approach

- Track upstream fixes, security updates and new capabilities instead of maintaining an independent implementation.
- Keep additional features isolated and avoid unnecessary dependencies, protocol changes and redesigns.
- Test each feature and its integration with the original client; prioritize reliability and performance.
- Offer useful improvements to upstream through its issue tracker. If upstream adopts a feature, retire the redundant downstream patch where appropriate.
- Distribute reviewed, signed builds without requiring users to build the app themselves.

This is an experimental project, not a promise of a fixed release schedule, support or compatibility across every device. Real-device validation so far has been on Android 16.

## Development

The repository separates the upstream mirror (`dev`), feature branches (`feat/*`), and the integrated distribution branch (`release`). See [maintenance and release policy](docs/fork-maintenance.md) and [agent rules](AGENTS.md).

Build with JDK 17 and the required Android SDK:

```sh
scripts/check.sh
./gradlew :app:assembleRelease :app:lintRelease
```

The Gradle release output is unsigned. Public builds are signed and distributed separately after review.

Issues affecting the original client belong in the [upstream issue tracker](https://github.com/anomalyco/opencode-android/issues). Report OCX-specific bugs and proposals in the [fork issue tracker](https://github.com/eugene-reim/opencode-android/issues). See the [roadmap](docs/roadmap.md) and [milestones](https://github.com/eugene-reim/opencode-android/milestones) for planned work.

## License and attribution

Based on OpenCode Android, copyright (c) 2026 Anomaly, under the [MIT License](LICENSE). Original license notices and bundled font licenses are retained. This independently maintained fork is not endorsed by Anomaly.
