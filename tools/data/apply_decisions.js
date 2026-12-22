// Applies decisions.jsonl (exported from WordLabeler) to the word list. Writes cleaned copies to tools/data/out/words_clean/
// and never touches assets/words. Usage: node tools/data/apply_decisions.js path/to/decisions.jsonl
const fs = require('fs'), path = require('path');
const src = process.argv[2]; if (!src) { console.error('usage: node apply_decisions.js decisions.jsonl'); process.exit(1); }
const dec = new Map();
for (const l of fs.readFileSync(src, 'utf8').split('\n').filter(Boolean)) {
  const { word, action } = JSON.parse(l);
  if (action === 'clear') dec.delete(word); else dec.set(word, action);
}
const DIR = path.join(__dirname, '../../BitikKeyboard/app/src/main/assets/words');
const OUT = path.join(__dirname, 'out/words_clean'); fs.mkdirSync(OUT, { recursive: true });
let removed = 0, kept = 0;
for (const f of fs.readdirSync(DIR).filter(f => /^kyw_.*\.txt$/.test(f))) {
  const lines = fs.readFileSync(path.join(DIR, f), 'utf8').split(/\r?\n/);
  const out = lines.filter(l => { const d = dec.get(l.normalize('NFC').trim().toLowerCase()); if (d === 'delete') { removed++; return false; } return true; });
  fs.writeFileSync(path.join(OUT, f), out.join('\n'));
}
for (const v of dec.values()) if (v === 'keep') kept++;
console.log({ decisions: dec.size, removed, markedKeep: kept, output: OUT });
