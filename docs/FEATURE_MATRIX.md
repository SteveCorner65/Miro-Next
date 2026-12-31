# Feature Matrix — Miro-Next

Status legend: `NOT STARTED` · `IN PROGRESS` · `IMPLEMENTED` · `BUILD VERIFIED` · `TEST VERIFIED` · `BLOCKED`

| Feature | Status | Notes |
| --- | --- | --- |
| Multi-module Android project (`stable` + `preview` IDs) | BUILD VERIFIED | CI run `53010071252` succeeded on `ac13141` (Preview & Stable APKs uploaded). |
| Three switchable UI profiles (Dartotsu, Yugen, Yorumi) | BUILD VERIFIED | Distinct layouts & themes sharing Room DB, reader, player & downloads. |
| Arabic RTL + English LTR localization | BUILD VERIFIED | Instant toggle + XML resources (`values/` & `values-en/`). |
| Real Room database (`:core:database` + KSP) | BUILD VERIFIED | `media_items`, `download_records`, `history_entries`, `bookmarks`, `extension_repos`. |
| Real MangaDex API v5 source (search, covers, AR/EN chapters, @Home pages) | TEST VERIFIED | `MangaDexSourceClient.kt` + unit tests passing in CI run `53010071252`. |
| Real AniList GraphQL discovery (Anime & Manga) + OAuth2 sync | TEST VERIFIED | `AniListClient.kt` + Keystore token + `AniListClientTest` passing in CI. |
| Real WorkManager offline chapter downloader | BUILD VERIFIED | `ChapterDownloadWorker.kt` (atomic `.part` → `.jpg`), Room tracking, auto offline loading. |
| Bounded Coil image cache (`MiroApplication`) | BUILD VERIFIED | 25% RAM cache + 120 MB disk cache for low-memory devices. |
| Unified Manga/Manhwa/Webtoon Reader with real Coil pages | BUILD VERIFIED | Live + offline loading, RTL/LTR, modes, spacing, progress save, download trigger. |
| Unified Anime Player with live `ExoPlayer` (`Media3`) | BUILD VERIFIED | Live HLS/MP4 playback, real PiP, fullscreen landscape toggle, live track detection, speed, resume. |
| Light Novel prose reader with real SAF `.txt`/`.md` import | BUILD VERIFIED | AR RTL / EN LTR, Dark/Sepia/Light themes, font & line spacing, chapter progress. |
| Cloud LLM translation client + Android Keystore AES-GCM storage | TEST VERIFIED | `CloudTranslationClient.kt` + `SecureCredentialStore.kt`; consent-gated. |
| Real HTTPS extension repo index fetcher (`index.min.json`) | TEST VERIFIED | `ExtensionRepoClient.kt` + unit tests passing in CI. |
| Cross-source identity matching & anti-overwrite merge | TEST VERIFIED | `MiroCoreDataTest` passing in CI. |
| Local SHA-256 backup & restore via Android SAF | BUILD VERIFIED | `CreateDocument` / `OpenDocument` wired in `MainActivity.kt`; SHA-256 unit-tested. |
| Native `yakuyomi-engine` NCNN on-device JNI weights | NOT STARTED | Requires C++/JNI integration + optional SHA-256 model downloader (no models bundled). |
| Sandboxed external APK/JS extension execution | NOT STARTED | Requires isolated process/QuickJS runtime + signature verification. |
| Real MyAnimeList PKCE OAuth sync | NOT STARTED | Needs MAL OAuth client registration. |
| Real-device / emulator runtime testing | NOT STARTED | CI verifies JVM unit tests and APK compilation only. |
| GitHub Actions CI (`Preview` + `Stable` APK artifacts) | BUILD VERIFIED | Run `53010071252` passing on `main` (`ac13141`). |
