# HANDOFF — Miro-Next

- **Repository:** `https://github.com/SteveCorner65/Miro-Next`
- **Branch:** `main`
- **Latest Verified Commit:** `ac13141`
- **Verified CI Run:** GitHub Actions run `53010071252` (`conclusion: success` — Unit Tests, Preview Debug APK & Stable Debug APK uploaded).
- **What Is Working & Verified (CI Build + Unit Tests):**
  - `:core:database` Room DB (`media_items`, `download_records`, `history_entries`, `bookmarks`, `extension_repos`).
  - Real `MangaDexSourceClient` (search, covers, AR/EN chapters, `@Home` pages).
  - Real `AniListClient` (public Anime/Manga GraphQL discovery + Keystore-encrypted OAuth2 sync).
  - Real `ChapterDownloadWorker` (`WorkManager` offline chapter downloads with atomic writes + auto offline loading).
  - Real `ExoPlayer` (`Media3`) with HLS/MP4 playback, PiP, fullscreen landscape toggle, and live track detection.
  - Real `LightNovelReaderScreen` with SAF `.txt`/`.md` local import, Arabic RTL, themes, font & line spacing.
  - Real `CloudTranslationClient` (OpenAI-compatible natural Arabic LLM) + Android Keystore AES-GCM secret storage.
  - Real `ExtensionRepoClient` (HTTPS `index.min.json` metadata parser).
  - Bounded Coil RAM/Disk cache (`MiroApplication`).
  - Real Android SAF JSON backup export/restore with SHA-256 integrity check.
  - 3 genuinely distinct switchable UI profiles (`Dartotsu`, `Yugen`, `Yorumi`).
- **Remaining External/Native Items:**
  1. On-device `yakuyomi-engine` NCNN C++/JNI integration + optional SHA-256 model downloader.
  2. Sandboxed third-party extension APK/QuickJS runtime + signature verification.
  3. Real MyAnimeList PKCE OAuth sync (requires MAL client ID).
  4. Real-device / emulator UI testing & release signing via GitHub Secrets.
