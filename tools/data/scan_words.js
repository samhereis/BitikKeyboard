// Scans the suggestion word list, flags suspicious entries, and writes words_all.tsv (also copied into WordLabeler/Resources)
// Does not modify assets/words. Usage: node tools/data/scan_words.js
const dicts = require('./dicts');
const fs = require('fs'), path = require('path');
const p = require('./pipeline');
const DIR = path.join(__dirname, '../../BitikKeyboard/app/src/main/assets/words');
const OUT = path.join(__dirname, 'out'); fs.mkdirSync(OUT, { recursive: true });

const RU_ENDINGS = /(ция|сия|ение|ание|ость|ский|ская|ское|ские|ться|ются|ает|ого|его|ому|ему|ным|ной|ных|ами|ении|ичес|ивн)$/;
const stats = {}; const rows = []; const seen = new Set(); let total = 0, dup = 0;
// Suspicion rate 0-100. Each signal is an independent probability that the word is bad; they combine as 1 - prod(1 - p),
// so one weak signal stays low (a Kyrgyz word can end in -ого or have a long vowel) and several weak ones add up.
const P = { no_vowel: .90, latin_digit: .95, hard_sign: .55, ru_letter: .45, cluster: .30, too_short: .40, odd_case: .20, punct: .40 };
const STRONG_RU_END = /(ция|сия|ение|ание|ость|ский|ская|ское|ские|ться|ются|ает|ичес|ивн)$/;
function suspicion(lw, flags) {
  let keep = 1;
  for (const g of flags) if (P[g]) keep *= 1 - P[g];
  const t = lw.match(/(.)\1\1/);
  if (t) keep *= 1 - (/[аоуыэөүиеёюя]/.test(t[1]) ? .25 : .60);
  if (flags.includes('ru_ending')) keep *= 1 - (STRONG_RU_END.test(lw) ? .50 : .15);
  return Math.round((1 - keep) * 100);
}
const tr = w => { const b = p.toBitik(w); return [b, p.bitikToLatin(b)]; };
for (const f of fs.readdirSync(DIR).filter(f => /^kyw_.*\.txt$/.test(f)).sort()) {
  for (const raw of fs.readFileSync(path.join(DIR, f), 'utf8').split(/\r?\n/)) {
    const w = raw.normalize('NFC').trim(); if (!w || w.startsWith('#')) continue; total++;
    const lw = w.toLowerCase(); if (seen.has(lw)) { dup++; continue; } seen.add(lw);
    const flags = [];
    if (/[ёщ]/.test(lw)) flags.push('ru_letter');
    if (RU_ENDINGS.test(lw)) flags.push('ru_ending');
    if (/ъ/.test(lw)) flags.push('hard_sign');
    if (/[a-z0-9]/i.test(lw)) flags.push('latin_digit');
    if (/-/.test(lw)) flags.push('dash');
    if (/[' .]/.test(lw)) flags.push('punct');
    if (w !== lw && w !== lw[0].toUpperCase() + lw.slice(1)) flags.push('odd_case');
    else if (w !== lw) flags.push('capitalized');
    if (/[бвгджзклмнпрстфхцчшщ]{4,}/.test(lw)) flags.push('cluster');
    if (/(.)\1\1/.test(lw)) flags.push('repeat3');
    if (lw.length <= 1) flags.push('too_short');
    if (!/[аоуыэөүиеёюя]/.test(lw)) flags.push('no_vowel');
    if (/[аоуы]/.test(lw) && /[эөүие]/.test(lw)) flags.push('mixed_harmony');
    let bitik = '', latin = '';
    try {
      if (flags.includes('latin_digit') || flags.includes('punct')) { /* no transcription */ }
      else if (flags.includes('dash')) {
        const parts = lw.split('-').filter(Boolean).map(tr);
        bitik = parts.map(x => x[0]).join('-'); latin = parts.map(x => x[1]).join('-');
      } else [bitik, latin] = tr(lw);
    } catch (e) { flags.push('error'); }
    for (const g of flags) stats[g] = (stats[g] || 0) + 1;
    rows.push([lw, flags.join(','), bitik, latin, suspicion(lw, flags), dicts.known(lw).join(',')].join('\t'));
  }
}
const body = 'word\tflags\tbitik\tlatin\trate\tknown\n' + rows.join('\n') + '\n';
fs.writeFileSync(path.join(OUT, 'words_all.tsv'), body);
const RES = path.join(__dirname, '../WordLabeler/Resources'); fs.mkdirSync(RES, { recursive: true });
fs.writeFileSync(path.join(RES, 'words_all.tsv'), body);   // bundled into the labeler app (git-ignored)
console.log({ total, unique: rows.length, duplicates: dup, flagCounts: stats });
