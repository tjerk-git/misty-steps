import { test } from "node:test";
import assert from "node:assert/strict";
import { parseRsvp, parsePlace, servedOn } from "../src/walk.ts";

const rsvp = { name: " Ann ", email: " Ann@Example.NL ", consent_walk: "on" };
const place = { name: "De Blokhuispoort", area: "Centrum", why: "A prison turned into a maze of studios" };

test("accepts a good RSVP, normalises the email and defaults guests to 1", () => {
  assert.deepEqual(parseRsvp(rsvp), { rsvp: { email: "ann@example.nl", name: "Ann", guests: 1, book_club: false } });
  assert.deepEqual(parseRsvp({ ...rsvp, guests: 3, book_club: "on" }), { rsvp: { email: "ann@example.nl", name: "Ann", guests: 3, book_club: true } });
  assert.deepEqual(parseRsvp({ ...rsvp, guests: "2" }), { rsvp: { email: "ann@example.nl", name: "Ann", guests: 2, book_club: false } });
});

test("guests must be a whole number from 1 to 6", () => {
  for (const guests of [0, 7, 2.5, "abc", -1, null]) assert.deepEqual(parseRsvp({ ...rsvp, guests }), { error: "guests" }, String(guests));
});

test("RSVP needs a name, a good email and consent", () => {
  assert.deepEqual(parseRsvp({ ...rsvp, name: " " }), { error: "name" });
  assert.deepEqual(parseRsvp({ ...rsvp, name: "x".repeat(81) }), { error: "name" });
  assert.deepEqual(parseRsvp({ ...rsvp, email: "nope" }), { error: "email" });
  assert.deepEqual(parseRsvp({ ...rsvp, consent_walk: undefined }), { error: "consent" });
});

test("keeps emoji, accents and markup in the name verbatim", () => {
  const r = parseRsvp({ ...rsvp, name: "Zoë <b>🌿</b>" });
  assert.deepEqual("rsvp" in r && r.rsvp.name, "Zoë <b>🌿</b>");
});

test("a filled honeypot is spam for both parsers", () => {
  assert.deepEqual(parseRsvp({ ...rsvp, website: "x" }), { spam: true });
  assert.deepEqual(parsePlace({ ...place, website: "x" }), { spam: true });
});

test("accepts a good place; link and credit are optional", () => {
  assert.deepEqual(parsePlace(place), { place: { ...place, link: null, credit: null } });
  assert.deepEqual(parsePlace({ ...place, link: "https://x.nl/a", credit: " Bo " }), { place: { ...place, link: "https://x.nl/a", credit: "Bo" } });
  assert.deepEqual(parsePlace({ ...place, link: "  " }), { place: { ...place, link: null, credit: null } });
});

test("refuses links that are not http(s)", () => {
  for (const link of ["javascript:alert(1)", "data:text/html,x", "ftp://x.nl", "x.nl"]) assert.deepEqual(parsePlace({ ...place, link }), { error: "link" }, link);
  assert.deepEqual(parsePlace({ ...place, link: "https://x.nl/" + "a".repeat(300) }), { error: "link" });
});

test("place needs name, area and why within the caps; markup is kept as text", () => {
  assert.deepEqual(parsePlace({ ...place, name: "" }), { error: "name" });
  assert.deepEqual(parsePlace({ ...place, name: "x".repeat(121) }), { error: "name" });
  assert.deepEqual(parsePlace({ ...place, area: "" }), { error: "area" });
  assert.deepEqual(parsePlace({ ...place, area: "x".repeat(161) }), { error: "area" });
  assert.deepEqual(parsePlace({ ...place, why: "" }), { error: "why" });
  assert.deepEqual(parsePlace({ ...place, why: "x".repeat(1001) }), { error: "why" });
  assert.deepEqual(parsePlace({ ...place, credit: "x".repeat(81) }), { error: "credit" });
  const r = parsePlace({ ...place, why: "<script>x</script>" });
  assert.equal("place" in r && r.place.why, "<script>x</script>");
});

test("misty.potloodgum.com serves only the walk form and its two posts", () => {
  for (const path of ["/form", "/form.html", "/api/walk", "/api/place"]) assert.equal(servedOn("misty.potloodgum.com", path), true, path);
  for (const path of ["/", "/index.html", "/api/signup", "/api/pending", "/api/ack", "/demo.mp4", "/form/x"]) assert.equal(servedOn("misty.potloodgum.com", path), false, path);
});

test("any other host is not limited", () => {
  assert.equal(servedOn("testers.potloodgum.com", "/"), true);
  assert.equal(servedOn("localhost", "/api/pending"), true);
});
