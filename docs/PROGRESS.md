# Progress Log — Miro-Next

## 2026-12-31 — Milestone 5 (`0554098`): JNI Bridge Contract, Model Download, Typesetting, Extension Manager & Backend Clients

- Pushed to `main`: `0554098bde42a2acbc3068668634531282f4a029`.
- **GitHub Actions run [#11 / 53018535219](https://github.com/SteveCorner65/Miro-Next/actions/runs/53018535219): SUCCESS.**
- Verified CI steps: JVM unit-test task, Preview Debug APK build, Stable Debug APK build, SHA-256 checksum generation, and upload of Preview APK, Stable APK and checksum artifacts.
- Added `YakuyomiNativeBridge`, an optional JNI loading/entry-point contract. It honestly reports the native library unavailable when `libyakuyomi_ncnn.so` is not packaged. **This does not complete NCNN C++ implementation or on-device inference.**
- Added `ModelDownloadManager`: HTTPS/pinned SHA-256/redistributable-flag/ABI gates, temporary download file, checksum validation, atomic finalization, storage calculation and deletion.
- Added `MangaPageImagePipeline`: mutable bitmap copy, perimeter-color sampling for heuristic bubble fill, RTL `StaticLayout` text fitting and outline-style sound-effect rendering. **This is not advanced AI inpainting; visual quality still requires real image/device testing.**
- Added `ExtensionPackageManager`: semantic-version comparison, update detection and compatibility/permission reporting. **An isolated third-party extension execution runtime is still absent.**
- Added `RewardSsvVerifier` HTTPS client and `AdminApiClient` HTTPS/RBAC-token client. **These are clients only; live AdMob integration, production SSV verification service and deployed RBAC admin backend remain unconfigured/not delivered.**
- CI workflow now generates and uploads SHA-256 checksums for Preview and Stable Debug APKs.
- New/updated test coverage is included in the successful CI unit-test task. The run does not establish device/emulator behavior or production backend readiness.

## Current verified CI artifacts

- `miro-preview-debug-apk`
- `miro-stable-debug-apk`
- `miro-apk-checksums-sha256`

See [Actions run 53018535219](https://github.com/SteveCorner65/Miro-Next/actions/runs/53018535219) for artifact downloads and run details.

## 2026-12-31 — Milestone 4 (`dca7ef4` → `181d512`): Translation Quality & Context Engine, Jikan/Kitsu, MAL PKCE, Extension Validator, Room v2, Rewards & Progression

- Earlier CI run `53016536736`: success (26/26 JVM unit tests reported in the previous handoff; Preview Debug APK & Stable Debug APK uploaded).
- Added Arabic translation quality/context engine, multi-source discovery/auth, Room v2 migration, rewarded access accounting, progression and local diagnostics.
- See the Milestone 5 entry above for newer status and boundaries.

## 2026-12-31 — Milestone 3 (`ac13141`)

- CI run `53010071252`: success.
- Room DB v1, WorkManager offline downloads, AniList GraphQL/OAuth, ExoPlayer PiP/fullscreen/tracks, Coil bounded cache, SAF Light Novel import.

## 2026-12-31 — Milestone 2 (`0a50630` → `3d336ce`)

- CI run `53006803856`: success.
- MangaDex API v5 client, extension repo index client, Cloud LLM translation client, Keystore AES-GCM storage, Coil reader pages, ExoPlayer, Light Novel reader, SAF backup export/restore.

## 2026-12-31 — Milestone 1 (`a6e054b`)

- CI run `53003164373`: success.
- Initial multi-module Android scaffold, 3 switchable UI profiles (Dartotsu, Yugen, Yorumi), Arabic RTL / English LTR, SHA-256 backup manager, licensing audit and CI workflow.
