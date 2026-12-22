#!/usr/bin/env python3
"""Split the still-undecided words into review groups (writes files, decides nothing).

Naive-Bayes character n-gram model: class KEEP = words already kept, class OUT = words already deleted.
LLR = mean over n-grams of log P(g|OUT) - log P(g|KEEP); high = looks like what was deleted
(Russian / foreign / typo shapes), low = looks like what was kept.
usage: split_remainder.py --decisions LOG --out DIR [--selftest]
"""
import argparse, csv, json, math, random, re, sys
from collections import Counter
from pathlib import Path

W = re.compile(r"[а-яёңөү]+")
def grams(w):
    s = "^" + w + "$"
    for n in (2, 3, 4, 5):
        for i in range(len(s) - n + 1):
            yield s[i:i+n]

class NB:
    def __init__(self, keep, out):
        self.k = Counter(g for w in keep for g in grams(w)); self.o = Counter(g for w in out for g in grams(w))
        self.kt = sum(self.k.values()); self.ot = sum(self.o.values()); self.v = len(set(self.k) | set(self.o))
    def llr(self, w):
        gs = list(grams(w)); s = 0.0
        for g in gs:
            s += math.log((self.o[g] + .5) / (self.ot + .5 * self.v)) - math.log((self.k[g] + .5) / (self.kt + .5 * self.v))
        return s / len(gs)

CASE = r"(?:дун|дин|дын|дүн|тун|тин|тын|түн|ду|ди|ды|ны|ни|ну|нү|га|ге|го|гө|ка|ке|ко|кө|да|де|до|дө|та|те|то|дан|ден|дон|дөн|тан|тен|ток|дор|дер|дөр|лар|лер|лор|лөр)?"
SURNAME = re.compile(r"^.{2,}?(?:ов|ова|ев|ева|овдун|евдин|ин|ина|овдор|евдер|ович|евич|овна|евна)" + CASE + r"$")
NAMEKY = re.compile(r"(?:уулу|кызы|тегин|уулунун|кызынын)$")

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--decisions", type=Path, required=True); ap.add_argument("--out", type=Path, required=True)
    ap.add_argument("--words", type=Path, default=Path(__file__).resolve().parent / "Resources/words_all.tsv")
    ap.add_argument("--selftest", action="store_true")
    a = ap.parse_args()
    dec = {}
    for l in a.decisions.read_text(encoding="utf-8").splitlines():
        d = json.loads(l); dec[d["word"]] = d["action"]
    rows = list(csv.DictReader(a.words.open(encoding="utf-8"), delimiter="\t"))
    keep = [r["word"] for r in rows if dec.get(r["word"]) == "keep" and W.fullmatch(r["word"])]
    out = [r["word"] for r in rows if dec.get(r["word"]) == "delete" and W.fullmatch(r["word"])]
    if a.selftest:
        random.seed(1); random.shuffle(keep); random.shuffle(out)
        kt, ot = keep[len(keep)//10:], out[len(out)//10:]; kh, oh = keep[:len(keep)//10][:5000], out[:len(out)//10]
        m = NB(kt, ot); ks = sorted(m.llr(w) for w in kh)
        for th in (0, 0.3, 0.6, 1.0):
            print(f"threshold {th}: held-out OUT flagged {sum(m.llr(w) > th for w in oh)/len(oh):.1%}, held-out KEEP flagged {sum(m.llr(w) > th for w in kh)/len(kh):.1%}")
        return
    m = NB(keep, out)
    groups = {k: [] for k in ("1_russian_or_foreign", "2_surnames_patronymics", "3_kyrgyz_name_patterns", "4_typo_or_odd_shape", "5_looks_kyrgyz_manual")}
    for r in rows:
        w = r["word"]
        if dec.get(w) in ("keep", "delete") or not W.fullmatch(w): continue
        s = m.llr(w); f = r["flags"]
        if NAMEKY.search(w): g = "3_kyrgyz_name_patterns"
        elif SURNAME.match(w) and s > -0.2: g = "2_surnames_patronymics"
        elif "ru_letter" in f or "ru_ending" in f or re.search("[ёщъ]", w) or s > 0.6: g = "1_russian_or_foreign"
        elif s > 0.15: g = "4_typo_or_odd_shape"
        else: g = "5_looks_kyrgyz_manual"
        groups[g].append((w, round(s, 2), r["rate"]))
    a.out.mkdir(parents=True, exist_ok=True)
    for g, items in groups.items():
        items.sort(key=lambda x: (-float(x[2] or 0), x[0]))
        (a.out / f"{g}.tsv").write_text("word\tscore\trate\n" + "".join(f"{w}\t{s}\t{r}\n" for w, s, r in items), encoding="utf-8")
        print(g, len(items), file=sys.stderr)

if __name__ == "__main__":
    main()
