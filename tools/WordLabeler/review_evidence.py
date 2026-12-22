#!/usr/bin/env python3
"""Measure evidence for WordLabeler's dictionary-missing entries without changing decisions."""

import argparse
from collections import Counter, defaultdict
import csv
from html import unescape
import json
import random
import re
from pathlib import Path
from unicodedata import normalize
from zipfile import ZipFile

ATTRIBUTE = re.compile(r'([a-z_]+)="([^"]*)"')
ORDINARY_POS = re.compile(r"^[^<]+<(?:n|adj|adv|v|prn|det|num|post|cnjcoo|cnjsub|ij|part|mod)>")
AMBIGUOUS_TAG = re.compile(r"<(?:np|abbr|acron|unk|guess)>")
FLAGGED = {"ru_letter", "ru_ending", "cluster", "hard_sign", "punct", "latin_digit"}


def read_words(path):
    with path.open(encoding="utf-8", newline="") as stream:
        return {
            row["word"]: set(row["flags"].split(",")) - {""}
            for row in csv.DictReader(stream, delimiter="\t")
            if not row["known"]
        }


def read_decisions(path):
    with path.open(encoding="utf-8") as stream:
        decisions = {}
        for line in stream:
            entry = json.loads(line)
            decisions[entry["word"]] = entry["action"]
        return decisions


def corpus_counts(path, candidates):
    counts = Counter()
    documents = defaultdict(set)
    collections = defaultdict(set)
    with ZipFile(path) as archive:
        [vrt] = [name for name in archive.namelist() if name.endswith(".vrt")]
        with archive.open(vrt) as stream:
            document = collection = None
            for line in stream:
                if line.startswith(b"<text "):
                    tags = dict(ATTRIBUTE.findall(line.decode("utf-8")))
                    collection = "news" if tags.get("journal") else "literature"
                    title = normalize("NFC", unescape(tags.get("title", "")).lower())
                    document = (collection, " ".join(title.split()) or tags["id"])
                elif line.startswith(b"</text>"):
                    document = collection = None
                elif document is not None and not line.startswith(b"<") and b"\t" in line:
                    token = normalize("NFC", line.split(b"\t", 1)[0].decode("utf-8"))
                    if token in candidates:
                        counts[token] += 1
                        documents[token].add(document)
                        collections[token].add(collection)
    return counts, documents, collections


def analyzer_for(path):
    import hfst

    stream = hfst.HfstInputStream(str(path))
    try:
        return stream.read()
    finally:
        stream.close()


def evidence_for(words, analyzer, corpus, headwords):
    counts, documents, collections = corpus
    for word, flags in words.items():
        readings = [value for value, _ in analyzer.lookup(word) if not value.startswith("*")]
        ordinary = [value for value in readings if ORDINARY_POS.match(value)]
        unambiguous = bool(ordinary) and not any(AMBIGUOUS_TAG.search(value) for value in readings)
        n_documents = len(documents.get(word, ()))
        n_collections = len(collections.get(word, ()))
        repeated = counts[word] >= 3 and n_documents >= 2
        rules = {
            "apertium": bool(readings),
            "ordinary": bool(unambiguous),
            "corpus_once": counts[word] > 0,
            "corpus_repeated": repeated,
            "corroborated": bool(unambiguous and repeated and not flags & FLAGGED),
            "cross_collection": bool(
                unambiguous and repeated and n_collections >= 2 and not flags & FLAGGED
            ),
        }
        if headwords is not None:
            rules["exact_headword"] = word in headwords
        yield word, rules, counts[word], n_documents, n_collections, tuple(ordinary[:2])


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--words", type=Path, required=True)
    parser.add_argument("--decisions", type=Path, required=True)
    parser.add_argument("--analyzer", type=Path, required=True)
    parser.add_argument("--corpus", type=Path, required=True)
    parser.add_argument("--headwords", type=Path, help="Authorized headword list, one word per line")
    args = parser.parse_args()
    words = read_words(args.words)
    decisions = read_decisions(args.decisions)
    headwords = None if args.headwords is None else {
        normalize("NFC", word.strip()).lower()
        for word in args.headwords.read_text(encoding="utf-8").splitlines()
    }
    corpus = corpus_counts(args.corpus, words)
    analyzer = analyzer_for(args.analyzer)
    summary = defaultdict(Counter)
    shortlisted = []
    disagreements = defaultdict(list)
    input_counts = Counter()
    for word, rules, tokens, documents, collections, readings in evidence_for(
        words, analyzer, corpus, headwords
    ):
        decision = decisions.get(word)
        category = decision if decision in {"keep", "delete"} else "pending"
        input_counts[category] += 1
        note = (word, tokens, documents, collections, readings)
        for rule, matched in rules.items():
            summary[rule][category] += matched
            if matched and category == "delete" and len(disagreements[rule]) < 10:
                disagreements[rule].append(note)
        if rules["corroborated"] and category == "pending":
            shortlisted.append(note)

    rng = random.Random(42)
    cross_collection = [note for note in shortlisted if note[3] >= 2]
    result = {
        "input": input_counts,
        "matches": summary,
        "corroborated_sample": rng.sample(shortlisted, min(24, len(shortlisted))),
        "cross_collection_sample": rng.sample(cross_collection, min(24, len(cross_collection))),
        "previous_deletes_matched": disagreements,
    }
    print(json.dumps(result, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
