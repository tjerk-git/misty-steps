import { EMAIL, flag } from "./signup.ts";

export const WALK_CONSENT_VERSION = "2026-12-03";

export interface Rsvp {
  email: string;
  name: string;
  guests: number;
  book_club: boolean;
}

export interface Place {
  name: string;
  area: string;
  why: string;
  link: string | null;
  credit: string | null;
}

const LIMITS = { name: 80, placeName: 120, area: 160, why: 1000, link: 300, credit: 80 };

const text = (v: unknown): string => (typeof v === "string" ? v.trim() : "");
const spam = (data: Record<string, unknown>) => typeof data.website === "string" && data.website !== "";

/** Checks what the walk form sent. A filled honeypot ("website") is reported as spam: the caller drops it silently. */
export function parseRsvp(data: Record<string, unknown>): { rsvp: Rsvp } | { spam: true } | { error: string } {
  if (spam(data)) return { spam: true };
  const name = text(data.name);
  if (name === "" || name.length > LIMITS.name) return { error: "name" };
  const email = text(data.email).toLowerCase();
  if (email.length > 254 || !EMAIL.test(email)) return { error: "email" };
  const raw = data.guests;
  const guests = raw === undefined || raw === "" ? 1 : typeof raw === "number" ? raw : typeof raw === "string" && /^\d+$/.test(raw.trim()) ? Number(raw) : NaN;
  if (!Number.isInteger(guests) || guests < 1 || guests > 6) return { error: "guests" };
  if (!flag(data.consent_walk)) return { error: "consent" };
  return { rsvp: { email, name, guests, book_club: flag(data.book_club) } };
}

/** Checks a curious place. Text stays text; only an http(s) link is accepted. */
export function parsePlace(data: Record<string, unknown>): { place: Place } | { spam: true } | { error: string } {
  if (spam(data)) return { spam: true };
  const name = text(data.name);
  if (name === "" || name.length > LIMITS.placeName) return { error: "name" };
  const area = text(data.area);
  if (area === "" || area.length > LIMITS.area) return { error: "area" };
  const why = text(data.why);
  if (why === "" || why.length > LIMITS.why) return { error: "why" };
  const link = text(data.link);
  if (link !== "" && (link.length > LIMITS.link || !/^https?:\/\/\S+$/i.test(link))) return { error: "link" };
  const credit = text(data.credit);
  if (credit.length > LIMITS.credit) return { error: "credit" };
  return { place: { name, area, why, link: link === "" ? null : link, credit: credit === "" ? null : credit } };
}

const WALK_HOST = "misty.potloodgum.com";
const WALK_PATHS = ["/form", "/form.html", "/api/walk", "/api/place"];

/** misty.potloodgum.com carries only the walk form and its two posts; every other host is not limited. */
export function servedOn(hostname: string, pathname: string): boolean {
  return hostname !== WALK_HOST || WALK_PATHS.includes(pathname);
}
