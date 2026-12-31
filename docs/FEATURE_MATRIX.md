# Feature Matrix — Miro-Next

Status legend: `NOT STARTED` · `IN PROGRESS` · `IMPLEMENTED` · `BUILD VERIFIED` · `TEST VERIFIED` · `BLOCKED`

| Feature | Status | Notes |
| --- | --- | --- |
| Multi-module Android project (`stable` + `preview` IDs) | BUILD VERIFIED | CI run `53003164373` succeeded for `a6e054b`; new run triggered for `0a50630`. |
| Three switchable UI profiles (Dartotsu, Yugen, Yorumi) | BUILD VERIFIED | Distinct layouts, navigation cues & themes sharing the same state/readers/player. |
| Arabic RTL + English LTR localization | BUILD VERIFIED | Instant toggle + XML resources (`values/` & `values-en/`). |
| Real MangaDex API v5 source (search, covers, AR/EN chapters, @Home pages) | IMPLEMENTED | `MangaDexSourceClient.kt` + unit tests in `MiroNetworkParsersTest.kt`. |
| Unified Manga/Manhwa/Webtoon Reader with real Coil page rendering | IMPLEMENTED | Live `SubcomposeAsyncImage` rendering, loading/error states, modes, RTL/LTR, progress save. |
| Real offline chapter downloads (`WorkManager` + disk archive) | NOT STARTED | Planned next milestone. |
| Unified Anime Player with live `ExoPlayer` (`Media3`) | IMPLEMENTED | Real `AndroidView(PlayerView)` supporting HLS/MP4 URLs, speed, seek, skip intro, error handling. |
| Picture-in-Picture & live anime source scraping adapter | NOT STARTED | Needs Android PiP action trigger + compatible Aniyomi source bridge. |
| Light Novel prose reader (AR RTL / EN LTR, themes, font/line spacing) | IMPLEMENTED | `LightNovelReaderScreen.kt` wired into `MainActivity`. |
| Cloud LLM translation client + Android Keystore API key storage | IMPLEMENTED | `CloudTranslationClient.kt` + `SecureCredentialStore.kt` (AES-GCM, consent-gated). |
| Native `yakuyomi-engine` NCNN on-device JNI integration | NOT STARTED | Requires C++/JNI integration + optional SHA-256 model downloader. |
| Real HTTPS extension repo index fetcher (`index.min.json`) | IMPLEMENTED | `ExtensionRepoClient.kt` + unit tests; never executes untrusted APKs silently. |
| Sandboxed external APK/JS extension execution | NOT STARTED | Needs process isolation + signature verification. |
| Cross-source identity matching & anti-overwrite merge | TEST VERIFIED | JUnit tests passing in CI (`MiroCoreDataTest`). |
| Local SHA-256 backup & restore via Android SAF | IMPLEMENTED | `CreateDocument` / `OpenDocument` wired in `MainActivity.kt`; no plaintext API keys in backups. |
| Real AniList / MyAnimeList OAuth2 sync | NOT STARTED | Requires OAuth client credentials & callback registration. |
| Room database migration | NOT STARTED | Currently using `SharedPreferences` JSON persistence. |
| GitHub Actions CI (`Preview` + `Stable` APK artifacts) | BUILD VERIFIED | `.github/workflows/android-ci.yml` passing on GitHub runners. |
