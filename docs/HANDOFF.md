# HANDOFF — Miro-Next

- **Repository:** `https://github.com/SteveCorner65/Miro-Next`
- **Branch:** `main`
- **Latest implementation commit covered here:** `0554098bde42a2acbc3068668634531282f4a029`.
- **Documentation synchronization:** `5bc86f8`, `32684d4`, and `4550fed` (Feature Matrix, this handoff, and Progress Log respectively).
- **Verified CI run:** [GitHub Actions #11](https://github.com/SteveCorner65/Miro-Next/actions/runs/53018535219) — conclusion: `success`.
- **CI steps verified:** unit tests, Preview Debug APK build, Stable Debug APK build, SHA-256 checksum generation, and upload of all three artifacts.
- **Artifacts:** `miro-preview-debug-apk`, `miro-stable-debug-apk`, `miro-apk-checksums-sha256`.
- **Artifact retention at verification:** listed as unexpired, with expiry 2027-03-31.
- **Important test boundary:** CI reports the unit-test step as successful. This is not evidence of real-device/emulator testing, production service setup, or complete native inference.

## Implemented and CI-verified foundations

- Room DB **v2** with explicit non-destructive `MIGRATION_1_2`.
- Public discovery clients: `MangaDexSourceClient`, `AniListClient`, `JikanAnimeClient`, `KitsuClient`.
- AniList OAuth2 and MyAnimeList OAuth 2.0 PKCE client; credential storage uses Android Keystore AES-GCM.
- Cloud translation client, Arabic quality/context processing, glossary gender hints, reading-order handling, SFX separation and typesetting plans.
- Android `Bitmap`/`Canvas` typesetting pipeline with perimeter-color sampling and RTL text layout. This is a heuristic renderer, not advanced AI inpainting.
- Yakuyomi model manifest/status handling, ABI checks, SHA-256 validation and atomic model download manager.
- Optional JNI bridge contract for `yakuyomi_ncnn`; the actual native shared library and inference implementation are not bundled.
- Extension repository index/security validation and extension package/update/compatibility manager. External extension execution remains disabled pending an isolated runtime.
- WorkManager offline chapter downloads, Coil cache, unified manga reader, Media3/ExoPlayer player foundation, and Light Novel SAF import.
- Rewarded chapter accounting (configurable 10 free + 10 per completed reward), progression (XP/levels/titles/badges), and local diagnostics UI.
- HTTPS Reward SSV client and HTTPS Admin API client that require configured server endpoints and bearer tokens; these clients do not constitute deployed production backends.
- Three switchable UI profiles (Dartotsu, Yugen, Yorumi), Arabic RTL / English LTR, and SHA-256 SAF backup/restore.

## Remaining work — do not mark complete prematurely

1. Build and package actual NCNN C++/JNI binaries with Android NDK/CMake for supported ABIs; implement and test real model loading/inference. Verify model licenses and pinned artifacts.
2. Deliver an isolated third-party extension runtime (separate process or suitable JS engine), signature verification, permission enforcement and lifecycle handling.
3. Integrate the live AdMob SDK and deploy/verify production server-side reward callbacks, signature validation and duplicate-event protection.
4. Deploy the production Developer Admin backend with server-side RBAC, admin provisioning, audit persistence and required management endpoints.
5. Perform real-device/emulator testing, including reader, translation, downloads, player, migration/restore and UI flows.
6. Configure release signing securely and validate a release build.
7. Verify real anime streaming providers separately; Jikan/Kitsu/AniList are discovery/metadata services and do not supply licensed playback streams by themselves.

## Latest commit scope (0554098)

Adds the optional Yakuyomi JNI bridge contract, atomic SHA-256 model downloader, Android Bitmap/Canvas Arabic typesetting pipeline, extension package manager, reward SSV client, RBAC Admin API client, CI APK checksum generation and checksum artifact upload.

## Continuation rules

- Continue from `main` at the latest commit; inspect current code before changing anything.
- Preserve existing package IDs, app identity, working features and migration safety.
- Do not claim external/native systems are production-ready without actual integration and runtime evidence.
- Run tests/builds after code changes, update this handoff and feature matrix, and report exact commit/run/artifact references.
