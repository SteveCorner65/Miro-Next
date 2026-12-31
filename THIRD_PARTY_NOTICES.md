# MIRO Third-Party Notices & Reference Audits

This document records the upstream reference projects inspected on `2026-12-31` and their licensing status. No third-party source code has been blindly copied into `Miro-Next`; the current baseline is an original clean-room Kotlin/Compose implementation inspired by the reference architectures.

## Inspected Upstream Repositories

| Repository | Commit SHA (Inspected) | Primary Stack | License | Integration Policy |
| --- | --- | --- | --- | --- |
| `aayush2622/Dartotsu` | `994bf6d02e` | Dart / Flutter | UPL (`GPLv3` + mandatory public source requirement) | Design & feature inspiration only; reimplemented natively in Kotlin/Compose. |
| `Project-DeepSync/Yugen` | `1ff896678d` | Kotlin / Android | `GPL-3.0` | Primary native architecture reference (Material 3, multi-tracker sync). |
| `davenarchives/Yorumi` | `c83ba95858` | TypeScript / React / Capacitor | `MIT` | Visual discovery & UX inspiration only; reimplemented natively in Compose. |
| `joyeli/Yakuyomi` | `579f3459b7` | Kotlin / Android (Mihon fork) | `Apache-2.0` (combined app `GPL-3.0`) | Translation integration reference. |
| `joyeli/yakuyomi-engine` | `fa7913a96b` | Kotlin / NCNN | `GPL-3.0` | Planned on-device detection/OCR/inpainting engine adapter target. |
