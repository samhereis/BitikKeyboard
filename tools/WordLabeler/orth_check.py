#!/usr/bin/env python3
"""Orthographic-variant check: Apertium spells -йу-/-йа-/-йо- where standard Kyrgyz writes ю/я/ё
(бай+ы+уу -> analyzer 'байуу', standard 'баюу'). An undecided word is proposed as keep when the
variant (ю->йу, я->йа, ё->йо, each occurrence or all) is read by the analyzer as an unambiguous
ordinary word.  usage: orth_check.py decisions.jsonl > keep.json   (needs hfst-lookup in apertium_tools/prefix/bin)
"""
import csv, json, re, subprocess, sys
from pathlib import Path
HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
from review_evidence import ORDINARY_POS, AMBIGUOUS_TAG

def variants(w):
    out = set()
    for a, b in (("ю", "йу"), ("я", "йа"), ("ё", "йо")):
        if a in w[1:]:
            out.add(re.sub(a, b, w))
            for m in re.finditer(a, w):
                if m.start() > 0: out.add(w[:m.start()] + b + w[m.end():])
    out.discard(w); return out

def main():
    dec = {}
    for l in Path(sys.argv[1]).read_text(encoding="utf-8").splitlines():
        d = json.loads(l)
        if d["action"] == "clear": dec.pop(d["word"], None)
        else: dec[d["word"]] = d["action"]
    words = [r["word"] for r in csv.DictReader((HERE / "Resources/words_all.tsv").open(encoding="utf-8"), delimiter="\t") if r["word"] not in dec]
    vm = {w: variants(w) for w in words}
    allv = sorted({v for s in vm.values() for v in s})
    r = subprocess.run([str(HERE / "apertium_tools/prefix/bin/hfst-lookup"), "-q", str(HERE / "apertium_tools/apertium-kir/kir.automorf.hfst")],
                       input="\n".join(allv) + "\n", capture_output=True, text=True)
    rd = {}
    for line in r.stdout.split("\n"):
        t = line.split("\t")
        if len(t) > 1 and "+?" not in t[1]: rd.setdefault(t[0], []).append(t[1])
    good = lambda v: bool(rd.get(v)) and not any(AMBIGUOUS_TAG.search(x) for x in rd[v]) and any(ORDINARY_POS.match(x) for x in rd[v])
    json.dump({"keep": [w for w in words if any(good(v) for v in vm[w])]}, sys.stdout, ensure_ascii=False); print()

main()
