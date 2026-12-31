-- MIRO administration database.
-- This schema stores only server-side records. No secrets or admin tokens belong here.

CREATE TABLE IF NOT EXISTS users (
    id TEXT PRIMARY KEY,
    status TEXT NOT NULL DEFAULT 'active'
        CHECK (status IN ('active', 'suspended', 'deleted')),
    created_at TEXT NOT NULL,
    last_seen_at TEXT
);

CREATE INDEX IF NOT EXISTS idx_users_last_seen_at
    ON users(last_seen_at);

CREATE TABLE IF NOT EXISTS events (
    id TEXT PRIMARY KEY,
    event_type TEXT NOT NULL
        CHECK (event_type IN (
            'translation_completed',
            'rewarded_ad_completed',
            'crash_reported'
        )),
    actor_id TEXT,
    target TEXT,
    metadata_json TEXT,
    created_at TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_events_type_created_at
    ON events(event_type, created_at);

CREATE TABLE IF NOT EXISTS audit_logs (
    id TEXT PRIMARY KEY,
    actor_id TEXT NOT NULL,
    action TEXT NOT NULL,
    target TEXT NOT NULL,
    timestamp_iso TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_audit_logs_timestamp
    ON audit_logs(timestamp_iso DESC);

CREATE TABLE IF NOT EXISTS app_settings (
    key TEXT PRIMARY KEY,
    value_json TEXT NOT NULL,
    updated_at TEXT NOT NULL,
    updated_by TEXT NOT NULL
);

INSERT OR IGNORE INTO app_settings (key, value_json, updated_at, updated_by)
VALUES
    ('min_supported_version', '"0.1.0"', '2026-12-31T00:00:00.000Z', 'system'),
    ('maintenance_notice', 'null', '2026-12-31T00:00:00.000Z', 'system');
