# Feature Matrix — Miro-Next

Status legend: `NOT STARTED` · `IN PROGRESS` · `IMPLEMENTED` · `BUILD VERIFIED` · `TEST VERIFIED` · `BLOCKED`

| Feature | Status | Notes |
| --- | --- | --- |
| Multi-module Android project (`stable` + `preview` IDs) | BUILD VERIFIED | CI run `53016536736` succeeded on `181d512` (Preview & Stable APKs uploaded). |
| Three switchable UI profiles (Dartotsu, Yugen, Yorumi) | BUILD VERIFIED | Distinct layouts & themes sharing Room DB v2, reader, player & downloads. |
| Arabic RTL + English LTR localization | BUILD VERIFIED | Instant toggle + XML resources (`values/` & `values-en/`). |
| Room database v2 (`:core:database` + KSP + `MIGRATION_1_2`) | BUILD VERIFIED | Explicit non-destructive migration adding `translation_cache`, `character_glossary`, `reward_events`. |
| MangaDex API v5 source (search, covers, AR/EN chapters, @Home pages) | TEST VERIFIED | `MangaDexSourceClient.kt` + unit tests passing in CI run `53016536736`. |
| AniList GraphQL discovery (Anime & Manga) + OAuth2 sync | TEST VERIFIED | `AniListClient.kt` + Keystore token + `AniListClientTest` passing in CI. |
| Jikan v4 (MAL) public Anime, Light Novel & episode metadata | TEST VERIFIED | `JikanAnimeClient.kt` + `MultiSourceAndAuthTest` passing (does NOT fabricate stream URLs). |
| Kitsu public JSON:API Anime & Manga discovery | TEST VERIFIED | `KitsuClient.kt` + `MultiSourceAndAuthTest` passing in CI. |
| MyAnimeList OAuth 2.0 PKCE client + Keystore token storage | TEST VERIFIED | `MyAnimeListAuthClient.kt` + `MultiSourceAndAuthTest`; requires user-registered MAL Client ID. |
| WorkManager offline chapter downloader | BUILD VERIFIED | `ChapterDownloadWorker.kt` (atomic `.part` → `.jpg`), Room tracking, auto offline loading. |
| Bounded Coil image cache (`MiroApplication`) | BUILD VERIFIED | 25% RAM cache + 120 MB disk cache for low-memory devices. |
| Unified Manga/Manhwa/Webtoon Reader with real Coil pages | BUILD VERIFIED | Live + offline loading, RTL/LTR, modes, spacing, progress save, download trigger. |
| Unified Anime Player with live `ExoPlayer` (`Media3`) | BUILD VERIFIED | Live HLS/MP4 playback, real PiP, fullscreen landscape toggle, live track detection, speed, resume. |
| Light Novel prose reader with real SAF `.txt`/`.md` import | BUILD VERIFIED | AR RTL / EN LTR, Dark/Sepia/Light themes, font & line spacing, chapter progress. |
| Cloud LLM translation client + Android Keystore AES-GCM storage | TEST VERIFIED | `CloudTranslationClient.kt` + quality check + max 1 controlled retry; consent-gated. |
| Arabic translation quality evaluator & context processor | TEST VERIFIED | `ArabicTranslationQuality.kt`, `DialogueContextProcessor.kt` (RTL/LTR order, glossary gender, SFX separation, bubble-bounded typesetting) + `ArabicTranslationEvaluationTest`. |
| Yakuyomi local NCNN model manifest & ABI/SHA-256 manager | TEST VERIFIED | `LocalModelManager.kt` reports honest `INCOMPATIBLE_ABI` / `NOT_INSTALLED` / `CHECKSUM_FAILED` states; native `.so` JNI bridge not yet compiled. |
| HTTPS extension repo index fetcher + security validator | TEST VERIFIED | `ExtensionRepoClient.kt` + `ExtensionSecurityValidator.kt` (blocks HTTP/localhost/traversal & unverified in-process execution). |
| Free chapter allowance & rewarded-ad accounting engine | TEST VERIFIED | `ChapterAccessController.kt` (10 free + 10 per completed ad, consent, dedup, graceful fallback) + `RewardsAndProgressionTest`; awaiting live AdMob SDK + SSV backend. |
| User progression system (XP, levels, AR/EN titles, badges) | TEST VERIFIED | `ProgressionEngine.kt` (anti-farming dedup) + `ProfileProgressionScreen` + unit tests. |
| Developer Diagnostics & Policy screen | BUILD VERIFIED | Local read-only diagnostics (`DeveloperDiagnosticsScreen`); production admin requires server-side RBAC backend. |
| Cross-source identity matching & anti-overwrite merge | TEST VERIFIED | `MiroCoreDataTest` passing in CI. |
| Local SHA-256 backup & restore via Android SAF | BUILD VERIFIED | `CreateDocument` / `OpenDocument` wired in `MainActivity.kt`; SHA-256 unit-tested. |
| Native `yakuyomi-engine` NCNN C++/JNI binaries & weights | NOT STARTED | Requires Android NDK build of `libyakuyomi_ncnn.so` + model license review & pinned SHA-256 checksums. |
| Sandboxed external APK/JS extension execution runtime | NOT STARTED | Requires isolated process/QuickJS runtime + package signature verification. |
| Real-device / emulator runtime testing | NOT STARTED | CI verifies JVM unit tests and APK compilation only. |
| Live AdMob SDK + Server-Side Verification (SSV) & RBAC Admin Backend | NOT STARTED | External credentials & backend infrastructure required (see `docs/ARCHITECTURE_AND_SECURITY.md`). |
| GitHub Actions CI (`Preview` + `Stable` APK artifacts) | BUILD VERIFIED | Run `53016536736` passing on `main` (`181d512`). |
