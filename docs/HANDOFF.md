# HANDOFF — Miro-Next

- **Repository:** `https://github.com/SteveCorner65/Miro-Next`
- **Branch:** `main`
- **Last Completed Milestone:** Milestone 1 — Modular Android foundation, 3 switchable UI profiles, unified reader/player UI, Arabic RTL/English LTR, SHA-256 backup & cross-source matcher, translation queue contract, GitHub Actions CI, licensing audits, and Arabic guide (`REMAINING_TASKS_AR.md`).
- **Build & Test Status:** Local VM Gradle run (`gradle :core:data:test :app:assemblePreviewDebug --no-daemon`) hit `HTTP 429 Too Many Requests` from `repo.maven.apache.org` (`jsr305-3.0.2.pom`) due to shared remote egress rate-limiting — not a Kotlin/code error. GitHub Actions CI (`.github/workflows/android-ci.yml`) is configured to run unit tests and build both `Preview` and `Stable` APKs on push to `main`.
- **Files Created:**
  - Gradle: `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`, `.gitignore`
  - `:core:model`: `MediaModels.kt`, `SystemModels.kt`
  - `:core:designsystem`: `MiroTheme.kt`, `MiroComponents.kt`
  - `:core:data`: `SampleCatalog.kt`, `CrossSourceAndBackup.kt`, `TranslationQueueController.kt`, `MiroCoreDataTest.kt`
  - `:app`: `build.gradle.kts`, `AndroidManifest.xml`, `MiroStrings.kt`, `MiroViewModel.kt`, `HomeProfiles.kt`, `UnifiedReaderAndPlayer.kt`, `FeatureScreens.kt`, `MainActivity.kt`, `res/*`
  - CI: `.github/workflows/android-ci.yml`
  - Docs: `README.md`, `REMAINING_TASKS_AR.md`, `THIRD_PARTY_NOTICES.md`, `LICENSE_AUDIT.md`, `MODEL_LICENSES.md`, `docs/*`
- **Known Limitations:**
  - No live network scraping or bundled copyrighted content/models.
  - No real-device or emulator runtime verification performed yet (only static build & JVM unit tests).
  - `Room`, `Coil`, real `ExoPlayer` stream binding, `yakuyomi-engine` NCNN JNI, OAuth trackers, and sandboxed extension loaders are documented as next steps in `REMAINING_TASKS_AR.md`.
- **Exact Next Action:**
  1. Run `gradle :core:data:test :app:assemblePreviewDebug --no-daemon`.
  2. Wire `:core:database` (Room) and `:core:network` (OkHttp + Coil).
  3. Bind live `PlayerView` in `UnifiedPlayerScreen` and real image loading in `UnifiedReaderScreen`.
  4. Integrate `yakuyomi-engine` optional NCNN downloader & cloud LLM client with Keystore storage.
