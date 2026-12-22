#!/usr/bin/env python3
"""One iteration of the pack loop.

Take the current pack (first N undecided words of the alphabetical queue = words without
wikt/apertium evidence), run the root-affix tiers (second_tier, family_tier) over the whole
corpus with the latest decisions, filter likely typos, and report which words of the pack pass.

usage: pack_loop.py decisions.jsonl out_dir [--size 500] [--apertium-only]
  writes out_dir/pack.txt (the pack), out_dir/auto_keep.json ({"keep": [...]}, whole corpus),
  out_dir/pack_auto.json ({"keep": [...]} only pack words), prints counts.
"""
import argparse, csv, json, os, subprocess, sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
RANK = {c: i for i, c in enumerate("абвгдеёжзийклмнңоөпрстуүфхцчшщъыьэюя")}
SWAP = {"н": "ң", "ң": "н", "у": "ү", "ү": "у", "о": "ө", "ө": "о", "ы": "и", "и": "ы", "э": "е", "е": "э"}

def key(w): return [RANK.get(c, 256 + ord(c)) for c in w]

def strict_neighbours(w):
    out = set()
    for i, c in enumerate(w):
        if c in SWAP: out.add(w[:i] + SWAP[c] + w[i+1:])
        if i + 1 < len(w) and w[i] != w[i+1]: out.add(w[:i] + w[i+1] + w[i] + w[i+2:])
    return out

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("decisions", type=Path); ap.add_argument("out", type=Path)
    ap.add_argument("--size", type=int, default=500); ap.add_argument("-k", type=int, default=10)
    ap.add_argument("--apertium-only", action="store_true", help="queue = words whose only dictionary evidence is apertium")
    a = ap.parse_args(); a.out.mkdir(parents=True, exist_ok=True)
    dec = {}
    for l in a.decisions.read_text(encoding="utf-8").splitlines():
        d = json.loads(l)
        if d["action"] == "clear": dec.pop(d["word"], None)
        else: dec[d["word"]] = d["action"]
    norm = a.out / "decisions.norm.jsonl"
    norm.write_text("".join(json.dumps({"word": w, "action": x}, ensure_ascii=False) + "\n" for w, x in dec.items()), encoding="utf-8")
    rows = list(csv.DictReader((HERE / "Resources/words_all.tsv").open(encoding="utf-8"), delimiter="\t"))
    rate = {r["word"]: float(r["rate"] or 0) for r in rows}
    wanted = {"apertium"} if a.apertium_only else set()
    queue = sorted((r["word"] for r in rows if {"wikt", "apertium"} & set(r["known"].split(",")) == wanted and r["word"] not in dec), key=key)
    pack = queue[:a.size]
    (a.out / "pack.txt").write_text("\n".join(pack), encoding="utf-8")
    env = dict(os.environ, PYTHONPATH=str(HERE / "apertium_tools/shim"))
    an = str(HERE / "apertium_tools/apertium-kir/kir.automorf.hfst")
    keep = set()
    for cmd in (["second_tier.py"], ["family_tier.py", "-k", str(a.k)]):
        r = subprocess.run([sys.executable, str(HERE / cmd[0]), "--decisions", str(norm), "--analyzer", an] + cmd[1:],
                           capture_output=True, text=True, env=env)
        got = set(json.loads(r.stdout)["keep"]) if r.stdout.strip() else set()
        print(cmd[0], len(got), file=sys.stderr); keep |= got
    kept = {w for w, x in dec.items() if x == "keep"}
    clean = sorted(w for w in keep if w not in dec and rate.get(w, 0) == 0 and not (strict_neighbours(w) & kept))
    inpack = [w for w in pack if w in set(clean)]
    json.dump({"keep": clean}, (a.out / "auto_keep.json").open("w", encoding="utf-8"), ensure_ascii=False)
    json.dump({"keep": inpack}, (a.out / "pack_auto.json").open("w", encoding="utf-8"), ensure_ascii=False)
    print(f"undecided_queue={len(queue)} pack={len(pack)} auto_corpus={len(clean)} auto_in_pack={len(inpack)}")

main()
