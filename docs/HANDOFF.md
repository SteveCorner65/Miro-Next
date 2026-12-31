# HANDOFF — Miro-Next

- **Repository:** `https://github.com/SteveCorner65/Miro-Next`
- **Branch:** `main`
- **Latest Verified Commit:** `181d512` (`181d5123e16fe738dced6d748f1a85683442a432`)
- **Verified CI Run:** GitHub Actions run `53016536736` (`conclusion: success`, 2m 24s — 26/26 JVM unit tests passing, Preview Debug APK & Stable Debug APK uploaded).
- **Verified Artifact Names:** `miro-preview-debug-apk`, `miro-stable-debug-apk`
- **Key Implemented & Verified Systems:**
  - `:core:database` Room DB **v2** with explicit non-destructive `MIGRATION_1_2` (`media_items`, `download_records`, `history_entries`, `bookmarks`, `extension_repos`, `translation_cache`, `character_glossary`, `reward_events`).
  - Live public discovery clients: `MangaDexSourceClient`, `AniListClient`, `JikanAnimeClient`, `KitsuClient`.
  - Auth/Sync: AniList OAuth2 + MyAnimeList OAuth 2.0 PKCE (`MyAnimeListAuthClient`) with Android Keystore AES-GCM encrypted storage (`SecureCredentialStore`).
  - Translation pipeline: `CloudTranslationClient` (consent-gated, quality check + 1 controlled retry), `ArabicTranslationQuality`, `DialogueContextProcessor` (RTL/LTR reading order, context windows, glossary gender, SFX separation, bubble-bounded Arabic typesetting), `LocalModelManager` (honest Yakuyomi NCNN ABI/SHA-256 status).
  - Extension security: `ExtensionRepoClient` + `ExtensionSecurityValidator` (HTTPS-only, blocks localhost/traversal and unverified in-process execution).
  - Offline downloads: `ChapterDownloadWorker` (`WorkManager`, atomic `.part` → `.jpg`, auto offline loading).
  - Player & readers: `Media3 / ExoPlayer` (HLS/MP4, PiP, landscape fullscreen, live track detection), `UnifiedReaderScreen`, `LightNovelReaderScreen` (SAF `.txt`/`.md` import).
  - Business/community systems: `ChapterAccessController` (configurable 10 free + 10 per completed rewarded ad, consent & dedup), `ProgressionEngine` (XP, levels, anti-farming, bilingual AR/EN titles & badges), `ProfileProgressionScreen`, `DeveloperDiagnosticsScreen`.
  - 3 genuinely distinct switchable UI profiles (`Dartotsu`, `Yugen`, `Yorumi`) + Arabic RTL / English LTR + SHA-256 SAF backup/restore.
- **Honest Remaining External/Native Items (Next Actions):**
  1. Compile native `yakuyomi-engine` NCNN C++/JNI (`libyakuyomi_ncnn.so`) for `arm64-v8a` / `armeabi-v7a`, confirm upstream model licenses, and pin SHA-256 checksums for optional downloader.
  2. Implement isolated sandbox runtime (QuickJS or separate signed process) + APK signature verification for third-party extensions.
  3. Register MAL OAuth Client ID (`miro://oauth/mal`), AdMob App/Unit IDs + Server-Side Verification (SSV), and server-side RBAC backend for Developer Administration.
  4. Configure release signing via GitHub Secrets and perform real-device / emulator UI testing.
