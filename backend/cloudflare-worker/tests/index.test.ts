import { describe, expect, it, vi } from "vitest";
import worker from "../src/index";

const OWNER_TOKEN = "miro-owner-test-token-with-at-least-32-characters";

function makeDatabase() {
  const batch = vi.fn(async () => []);
  const prepare = vi.fn((sql: string) => {
    let boundValues: unknown[] = [];
    const statement = {
      bind: (...values: unknown[]) => {
        boundValues = values;
        return statement;
      },
      first: async <T,>() => {
        if (sql.includes("FROM users WHERE")) return { value: 4 } as T;
        if (sql.includes("FROM users")) return { value: 20 } as T;
        if (boundValues[0] === "translation_completed") return { value: 101 } as T;
        if (boundValues[0] === "rewarded_ad_completed") return { value: 8 } as T;
        if (boundValues[0] === "crash_reported") return { value: 2 } as T;
        return null;
      },
      all: async <T,>() => {
        if (sql.includes("FROM app_settings")) {
          return {
            results: [
              { key: "min_supported_version", value_json: '"1.2.3"' },
              { key: "maintenance_notice", value_json: '"Scheduled maintenance"' },
            ] as T[],
          };
        }
        if (sql.includes("FROM audit_logs")) {
          return {
            results: [
              {
                id: "audit-1",
                actorId: "owner",
                action: "settings.updated",
                target: "maintenance_notice",
                timestampIso: "2026-12-31T10:00:00.000Z",
              },
            ] as T[],
          };
        }
        return { results: [] as T[] };
      },
      run: async () => ({ success: true }),
    };
    return statement;
  });

  return { db: { prepare, batch }, prepare, batch };
}

function request(path: string, token?: string, init: RequestInit = {}) {
  const headers = new Headers(init.headers);
  if (token) headers.set("Authorization", "Bearer " + token);
  return new Request("https://miro-admin.example" + path, { ...init, headers });
}

describe("MIRO admin Worker", () => {
  it("exposes a minimal public health check", async () => {
    const response = await worker.fetch(request("/health"), {} as never);
    expect(response.status).toBe(200);
    expect(await response.json()).toEqual({ ok: true, service: "miro-admin-api" });
  });

  it("rejects admin requests when the owner token is missing", async () => {
    const response = await worker.fetch(request("/v1/admin/overview"), {} as never);
    expect(response.status).toBe(503);
    expect(await response.json()).toEqual({ error: "admin_auth_not_configured" });
  });

  it("rejects invalid owner credentials", async () => {
    const response = await worker.fetch(
      request("/v1/admin/overview", "not-the-owner-token-at-all-000000000000"),
      { ADMIN_TOKEN: OWNER_TOKEN } as never,
    );
    expect(response.status).toBe(401);
  });

  it("returns real database-backed overview fields in the Android client contract", async () => {
    const { db } = makeDatabase();
    const response = await worker.fetch(
      request("/v1/admin/overview", OWNER_TOKEN),
      { DB: db, ADMIN_TOKEN: OWNER_TOKEN } as never,
    );

    expect(response.status).toBe(200);
    expect(await response.json()).toEqual({
      totalUsers: 20,
      activeUsers24h: 4,
      translationsToday: 101,
      rewardedAdCompletionsToday: 8,
      crashReports24h: 2,
      minSupportedVersion: "1.2.3",
      maintenanceNotice: "Scheduled maintenance",
    });
  });

  it("returns audit records with the exact Android model field names", async () => {
    const { db } = makeDatabase();
    const response = await worker.fetch(
      request("/v1/admin/audit-logs?limit=10", OWNER_TOKEN),
      { DB: db, ADMIN_TOKEN: OWNER_TOKEN } as never,
    );

    expect(response.status).toBe(200);
    expect(await response.json()).toEqual([
      {
        id: "audit-1",
        actorId: "owner",
        action: "settings.updated",
        target: "maintenance_notice",
        timestampIso: "2026-12-31T10:00:00.000Z",
      },
    ]);
  });

  it("validates audit page size instead of accepting unbounded reads", async () => {
    const { db } = makeDatabase();
    const response = await worker.fetch(
      request("/v1/admin/audit-logs?limit=1000", OWNER_TOKEN),
      { DB: db, ADMIN_TOKEN: OWNER_TOKEN } as never,
    );
    expect(response.status).toBe(400);
    expect(await response.json()).toEqual({ error: "invalid_limit" });
  });

  it("does not accept unknown administrative settings", async () => {
    const { db, batch } = makeDatabase();
    const response = await worker.fetch(
      request("/v1/admin/settings", OWNER_TOKEN, {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ makeMeSuperuser: true }),
      }),
      { DB: db, ADMIN_TOKEN: OWNER_TOKEN } as never,
    );

    expect(response.status).toBe(400);
    expect(batch).not.toHaveBeenCalled();
  });
});
