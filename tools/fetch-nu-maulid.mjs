// Ambil teks maulid dari quran.nu.or.id (payload RSC Next.js) -> JSON.
// Ponytail: scraper rapuh kalau markup NU berubah; ganti ke endpoint resmi bila tersedia.
// Pakai: node tools/fetch-nu-maulid.mjs [slug...]
import { writeFile, mkdir } from "node:fs/promises";

const BASE = "https://quran.nu.or.id/maulid/";
const slugs = process.argv.slice(2);
if (!slugs.length) slugs.push("maulid-dibai", "maulid-simthud-duror");

// Penting: bangun semua regex dengan string biasa, bukan String.raw (backslash hilang).
const STR = '"((?:[^"\\\\]|\\\\.)*)"';
const esc = (s) => s.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
const RE_ID = new RegExp('"id":([0-9]+),"category_id":([0-9]+),"arabic":' + STR, "g");

function field(json, key) {
  const m = new RegExp('"' + esc(key) + '":' + STR).exec(json);
  return m ? JSON.parse('"' + m[1] + '"') : null;
}
function num(json, key) {
  const m = new RegExp('"' + esc(key) + '":([0-9]+)').exec(json);
  return m ? Number(m[1]) : null;
}

function extract(html) {
  // Satu push = satu record JSON utuh; array "content" tersebar di beberapa push berurutan.
  const text = [...html.matchAll(/self\.__next_f\.push\(\[1,("(?:[^"\\]|\\.)*")\]\)/g)]
    .map((m) => JSON.parse(m[1]))
    .join("")
    .replace(/\\n/g, "");
  const body = text.slice(text.indexOf('"content":['));

  const items = [];
  for (const m of body.matchAll(RE_ID)) {
    const start = m.index;
    const json = body.slice(start, body.indexOf("}", start));
    items.push({
      id: Number(m[1]),
      category_id: Number(m[2]),
      order: num(json, "order"),
      type: num(json, "type"),
      arabic: JSON.parse('"' + m[3] + '"'),
      transliteration: field(json, "transliteration"),
      translate: field(json, "translate"),
    });
  }
  return items;
}

await mkdir("data/nu", { recursive: true });
for (const slug of slugs) {
  const url = BASE + slug;
  const res = await fetch(url);
  if (!res.ok) {
    console.error(`${slug}: HTTP ${res.status}`);
    process.exitCode = 1;
    continue;
  }
  const items = extract(await res.text()).sort((a, b) => (a.order ?? 0) - (b.order ?? 0));
  if (!items.length) {
    console.error(`${slug}: 0 segmen, parser perlu diperbarui`);
    process.exitCode = 1;
    continue;
  }
  const out = {
    schema_version: "1.0.0",
    source: {
      provider: "Quran NU Online",
      url,
      scraped_at: new Date().toISOString(),
      note: "Hak cipta naskah/terjemahan mengikuti ketentuan NU Online; verifikasi izin sebelum distribusi",
    },
    slug,
    segment_count: items.length,
    segments: items,
  };
  await writeFile(`data/nu/${slug}.json`, JSON.stringify(out, null, 2), "utf8");
  console.log(`${slug}: ${items.length} segmen -> data/nu/${slug}.json`);
}
