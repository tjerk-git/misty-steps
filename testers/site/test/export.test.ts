import { test } from "node:test";
import assert from "node:assert/strict";
import { authorized, pendingSignups, acknowledge, pendingRsvps, pendingPlaces, acknowledgeRsvps, acknowledgePlaces } from "../src/export.ts";

test("authorized needs the exact bearer token and a token set", () => {
  assert.equal(authorized("Bearer tok", "tok"), true);
  assert.equal(authorized("Bearer wrong", "tok"), false);
  assert.equal(authorized("tok", "tok"), false);
  assert.equal(authorized(null, "tok"), false);
  assert.equal(authorized("Bearer ", ""), false);
  assert.equal(authorized("Bearer tok", undefined), false);
});

function fakeDb(rows: Record<string, unknown>[] = []) {
  const runs: { sql: string; args: unknown[] }[] = [];
  const db = {
    prepare(sql: string) {
      let args: unknown[] = [];
      const stmt = {
        bind(...v: unknown[]) { args = v; return stmt; },
        async run() { runs.push({ sql, args }); return {}; },
        async all() { runs.push({ sql, args }); return { results: rows }; },
      };
      return stmt;
    },
  };
  return { db, runs };
}

test("pendingSignups reads only unsynced rows, oldest first, at most 100, newsletter as a boolean", async () => {
  const { db, runs } = fakeDb([{ email: "a@example.nl", platform: "ios", newsletter: 1, consent_version: "2026-11-18", created_at: "2026-11-18T09:00:00.000Z" }]);
  const items = await pendingSignups(db);
  assert.match(runs[0].sql, /synced_at IS NULL/);
  assert.match(runs[0].sql, /ORDER BY created_at/);
  assert.match(runs[0].sql, /LIMIT 100/);
  assert.deepEqual(items, [{ email: "a@example.nl", platform: "ios", newsletter: true, consent_version: "2026-11-18", signed_up_at: "2026-11-18T09:00:00.000Z" }]);
});

test("acknowledge marks each given address as synced and returns how many", async () => {
  const { db, runs } = fakeDb();
  assert.equal(await acknowledge(db, ["a@example.nl", "b@example.nl"]), 2);
  assert.equal(runs.length, 2);
  assert.match(runs[0].sql, /UPDATE signups SET synced_at = \? WHERE email = \?/);
  assert.equal(runs[1].args[1], "b@example.nl");
});

test("acknowledge ignores anything that is not a short string and caps the list at 100", async () => {
  const { db, runs } = fakeDb();
  const many = Array.from({ length: 150 }, (_, i) => `p${i}@example.nl`);
  assert.equal(await acknowledge(db, [...many, 5 as unknown as string, "x".repeat(300)]), 100);
  assert.equal(runs.length, 100);
});

test("pendingRsvps reads only unsynced rows, oldest first, with book_club as a boolean", async () => {
  const { db, runs } = fakeDb([{ email: "a@example.nl", name: "Ann", guests: 2, book_club: 1, consent_version: "2026-12-03", created_at: "2026-12-04T09:00:00.000Z" }]);
  const items = await pendingRsvps(db);
  assert.match(runs[0].sql, /FROM walk_rsvps WHERE synced_at IS NULL ORDER BY created_at LIMIT 100/);
  assert.deepEqual(items, [{ email: "a@example.nl", name: "Ann", guests: 2, book_club: true, consent_version: "2026-12-03", signed_up_at: "2026-12-04T09:00:00.000Z" }]);
});

test("pendingPlaces carries the row id as id", async () => {
  const { db, runs } = fakeDb([{ id: 7, name: "Blokhuispoort", area: "Centrum", why: "Maze", link: null, credit: "Bo", created_at: "2026-12-04T09:00:00.000Z" }]);
  const items = await pendingPlaces(db);
  assert.match(runs[0].sql, /FROM curious_places WHERE synced_at IS NULL ORDER BY created_at LIMIT 100/);
  assert.deepEqual(items, [{ id: 7, name: "Blokhuispoort", area: "Centrum", why: "Maze", link: null, credit: "Bo", submitted_at: "2026-12-04T09:00:00.000Z" }]);
});

test("acknowledgeRsvps matches the lower-cased address and ignores non-strings", async () => {
  const { db, runs } = fakeDb();
  assert.equal(await acknowledgeRsvps(db, ["a@example.nl", 5, ""]), 1);
  assert.match(runs[0].sql, /UPDATE walk_rsvps SET synced_at = \? WHERE email = \?/);
});

test("acknowledgePlaces takes whole numbers only and caps the list at 100", async () => {
  const { db, runs } = fakeDb();
  const ids = Array.from({ length: 150 }, (_, i) => i + 1);
  assert.equal(await acknowledgePlaces(db, [...ids, "x", 2.5, -3, null]), 100);
  assert.match(runs[0].sql, /UPDATE curious_places SET synced_at = \? WHERE id = \?/);
  assert.equal(runs.length, 100);
});
