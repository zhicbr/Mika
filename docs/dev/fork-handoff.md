# Fork Maintenance & Release Handoff

This document describes how this fork (`zhicbr/Mika`) differs from upstream (`wangzan101/Mika`), how to build, sign, and publish releases, and what to check when syncing upstream changes.

> Keep all signing keystores, passwords, tokens, and private environment notes **out of this repository**.

## 1. Differences From Upstream

Starting from upstream `v0.1.68` (`versionCode 69`, commit `b2aed6f` → `dbb3e90`):

- **Promotional / personal contact UI removed** (`app/`):
  - Removed the upgrade star prompt dialog, state, and triggers.
  - Removed hardcoded empty-chat promotional task cards (GitHub star, social follow, beta group chat, share link) and PromoSeen tracking; empty chats pick directly from the app-matched idea library and system-intent examples.
  - Removed the About screen's personal contact/WeChat QR (`wechat_qr.jpg`), social link, GitHub issue feedback sheet, repo/guide rows, and footer author line. Kept local diagnostics preview/copy as a standalone row.
  - Removed the self-check screen's GitHub issue button and neutralized report-to-us advice wording in default/zh/zh-Hant strings.
  - Removed the corresponding unused string keys across all 15 `values*` locale directories while keeping `wechat_qr_*` strings used for the user's own WeChat bot binding.
- **License compliance preserved**:
  - `LICENSE`, `NOTICE`, `licenses/THIRD_PARTY_NOTICES.md`, `LicensesScreen`, and the About screen's Apache-2.0 license link remain intact.
- **Updater & mirrors switched to this fork**:
  - `app/src/main/java/com/wangzan101/mika/about/MikaLinks.kt` points `REPO` and `LATEST_RELEASE_API` to `zhicbr/Mika`.
  - `app/src/main/java/com/wangzan101/mika/download/DownloadUrls.kt` restricts APK updates to `zhicbr/Mika/releases/download/`, while keeping a separate voice-pack allowlist (`requirePackRelease`) for upstream `voice-models-v1` manual downloads (voice packs are never downloaded automatically on startup).
  - `app/src/main/java/com/wangzan101/mika/about/UpdateMirrors.kt` defaults to `enabled = false` with an empty `PRESETS` list (no preconfigured third-party proxy mirrors).
- **HTTP User-Agent updated**:
  - Updated the repository URL in `JsonHttp.kt`, `GoogleGroundingSearch.kt`, and `DiscordApi.kt` to `https://github.com/zhicbr/Mika`.
- **Tests and docs updated**:
  - Updated `ApkIntegrityTest`, `UpdateMirrorStoreTest`, `DownloadUrlsTest`, `ChatCopyTest`, `EmptyIdeasTest`, `StringResourcesTest`, `AboutScreenTest`, `SelfCheckScreenTest`, and `docs/dev/ui.md`. Removed StarPromptPolicyTest and MikaLinksTest.

## 2. Build Toolchain

- **JDK 17** (`jvmToolchain(17)` is configured in both `:core` and `:app`; set `JAVA_HOME` explicitly if JDK 21 is the system default).
- **Go 1.27.4+** for `:app:tailscaleBinary` (`companions/tailscale/go.mod` requires `go 1.27.4`; `companions/relay` requires `go 1.23`).
- **Android SDK** with `platforms;android-36`, `build-tools;35.0.0`, and `platform-tools`.
- **Memory**: `gradle.properties` allocates `-Xmx3g` for Gradle and `-Xmx6g` for the Kotlin daemon.

## 3. Verification & Release Workflow

1. **Run unit tests and repository guards**:
   ```sh
   ./gradlew :core:test :app:testDebugUnitTest --stacktrace
   ```
   `:core:test` runs `:core:repoTest`, which includes `DocsConsistencyTest`, `PackageDependencyTest`, `SingleEntryTest`, and `TaskSetTest`.
