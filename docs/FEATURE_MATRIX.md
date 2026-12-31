# Feature Matrix — Miro-Next

Status legend: `NOT STARTED` · `IN PROGRESS` · `IMPLEMENTED` · `BUILD VERIFIED` · `TEST VERIFIED` · `BLOCKED`

| Feature | Status | Notes |
| --- | --- | --- |
| Multi-module Android project (`stable` + `preview` IDs) | BUILD VERIFIED | CI run `53006803856` succeeded on `3d336ce` (Preview & Stable APKs uploaded). |
| Three switchable UI profiles (Dartotsu, Yugen, Yorumi) | BUILD VERIFIED | Distinct layouts, navigation cues & themes sharing the same state/readers/player. |
| Arabic RTL + English LTR localization | BUILD VERIFIED | Instant toggle + XML resources (`values/` & `values-en/`). |
| Real MangaDex API v5 source (search, covers, AR/EN chapters, @Home pages) | TEST VERIFIED | `MangaDexSourceClient.kt` + unit tests passing in CI run `53006803856`. |
| Unified Manga/Manhwa/Webtoon Reader with real Coil page rendering | BUILD VERIFIED | Live `SubcomposeAsyncImage` rendering, loading/error states, modes, RTL/LTR, progress save. |
| Real offline chapter downloads (`WorkManager` + disk archive) | NOT STARTED | Planned next milestone. |
| Unified Anime Player with live `ExoPlayer` (`Media3`) | BUILD VERIFIED | Real `AndroidView(PlayerView)` supporting HLS/MP4 URLs, speed, seek, skip intro, error handling. |
| Picture-in-Picture & live anime source scraping adapter | NOT STARTED | Needs Android PiP action trigger + compatible Aniyomi source bridge. |
| Light Novel prose reader (AR RTL / EN LTR, themes, font/line spacing) | BUILD VERIFIED | `LightNovelReaderScreen.kt` wired into `MainActivity`. |
| Cloud LLM translation client + Android Keystore API key storage | TEST VERIFIED | `CloudTranslationClient.kt` + `SecureCredentialStore.kt`; parser/payload tests passing in CI. |
| Native `yakuyomi-engine` NCNN on-device JNI integration | NOT STARTED | Requires C++/JNI integration + optional SHA-256 model downloader. |
| Real HTTPS extension repo index fetcher (`index.min.json`) | TEST VERIFIED | `ExtensionRepoClient.kt` + unit tests passing in CI; never executes untrusted APKs silently. |
| Sandboxed external APK/JS extension execution | NOT STARTED | Needs process isolation + signature verification. |
| Cross-source identity matching & anti-overwrite merge | TEST VERIFIED | JUnit tests passing in CI (`MiroCoreDataTest`). |
| Local SHA-256 backup & restore via Android SAF | BUILD VERIFIED | `CreateDocument` / `OpenDocument` wired in `MainActivity.kt`; SHA-256 unit-tested. |
| Real AniList / MyAnimeList OAuth2 sync | NOT STARTED | Requires OAuth client credentials & callback registration. |
| Room database migration | NOT STARTED | Currently using `SharedPreferences` JSON persistence. |
| GitHub Actions CI (`Preview` + `Stable` APK artifacts) | BUILD VERIFIED | Run `53006803856` passing on `main` (`3d336ce`). |
