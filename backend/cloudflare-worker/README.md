# MIRO Cloudflare Admin API

This is a separate backend project inside the Android repository. Cloudflare Workers Builds must use this directory as its **Root directory**:

\`backend/cloudflare-worker\`

## Current scope

Implemented in this first backend milestone:

- Public \`GET /health\` endpoint.
- Owner-only Bearer-token authentication. The token is a Cloudflare runtime secret and must never be committed to Git or embedded in the APK.
- \`GET /v1/admin/overview\`, matching the existing Android \`AdminOverviewMetrics\` model.
- \`GET /v1/admin/audit-logs?limit=50\`, matching the existing Android \`AdminAuditEntry\` model.
- \`GET /v1/admin/settings\` and validated \`PUT /v1/admin/settings\` for the minimum supported version and maintenance notice.
- D1 schema for users, aggregate events, audit records, and app settings.
- Audit persistence for settings changes.
- Bounded audit pagination, input validation, non-cacheable API responses, and generic server errors.
- Unit tests for authentication and the Android API response contracts.

## Important honest boundaries

This is the secure API foundation, **not yet the complete in-app administration experience**.

- The Android diagnostics screen is still local/read-only; the app has not yet been wired to this API or given a secure owner-token entry flow.
- User registration/activity, translation events, rewarded-ad callbacks, and crash reporting are not yet sending records to this database. Until those integrations exist, the corresponding dashboard counters will correctly remain zero rather than inventing statistics.
- User suspension/deletion, moderation, source management, remote feature flags, and reward/AdMob SSV administration are not implemented in this milestone.
- The single owner credential is configured as a Cloudflare secret. There is no public admin registration or self-service role escalation.

Do not describe these remaining functions as complete until their Android integration, server validation, tests, and real deployment are verified.

## Local verification

From this directory:

\`\`\`sh
npm install
npm run build
\`\`\`

Apply the migration locally:

\`\`\`sh
npm run db:migrate:local
\`\`\`

## Cloudflare setup — free tier only

Do not deploy until all prerequisites below are satisfied.

1. Keep the Cloudflare account on the **Workers Free** plan. Do not add a payment card, start a paid plan, or enable any paid product.
2. Create one D1 database named \`miro-admin\` using the free allowance.
3. Replace \`REPLACE_AFTER_CREATING_D1\` in \`wrangler.jsonc\` with the database ID Cloudflare displays. Never put an API token or admin secret in this file.
4. Configure the runtime secret \`ADMIN_TOKEN\` in the Worker settings. Use a long, randomly generated value of at least 32 characters. Do not send it in chat, put it in GitHub, or commit it to this repository.
5. Apply the remote D1 migration with \`npm run db:migrate:remote\`.
6. Verify \`GET /health\`, then verify the authenticated endpoints using the owner token stored privately.
7. Only after the D1 ID and runtime secret are configured should the production branch be connected to automatic deployment.

### Workers Builds settings

- Root directory: \`backend/cloudflare-worker\`
- Build command: \`npm run build\`
- Deploy command: \`npm run deploy\`
- Preview command: \`npm run preview\`
- Enable Preview Builds: leave disabled for the initial production setup.
- Protect with Cloudflare Access: leave disabled for this API. Native Android requests use the server-side Bearer-token check; an Access login wall would block the app.

Do not point the Worker at the repository root. The root contains the Android Gradle project, not a Cloudflare Worker.

## Free-tier guardrails

Cloudflare's published free allowances are limited, not unlimited. At the time this setup was written, Workers Free includes 100,000 requests/day and a 10 ms CPU limit per invocation. D1 Free includes 5 million rows read/day, 100,000 rows written/day, and 5 GB total stored data. Free limits can cause operations to fail when exceeded; they are not a promise of unlimited service.

If Cloudflare asks to upgrade, add a card, or enable billing to continue, stop and do not accept. MIRO's backend must remain optional: if the free allowance is exhausted or the backend is unavailable, the reader itself must continue to work.

Official references:

- https://developers.cloudflare.com/workers/platform/pricing/
- https://developers.cloudflare.com/workers/platform/limits/
- https://developers.cloudflare.com/workers/ci-cd/builds/configuration/
- https://developers.cloudflare.com/d1/platform/pricing/
