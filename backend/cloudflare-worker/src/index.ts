interface D1PreparedStatement {
  bind(...values: unknown[]): D1PreparedStatement;
  first<T = unknown>(): Promise<T | null>;
  all<T = unknown>(): Promise<{ results?: T[] }>;
  run(): Promise<unknown>;
}

interface D1Database {
  prepare(query: string): D1PreparedStatement;
  batch<T = unknown>(statements: D1PreparedStatement[]): Promise<T[]>;
}

interface Env {
  DB?: D1Database;
  ADMIN_TOKEN?: string;
  ENVIRONMENT?: string;
}

interface CountRow { value: number | string; }
interface SettingRow { key: string; value_json: string; }
interface AuditRow {
  id: string;
  actorId: string;
  action: string;
  target: string;
  timestampIso: string;
}

interface AdminSettings {
  minSupportedVersion: string;
  maintenanceNotice: string | null;
}

const DEFAULT_SETTINGS: AdminSettings = {
  minSupportedVersion: "0.1.0",
  maintenanceNotice: null,
};

function json(data: unknown, status = 200): Response {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      "Cache-Control": "no-store",
      "X-Content-Type-Options": "nosniff",
      "Referrer-Policy": "no-referrer",
    },
  });
}

function errorResponse(code: string, status: number): Response {
  return json({ error: code }, status);
}

async function tokenMatches(expected: string, supplied: string): Promise<boolean> {
  if (expected.length < 32 || supplied.length < 32) return false;

  const encoder = new TextEncoder();
  const [expectedDigest, suppliedDigest] = await Promise.all([
    crypto.subtle.digest("SHA-256", encoder.encode(expected)),
    crypto.subtle.digest("SHA-256", encoder.encode(supplied)),
  ]);

  const left = new Uint8Array(expectedDigest);
  const right = new Uint8Array(suppliedDigest);
  let difference = 0;
  for (let index = 0; index < left.length; index += 1) {
    difference |= left[index] ^ right[index];
  }
  return difference === 0;
}

async function isAuthorized(request: Request, env: Env): Promise<boolean> {
  const configuredToken = env.ADMIN_TOKEN;
  if (!configuredToken || configuredToken.length < 32) return false;

  const header = request.headers.get("Authorization") ?? "";
  if (!header.startsWith("Bearer ")) return false;
  return tokenMatches(configuredToken, header.slice(7).trim());
}

function parseSetting<T>(value: string | undefined, fallback: T): T {
  if (value === undefined) return fallback;
  try {
    return JSON.parse(value) as T;
  } catch {
    return fallback;
  }
}

async function loadSettings(db: D1Database): Promise<AdminSettings> {
  const result = await db
    .prepare("SELECT key, value_json FROM app_settings WHERE key IN (?, ?)")
    .bind("min_supported_version", "maintenance_notice")
    .all<SettingRow>();

  const values = new Map((result.results ?? []).map((row) => [row.key, row.value_json]));
  return {
    minSupportedVersion: parseSetting(
      values.get("min_supported_version"),
      DEFAULT_SETTINGS.minSupportedVersion,
    ),
    maintenanceNotice: parseSetting(
      values.get("maintenance_notice"),
      DEFAULT_SETTINGS.maintenanceNotice,
    ),
  };
}

async function count(db: D1Database, query: string, ...values: unknown[]): Promise<number> {
  const row = await db.prepare(query).bind(...values).first<CountRow>();
  return Number(row?.value ?? 0);
}

async function getOverview(db: D1Database): Promise<Response> {
  const now = new Date();
  const dayStart = new Date(
    Date.UTC(now.getUTCFullYear(), now.getUTCMonth(), now.getUTCDate()),
  ).toISOString();
  const last24Hours = new Date(now.getTime() - 24 * 60 * 60 * 1000).toISOString();

  const [
    totalUsers,
    activeUsers24h,
    translationsToday,
    rewardedAdCompletionsToday,
    crashReports24h,
    settings,
  ] = await Promise.all([
    count(db, "SELECT COUNT(*) AS value FROM users"),
    count(db, "SELECT COUNT(*) AS value FROM users WHERE last_seen_at >= ?", last24Hours),
    count(
      db,
      "SELECT COUNT(*) AS value FROM events WHERE event_type = ? AND created_at >= ?",
      "translation_completed",
      dayStart,
    ),
    count(
      db,
      "SELECT COUNT(*) AS value FROM events WHERE event_type = ? AND created_at >= ?",
      "rewarded_ad_completed",
      dayStart,
    ),
    count(
      db,
      "SELECT COUNT(*) AS value FROM events WHERE event_type = ? AND created_at >= ?",
      "crash_reported",
      last24Hours,
    ),
    loadSettings(db),
  ]);

  return json({
    totalUsers,
    activeUsers24h,
    translationsToday,
    rewardedAdCompletionsToday,
    crashReports24h,
    minSupportedVersion: settings.minSupportedVersion,
    maintenanceNotice: settings.maintenanceNotice,
  });
}

