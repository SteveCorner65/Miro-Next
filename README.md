# MIRO — Unified Manga, Manhwa, Webtoon, Anime & Light Novel App

**Miro-Next** is the independent, modular native Android application (`Kotlin` + `Jetpack Compose` + `Material 3`) combining the strongest capabilities and experiences inspired by:

- **Dartotsu** (`aayush2622/Dartotsu`) — tracking, stats & library presentation
- **Yugen** (`Project-DeepSync/Yugen`) — Android-native Material 3 architecture & multi-tracker foundation
- **Yorumi** (`davenarchives/Yorumi`) — visual cinema-first discovery experience
- **Yakuyomi** (`joyeli/Yakuyomi` + `joyeli/yakuyomi-engine`) — on-device NCNN + cloud LLM manga translation pipeline

> **اقرأ دليل المتبقي بالعربية:** [`REMAINING_TASKS_AR.md`](REMAINING_TASKS_AR.md)
> **Session handoff:** [`docs/HANDOFF.md`](docs/HANDOFF.md)

## Package Identities

| Channel | Application ID |
| --- | --- |
| Stable | `com.stevecorner65.miro` |
| Preview | `com.stevecorner65.miro.preview` |

## Current Modules

- `:app` — Main Android app, 3 switchable UI profiles, unified reader, Media3-ready anime player, library, search, extensions, settings & backup UI.
- `:core:model` — Pure Kotlin domain models (`MediaItem`, `UiProfile`, `TranslationConfig`, `ExtensionInfo`, `BackupPayload`, etc.).
- `:core:designsystem` — MIRO branding, 3 distinct Material 3 profile themes, RTL/LTR layout direction helpers, reusable components.
- `:core:data` — `SampleCatalog`, `CrossSourceMatcher`, SHA-256 `BackupManager`, `TranslationQueueController`, and JUnit tests.

## Build & Test

```bash
gradle :core:data:test --no-daemon
gradle :app:assemblePreviewDebug --no-daemon
gradle :app:assembleStableDebug --no-daemon
```

GitHub Actions CI (`.github/workflows/android-ci.yml`) automatically runs tests and builds both Preview and Stable APKs on every push to `main`.

## License

MIRO is licensed under **GPL-3.0** for compatibility with Yugen (`GPL-3.0`), Yakuyomi/Mihon (`Apache-2.0`), `yakuyomi-engine` (`GPL-3.0`), and Yorumi (`MIT`). See [`LICENSE_AUDIT.md`](LICENSE_AUDIT.md), [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md), and [`MODEL_LICENSES.md`](MODEL_LICENSES.md).
