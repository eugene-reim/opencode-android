# Downstream maintenance

This is a small, maintained downstream patch set, not an independently developed
OpenCode client. Prefer upstream fixes and avoid unrelated redesigns, protocol
changes and dependencies. If upstream implements symbol font support, evaluate
migration to the upstream feature and retire the redundant patch.

## Branches

| Branch | Purpose |
| --- | --- |
| `dev` | Unmodified mirror of upstream/dev; fast-forward only |
| `feat/custom-fonts` | Feature implementation, tests, translations and parity docs; no distribution branding or release configuration |
| `release` | Integrates the feature; owns the unofficial app identity, release docs and fork-specific CI |

The upstream remote is read-only by convention. Never push to it. Keep published
history intact; integrate new upstream commits into the feature branch with a
reviewed merge, then merge the feature into the release branch. Before publishing
anything, verify the upstream base and review the resulting diff. Do not sync
`dev` while inherited upstream workflows could run in the fork.

For each upstream update:

1. Fetch upstream/dev and review changes to shared storage, typography,
   transcript, settings, dependencies, security and server API.
2. Update the mirror and integrate upstream into the feature branch.
3. Resolve conflicts in the feature branch; keep upstream behavior wherever possible.
4. Run the full repository check, native symbol-font instrumentation and release build.
5. Merge the reviewed feature into the release branch. Review any upstream workflow
   changes: the release branch must not run Anomaly's Play publishing or PR-closing automation.
6. Verify install/update, pairing, existing font selection, preview, representative
   transcripts, clipboard, and performance. Publish only a reviewed build.

Upstream currently directs external contributors to issues rather than pull
requests. Discuss the feature in existing issue #368 when appropriate; offer
the clean feature diff and test results, not the distribution branch.

## Build and verification

Follow the upstream AGENTS.md rules for application code. The fork-specific workflow runs only on the distribution branch. Push builds
run checks and produce unsigned artifacts with read-only permissions. A manual
dispatch with a nonempty release_version first runs the same checks, then requests
approval in the protected release environment before signing in a separate runner.
The signing job has read-only repository permissions, never checks out or executes
repository code, and checks the exact build digest, package identity, version and
signing certificate. A separate job without signing credentials creates a draft
prerelease; review and publish that draft manually. Keep upstream automation on the mirror inactive; do not enable or dispatch
its release workflow in the fork. The standard runner and fork workflow must be
validated on GitHub before relying on them.

Run `scripts/check.sh` for translations, debug assemblies, lint and all JVM tests.
Run `./gradlew :app:assembleRelease :app:lintRelease` with explicit
`OC_VERSION_CODE` and `OC_VERSION_NAME` for release verification.
Run the native checks documented in [core/src/androidTest](../core/src/androidTest/README.md).
The native runner contains synthetic test fixtures, not production assets.

## Cloud release workflow

Open Actions > Fork build > Run workflow on the release branch. Enter a version
name (for example 0.1.1-fork.1). An empty version runs CI only. Approve the signing
deployment after inspecting the source revision and build result. The workflow
uses versionCode 1000 + the workflow run number; do not reset this counter or
publish an older draft over a newer version. Re-running a published build must not
replace its assets. Inspect the signed APK and draft release notes, then publish
the draft as an experimental prerelease.

The release environment permits only the release branch, requires a reviewer,
and disallows administrator bypass. Its only signing secrets are
ANDROID_KEYSTORE_BASE64 and ANDROID_KEYSTORE_PASSWORD. Never expose them to
build jobs, pull requests, or the publication job. Keep a local encrypted backup
of the original key and password. Do not approve unreviewed workflow changes.
A signing certificate change requires an explicit migration plan.

## Local signing and distribution

Use a permanent fork-owned signing key. Keep it outside the repository, restrict
its filesystem permissions and maintain an encrypted, independently recoverable
backup. Never publish the key, password, pairing tokens, personal logs or server
configuration. Never regenerate the signing key for routine updates.

Build unsigned APKs without credentials. Verify the input and align the APK before
signing with Android SDK zipalign and apksigner. Verify the output certificate and
alignment, application ID, release flags and version code, and generate SHA-256.
Keep a record of the exact source commit, version, certificate digest, APK digest,
test reports and R8 mapping locally. Do not include private diagnostic data in public
artifacts.

Use the same package ID and certificate for all updates. Increase versionCode for
each public release; prefer the cloud workflow counter to avoid collisions. The version name should identify the fork version and the release
notes should identify the upstream revision. Treat unsigned CI artifacts as build
outputs, not trusted installable releases.

Publish signed APKs and checksums as experimental GitHub prereleases only after
review. Preserve all MIT and bundled third-party license notices. Use clear
unofficial branding; do not claim affiliation or use upstream Play release credentials.
Do not promise an update schedule, device compatibility or security support that
the maintainer cannot provide.

## Risks and stopping conditions

- Upstream security fixes and protocol changes may require prompt integration.
- Changes to core storage and text rendering are especially likely to conflict.
- Separate Android package data does not migrate automatically to the official app.
- A lost signing key prevents seamless updates of existing installations.
- User-supplied fonts are untrusted; keep bounded validation and Android security
  updates. An optional font must never block normal app rendering.
- Keep generated translations subject to native-speaker review.
- Public distribution creates maintenance expectations; keep releases experimental
  until broader device and real-world testing is available.

If maintaining this patch becomes costly, prefer freezing new features and offering
the implementation to upstream over developing an incompatible client.