async function getAuditLogs(request: Request, db: D1Database): Promise<Response> {
  const rawLimit = new URL(request.url).searchParams.get("limit");
  const parsedLimit = rawLimit === null ? 50 : Number(rawLimit);
  if (!Number.isInteger(parsedLimit) || parsedLimit < 1 || parsedLimit > 100) {
    return errorResponse("invalid_limit", 400);
  }

  const result = await db
    .prepare(
      "SELECT id, actor_id AS actorId, action, target, timestamp_iso AS timestampIso " +
      "FROM audit_logs ORDER BY timestamp_iso DESC LIMIT ?",
    )
    .bind(parsedLimit)
    .all<AuditRow>();

  return json(result.results ?? []);
}

async function updateSettings(request: Request, env: Env): Promise<Response> {
  const db = env.DB;
  if (!db) return errorResponse("database_not_configured", 503);

  const declaredLength = Number(request.headers.get("Content-Length") ?? "0");
  if (declaredLength > 4096) return errorResponse("payload_too_large", 413);

  const rawBody = await request.text();
  if (rawBody.length > 4096) return errorResponse("payload_too_large", 413);

  let body: Record<string, unknown>;
  try {
    const parsed: unknown = JSON.parse(rawBody);
    if (!parsed || typeof parsed !== "object" || Array.isArray(parsed)) {
      return errorResponse("invalid_json_object", 400);
    }
    body = parsed as Record<string, unknown>;
  } catch {
    return errorResponse("invalid_json", 400);
  }

  const allowedKeys = new Set(["minSupportedVersion", "maintenanceNotice"]);
  const keys = Object.keys(body);
  if (keys.length === 0 || keys.some((key) => !allowedKeys.has(key))) {
    return errorResponse("unsupported_or_empty_settings", 400);
  }

  const updates: Array<{ key: string; value: string | null }> = [];

  if (Object.hasOwn(body, "minSupportedVersion")) {
    const version = body.minSupportedVersion;
    if (typeof version !== "string" || !/^\d+\.\d+\.\d+$/.test(version)) {
      return errorResponse("invalid_min_supported_version", 400);
    }
    updates.push({ key: "min_supported_version", value: version });
  }

  if (Object.hasOwn(body, "maintenanceNotice")) {
    const notice = body.maintenanceNotice;
    if (notice !== null && (typeof notice !== "string" || notice.length > 280)) {
      return errorResponse("invalid_maintenance_notice", 400);
    }
    updates.push({ key: "maintenance_notice", value: notice as string | null });
  }

  const now = new Date().toISOString();
  const statements = updates.map(({ key, value }) =>
    db
      .prepare(
        "INSERT INTO app_settings (key, value_json, updated_at, updated_by) " +
        "VALUES (?, ?, ?, 'owner') ON CONFLICT(key) DO UPDATE SET " +
        "value_json = excluded.value_json, updated_at = excluded.updated_at, " +
        "updated_by = excluded.updated_by",
      )
      .bind(key, JSON.stringify(value), now),
  );

  const changedKeys = updates.map((item) => item.key).join(",");
  statements.push(
    db
      .prepare(
        "INSERT INTO audit_logs (id, actor_id, action, target, timestamp_iso) " +
        "VALUES (?, 'owner', 'settings.updated', ?, ?)",
      )
      .bind(crypto.randomUUID(), changedKeys, now),
  );

  await db.batch(statements);
  return json(await loadSettings(db));
}

async function handleRequest(request: Request, env: Env): Promise<Response> {
  const path = new URL(request.url).pathname;

  if (request.method === "GET" && path === "/health") {
    return json({ ok: true, service: "miro-admin-api" });
  }

  if (!path.startsWith("/v1/admin/")) return errorResponse("not_found", 404);

  if (!env.ADMIN_TOKEN || env.ADMIN_TOKEN.length < 32) {
    return errorResponse("admin_auth_not_configured", 503);
  }

  if (!(await isAuthorized(request, env))) return errorResponse("unauthorized", 401);
  if (!env.DB) return errorResponse("database_not_configured", 503);

  if (request.method === "GET" && path === "/v1/admin/overview") {
    return getOverview(env.DB);
  }
  if (request.method === "GET" && path === "/v1/admin/audit-logs") {
    return getAuditLogs(request, env.DB);
  }
  if (request.method === "GET" && path === "/v1/admin/settings") {
    return json(await loadSettings(env.DB));
  }
  if (request.method === "PUT" && path === "/v1/admin/settings") {
    return updateSettings(request, env);
  }

  return errorResponse("not_found", 404);
}

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    try {
      return await handleRequest(request, env);
    } catch {
      // Never expose database details, credentials, or stack traces to API clients.
      return errorResponse("internal_server_error", 500);
    }
  },
};
