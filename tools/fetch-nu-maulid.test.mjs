import assert from "node:assert/strict";
import diba from "../data/nu/maulid-dibai.json" with { type: "json" };
import simthud from "../data/nu/maulid-simthud-duror.json" with { type: "json" };

for (const ds of [diba, simthud]) {
  assert.equal(ds.segment_count, ds.segments.length, `${ds.slug}: segment_count`);
  assert.ok(ds.segments.length > 20, `${ds.slug}: terlalu sedikit segmen`);
  const ids = new Set(ds.segments.map((s) => s.id));
  assert.equal(ids.size, ds.segments.length, `${ds.slug}: id duplikat`);
  const orders = ds.segments.map((s) => s.order);
  assert.deepEqual(orders, [...orders].sort((a, b) => a - b), `${ds.slug}: order tidak urut`);
  for (const s of ds.segments) {
    assert.ok(typeof s.arabic === "string", `${ds.slug}#${s.id}: arabic`);
    assert.ok(!/\\/.test(s.arabic), `${ds.slug}#${s.id}: escape sisa di arabic`);
    assert.ok(typeof s.translate === "string", `${ds.slug}#${s.id}: translate`);
  }
  const arabicChars = ds.segments.reduce((n, s) => n + (s.arabic.match(/[\u0600-\u06FF]/g) || []).length, 0);
  assert.ok(arabicChars > 1000, `${ds.slug}: teks Arab terlalu pendek (${arabicChars})`);
}

assert.ok(diba.segments.some((s) => s.arabic.includes("اللّٰهُمَّ") || s.arabic.length > 100), "diba: teks Arab hilang");
assert.ok(simthud.segments.some((s) => s.arabic.includes("يَا رَبِّ صَلِّ")), "simthud: bait pembuka hilang");
console.log(`ok — diba ${diba.segment_count} segmen, simthud ${simthud.segment_count} segmen`);
