# Progress Log — Miro-Next

## 2026-12-31 — Milestone 1: Initial Foundation, 3 UI Profiles, Reader/Player Shells, CI & Docs

- Inspected upstream metadata, directory trees, and licenses for:
  - `aayush2622/Dartotsu` (`994bf6d02e`, UPL)
  - `Project-DeepSync/Yugen` (`1ff896678d`, GPL-3.0)
  - `davenarchives/Yorumi` (`c83ba95858`, MIT)
  - `joyeli/Yakuyomi` (`579f3459b7`, Apache-2.0 / combined GPL-3.0)
  - `joyeli/yakuyomi-engine` (`fa7913a96b`, GPL-3.0)
- Verified toolchain: OpenJDK 21, Gradle 8.8, Android SDK platforms 34/35/36.
- Scaffolded `:app`, `:core:model`, `:core:designsystem`, `:core:data` with `stable` (`com.stevecorner65.miro`) and `preview` (`com.stevecorner65.miro.preview`) flavors.
- Implemented all 3 genuinely distinguishable UI profiles (`Dartotsu`, `Yugen`, `Yorumi`), instant Arabic RTL / English LTR switching, unified reader UI, Media3-ready anime player UI, library, search, extensions registry, settings, and SHA-256 backup/verify.
- Added JUnit tests in `:core:data`, GitHub Actions CI workflow, licensing audit files, and Arabic remaining-tasks guide (`REMAINING_TASKS_AR.md`).
- Local VM build check (`gradle :core:data:test :app:assemblePreviewDebug`) stopped on `HTTP 429 Too Many Requests` from `repo.maven.apache.org` (shared IP rate limit). Pushing to GitHub triggers `.github/workflows/android-ci.yml` for full CI build and APK artifacts.
