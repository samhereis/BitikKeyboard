#!/usr/bin/env python3
"""Fourth tier: chains learned from the REVIEWED vocabulary itself.

For every pair (kept root R, kept word R+c) the chain c is counted once per distinct R and harmony
class of R. An undecided word U = R + c (R kept, len(R) >= --min-root) is proposed when c has
support >= --support among roots of the same harmony class. Evidence is entirely the human-reviewed
kept set; no analyzer needed. The caller applies the typo filter.

usage: kept_family.py decisions.jsonl [--support 8] [--min-root 4] [--explain FILE] > keep.json
"""
import argparse, csv, json, re, sys
from collections import defaultdict
from pathlib import Path
HERE = Path(__file__).resolve().parent
W = re.compile(r"[а-яёңөү]+")
VOW = set("аоуыэеиөүяёю")
HCLASS = {"а":"A","ы":"A","я":"A","о":"O","у":"U","э":"E","е":"E","и":"E","ө":"Ö","ү":"Ü","ё":"O","ю":"U"}
def hkey(w):
    last = next((c for c in reversed(w) if c in HCLASS), "а")
    return (HCLASS[last], w[-1] in VOW)

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("decisions", type=Path)
    ap.add_argument("--support", type=int, default=8); ap.add_argument("--min-root", type=int, default=4)
    ap.add_argument("--precision", type=float, default=0.9); ap.add_argument("--min-chain", type=int, default=1); ap.add_argument("--max-chain", type=int, default=14); ap.add_argument("--explain", type=Path)
    a = ap.parse_args()
    dec = {}
    for l in a.decisions.read_text(encoding="utf-8").splitlines():
        d = json.loads(l)
        if d["action"] == "clear": dec.pop(d["word"], None)
        else: dec[d["word"]] = d["action"]
    kept = {w for w, x in dec.items() if x == "keep" and W.fullmatch(w)}
    words = [r["word"] for r in csv.DictReader((HERE / "Resources/words_all.tsv").open(encoding="utf-8"), delimiter="\t") if W.fullmatch(r["word"])]
    undecided = [w for w in words if w not in dec]
    support = defaultdict(set); dele = defaultdict(int)
    for w in kept:
        for i in range(a.min_root, len(w)):
            p = w[:i]
            if p in kept and a.min_chain <= len(w) - i <= a.max_chain:
                support[(w[i:], hkey(p))].add(p)
    for w, x in dec.items():
        if x != "delete" or not W.fullmatch(w): continue
        for i in range(a.min_root, len(w)):
            p = w[:i]
            if p in kept and a.min_chain <= len(w) - i <= a.max_chain: dele[(w[i:], hkey(p))] += 1
    good = {k for k, v in support.items() if len(v) >= a.support and len(v) / (len(v) + dele[k]) >= a.precision}
    keep, out = [], []
    for u in undecided:
        for i in range(a.min_root, len(u)):
            r, c = u[:i], u[i:]
            if r in kept and len(c) >= a.min_chain and (c, hkey(r)) in good:
                keep.append(u); out.append(f"{u}\t{r}+{c}\t{len(support[(c, hkey(r))])}"); break
    if a.explain: a.explain.write_text("\n".join(out) + "\n", encoding="utf-8")
    json.dump({"keep": keep}, sys.stdout, ensure_ascii=False); print()

main()
