# Publishing XGO

[Build](../.github/workflows/build.yml) checks pushes to main and pull requests, excluding documentation-only changes. It checks out the pinned shadow-ui submodule, runs both test suites and Android lint, builds both variants, and retains the debug APK for seven days. A maintainer can request a signed test APK from main using the signed input. The signed test artifact expires after one day.

## Create a release

1. Increment `versionCode` and set `versionName` in [app/build.gradle.kts](../app/build.gradle.kts). Use `Canary 0.1.0` for a preview or `1.0.0` for a stable release. Update the README badge and write the changelog in `docs/releases/<tag>.md`.
2. Push the changes to main and run [Release](../.github/workflows/release.yml) from main. You can also use `gh workflow run release.yml --ref main`. Optional notes override the changelog. If neither is available, GitHub generates notes.
3. Check the tag and the attached APK, SHA-256 file and compressed R8 mapping. Canary, Alpha, Beta and RC versions are prereleases. An existing tag is never replaced.

Only the signing step receives `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD`. Store the signing key and its passwords in a separate secure backup. The release tooling pins the public certificate fingerprint and checks the APK identity, version and LSPosed metadata. Gradle alone produces an unsigned release APK.

## LSPosed mirror

[Sync to LSPosed modules repo](../.github/workflows/sync-modules-repo.yml) copies the published APK to [the module repository](https://github.com/Xposed-Modules-Repo/com.eggfine.xgo). It uses the signed APK's version code and name for the destination tag. For example, `v0.1.0-canary` becomes `10-Canary_0.1.0`. The mirror uses an ordinary release with the channel in the title.

For automatic mirroring, configure the XGO Actions secret `MODULES_REPO_TOKEN` with Contents read/write access to `Xposed-Modules-Repo/com.eggfine.xgo`. Without it, Release still publishes to XGO and records a warning. Run the sync workflow with the existing source tag after configuring access, or use a local GitHub CLI session with write access to the module repository.

```sh
python tools/sync_modules.py v0.1.0-canary
```

Local sync needs Python 3.10+, `gh` and Android build-tools 37.0.0 under `ANDROID_HOME`. It checks the checksum and signing certificate before mirroring and compares the downloaded mirror with the original. Repeating the command updates module metadata and verifies the existing APK. Use `--metadata-only` for changes to the [module README](modules-repo.md) without a release.
