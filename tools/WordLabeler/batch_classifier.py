#!/usr/bin/env python3
"""Batch classifier trained on the hand-labelled loop packs (batch-047..N-decisions.json).

Features come from the reviewed vocabulary EXCLUDING the hand-labelled words (so they are
computed the same way for training rows and for undecided words):
  kept-root family, remainder-chain kept rate, typo twins among kept words, character trigram
  log-odds (kept vs deleted), Russian-only letters, harmony mixing, ending kept rate, and the
  word's frequency rank in the keyboard word list.
Pure-Python logistic regression; grouped cross-validation reports precision/recall per threshold.

usage: batch_classifier.py decisions.jsonl [--first 47 --last 67] [--apply out.json --keep-t 0.9 --del-t 0.05]
"""
import argparse, csv, json, math, random, sys
from collections import defaultdict, Counter
from pathlib import Path
HERE = Path(__file__).resolve().parent
D = HERE / "review/deferred"
SWAP = {"н": "ң", "ң": "н", "у": "ү", "ү": "у", "о": "ө", "ө": "о", "ы": "и", "и": "ы", "э": "е", "е": "э"}
RUS = set("ёщцфхвжьъэ")
BACK, FRONT = set("аоуы"), set("еиэөү")

def load(a):
    dec = {}
    for l in Path(a.decisions).read_text(encoding="utf-8").splitlines():
        d = json.loads(l)
        if d["action"] == "clear": dec.pop(d["word"], None)
        else: dec[d["word"]] = d["action"]
    lab = {}
    for n in range(a.first, a.last + 1):
        if str(n) in a.skip.split(","): continue   # automatic batches are not hand labels
        f = D / f"batch-{n:03d}-decisions.json"
        if not f.exists(): continue
        b = json.loads(f.read_text(encoding="utf-8"))
        for w in b.get("keep", []): lab[w] = 1
        for w in b.get("delete", []): lab[w] = 0
    return dec, lab

def strict_nb(w):
    out = set()
    for i, c in enumerate(w):
        if c in SWAP: out.add(w[:i] + SWAP[c] + w[i+1:])
        if i + 1 < len(w) and w[i] != w[i+1]: out.add(w[:i] + w[i+1] + w[i] + w[i+2:])
    return out

def build(dec, lab, words):
    base = {w: x for w, x in dec.items() if w not in lab}
    K = {w for w, x in base.items() if x == "keep"}; Dl = {w for w, x in base.items() if x == "delete"}
    # prefix counts
    kp, ap = Counter(), Counter()
    for w in K:
        for i in range(4, len(w)): kp[w[:i]] += 1
    for w in words:
        for i in range(4, len(w)): ap[w[:i]] += 1
    # chain stats: kept root + remainder
    nk, nd = Counter(), Counter()
    for pool, cnt in ((K, nk), (Dl, nd)):
        for w in pool:
            seen = set()
            for i in range(4, len(w)):
                if w[:i] in K and len(w) - i <= 14:
                    c = w[i:]
                    if c not in seen: cnt[c] += 1; seen.add(c)
    # trigram counts
    tk, td = Counter(), Counter()
    def tri(w):
        s = "^" + w + "$"; return [s[i:i+3] for i in range(len(s) - 2)]
    for w in K:
        for t in tri(w): tk[t] += 1
    for w in Dl:
        for t in tri(w): td[t] += 1
    nK, nD = sum(tk.values()), sum(td.values())
    # ending kept rate
    e3k, e3d = Counter(), Counter()
    for w in K: e3k[w[-3:]] += 1
    for w in Dl: e3d[w[-3:]] += 1
    # frequency rank within first letter
    pos, cntl = {}, Counter()
    for w in words: cntl[w[:1]] += 1
    seen = Counter()
    for w in words:
        pos[w] = seen[w[:1]] / cntl[w[:1]]; seen[w[:1]] += 1
    return dict(K=K, Dl=Dl, kp=kp, ap=ap, nk=nk, nd=nd, tk=tk, td=td, nK=nK, nD=nD, e3k=e3k, e3d=e3d, pos=pos, tri=tri)

def feats(w, S):
    K, Dl = S["K"], S["Dl"]
    f = []
    f.append(len(w) / 10)
    root = next((w[:i] for i in range(len(w) - 1, 3, -1) if w[:i] in K and len(w) - i <= 14), None)
    if root:
        c = w[len(root):]
        rate = (S["nk"][c] + 0.5) / (S["nk"][c] + S["nd"][c] + 1)
        f += [1, len(root) / len(w), math.log1p(S["kp"][root]), math.log1p(S["ap"][root]), rate, math.log1p(S["nk"][c]), len(c) / 10]
    else:
        f += [0, 0, 0, math.log1p(S["ap"][w[:4]]) if len(w) > 4 else 0, 0.5, 0, 0]
    nb = strict_nb(w)
    f.append(1.0 if nb & K else 0.0)
    f.append(1.0 if nb & Dl else 0.0)
    dele1 = {w[:i] + w[i+1:] for i in range(len(w))}
    f.append(1.0 if dele1 & K else 0.0)
    ins_hit = 0.0
    f.append(math.log1p(S["kp"][w]) if len(w) > 4 else 0.0)   # kept words that extend this word
    f.append(math.log1p(S["ap"][w]) if len(w) > 4 else 0.0)
    ts = S["tri"](w)
    lo = 0.0
    for t in ts:
        lo += math.log((S["tk"][t] + 0.5) / (S["nK"] + 1)) - math.log((S["td"][t] + 0.5) / (S["nD"] + 1))
    f.append(lo / len(ts)); f.append(max(-3, min(3, lo / 5)))
    f.append(sum(c in RUS for c in w) / len(w)); f.append(1.0 if any(c in RUS for c in w) else 0.0)
    vs = [c for c in w if c in BACK or c in FRONT]
    mix = sum(1 for a, b in zip(vs, vs[1:]) if (a in BACK) != (b in BACK))
    f.append(min(mix, 3) / 3)
    e = w[-3:]
    f.append((S["e3k"][e] + 0.5) / (S["e3k"][e] + S["e3d"][e] + 1))
    f.append(S["pos"].get(w, 0.5))
    f.append(1.0 if any(c in "ңөү" for c in w) else 0.0)
    return f

