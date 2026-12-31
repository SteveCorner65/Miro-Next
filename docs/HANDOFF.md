# HANDOFF — Miro-Next

- **Repository:** `https://github.com/SteveCorner65/Miro-Next`
- **Stable branch:** `main`
- **Latest stable Android implementation covered:** `0554098bde42a2acbc3068668634531282f4a029`.
- **Documentation synchronization on main:** `5bc86f8`, `32684d4`, and `4550fed`.
- **Verified Android CI run:** [GitHub Actions #11](https://github.com/SteveCorner65/Miro-Next/actions/runs/53018535219) — success.
- **Important test boundary:** Android CI success is not evidence of real-device/emulator testing, production service setup, or complete native inference.

## Implemented and CI-verified Android foundations

- Room DB **v2** with explicit non-destructive `MIGRATION_1_2`.
- Public discovery clients: `MangaDexSourceClient`, `AniListClient`, `JikanAnimeClient`, `KitsuClient`.
- AniList OAuth2 and MyAnimeList OAuth 2.0 PKCE client; credential storage uses Android Keystore AES-GCM.
- Cloud translation client, Arabic quality/context processing, glossary gender hints, reading-order handling, SFX separation and typesetting plans.
- Android `Bitmap`/`Canvas` typesetting pipeline with perimeter-color sampling and RTL text layout. This is a heuristic renderer, not advanced AI inpainting.
- Yakuyomi model manifest/status handling, ABI checks, SHA-256 validation and atomic model download manager. Native NCNN inference is not bundled.
- Extension repository index/security validation and package/update manager. External extension execution remains disabled pending an isolated runtime.
- WorkManager offline chapter downloads, Coil cache, unified manga reader, Media3/ExoPlayer player foundation, and Light Novel SAF import.
- Rewarded chapter accounting, progression (XP/levels/titles/badges), and local diagnostics UI.
- HTTPS Reward SSV client and HTTPS Admin API client; clients do not constitute deployed production backends.
- Three switchable UI profiles (Dartotsu, Yugen, Yorumi), Arabic RTL / English LTR, and SHA-256 SAF backup/restore.

## 2026-12-31 — Cloudflare Admin API foundation (draft PR #1)

- **Branch:** `feature/cloudflare-admin-backend`
- **Draft PR:** https://github.com/SteveCorner65/Miro-Next/pull/1
- **Latest backend commit:** `2e33620a5a35a3ef855790c820db2e3b4af8d795`
- **Worker CI run:** https://github.com/SteveCorner65/Miro-Next/actions/runs/53024564805 — success (TypeScript check and 7 API tests).
- Added a separate Worker project under `backend/cloudflare-worker/`; Android Gradle modules and package IDs were not changed.
- Implemented owner Bearer-token authentication, `GET /health`, `GET /v1/admin/overview`, `GET /v1/admin/audit-logs`, and read/update endpoints for the maintenance notice and minimum supported version.
- Added D1 migration tables for users, aggregate events, audit logs and app settings. Settings updates and audit entries are committed in one D1 batch.
- **Not production-ready yet:** D1 database ID is a placeholder; no Cloudflare deployment or live D1 migration has happened; `ADMIN_TOKEN` is not configured; Android is not yet wired to this API or an owner-token entry flow.
- User registration/activity, translation telemetry, rewarded-ad SSV callbacks, crash ingestion, user moderation, source management and remote feature flags are not implemented. Metrics must remain zero until real data integrations exist.
- The draft PR must not be merged/deployed until the owner creates the free D1 database, its ID is added to `wrangler.jsonc`, the runtime `ADMIN_TOKEN` secret is set, and the remote migration is applied.
- Keep the Cloudflare account on the Free plan. Do not add a payment card or enable paid services. If free limits are exhausted, backend operations may fail; the reader must remain usable.

## Remaining work — do not mark complete prematurely

1. Build and package actual NCNN C++/JNI binaries with Android NDK/CMake for supported ABIs; implement and test real model loading/inference. Verify model licenses and pinned artifacts.
2. Deliver an isolated third-party extension runtime, signature verification, permission enforcement and lifecycle handling.
3. Integrate the live AdMob SDK and deploy/verify production server-side reward callbacks, signature validation and duplicate-event protection.
4. Finish the Developer Admin system: provision the D1 database and Worker secret, deploy and verify the API, connect Android UI securely, then implement and test real user/activity ingestion, user moderation, source management, feature flags and full audit coverage.
5. Perform real-device/emulator testing, including reader, translation, downloads, player, migration/restore and UI flows.
6. Configure release signing securely and validate a release build.
7. Verify real anime streaming providers separately; metadata APIs do not supply licensed playback streams by themselves.

## Continuation rules

- Continue from `main` at the latest stable commit; inspect current code before changing anything.
- Preserve existing package IDs, app identity, working features and migration safety.
- Keep experimental backend work on its own branch until reviewed and externally configured.
- Do not claim external/native systems are production-ready without actual integration and runtime evidence.
- Run tests/builds after code changes, update this handoff and feature matrix, and report exact commit/run/artifact references.
