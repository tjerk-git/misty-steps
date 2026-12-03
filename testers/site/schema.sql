-- Tester sign-ups. The email is what the person gave; consent is stored as proof (what was agreed, when).
CREATE TABLE IF NOT EXISTS signups (
  email TEXT PRIMARY KEY,
  platform TEXT NOT NULL,
  newsletter INTEGER NOT NULL,
  consent_version TEXT NOT NULL,
  created_at TEXT NOT NULL,
  invited_at TEXT,
  synced_at TEXT -- set once Todododo has pulled and confirmed the row
);

-- The walk of 7 January 2027 (misty.potloodgum.com/form): RSVPs by email, and curious places people share.
CREATE TABLE IF NOT EXISTS walk_rsvps (
  email TEXT PRIMARY KEY,
  name TEXT NOT NULL,
  guests INTEGER NOT NULL,
  book_club INTEGER NOT NULL,
  consent_version TEXT NOT NULL,
  created_at TEXT NOT NULL,
  synced_at TEXT -- set once Todododo has pulled and confirmed the row
);
CREATE TABLE IF NOT EXISTS curious_places (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  name TEXT NOT NULL,
  area TEXT NOT NULL,
  why TEXT NOT NULL,
  link TEXT,
  credit TEXT,
  created_at TEXT NOT NULL,
  synced_at TEXT
);
