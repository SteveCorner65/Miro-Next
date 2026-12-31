# Feature Matrix — Miro-Next

Status legend: `NOT STARTED` · `IN PROGRESS` · `IMPLEMENTED` · `BUILD VERIFIED` · `TEST VERIFIED` · `BLOCKED`

| Feature | Status | Notes |
| --- | --- | --- |
| Multi-module Android project (`stable` + `preview` IDs) | IN PROGRESS | Gradle build currently running. |
| Three switchable UI profiles (Dartotsu, Yugen, Yorumi) | IMPLEMENTED | Distinct layouts & themes, instant switch, no restart. |
| Arabic RTL + English LTR localization | IMPLEMENTED | Instant toggle + XML resources (`values/` & `values-en/`). |
| Unified Manga/Manhwa/Webtoon Reader UI | IMPLEMENTED | Modes, RTL/LTR, zoom, spacing, original/translated toggle, progress persistence. |
| Real chapter image fetching, Coil cache & offline downloads | NOT STARTED | Next milestone (`:core:network` + `:core:downloads`). |
| Unified Anime Player UI (Media3 / ExoPlayer deps wired) | IMPLEMENTED | Quality, subtitle, audio, speed, skip intro, next episode, progress save. |
| Live HLS/MP4 playback & PiP | NOT STARTED | Needs `PlayerView` binding + real test streams. |
| Cross-source identity matching & anti-overwrite merge | IMPLEMENTED | Unit-tested in `:core:data` (`MiroCoreDataTest`). |
| Local SHA-256 backup & restore validation | IMPLEMENTED | Unit-tested in `:core:data` (`MiroCoreDataTest`). SAF file picker pending. |
| Translation pipeline contract & bounded queue | IMPLEMENTED | 11-stage contract, cloud consent gate, local model check, unit-tested. |
| Native `yakuyomi-engine` NCNN JNI integration | NOT STARTED | Requires C++/JNI integration + optional model downloader. |
| Cloud LLM translation HTTP client & Arabic typesetting | NOT STARTED | Requires EncryptedSharedPreferences key storage + bubble renderer. |
| External extensions repo registry & UI | IMPLEMENTED | Repo add/toggle UI & adapter specs; isolated APK/JS loading pending. |
| Real AniList / MyAnimeList / MangaBaka OAuth sync | NOT STARTED | Needs OAuth client config and `:core:network`. |
| Light Novel text reader | NOT STARTED | Model & sample item exist; dedicated reader screen pending. |
| Tajawal Arabic font bundling | NOT STARTED | Verify OFL license before committing `.ttf`. |
| Room database migration | NOT STARTED | Currently using `SharedPreferences` JSON persistence. |
| GitHub Actions CI (`Preview` + `Stable` APK) | IMPLEMENTED | `.github/workflows/android-ci.yml` added. |
