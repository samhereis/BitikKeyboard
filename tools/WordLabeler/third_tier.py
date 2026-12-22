#!/usr/bin/env python3
"""(harmony-keyed variant, third_tier.py) Second-tier root-and-affix check for words the Apertium analyzer cannot read.

U = ROOT + REMAINDER, where ROOT is an already approved lemma-like word (Apertium lemma or
dictionary headword). The remainder is accepted only if the exact-spelling analyzer reads
MODEL + REMAINDER as an unambiguous ordinary word with lemma MODEL, for every one of up to
three real Apertium lemmas MODEL that end in the same harmony class and final consonant as ROOT (same last vowel
and consonant, so harmony and consonant alternation agree).

usage: second_tier.py --decisions LOG --analyzer kir.automorf.hfst [--explain FILE] > keep.json
"""
import argparse, csv, json, re, sys
from collections import defaultdict
from pathlib import Path
import hfst
from review_evidence import ORDINARY_POS, AMBIGUOUS_TAG

W = re.compile(r"[а-яёңөү]+")
VOW = set("аоуыэеиөүяёюо")
HCLASS = {"а":"A","ы":"A","я":"A","о":"O","у":"U","э":"E","е":"E","и":"E","ө":"Ö","ү":"Ü","ё":"O","ю":"U"}
def hkey(w):
    last = next((c for c in reversed(w) if c in HCLASS), "а")
    return (HCLASS[last], w[-1], w[-2] in VOW if len(w) > 1 else False)

def selftest(rows, dec, an, roots, ok, a):
    import random
    random.seed(4)
    swap = {"а":"э","о":"ө","у":"ү","ы":"и","э":"а","ө":"о","ү":"у","и":"ы"}
    valid = [r["word"] for r in rows if dec.get(r["word"]) == "keep" and W.fullmatch(r["word"]) and len(r["word"]) > 7]
    sample = random.sample(valid, 6000)
    def acc(u):
        for i in range(len(u) - 2, a.min_root - 1, -1):
            if u[:i] in roots and ok(u[:i], u[i:]): return True
        return False
    # roots must not trivially contain the word itself
    good = sum(acc(u) for u in sample)
    bad = bt = 0
    for u in sample:
        idx = [i for i in range(len(u) - 3, len(u)) if u[i] in swap]
        if not idx: continue
        i = random.choice(idx); m = u[:i] + swap[u[i]] + u[i+1:]
        if m in dec or m == u: continue
        bt += 1; bad += acc(m)
    print(f"accepts valid {good}/{len(sample)}; accepts harmony-broken {bad}/{bt}", file=sys.stderr)

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--decisions", type=Path, required=True)
    ap.add_argument("--analyzer", type=Path, required=True)
    ap.add_argument("--words", type=Path, default=Path(__file__).resolve().parent / "Resources/words_all.tsv")
    ap.add_argument("--headwords", type=Path, default=Path(__file__).resolve().parent / "Resources/yudakhin_headwords.txt")
    ap.add_argument("--explain", type=Path)
    ap.add_argument("--selftest", action="store_true")
    ap.add_argument("--min-root", type=int, default=4)
    ap.add_argument("--models", type=int, default=3)
    a = ap.parse_args()
    an = hfst.HfstInputStream(str(a.analyzer)).read()
    dec = {}
    for l in a.decisions.read_text(encoding="utf-8").splitlines():
        d = json.loads(l); dec[d["word"]] = d["action"]
    heads = {l.strip() for l in a.headwords.read_text(encoding="utf-8").splitlines() if l.strip()}
    rows = list(csv.DictReader(a.words.open(encoding="utf-8"), delimiter="\t"))
    undecided = [r["word"] for r in rows if dec.get(r["word"]) not in ("keep", "delete") and W.fullmatch(r["word"])]
    roots, models, rootpos = set(), defaultdict(list), {}
    for r in rows:
        w = r["word"]
        if dec.get(w) != "keep" or not W.fullmatch(w) or len(w) < a.min_root: continue
        rd = [x for x, _ in an.lookup(w)]
        pos = None
        if f"{w}<n><nom>" in rd: pos = "n"
        elif f"{w}<adj>" in rd: pos = "adj"
        elif any(f"{w}<v><{v}><imp><p2><sg>" in rd for v in ("iv", "tv")): pos = "v"
        if pos and not any(AMBIGUOUS_TAG.search(x) for x in rd):
            roots.add(w); rootpos[w] = pos; models[(hkey(w), pos)].append(w)
        elif w in heads:
            roots.add(w); rootpos[w] = "n"
    for k in models: models[k].sort(key=lambda m: (-len(m), m))
    print(f"roots {len(roots)} undecided {len(undecided)}", file=sys.stderr)
    cache = {}
    def reads(model, rem):
        key = (model, rem)
        if key not in cache:
            form = model + rem
            rd = [x for x, _ in an.lookup(form)]
            good = bool(rd) and not any(AMBIGUOUS_TAG.search(x) for x in rd) and \
                any(x.startswith(model + "<") and ORDINARY_POS.match(x) for x in rd)
            cache[key] = good
        return cache[key]
    def ok(root, rem):
        for pos in ((rootpos[root],) if rootpos[root] != "adj" else ("adj", "n")):
            ms = [m for m in models.get((hkey(root), pos), ()) if m != root][: a.models]
            if len(ms) >= a.models and all(reads(m, rem) for m in ms):
                return pos, ms
        return None
    if a.selftest:
        selftest(rows, dec, an, roots, ok, a); return
    keep, out = [], []
    for u in undecided:
        for i in range(len(u) - 2, a.min_root - 1, -1):
            root, rem = u[:i], u[i:]
            if root in roots and (res := ok(root, rem)):
                keep.append(u); out.append(f"{u}\t{root}+{rem}\t{res[0]} like {','.join(res[1])}"); break
    if a.explain: a.explain.write_text("\n".join(out) + "\n", encoding="utf-8")
    json.dump({"keep": keep}, sys.stdout, ensure_ascii=False); print()

if __name__ == "__main__":
    main()
