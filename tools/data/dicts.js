// Dictionary lookups built by build_dicts.js. known(word) -> list of source ids that recognize the word.
const fs = require('fs'), path = require('path');
const rd = f => { try { return new Set(fs.readFileSync(path.join(__dirname, 'out', f), 'utf8').split('\n').filter(Boolean)); } catch { return new Set(); } };
const WIKT = rd('dict_wikt.txt'), STEMS = rd('dict_apertium_stems.txt'), SUF = rd('dict_suffixes.txt');
const chain = r => { if (r === '') return true; for (let l = 1; l <= Math.min(6, r.length); l++) if (SUF.has(r.slice(0, l)) && chain(r.slice(l))) return true; return false; };
// apertium-kir stems are matched with learned suffix chains (the real analyzer needs hfst).
const apertium = w => { for (let l = w.length; l >= 2; l--) if (STEMS.has(w.slice(0, l)) && (l >= 3 || l === w.length) && chain(w.slice(l))) return true; return false; };
const part = w => w.split('-').filter(Boolean);
module.exports = {
  SOURCES: ['wikt', 'apertium'],
  known(w) {
    const parts = part(w), out = [];
    if (parts.length && parts.every(p => WIKT.has(p))) out.push('wikt');
    if (parts.length && parts.every(p => apertium(p))) out.push('apertium');
    return out;
  },
};
