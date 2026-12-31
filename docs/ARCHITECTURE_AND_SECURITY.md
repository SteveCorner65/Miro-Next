# MIRO — Architecture, Security, Licensing & External Setup Guide

This document records the honest engineering boundaries for features that require external credentials, server infrastructure, native binaries, or third-party licensing verification.

## 1. Yakuyomi Local NCNN Engine

- **Manifest & ABI check:** Implemented in `core/data/.../LocalModelManager.kt` (`supportedManifest`, `evaluateStatus`, `computeSha256`).
- **Status reporting:** Explicitly reports `INCOMPATIBLE_ABI`, `NOT_INSTALLED`, `CHECKSUM_FAILED`, or `READY` — never pretends offline inference is active when native binaries or model weights are absent.
- **What remains external:**
  - Compiling `libyakuyomi_ncnn.so` (NCNN/C++/JNI) for `arm64-v8a` and `armeabi-v7a` using Android NDK.
  - Verifying redistribution license terms for each upstream model weight file (DBNet detector, 48px CTC OCR, AOT-GAN inpainter) and pinning SHA-256 checksums before enabling automated model downloads.

## 2. Cloud LLM Arabic Translation

- **Implemented:** `CloudTranslationClient.kt` (HTTPS-only OpenAI-compatible chat completions, Android Keystore AES-GCM API key storage, explicit user consent gate), `DialogueContextProcessor.kt` (RTL/LTR reading order, sliding dialogue context windows, character glossary gender hints, SFX separation, bubble-bounded Arabic typesetting plans), `ArabicTranslationQuality.kt` (deterministic quality evaluator + single controlled retry), Room v2 `translation_cache` & `character_glossary` tables.
- **Note:** No paid API keys are bundled or hardcoded.

## 3. Content Sources & Anime Playback

- **Live public metadata/discovery (no auth):**
  - `MangaDexSourceClient` — Manga/Manhwa/Webtoon search, covers, AR/EN chapters, `@Home` pages, offline WorkManager downloads.
  - `AniListClient` — Public Anime/Manga GraphQL discovery + optional OAuth2 `SaveMediaListEntry` sync.
  - `JikanAnimeClient` — Public Jikan v4 (MAL) Anime, Light Novel & episode metadata. **Does not fabricate stream URLs.**
  - `KitsuClient` — Public Kitsu JSON:API Anime & Manga discovery.
- **Player:** Real `Media3 / ExoPlayer` with HLS/MP4 playback, PiP, fullscreen landscape toggle, live track detection, speed, resume, and error recovery. Direct user/legitimate HLS/MP4 stream URLs play natively; third-party illegal scrapers are intentionally excluded.

## 4. Extension Runtime Security Model

- `ExtensionRepoClient` + `ExtensionSecurityValidator` enforce HTTPS-only repository manifests (`index.min.json`), block localhost/traversal paths, and prohibit silent in-process execution of untrusted third-party APK/JS code.
- Running arbitrary community extensions requires an isolated process / sandbox runtime (e.g., QuickJS sandbox or separate signed process) plus package signature verification.

## 5. MyAnimeList OAuth 2.0 PKCE

- Implemented in `MyAnimeListAuthClient.kt` (`generateCodeVerifier`, `buildAuthorizeUrl`, `exchangeCodeForToken`, `refreshToken`, `syncProgress`) with Keystore AES-GCM token storage in `SecureCredentialStore`.
- **External setup:** Register an app on `https://myanimelist.net/apiconfig` with redirect URI `miro://oauth/mal` and supply the resulting Client ID.

## 6. Rewarded Advertising & Developer Administration

- **Reward accounting:** `ChapterAccessController.kt` enforces configurable policy (default: 10 free unlocks, then +10 per completed rewarded ad), explicit consent, event-ID deduplication, separated entitlement buckets, and graceful fallback when ads are unavailable.
- **External requirements for production launch:**
  - Google AdMob App ID + Rewarded Ad Unit ID + **Server-Side Verification (SSV)** endpoint so client counters are not authoritative.
  - Dedicated backend with **server-side RBAC** for the Developer Administration Panel (the in-app `DeveloperDiagnosticsScreen` is honestly labelled as local read-only diagnostics).
  - Release signing keystore stored in GitHub Secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`).
