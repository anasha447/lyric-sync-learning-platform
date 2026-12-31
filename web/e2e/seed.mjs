// Seeds one published song into the compose stack for the end-to-end test against the real backend.
//   docker compose --profile app up -d --wait   (from the repo root)
//   node e2e/seed.mjs                           (from web/)
// Idempotent: a song that's already published is reused.
import { execFileSync } from "node:child_process";
import { writeFileSync } from "node:fs";
import { fileURLToPath } from "node:url";

const API = process.env.LYRICSYNC_API_ORIGIN ?? `http://localhost:${process.env.HTTP_PORT ?? "80"}`;
const API_SITE = "http://localhost"; // one of our own pages, as APP_ORIGINS lists them
const REPO_ROOT = fileURLToPath(new URL("../..", import.meta.url));
const OUT = fileURLToPath(new URL("./.seeded-song.json", import.meta.url));
const TITLE = "Das Testlied";
const DURATION_MS = 8_000;

/**
 * A silent MP3 (MPEG-1 Layer III, 128 kbit/s, 44.1 kHz, mono). Every frame is a 4-byte header
 * followed by zeros, and all-zero frame data decodes to silence, so no binary file is needed.
 */
function silentMp3(seconds) {
  const frameBytes = 417; // 144 × 128 000 / 44 100, no padding
  const frames = Math.ceil(seconds / (1152 / 44_100));
  const mp3 = Buffer.alloc(frames * frameBytes);
  for (let i = 0; i < frames; i++) mp3.set([0xff, 0xfb, 0x90, 0xc0], i * frameBytes);
  return mp3;
}

const sql = (query) =>
  execFileSync(
    "docker",
    ["compose", "exec", "-T", "postgres", "psql", "-U", "lyricsync", "-d", "lyricsync", "-tA", "-v", "ON_ERROR_STOP=1", "-c", query],
    { cwd: REPO_ROOT, encoding: "utf8" },
  ).trim();

const json = (body) => ({ method: "POST", headers: { Origin: API_SITE, "Content-Type": "application/json" }, body: JSON.stringify(body) });

/** Uploading needs an admin. This one lives only as long as this script. */
async function adminCookie(email) {
  const login = { email, password: `Linden-${crypto.randomUUID()}-42abcdef` };
  const signUp = await fetch(`${API}/api/auth/signup`, json(login));
  if (signUp.status !== 201) throw new Error(`Signing up failed: ${signUp.status} ${await signUp.text()}`);
  sql(`UPDATE identity.account SET role = 'ADMIN' WHERE email = '${email}'`);
  const signedIn = await fetch(`${API}/api/auth/login`, json(login)); // the role is inside the token, so a new one is needed
  if (!signedIn.ok) throw new Error(`Logging in failed: ${signedIn.status} ${await signedIn.text()}`);
  return signedIn.headers.getSetCookie().find((c) => c.startsWith("access_token=")).split(";")[0];
}

/** The upload goes through RabbitMQ to the nlp-service and back; only an analysed song can be published. */
async function analysed(id, headers) {
  for (let i = 0; i < 60; i++) {
    const { status, failureReason } = await (await fetch(`${API}/api/admin/songs/${id}`, { headers })).json();
    if (status === "READY_FOR_REVIEW") return;
    if (status === "FAILED") throw new Error(`Analysing the test song failed: ${failureReason}`);
    await new Promise((r) => setTimeout(r, 1_000));
  }
  throw new Error("The test song wasn't analysed within a minute; is the nlp service running?");
}

/** This stack has no dictionary, and a song is only published once an admin has looked at such words. */
async function markWordsWithoutMeaning(id, headers) {
  const { lines } = await (await fetch(`${API}/api/admin/songs/${id}/tokens?status=UNMATCHED`, { headers })).json();
  for (const { id: word } of lines.flatMap((line) => line.words)) {
    const marked = await fetch(`${API}/api/admin/tokens/${word}`, {
      method: "PATCH",
      headers: { ...headers, "Content-Type": "application/json" },
      body: JSON.stringify({ withoutEntry: true }),
    });
    if (!marked.ok) throw new Error(`Marking a word failed: ${marked.status} ${await marked.text()}`);
  }
}

let slug = sql(`SELECT slug FROM catalog.song WHERE title = '${TITLE}' AND status = 'PUBLISHED' LIMIT 1`);

if (!slug) {
  const email = `seed-${Date.now()}@example.com`;
  try {
    slug = await seed({ Cookie: await adminCookie(email), Origin: API_SITE });
  } finally {
    sql(`DELETE FROM learning.learner WHERE account_id IN (SELECT id FROM identity.account WHERE email = '${email}')`);
    sql(`DELETE FROM identity.account WHERE email = '${email}'`);
  }
}

async function seed(headers) {
  const form = new FormData();
  form.append("audio", new Blob([silentMp3(DURATION_MS / 1000)], { type: "audio/mpeg" }), "testlied.mp3");
  form.append("lrcText", "[00:00.50]Erste Zeile\n[00:02.00]Zweite Zeile\n[00:04.00]Dritte Zeile\n[00:06.00]Letzte Zeile\n");
  form.append("title", TITLE);
  form.append("artistName", "lyricsync tests");
  form.append("cefrLevel", "A2");
  form.append("licenseType", "own_recording");
  form.append("licenseNote", "Generated silence for the end-to-end test.");
  form.append("durationMs", String(DURATION_MS));

  const response = await fetch(`${API}/api/admin/songs`, { method: "POST", headers, body: form });
  if (response.status !== 201) throw new Error(`Ingesting the test song failed: ${response.status} ${await response.text()}`);
  const song = await response.json();
  await analysed(song.id, headers);
  await markWordsWithoutMeaning(song.id, headers);

  const published = await fetch(`${API}/api/admin/songs/${song.id}/publish`, { method: "POST", headers });
  if (!published.ok) throw new Error(`Publishing the test song failed: ${published.status} ${await published.text()}`);
  return song.slug;
}

writeFileSync(OUT, JSON.stringify({ slug, title: TITLE }, null, 2));
console.log(`Seeded song: ${slug}`);
