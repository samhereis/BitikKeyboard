// Builds lookup lists from external Kyrgyz dictionaries (kept in out/, never committed).
//  node build_dicts.js <kaikki_kyrgyz.jsonl> <apertium-kir.kir.lexc>
const fs = require('fs'), path = require('path');
const [, , KAIKKI, LEXC] = process.argv;
const OUT = path.join(__dirname, 'out');
fs.mkdirSync(OUT, { recursive: true });
const cyr = /^[а-яёүөңһ]+(-[а-яёүөңһ]+)*$/;

// Source 1: Wiktionary (via kaikki.org): lemmas + every listed inflected form.
const wikt = new Set(), sufCount = new Map();
for (const line of fs.readFileSync(KAIKKI, 'utf8').split('\n')) {
  if (!line) continue;
  const d = JSON.parse(line);
  const lem = (d.word || '').toLowerCase();
  for (const f of d.forms || []) {   // learn suffixes: form = lemma-stem + suffix
    const fw = (f.form || '').toLowerCase();
    let i = 0; while (i < lem.length && i < fw.length && lem[i] === fw[i]) i++;
    if (i >= 2 && cyr.test(fw) && fw.length > i && fw.length - i <= 8) { const x = fw.slice(i); sufCount.set(x, (sufCount.get(x) || 0) + 1); }
  }
  for (const w of [d.word, ...(d.forms || []).map(f => f.form)]) {
    const lw = (w || '').toLowerCase().trim();
    if (cyr.test(lw)) wikt.add(lw);
  }
}
fs.writeFileSync(path.join(OUT, 'dict_wikt.txt'), [...wikt].sort().join('\n') + '\n');

// Suffixes seen at least twice; a chain of these after an apertium stem counts as a morphological match.
const sufs = [...sufCount].filter(([x, n]) => n >= 3 && x.length <= 6).map(([x]) => x).sort();
fs.writeFileSync(path.join(OUT, 'dict_suffixes.txt'), sufs.join('\n') + '\n');

// Source 2: apertium-kir stems (surface side of "surface:lemma LEXICON ;" lines).
const stems = new Set();
for (const raw of fs.readFileSync(LEXC, 'utf8').split('\n')) {
  const m = raw.match(/^\s*([^\s:!;<>%]+)(?::[^\s]*)?\s+[A-Z0-9_-]+\s*;/);
  if (!m) continue;
  const s = m[1].toLowerCase();
  if (cyr.test(s) && s.length >= 2) stems.add(s);
}
fs.writeFileSync(path.join(OUT, 'dict_apertium_stems.txt'), [...stems].sort().join('\n') + '\n');
console.log('suffixes:', sufs.length, ' wiktionary forms:', wikt.size, ' apertium stems:', stems.size);
