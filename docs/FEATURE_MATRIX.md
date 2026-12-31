# Feature Matrix — Miro-Next

Status legend: `NOT STARTED` · `IN PROGRESS` · `IMPLEMENTED` · `BUILD VERIFIED` · `TEST VERIFIED` · `BLOCKED`

| Feature | Status | Notes |
| --- | --- | --- |
| Multi-module Android project (`stable` + `preview` IDs) | BUILD VERIFIED | CI run `53018535219` succeeded on `0554098`; Preview & Stable Debug APKs and checksum artifact uploaded. |
| Three switchable UI profiles (Dartotsu, Yugen, Yorumi) | BUILD VERIFIED | Distinct layouts & themes sharing Room DB v2, reader, player & downloads. |
| Arabic RTL + English LTR localization | BUILD VERIFIED | Instant toggle + XML resources (`values/` & `values-en/`). |
| Room database v2 (`:core:database` + KSP + `MIGRATION_1_2`) | BUILD VERIFIED | Explicit non-destructive migration adding `translation_cache`, `character_glossary`, `reward_events`. |
| MangaDex API v5 source (search, covers, AR/EN chapters, @Home pages) | TEST VERIFIED | `MangaDexSourceClient.kt` + unit tests passing in CI run `53018535219`. |
| AniList GraphQL discovery (Anime & Manga) + OAuth2 sync | TEST VERIFIED | `AniListClient.kt` + Keystore token + unit tests passing in CI. |
| Jikan v4 (MAL) public Anime, Light Novel & episode metadata | TEST VERIFIED | `JikanAnimeClient.kt` + tests; does NOT fabricate stream URLs. |
| Kitsu public JSON:API Anime & Manga discovery | TEST VERIFIED | `KitsuClient.kt` + tests passing in CI. |
| MyAnimeList OAuth 2.0 PKCE client + Keystore token storage | TEST VERIFIED | `MyAnimeListAuthClient.kt` + tests; requires user-registered MAL Client ID. |
| WorkManager offline chapter downloader | BUILD VERIFIED | `ChapterDownloadWorker.kt` (atomic `.part` → `.jpg`), Room tracking, auto offline loading. |
| Bounded Coil image cache (`MiroApplication`) | BUILD VERIFIED | 25% RAM cache + 120 MB disk cache for low-memory devices. |
| Unified Manga/Manhwa/Webtoon Reader with real Coil pages | BUILD VERIFIED | Live + offline loading, RTL/LTR, modes, spacing, progress save, download trigger. |
| Unified Anime Player with live `ExoPlayer` (`Media3`) | BUILD VERIFIED | HLS/MP4 playback, PiP, fullscreen, track detection, speed, resume; actual provider availability remains separate. |
| Light Novel prose reader with real SAF `.txt`/`.md` import | BUILD VERIFIED | AR RTL / EN LTR, Dark/Sepia/Light themes, font & line spacing, chapter progress. |
| Cloud LLM translation client + Android Keystore AES-GCM storage | TEST VERIFIED | `CloudTranslationClient.kt` + quality check + max 1 controlled retry; consent-gated. |
| Arabic translation quality evaluator & dialogue context processor | TEST VERIFIED | `ArabicTranslationQuality.kt`, `DialogueContextProcessor.kt` (reading order, context windows, glossary gender hints, SFX separation, typesetting plans) + tests. |
| Android Bitmap/Canvas manga typesetting renderer | BUILD VERIFIED | `MangaPageImagePipeline.kt` renders on a mutable bitmap copy, samples perimeter colors for bubble fills, fits RTL text, and uses outline-style SFX. This is heuristic fill/blending, not advanced AI inpainting; visual quality needs device/image testing. |
| Yakuyomi local model manifest, ABI/SHA-256 manager & atomic downloader | TEST VERIFIED | Model download requires HTTPS, redistributable license flag, pinned SHA-256 and supported ABI; checksum verified before finalizing. Actual model availability/license and device inference remain unverified. |
| Yakuyomi JNI bridge contract | BUILD VERIFIED | `YakuyomiNativeBridge` attempts to load optional `libyakuyomi_ncnn.so` and exposes native declarations. Native NCNN library is NOT bundled/compiled in this commit; local inference is not complete. |
| HTTPS extension repo index fetcher + security validator | TEST VERIFIED | `ExtensionRepoClient.kt` + `ExtensionSecurityValidator.kt` block unsafe URLs/paths and unverified in-process execution. |
| Extension package/update/compatibility manager | TEST VERIFIED | Version comparison, update detection and compatibility/permission reporting added. It explicitly requires an isolated runtime; no third-party APK/JS execution sandbox is delivered. |
| Free chapter allowance & rewarded-ad accounting engine | TEST VERIFIED | `ChapterAccessController.kt` (10 free + 10 per completed reward, consent, dedup, graceful fallback); client accounting is not a live AdMob integration. |
| Reward SSV HTTPS client | TEST VERIFIED | `RewardSsvVerifier` validates HTTPS/token/event inputs and calls a configured backend. No live AdMob SDK, Google callback signature validation service, or production SSV backend is included. |
| User progression system (XP, levels, AR/EN titles, badges) | TEST VERIFIED | `ProgressionEngine.kt` (anti-farming dedup) + `ProfileProgressionScreen` + unit tests. |
| Developer Diagnostics & Policy screen | BUILD VERIFIED | Local read-only diagnostics (`DeveloperDiagnosticsScreen`); not a production admin console. |
| Developer Admin API client | TEST VERIFIED | HTTPS-only client requiring server-issued bearer token for overview/audit endpoints. Production RBAC backend, admin identity provisioning and management APIs remain external/not implemented here. |
| Cross-source identity matching & anti-overwrite merge | TEST VERIFIED | `MiroCoreDataTest` passing in CI. |
| Local SHA-256 backup & restore via Android SAF | BUILD VERIFIED | `CreateDocument` / `OpenDocument` wired in `MainActivity.kt`; SHA-256 unit-tested. |
| Native `yakuyomi-engine` NCNN C++/JNI binaries & weights | NOT STARTED | Requires Android NDK/CMake build of `libyakuyomi_ncnn.so`, real JNI implementation, model license review and pinned model artifacts. |
| Sandboxed external APK/JS extension execution runtime | NOT STARTED | Requires isolated process/QuickJS runtime, package signature verification and runtime permission enforcement. |
| Real-device / emulator runtime testing | NOT STARTED | CI verifies JVM unit tests and APK compilation only; no device/emulator UI test evidence is recorded. |
| Live AdMob SDK + production SSV backend | NOT STARTED | Requires AdMob App/Unit IDs, consent configuration and server-side callback verification/de-duplication. |
| Production RBAC Admin Backend | NOT STARTED | Requires deployed HTTPS backend, server-side authorization, admin provisioning and audit storage. |
| Release signing | BLOCKED | Requires production signing configuration/secrets and release validation. |
| GitHub Actions CI (Preview + Stable Debug APKs + checksums) | BUILD VERIFIED | Run `53018535219` passed on `main` at `0554098`; three artifacts uploaded. |
