# Progress Log — Miro-Next

## 2026-12-31 — Milestone 2 (`0a50630`): Real APIs, Live Readers/Player, Keystore Security & SAF Backup

- Verified Milestone 1 (`a6e054b`) passed **GitHub Actions CI** (run `53003164373`: `conclusion: success` — unit tests + Preview & Stable APKs).
- Added real **MangaDex API v5** client (`MangaDexSourceClient.kt`) with search, covers, AR/EN chapters, and `@Home` page URLs + unit tests (`MiroNetworkParsersTest.kt`).
- Added real HTTPS **Extension Repository** `index.min.json` fetcher/parser (`ExtensionRepoClient.kt`) + unit tests.
- Added real **OpenAI-compatible Cloud LLM** translation client (`CloudTranslationClient.kt`) with natural Arabic prompt & explicit consent check + unit tests.
- Added **Android Keystore AES-GCM** encrypted credential storage (`SecureCredentialStore.kt`) so API keys are never stored in plaintext or backups.
- Upgraded `UnifiedReaderScreen` to render **real chapter pages via Coil** (`SubcomposeAsyncImage`) with loading/error states and live chapter switching.
- Upgraded `UnifiedPlayerScreen` to mount a **real `Media3 / ExoPlayer`** inside `AndroidView(PlayerView)` for HLS/MP4 playback, speed control, seek, error reporting, and resume persistence.
- Added dedicated **`LightNovelReaderScreen`** with Arabic RTL / English LTR, Dark/Sepia/Light themes, font sizing, line spacing, and chapter progress save.
- Wired **Android Storage Access Framework (`SAF`)** backup export & restore (`CreateDocument` / `OpenDocument`).

## 2026-12-31 — Milestone 1 (`a6e054b`): Initial Foundation

- Scaffolded `:app`, `:core:model`, `:core:designsystem`, `:core:data` with `stable` (`com.stevecorner65.miro`) and `preview` (`com.stevecorner65.miro.preview`) flavors.
- Implemented 3 switchable UI profiles (`Dartotsu`, `Yugen`, `Yorumi`), Arabic RTL / English LTR, SHA-256 backup manager, licensing audits, CI workflow, and `REMAINING_TASKS_AR.md`.
