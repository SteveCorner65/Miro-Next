# Progress Log — Miro-Next

## 2026-12-31 — Milestone 4 (`dca7ef4` → `181d512`): Translation Quality & Context Engine, Jikan/Kitsu, MAL PKCE, Extension Validator, Room v2, Rewards & Progression

- **GitHub Actions CI run `53016536736`: `success`** (2m 24s) — All 26 JVM unit tests passing + Preview Debug APK & Stable Debug APK uploaded!
- Added **Arabic Translation Quality & Context Engine**:
  - `TranslationModels.kt` (regions, glossary, context items, typesetting plans, inpainting strategies, quality reports, local model manifest models).
  - `ArabicTranslationQuality.kt` (Arabic ratio, leftover English, mixed-script check with acronym allowlist, line-count parity, repetition & overflow checks, numbered LLM response parser) + `CloudTranslationClient.translateDialogueWithQualityCheck` (max 1 controlled retry).
  - `DialogueContextProcessor.kt` (RTL manga vs LTR manhwa/webtoon reading order, sliding context windows, glossary gender hints, SFX separation, bubble-bounded Arabic typesetting & outline-only SFX plans).
  - `LocalModelManager.kt` (Yakuyomi NCNN model specs, ABI check, SHA-256 verification, honest `INCOMPATIBLE_ABI` / `NOT_INSTALLED` / `CHECKSUM_FAILED` reporting).
  - `ArabicTranslationEvaluationTest.kt` (9 passing evaluation tests).
- Added **Multi-Source Discovery & Security**:
  - `JikanAnimeClient.kt` (public Jikan v4 Anime, Light Novels, episode metadata — no fabricated stream URLs).
  - `KitsuClient.kt` (public Kitsu JSON:API Anime & Manga discovery).
  - `MyAnimeListAuthClient.kt` (OAuth 2.0 PKCE authorize URL, token exchange, token refresh, list sync) + Keystore encrypted storage in `SecureCredentialStore`.
  - `ExtensionSecurityValidator.kt` (HTTPS-only, blocks localhost/traversal, blocks unverified in-process execution) wired into `ExtensionRepoClient`.
  - `MultiSourceAndAuthTest.kt` (4 passing tests).
- Added **Room Database v2, Rewarded Access Accounting & Progression**:
  - Explicit non-destructive `MIGRATION_1_2` adding `translation_cache`, `character_glossary`, and `reward_events`.
  - `ChapterAccessController.kt` (configurable 10 free + 10 per completed rewarded ad, explicit consent, duplicate event ID rejection, graceful fallback when ads unavailable).
  - `ProgressionEngine.kt` (XP curve, anti-farming unique unit deduplication, bilingual AR/EN collectible titles & achievement badges).
  - `RewardsAndProgressionTest.kt` (3 passing tests).
- Added **`ProfileProgressionScreen`** and honest read-only **`DeveloperDiagnosticsScreen`**, wired into `MainActivity`, `SettingsScreen`, `SearchScreen`, and `MiroViewModel`.
- Added **`docs/ARCHITECTURE_AND_SECURITY.md`** documenting external setup requirements (NDK/NCNN, MAL Client ID, AdMob SSV, RBAC backend, release signing).

## 2026-12-31 — Milestone 3 (`ac13141`)

- **GitHub Actions CI run `53010071252`: `success`** (4m 27s).
- Room DB v1 (`:core:database`), WorkManager offline downloads (`ChapterDownloadWorker`), AniList GraphQL/OAuth, ExoPlayer PiP/fullscreen/tracks, Coil bounded cache, SAF Light Novel import.

## 2026-12-31 — Milestone 2 (`0a50630` → `3d336ce`)

- **GitHub Actions CI run `53006803856`: `success`**.
- MangaDex API v5 client, extension repo `index.min.json` client, Cloud LLM translation client, Keystore AES-GCM storage, Coil reader pages, live ExoPlayer, Light Novel reader, SAF backup export/restore.

## 2026-12-31 — Milestone 1 (`a6e054b`)

- **GitHub Actions CI run `53003164373`: `success`**.
- Initial multi-module Android scaffold, 3 switchable UI profiles (`Dartotsu`, `Yugen`, `Yorumi`), Arabic RTL / English LTR, SHA-256 backup manager, licensing audit, CI workflow.
