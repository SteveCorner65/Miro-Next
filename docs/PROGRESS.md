# Progress Log — Miro-Next

## 2026-12-31 — Milestone 3 (`ac13141`): Room DB, WorkManager Offline Downloads, AniList GraphQL/OAuth, PiP & Tracks, Coil Cache & SAF Novel Import

- **GitHub Actions CI run `53010071252`: `success`** (4m 27s) — Unit Tests + Preview Debug APK + Stable Debug APK uploaded!
- Added `:core:database` (Room + KSP): `MediaEntity`, `DownloadRecordEntity`, `HistoryEntryEntity`, `BookmarkEntity`, `ExtensionRepoEntity`, `MiroDao`, `MiroDatabase`.
- Migrated `MiroViewModel` to persist library, progress, history, downloads, and extension repositories in **Room DB**.
- Added **`ChapterDownloadWorker`** (`WorkManager`) downloading real MangaDex `@Home` images atomically (`.part` → `.jpg`) with Room status tracking and **automatic offline loading** in `UnifiedReaderScreen`.
- Added **`AniListClient`** (real GraphQL public search for Anime/Manga + `SaveMediaListEntry` OAuth2 sync) with Keystore-encrypted token storage in `SecureCredentialStore` + `AniListClientTest`.
- Added **`MiroApplication`** configuring bounded **Coil** memory (25%) and disk (120 MB) caches.
- Upgraded **`UnifiedPlayerScreen`** (`ExoPlayer`) with real **Picture-in-Picture (`PiP`)**, **Landscape Fullscreen toggle**, and live stream track detection (`Tracks` listener).
- Upgraded **`LightNovelReaderScreen`** with real **Android SAF `.txt`/`.md` import**.

## 2026-12-31 — Milestone 2 (`0a50630` → `3d336ce`)

- **GitHub Actions CI run `53006803856`: `success`**.
- Added real MangaDex API v5 client, Extension repo `index.min.json` client, Cloud LLM translation client, Keystore AES-GCM storage, Coil reader pages, live ExoPlayer, Light Novel reader, and SAF backup export/restore.

## 2026-12-31 — Milestone 1 (`a6e054b`)

- **GitHub Actions CI run `53003164373`: `success`**.
- Initial multi-module Android scaffold, 3 switchable UI profiles (`Dartotsu`, `Yugen`, `Yorumi`), Arabic RTL / English LTR, SHA-256 backup manager, licensing audit, CI workflow, and `REMAINING_TASKS_AR.md`.
