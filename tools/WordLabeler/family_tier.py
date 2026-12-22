#!/usr/bin/env python3
"""Third-tier root-and-affix check: a stem is approved by its FAMILY.

A stem S (>= 4 letters) is approved when at least K different remainders R in the corpus
(non-deleted words) satisfy: S+R is in the corpus, R is a suffix chain learned from the analyzer
(seen on >= MINSUP distinct approved lemmas), and the analyzer reads MODEL+R as an unambiguous
ordinary word for MODELS real lemmas that end in the same last two letters as S (POS-matched).
Typos and garbled words almost never form such families; real roots do.
Every undecided S+R that passes the same check is then proposed as keep.

usage: family_tier.py --decisions LOG --analyzer kir.automorf.hfst -k 4 --explain FILE > keep.json
"""
import argparse, csv, json, re, sys
from collections import defaultdict, Counter
from pathlib import Path
import hfst
from review_evidence import ORDINARY_POS, AMBIGUOUS_TAG

W = re.compile(r"[а-яёңөү]+")

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--decisions", type=Path, required=True)
    ap.add_argument("--analyzer", type=Path, required=True)
    ap.add_argument("--words", type=Path, default=Path(__file__).resolve().parent / "Resources/words_all.tsv")
    ap.add_argument("-k", type=int, default=4)
    ap.add_argument("--models", type=int, default=3)
    ap.add_argument("--minsup", type=int, default=15)
    ap.add_argument("--min-stem", type=int, default=4)
    ap.add_argument("--explain", type=Path)
    a = ap.parse_args()
    an = hfst.HfstInputStream(str(a.analyzer)).read()
    dec = {}
    for l in a.decisions.read_text(encoding="utf-8").splitlines():
        d = json.loads(l); dec[d["word"]] = d["action"]
    rows = [r["word"] for r in csv.DictReader(a.words.open(encoding="utf-8"), delimiter="\t") if W.fullmatch(r["word"])]
    models, sup = defaultdict(list), defaultdict(set)
    for w in rows:
        if dec.get(w) != "keep": continue
        rd = [x for x, _ in an.lookup(w)]
        if not rd or any(AMBIGUOUS_TAG.search(x) for x in rd): continue
        pos = "n" if f"{w}<n><nom>" in rd else "adj" if f"{w}<adj>" in rd else \
              "v" if any(f"{w}<v><{v}><imp><p2><sg>" in rd for v in ("iv", "tv")) else None
        if pos and len(w) >= 3: models[(w[-2:], pos)].append(w)
        for x in rd:
            lem = x.split("<")[0]
            if len(lem) >= 3 and w.startswith(lem) and len(w) > len(lem): sup[w[len(lem):]].add(lem)
    for k in models: models[k].sort(key=lambda m: (-len(m), m))
    suffixes = {r for r, ls in sup.items() if len(ls) >= a.minsup and len(r) >= 2}
    print(f"suffix chains {len(suffixes)}, model groups {len(models)}", file=sys.stderr)
    cache = {}
    def reads(model, rem):
        key = (model, rem)
        if key not in cache:
            rd = [x for x, _ in an.lookup(model + rem)]
            cache[key] = bool(rd) and not any(AMBIGUOUS_TAG.search(x) for x in rd) and \
                any(x.startswith(model + "<") and ORDINARY_POS.match(x) for x in rd)
        return cache[key]
    def ok(stem, rem):
        for pos in ("n", "v"):
            ms = [m for m in models.get((stem[-2:], pos), ()) if m != stem][: a.models]
            if len(ms) >= a.models and all(reads(m, rem) for m in ms): return pos
        return None
    alive = {w for w in rows if dec.get(w) != "delete"}
    fam = defaultdict(set)
    for w in alive:
        for i in range(a.min_stem, len(w) - 1):
            if w[i:] in suffixes: fam[w[:i]].add(w[i:])
    approved = {}
    for stem, rems in fam.items():
        if len(rems) < a.k: continue
        good = {r for r in rems if ok(stem, r)}
        if len(good) >= a.k: approved[stem] = good
    keep, out = [], []
    for w in rows:
        if dec.get(w) in ("keep", "delete"): continue
        for i in range(len(w) - 2, a.min_stem - 1, -1):
            st = w[:i]
            if st in approved and w[i:] in approved[st] and ok(st, w[i:]):
                keep.append(w); out.append(f"{w}\t{st}+{w[i:]}\tfamily {len(approved[st])}"); break
    print(f"approved stems {len(approved)}, promoted {len(keep)}", file=sys.stderr)
    if a.explain: a.explain.write_text("\n".join(out) + "\n", encoding="utf-8")
    json.dump({"keep": keep}, sys.stdout, ensure_ascii=False); print()

if __name__ == "__main__":
    main()
