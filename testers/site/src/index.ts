import { acknowledge, acknowledgePlaces, acknowledgeRsvps, authorized, pendingPlaces, pendingRsvps, pendingSignups, type Db } from "./export.ts";
import { CONSENT_VERSION, parseSignup } from "./signup.ts";
import { WALK_CONSENT_VERSION, parsePlace, parseRsvp, servedOn } from "./walk.ts";

interface Env {
  DB: Db;
  ASSETS: { fetch(request: Request): Promise<Response> };
  /** The secret Todododo sends as a bearer token to read and confirm sign-ups. */
  TESTERS_EXPORT_TOKEN?: string;
}

const MAX_BODY = 2000;
const MAX_WALK_BODY = 4000;
const json = (body: unknown, status = 200) =>
  new Response(JSON.stringify(body), { status, headers: { "content-type": "application/json", "cache-control": "no-store" } });

async function readJson(request: Request): Promise<Record<string, unknown> | null> {
  const text = await request.text();
  if (text.length > MAX_BODY * 10) return null;
  try {
    const data = JSON.parse(text);
    return data && typeof data === "object" ? data : null;
  } catch {
    return null;
  }
}

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const { pathname, hostname } = new URL(request.url);
    // misty.potloodgum.com only carries the walk form; the tester page lives on testers.potloodgum.com.
    if (!servedOn(hostname, pathname)) return new Response(null, { status: 404 });
    if (pathname === "/api/walk" || pathname === "/api/place") return answer(request, env, pathname);
    if (pathname === "/api/pending" || pathname === "/api/ack") return pull(request, env, pathname);
    if (pathname !== "/api/signup") return env.ASSETS.fetch(request);
    if (request.method !== "POST") return new Response(null, { status: 405, headers: { Allow: "POST" } });

    const text = await request.text();
    if (text.length > MAX_BODY) return json({ error: "too_large" }, 413);
    let data: Record<string, unknown>;
    try {
      data = JSON.parse(text);
    } catch {
      return json({ error: "bad_request" }, 400);
    }
    const result = parseSignup(data);
    if ("spam" in result) return json({ ok: true });
    if ("error" in result) return json({ error: result.error }, 400);

    const s = result.signup;
    // Signing up again with the same address updates the choices (and queues it for Todododo again); the answer never reveals whether it was new.
    await env.DB.prepare(
      `INSERT INTO signups (email, platform, newsletter, consent_version, created_at) VALUES (?, ?, ?, ?, ?)
       ON CONFLICT(email) DO UPDATE SET platform = excluded.platform, newsletter = excluded.newsletter, consent_version = excluded.consent_version, synced_at = NULL`,
    )
      .bind(s.email, s.platform, s.newsletter ? 1 : 0, CONSENT_VERSION, new Date().toISOString())
      .run();
    return json({ ok: true });
  },
};

/** The walk form's two POST routes: an RSVP (upsert by email) and a curious place. A filled honeypot is answered ok and dropped. */
async function answer(request: Request, env: Env, pathname: string): Promise<Response> {
  if (request.method !== "POST") return new Response(null, { status: 405, headers: { Allow: "POST" } });
  const text = await request.text();
  if (text.length > MAX_WALK_BODY) return json({ error: "too_large" }, 413);
  let data: Record<string, unknown>;
  try {
    const parsed = JSON.parse(text);
    if (!parsed || typeof parsed !== "object" || Array.isArray(parsed)) return json({ error: "bad_request" }, 400);
    data = parsed;
  } catch {
    return json({ error: "bad_request" }, 400);
  }
  const now = new Date().toISOString();
  if (pathname === "/api/walk") {
    const result = parseRsvp(data);
    if ("spam" in result) return json({ ok: true });
    if ("error" in result) return json({ error: result.error }, 400);
    const r = result.rsvp;
    await env.DB.prepare(
      `INSERT INTO walk_rsvps (email, name, guests, book_club, consent_version, created_at) VALUES (?, ?, ?, ?, ?, ?)
       ON CONFLICT(email) DO UPDATE SET name = excluded.name, guests = excluded.guests, book_club = excluded.book_club, consent_version = excluded.consent_version, synced_at = NULL`,
    )
      .bind(r.email, r.name, r.guests, r.book_club ? 1 : 0, WALK_CONSENT_VERSION, now)
      .run();
    return json({ ok: true });
  }
  const result = parsePlace(data);
  if ("spam" in result) return json({ ok: true });
  if ("error" in result) return json({ error: result.error }, 400);
  const p = result.place;
  await env.DB.prepare("INSERT INTO curious_places (name, area, why, link, credit, created_at) VALUES (?, ?, ?, ?, ?, ?)")
    .bind(p.name, p.area, p.why, p.link, p.credit, now)
    .run();
  return json({ ok: true });
}

/** The two routes Todododo calls. Without the right bearer token they do not exist (404). */
async function pull(request: Request, env: Env, pathname: string): Promise<Response> {
  if (!authorized(request.headers.get("authorization"), env.TESTERS_EXPORT_TOKEN)) return new Response(null, { status: 404 });
  if (pathname === "/api/pending") {
    if (request.method !== "GET") return new Response(null, { status: 405, headers: { Allow: "GET" } });
    return json({ items: await pendingSignups(env.DB), rsvps: await pendingRsvps(env.DB), places: await pendingPlaces(env.DB) });
  }
  if (request.method !== "POST") return new Response(null, { status: 405, headers: { Allow: "POST" } });
  const body = await readJson(request);
  const list = (v: unknown): unknown[] | null => (v === undefined ? [] : Array.isArray(v) ? v : null);
  const emails = body && list(body.emails);
  const rsvpEmails = body && list(body.rsvp_emails);
  const placeIds = body && list(body.place_ids);
  if (!body || !emails || !rsvpEmails || !placeIds || (body.emails === undefined && body.rsvp_emails === undefined && body.place_ids === undefined)) {
    return json({ error: "bad_request" }, 400);
  }
  const acknowledged = await acknowledge(env.DB, emails);
  await acknowledgeRsvps(env.DB, rsvpEmails);
  await acknowledgePlaces(env.DB, placeIds);
  return json({ ok: true, acknowledged });
}
