# Downstream maintenance

OpenCode Extended (OCX) is a maintained downstream patch set, not an independently developed
OpenCode client. Prefer upstream fixes and avoid unnecessary redesigns, protocol
changes and dependencies. Maintain independently reviewable improvements;
additional symbol fonts are the first feature, not the limit of the project.
If upstream adopts a downstream feature, evaluate migration and retire the
redundant patch.

## Branches

| Branch | Purpose |
| --- | --- |
| `dev` | Unmodified mirror of upstream/dev; fast-forward only |
| `feat/*` | Individual feature implementations, tests, translations and parity docs; no distribution branding or release configuration |
| `feat/custom-fonts` | Additional symbol fonts, the first feature branch |
| `fix/*` | Focused fixes as needed, targeting the relevant feature or distribution branch |
| `release` | Integrates reviewed features; owns the unofficial app identity, release docs and fork-specific CI |

The upstream remote is read-only by convention. Never push to it. Keep published
history intact; integrate new upstream commits into active feature branches with
reviewed merges, then integrate them into the release branch and resolve any
cross-feature conflicts there. Keep independent features free of unrelated
downstream branding or changes. Before publishing anything, verify the upstream
base and review the resulting diff. Do not sync
`dev` while inherited upstream workflows could run in the fork.

For each upstream update:

1. Fetch upstream/dev and review changes affecting downstream features, dependencies,
   security and server API.
2. Update the mirror and integrate upstream into the relevant active feature branches.
3. Resolve feature-level conflicts; keep upstream behavior wherever possible.
4. Run relevant feature tests and review each patch.
5. Integrate the reviewed changes into the release branch. Review interactions between
   features and upstream workflow changes: the release branch must not run Anomaly's
   Play publishing or PR-closing automation.
6. Run the full repository check, release build and applicable native/feature tests.
   Verify install/update, pairing and affected user flows. Publish only a reviewed build.

Upstream currently directs external contributors to issues rather than pull
requests. Discuss each improvement in the relevant upstream issue and offer
the clean feature diff and test results, not the distribution branch.
Additional symbol fonts relate to existing issue #368.

## Build and verification

Follow the upstream AGENTS.md rules for application code. Two fork-specific
workflows run on the distribution branch:

- **OCX CI** runs the complete debug checks on relevant pushes or manual
  dispatch. Documentation-only pushes do not trigger it. Superseded CI
  runs are canceled automatically. No release APK is built or signed.
- **OCX release** is manual-only and runs the same complete debug checks,
  then assembles and lints an unsigned Release APK. A separate runner
  signs it after environment approval, and another job creates a draft
  prerelease. Ordinary CI cannot cancel a release run.

Both build jobs use stable debug version metadata (versionCode 1 and
versionName 0.1.0-ci), the upstream Maven mirror, and the trusted Gradle
cache. Release-specific version metadata is applied only during Release
assembly. Runner resources and command wall time, CPU time and maximum
resident memory are reported in the logs. Command resource totals may not
include detached Gradle or Kotlin daemons. Keep the upstream four-worker
limit until runner measurements justify a different setting.

The signing job has read-only repository permissions, never checks out or
executes repository code, and checks the exact build digest, package identity,
version and signing certificate. A separate job without signing credentials
creates a draft prerelease; review and publish that draft manually.
Keep upstream automation on the mirror inactive; do not enable or dispatch
its release workflow in the fork.

Run `scripts/check.sh` for translations, debug assemblies, lint and all JVM tests.
Run `./gradlew :app:assembleRelease :app:lintRelease` with explicit
`OC_VERSION_CODE` and `OC_VERSION_NAME` for release verification.
Run the native checks documented in [core/src/androidTest](../core/src/androidTest/README.md).
The native runner contains synthetic test fixtures, not production assets.

## Cloud release workflow

Open Actions > OCX release > Run workflow on the release branch. Enter a version
name (for example 0.1.0-ocx.1). For checks only, dispatch OCX CI. Approve the signing
deployment after inspecting the source revision and build result. The workflow
uses versionCode 1000 + the release workflow run number. Keep the existing
workflow filename (fork-build.yml) and do not reset this counter or
publish an older draft over a newer version. Re-running a published build must not
replace its assets. Inspect the signed APK and draft release notes, then publish
the draft as an experimental prerelease.

The release environment permits only the release branch, requires a reviewer,
and disallows administrator bypass. Its only signing secrets are
ANDROID_KEYSTORE_BASE64 and ANDROID_KEYSTORE_PASSWORD. Never expose them to
build jobs, pull requests, or the publication job. Keep a local encrypted backup
of the original key and password. Do not approve unreviewed workflow changes.
A signing certificate change requires an explicit migration plan.

### Release recovery

Do not change workflow files or the default branch while a release is running
or awaiting approval. GitHub may reject release creation for a built commit
with different workflow files, even with contents: write. Do not broaden the
workflow token, introduce a personal token, or retarget the release to a
different commit to avoid this restriction.

If signing succeeded but draft creation failed, download the exact signed
artifact from the reviewed run before its retention expires. Verify the APK
SHA-256 against the signing job output, its package, version, certificate,
and source-commit.txt against the run. The maintainer can create a draft
prerelease manually through GitHub with the exact source commit and unused
version tag, upload the APK and checksum, and review it before publishing.
Alternatively dispatch a new release from the current revision and review
its signing deployment. Never overwrite an existing version or tag.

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

Use the public OCX package ID `io.github.eugenereim.opencode` and the same
signing certificate for all updates. Earlier private test builds used a different
ID; they are not public update targets. Increase versionCode for
each public release; prefer the cloud workflow counter to avoid collisions. The
version name should identify the fork version and the release notes should
identify the upstream revision. Treat unsigned CI artifacts as build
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

If maintaining the downstream patch set becomes costly, prefer freezing new
features and offering improvements to upstream over developing an incompatible
client.
