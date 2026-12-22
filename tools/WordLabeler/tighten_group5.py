#!/usr/bin/env python3
"""Tighten split group 5: drop suspicious / typo-shaped words, write the survivors as a keep batch.

Dropped when: the app's suspicion rate > 0; or one confusable-letter substitution (н<->ң, у<->ү,
о<->ө, ы<->и, э<->е) or one adjacent transposition gives an already-kept word; or a doubled-consonant
+ т cluster pattern typical of typos (ссттт).  usage: tighten_group5.py --decisions LOG --group5 TSV --out JSON
"""
import argparse, csv, json, re
from pathlib import Path
CONF = {"у": "ү", "ү": "у", "о": "ө", "ө": "о", "н": "ң", "ң": "н", "и": "ы", "ы": "и", "э": "е", "е": "э"}
def neighbors(w):
    for i, ch in enumerate(w):
        if ch in CONF: yield w[:i] + CONF[ch] + w[i+1:]
        if i + 1 < len(w) and w[i] != w[i+1]: yield w[:i] + w[i+1] + w[i] + w[i+2:]
def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--decisions", type=Path, required=True); ap.add_argument("--group5", type=Path, required=True)
    ap.add_argument("--out", type=Path, required=True); ap.add_argument("--dropped", type=Path)
    a = ap.parse_args()
    kept = set()
    for l in a.decisions.read_text(encoding="utf-8").splitlines():
        d = json.loads(l)
        if d["action"] == "keep": kept.add(d["word"])
    keep, drop = [], []
    for r in csv.DictReader(a.group5.open(encoding="utf-8"), delimiter="\t"):
        w = r["word"]
        why = None
        if float(r["rate"] or 0) > 0: why = "suspicion rate"
        elif any(n in kept for n in neighbors(w)): why = "one confusable/transposition edit from a kept word"
        elif re.search(r"[бвгджзклмнпрстфхцчшщ]{2}т(?:а|ы|ы|т|ү)", w) and re.search(r"([бвгджзклмнпрстфхцчшщ])\1т", w): why = "doubled consonant + т"
        (drop if why else keep).append((w, why))
    a.out.write_text(json.dumps({"keep": [w for w, _ in keep]}, ensure_ascii=False), encoding="utf-8")
    if a.dropped: a.dropped.write_text("word\twhy\n" + "".join(f"{w}\t{y}\n" for w, y in drop), encoding="utf-8")
    print(len(keep), "keep", len(drop), "dropped")
main()