def train(X, y, epochs=60, lr=0.05, l2=1e-4):
    n, m = len(X), len(X[0])
    mu = [sum(r[j] for r in X) / n for j in range(m)]
    sd = [max(1e-6, (sum((r[j] - mu[j]) ** 2 for r in X) / n) ** 0.5) for j in range(m)]
    Z = [[(r[j] - mu[j]) / sd[j] for j in range(m)] for r in X]
    wgt, b = [0.0] * m, 0.0
    idx = list(range(n)); random.seed(1)
    for ep in range(epochs):
        random.shuffle(idx)
        for i in idx:
            z = b + sum(wgt[j] * Z[i][j] for j in range(m))
            p = 1 / (1 + math.exp(-max(-30, min(30, z))))
            g = p - y[i]
            for j in range(m): wgt[j] -= lr * (g * Z[i][j] + l2 * wgt[j])
            b -= lr * g
        lr *= 0.95
    return mu, sd, wgt, b

def predict(model, r):
    mu, sd, wgt, b = model
    z = b + sum(wgt[j] * (r[j] - mu[j]) / sd[j] for j in range(len(r)))
    return 1 / (1 + math.exp(-max(-30, min(30, z))))

def report(probs, ys, tag):
    print(f"-- {tag}: n={len(ys)} base keep rate {sum(ys)/len(ys):.2f}")
    for t in (0.5, 0.7, 0.8, 0.9, 0.95):
        sel = [(p, y) for p, y in zip(probs, ys) if p >= t]
        if sel: print(f"  keep if p>={t}: {len(sel)} words ({len(sel)/len(ys):.0%} of all, {sum(y for _, y in sel)/max(1,sum(ys)):.0%} of true keeps), precision {sum(y for _, y in sel)/len(sel):.3f}")
    for t in (0.5, 0.3, 0.2, 0.1, 0.05):
        sel = [(p, y) for p, y in zip(probs, ys) if p <= t]
        if sel: print(f"  delete if p<={t}: {len(sel)} words ({len(sel)/len(ys):.0%} of all, {sum(1-y for _, y in sel)/max(1,len(ys)-sum(ys)):.0%} of true deletes), precision {sum(1-y for _, y in sel)/len(sel):.3f}")

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("decisions"); ap.add_argument("--first", type=int, default=47); ap.add_argument("--last", type=int, default=67)
    ap.add_argument("--skip", default="68,69,71,88,106,112"); ap.add_argument("--apply"); ap.add_argument("--keep-t", type=float, default=0.9); ap.add_argument("--del-t", type=float, default=0.05)
    ap.add_argument("--dump")
    a = ap.parse_args()
    dec, lab = load(a)
    words = [r["word"] for r in csv.DictReader((HERE / "Resources/words_all.tsv").open(encoding="utf-8"), delimiter="\t")]
    S = build(dec, lab, words)
    hw = [w for w in lab if w in set(words)]
    X = [feats(w, S) for w in hw]; y = [lab[w] for w in hw]
    print("labelled", len(hw), "keeps", sum(y), file=sys.stderr)
    # grouped 5-fold CV by first 4 letters
    groups = sorted({w[:4] for w in hw}); random.seed(3); random.shuffle(groups)
    fold = {g: i % 5 for i, g in enumerate(groups)}
    probs = [0.0] * len(hw)
    for k in range(5):
        tr = [i for i, w in enumerate(hw) if fold[w[:4]] != k]; te = [i for i, w in enumerate(hw) if fold[w[:4]] == k]
        m = train([X[i] for i in tr], [y[i] for i in tr])
        for i in te: probs[i] = predict(m, X[i])
    report(probs, y, "grouped 5-fold CV on hand labels")
    if a.apply:
        model = train(X, y)
        und = [w for w in words if w not in dec]
        out = []
        for w in und:
            out.append((w, predict(model, feats(w, S))))
        kp = [w for w, p in out if p >= a.keep_t]; dp = [w for w, p in out if p <= a.del_t]
        json.dump({"keep": kp, "delete": dp, "scores": {w: round(p, 3) for w, p in out}}, open(a.apply, "w", encoding="utf-8"), ensure_ascii=False)
        print(f"undecided {len(und)}: keep>= {a.keep_t}: {len(kp)}, delete<= {a.del_t}: {len(dp)}", file=sys.stderr)

main()
