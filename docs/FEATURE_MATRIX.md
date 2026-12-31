# Feature Matrix — Miro-Next

Status legend: `NOT STARTED` · `IN PROGRESS` · `IMPLEMENTED` · `BUILD VERIFIED` · `TEST VERIFIED` · `BLOCKED`

| Feature | Status | Notes |
| --- | --- | --- |
| Multi-module Android project (`stable` + `preview` IDs) | BUILD VERIFIED | Android CI run `53018535219` succeeded on `0554098`; Preview & Stable Debug APKs and checksum artifact uploaded. |
| Three switchable UI profiles (Dartotsu, Yugen, Yorumi) | BUILD VERIFIED | Distinct layouts & themes sharing Room DB v2, reader, player & downloads. |
| Arabic RTL + English LTR localization | BUILD VERIFIED | Instant toggle + XML resources (`values/` & `values-en/`). |
| Room database v2 (`:core:database` + KSP + `MIGRATION_1_2`) | BUILD VERIFIED | Explicit non-destructive migration adding `translation_cache`, `character_glossary`, `reward_events`. |
| MangaDex API v5 source | TEST VERIFIED | Search, covers, AR/EN chapters, @Home pages and offline loading. |
| AniList GraphQL discovery + OAuth2 sync | TEST VERIFIED | Public Anime/Manga discovery and optional Keystore-backed sync. |
| Jikan v4 metadata | TEST VERIFIED | Anime, Light Novel and episode metadata; does not fabricate stream URLs. |
| Kitsu public JSON:API discovery | TEST VERIFIED | Anime & Manga metadata. |
| MyAnimeList OAuth 2.0 PKCE client | TEST VERIFIED | Keystore token storage; requires user-registered MAL Client ID. |
| WorkManager offline chapter downloader | BUILD VERIFIED | Atomic `.part` to final file, Room tracking and offline loading. |
| Bounded Coil image cache | BUILD VERIFIED | 25% RAM cache + 120 MB disk cache. |
| Unified Manga/Manhwa/Webtoon Reader | BUILD VERIFIED | Live + offline loading, RTL/LTR, modes, spacing, progress and download trigger. |
| Unified Anime Player with Media3/ExoPlayer | BUILD VERIFIED | HLS/MP4 playback foundation; actual provider availability remains separate. |
| Light Novel prose reader | BUILD VERIFIED | SAF `.txt`/`.md` import, AR RTL / EN LTR and reading preferences. |
| Cloud LLM translation client | TEST VERIFIED | HTTPS client, Android Keystore AES-GCM storage, explicit consent gate. |
| Arabic translation quality/context processor | TEST VERIFIED | Reading order, context windows, glossary gender hints, SFX separation and typesetting plans. |
| Android Bitmap/Canvas manga typesetting renderer | BUILD VERIFIED | Heuristic bubble fill and RTL text fitting; not advanced AI inpainting; needs device/image testing. |
| Yakuyomi local model manager | TEST VERIFIED | Manifest, ABI/SHA-256 checks and atomic download; actual model licenses and inference remain unverified. |
| Yakuyomi JNI bridge contract | BUILD VERIFIED | Optional native library contract only; NCNN library is not bundled. |
| HTTPS extension repo validator | TEST VERIFIED | Blocks unsafe URLs/paths and unverified in-process execution. |
| Extension package/update manager | TEST VERIFIED | Version and compatibility reporting; no isolated third-party runtime. |
| Free chapter allowance & rewarded-ad accounting | TEST VERIFIED | Client-side accounting only; not a live AdMob integration. |
| Reward SSV HTTPS client | TEST VERIFIED | Client only; no live AdMob SDK or production callback signature verification. |
| User progression system | TEST VERIFIED | XP, levels, AR/EN titles, badges and anti-farming deduplication. |
| Developer Diagnostics screen | BUILD VERIFIED | Local read-only diagnostics; not a production admin console. |
| Developer Admin API client | TEST VERIFIED | HTTPS-only overview/audit client requiring server-issued Bearer token. |
| Cloudflare Worker Admin API foundation | TEST VERIFIED | Draft PR #1; owner auth, overview, audit logs, settings, D1 schema and tests. CI run `53024564805` passed. Not deployed; D1 ID is placeholder; Android is not wired to it. |
| D1 admin schema | IMPLEMENTED | Users, aggregate events, audit logs and app settings migration included in draft PR #1; remote migration not yet applied. |
| Production Developer Admin system | IN PROGRESS | Backend foundation exists on draft branch. Deployment, secret provisioning, Android secure integration, telemetry ingestion, moderation, source controls and feature flags remain. |
| Cross-source identity matching & anti-overwrite merge | TEST VERIFIED | `MiroCoreDataTest` passing in Android CI. |
| Local SHA-256 backup & restore via Android SAF | BUILD VERIFIED | Create/OpenDocument wired in Android; SHA-256 unit-tested. |
| Native Yakuyomi NCNN binaries & weights | NOT STARTED | Requires Android NDK/CMake, real JNI implementation, license review and pinned model artifacts. |
| Sandboxed external APK/JS extension runtime | NOT STARTED | Requires isolated process/JS engine, signature verification and runtime permissions. |
| Real-device / emulator runtime testing | NOT STARTED | CI verifies JVM tests and APK compilation only. |
| Live AdMob SDK + production SSV backend | NOT STARTED | Requires SDK setup, consent configuration and server-side callback verification/de-duplication. |
| Release signing | BLOCKED | Requires production signing configuration/secrets and release validation. |
| Android GitHub Actions CI | BUILD VERIFIED | Run `53018535219` passed on `main`. |
| Cloudflare Worker CI | TEST VERIFIED | Run `53024564805` passed TypeScript check and Worker tests on `feature/cloudflare-admin-backend`. |
