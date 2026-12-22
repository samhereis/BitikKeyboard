// Runs the app's real JS transcribers in Node. Cyrillic -> Bitik (Altay, Modern) -> Latin reading.
// Usage: const p = require('./pipeline'); p.toBitik('электрондук'); p.bitikToLatin(bitik)
const fs = require('fs'), path = require('path'), vm = require('vm');
const ASSETS = process.env.ASSETS || path.join(__dirname, '../../BitikKeyboard/app/src/main/assets');
const load = f => fs.readFileSync(path.join(ASSETS, f), 'utf8');

const ctxA = vm.createContext({ console }); ctxA.global = ctxA; ctxA.window = ctxA;
vm.runInContext(load('transcriber_alphabet_modern.js'), ctxA);
const alpha = new ctxA.Transcrptiber_Old();

// Same patch as BitikReadings.forVariant for the Modern (SAMAGAN) keyboard.
let readSrc = load('transcriber_modern.js')
  .replace('new TranscriptionEntry("𐰩", "NÇ", CharacterType.Character),', 'new TranscriptionEntry("𐰩", "U", CharacterType.HardVowel),')
  .replace('new TranscriptionEntry("𐰆", "U", CharacterType.HardVowel, "O"),', 'new TranscriptionEntry("𐰆", "O", CharacterType.HardVowel),');
const ctxR = vm.createContext({ console }); vm.runInContext(readSrc, ctxR);
const reader = vm.runInContext('new CorrentText_Old()', ctxR);

// Mirrors TranscriptionProccessor.processTranscription_alphabet for Altay defaults is applied by the caller if needed.
exports.toBitik = w => alpha.GetTranscription(w).replace(/‬/g, '');
exports.bitikToLatin = b => reader.GetTranscription(b);
exports.bitikToLatinAlt = b => reader.GetTranscription_Alternative(b);
if (require.main === module) for (const w of process.argv.slice(2)) {
  const b = exports.toBitik(w); console.log(w, b, exports.bitikToLatin(b), exports.bitikToLatinAlt(b));
}