2. **Build unsigned universal and arm64 release APKs**:
   ```sh
   ./gradlew :app:assembleRelease --stacktrace
   ```
   Outputs: `app/build/outputs/apk/release/app-universal-release-unsigned.apk` and `app-arm64-v8a-release-unsigned.apk`.
   Because this fork does not use upstream's old debug keystore rotation (`app/signing/mika.lineage`), sign the unsigned APKs directly with `apksigner` using this fork's private PKCS12 release keystore (never committed):
   - Public signing certificate DN: `CN=Mika Personal, O=zhicbr`
   - Public certificate SHA-256: `e8cd41c6c66d0769b68ee487111eabbd84e0a085fcfa70a6ee554f214e56594e`
   - Output names must match `Releases.kt` conventions: `Mika-v<version>.apk`, `Mika-v<version>-arm64.apk`, plus `SHA256SUMS.txt`.
   - Always verify with `zipalign -c -v 4`, `apksigner verify -v --print-certs`, and `aapt2 dump badging`.
3. **Publish tag and GitHub Release**:
   - Push `main` and annotated tag `v<version>`.
   - Create a draft release, upload the two signed APKs and `SHA256SUMS.txt`, then publish with `make_latest: "true"`.
   - If uploading through an HTTP proxy that performs `Authorization: Bearer` substitution (where `gh`'s default `Authorization: token` header fails with `401`), call the GitHub REST API directly with `curl -H "Authorization: Bearer $TOKEN"` against `uploads.github.com` and `api.github.com`.
   - Verify via `https://api.github.com/repos/zhicbr/Mika/releases/latest` (include a `User-Agent` header).

## 4. Known Pitfalls

- **`git shortlog` hangs without a revision**: pass `HEAD` explicitly (`git shortlog -sn --no-merges HEAD`).
- **`DocsConsistencyTest` checks backticked names/paths in `docs/`**: update `docs/dev/ui.md` whenever removing classes or files referenced there.
- **15-locale string parity**: `StringResourcesTest` fails if any removed or added string key is out of sync across the 15 `values*` directories or left in `uyghurLiterals`.
- **Voice-pack allowlist coupling**: keep `DownloadUrls` APK validation separate from manual voice-pack downloads so switching `MikaLinks.REPO` does not break `assets/voice-models/catalog.json`.
- **Long release builds**: cold `:app:assembleRelease` runs near 9–10 minutes (`tailscaleBinary`, `mergeExtDexRelease`, `lintVitalAnalyzeRelease`). If a command times out, check `app/build/outputs/apk/release/` and `zipalign -c -v 4` before rebuilding.
- **Do not strip `wechat_qr_*` strings**: those belong to the user's WeChat bot pairing QR feature, not the removed image resource.

## 5. Upstream Sync Checklist

After merging upstream `wangzan101/Mika`:

1. Confirm removed promo UI/resources have not returned (`StarPrompt*`, `ChatCopy` promos, PromoSeen, `wechat_qr.jpg`, QrImage, About contact/social/author rows, self-check GitHub button).
2. Confirm `MikaLinks.kt` still targets `zhicbr/Mika`, `DownloadUrls.kt` still separates APK vs voice-pack allowlists, and `UpdateMirrors.kt` keeps `PRESETS` empty and disabled by default.
3. Confirm `JsonHttp.kt`, `GoogleGroundingSearch.kt`, and `DiscordApi.kt` keep `https://github.com/zhicbr/Mika` in their `User-Agent`.
4. Confirm `LICENSE`, `NOTICE`, `LicensesScreen`, and the About license link remain intact.
5. Run `./gradlew :core:test :app:testDebugUnitTest --stacktrace` before cutting a release.

## 6. Minor Follow-Ups

- Optional: switch remaining doc links in `app/src/main/java/com/wangzan101/mika/voice/FunAsrProtocol.kt`, `app/src/main/java/com/wangzan101/mika/mcp/ui/McpScreen.kt`, and `strings_mcp.xml` from `wangzan101/Mika` to `zhicbr/Mika`.
- Optional: add a GitHub Actions release workflow (e.g., .github/workflows/release.yml) using repository Actions Secrets to build, sign, and publish on `v*` tags.
- Note: upstream currently keeps `reviewFinalAnswer = false` (while `ConfirmationGate` is enabled); `eval/README.md` and `docs/dev/architecture.md` have minor pre-existing doc drift on `autonomous` and `companions/tailscale`.
