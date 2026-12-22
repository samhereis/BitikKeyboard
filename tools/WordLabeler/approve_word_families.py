#!/usr/bin/env python3
"""Produce a WordLabeler keep list from pending words and explicitly approved Kyrgyz stems."""

import argparse
from collections import defaultdict
import csv
import json
from pathlib import Path
import re
import sys
from unicodedata import normalize

from kyrgyz_derivations import (
    ATTESTED_DERIVATIVES, HARMONY, contracted_agent_nouns, derive,
    inflection_model, read_headwords,
)
from review_evidence import AMBIGUOUS_TAG, analyzer_for, read_decisions


WORD = re.compile(r"[а-яёңөү]+")
RHYME = re.compile(r"[аеиоуюяёыэөү][бвгджзйклмнңпрстфхцчшщъь]*$")
POS = {"n", "v", "adj", "adv", "num"}
VOICED_ENDINGS = {"к": "г", "п": "б"}
# Apertium encodes these joined Kyrgyz suffixes as separate analysis tokens.
QUESTION_SUFFIX = re.compile(r"(?:э<cop><aor><p2>(?:<frm>)?<(?:sg|pl)>\+)?бы<qst>")
CHI_VERB_MOODS = ("<imp>", "<opt>", "<gna_cond>", "<prc_cond>")


def pending_words(path):
    data = path.read_text(encoding="utf-8-sig").strip()
    values = json.loads(data) if data.startswith("[") else data.splitlines()
    if not isinstance(values, list) or not all(isinstance(word, str) for word in values):
        raise ValueError("Expected a JSON array of words or one pending word per line.")
    return dict.fromkeys(word.strip() for word in values if word.strip())


def parse_lemma(spec):
    lemma, separator, pos = spec.partition(":")
    if not separator or not WORD.fullmatch(lemma) or pos not in POS:
        raise ValueError(f"Use LEMMA:POS ({', '.join(sorted(POS))}): {spec}")
    return lemma, pos


def parse_model(spec):
    stem, separator, model = spec.partition("=")
    if not separator:
        raise ValueError(f"Use APPROVED_STEM=MODEL:POS: {spec}")
    model, pos = parse_lemma(model)
    if not WORD.fullmatch(stem) or pos not in {"n", "v"}:
        raise ValueError(f"Use a Cyrillic stem and a noun or verb model: {spec}")
    stem_rhyme, model_rhyme = RHYME.search(stem), RHYME.search(model)
    if stem == model or stem_rhyme is None or model_rhyme is None or stem_rhyme[0] != model_rhyme[0]:
        raise ValueError(f"The approved stem and model must match from the final vowel onward: {spec}")
    return stem, (model, pos)


def queue_words(path):
    with path.open(encoding="utf-8", newline="") as stream:
        for row in csv.DictReader(stream, delimiter="\t"):
            if not {"wikt", "apertium"}.intersection(row["known"].split(",")):
                yield row["word"]


def reviewed_lemmas(decisions, analyzer):
    for word, action in decisions.items():
        if action != "keep" or not WORD.fullmatch(word):
            continue
        readings = [reading for reading, _ in analyzer.lookup(word)]
        if any(AMBIGUOUS_TAG.search(reading) for reading in readings):
            continue
        if f"{word}<n><nom>" in readings:
            yield word, "n"
        if f"{word}<adj>" in readings:
            yield word, "adj"
        if any(
            f"{word}<v><{voice}><imp><p2><sg>" in readings for voice in ("iv", "tv")
        ):
            yield word, "v"


def expand_lemmas(lemmas, models, headwords, decisions, analyzer, generator):
    """Follow two word-building steps, then let Apertium handle inflection."""
    roots = lemmas | {(stem, pos) for stem, (_, pos) in models.items()}
    native = {root: root[0] for root in sorted(lemmas)}
    templates = {(stem, *model): stem for stem, model in models.items()}
    visited = roots.copy()
    layer = {root: root[0] for root in sorted(roots)}
    for _ in range(2):
        next_layer = {}
        for (stem, pos), origin in layer.items():
            candidates = list(derive(stem, pos))
            if pos == "v":
                candidates.extend((word, "n", True) for word in contracted_agent_nouns(stem, generator))
            for word, derived_pos, lexical in candidates:
                lemma = (word, derived_pos)
                if word is None or lemma in visited or decisions.get(word) == "delete":
                    continue
                readings = [reading for reading, _ in analyzer.lookup(word)]
                if any(AMBIGUOUS_TAG.search(reading) for reading in readings):
                    continue
                known = verified_reading(word, {lemma}, readings, generator)
                if known:
                    native[lemma] = origin
                else:
                    if lexical and word not in headwords:
                        continue
                    model = inflection_model(word, derived_pos)
                    if not model:
                        continue
                    templates[(word, *model)] = origin
                visited.add(lemma)
                next_layer[lemma] = origin
        layer = next_layer
    return native, templates


def model_prefixes(templates):
    prefixes = defaultdict(list)
    for (stem, model, pos), origin in templates.items():
        source = origin if origin == stem else f"{origin} → {stem}"
        prefixes[stem].append((model, (model, pos), source, False))
        if pos == "v" and len(stem) > 1 and stem[-1] == model[-1] and stem[-1] in HARMONY:
            # Verbal endings such as -оо replace the final stem vowel.
            prefixes[stem[:-1]].append((model[:-1], (model, pos), source, True))
        if stem[-1] in VOICED_ENDINGS and stem[-1] == model[-1]:
            changed_end = VOICED_ENDINGS[stem[-1]]
            prefixes[stem[:-1] + changed_end].append((model[:-1] + changed_end, (model, pos), source, False))
    return prefixes


def verified_model(surface, prefixes, analyzer, generator):
    for length in range(len(surface), 0, -1):
        ending = surface[length:]
        for model_prefix, lemma, origin, replaces_vowel in prefixes.get(surface[:length], ()):
            if replaces_vowel and ending[:1] not in HARMONY:
                continue
            model_form = model_prefix + ending
            readings = [reading for reading, _ in analyzer.lookup(model_form)]
            reading = verified_reading(model_form, {lemma}, readings, generator)
            if reading:
                return f"{origin} via {reading}"
    return None


def approved_forms(words, lemmas, models, decisions, analyzer, generator):
    prefixes = model_prefixes(models)
    for word in dict.fromkeys(words):
        surface = normalize("NFC", word)
        if not WORD.fullmatch(surface) or decisions.get(word) in {"keep", "delete"}:
            continue
        readings = [reading for reading, _ in analyzer.lookup(surface)]
        if any(AMBIGUOUS_TAG.search(reading) for reading in readings):
            continue
        reading = verified_reading(surface, lemmas, readings, generator)
        reason = f"{lemmas[reading_lemma(reading)]} via {reading}" if reading else None
        if reason is None and prefixes:
            reason = verified_model(surface, prefixes, analyzer, generator)
        if reason:
            yield word, reason


def reading_lemma(reading):
    lemma, _, tags = reading.partition("<")
    return lemma, tags.partition(">")[0]


def has_joined_suffixes(base, suffixes):
    if QUESTION_SUFFIX.fullmatch(suffixes):
        return True
    if suffixes not in {"чы<emph>", "чы<qst>"}:
        return False
    if base == "анан<adv>":
        return True
    return reading_lemma(base)[1] == "v" and any(tag in base for tag in CHI_VERB_MOODS)


def verified_reading(surface, stems, readings, generator):
    for reading in readings:
        base, joined, suffixes = reading.partition("+")
        if reading_lemma(base) not in stems:
            continue
        if joined and not has_joined_suffixes(base, suffixes):
            continue
        if any(normalize("NFC", form) == surface for form, _ in generator.lookup(reading)):
            return reading
    return None


def main():
    parser = argparse.ArgumentParser(
        description=__doc__,
        epilog="Use --model активист=артист:n for a reviewed noun missing from Apertium. "
        "Choose a model with the same declension or conjugation class.",
    )
    queue = parser.add_mutually_exclusive_group(required=True)
    queue.add_argument("--pending", type=Path, help="WordLabeler Copy words output or a JSON array")
    queue.add_argument("--words", type=Path, help="Scan the full alphabetical review queue from words_all.tsv")
    parser.add_argument("--decisions", type=Path, help="Exclude existing keep/delete decisions from this JSONL")
    parser.add_argument("--analyzer", required=True, type=Path, help="Apertium kir.automorf.hfst")
    parser.add_argument("--generator", required=True, type=Path, help="Apertium kir.autogen.hfst")
    parser.add_argument("--lemma", action="append", default=[], help="Approved LEMMA:POS present in Apertium")
    parser.add_argument("--lemmas-file", type=Path, help="One approved LEMMA:POS per line")
    parser.add_argument("--reviewed-lemmas", action="store_true", help="Use already-kept Apertium noun, adjective and verb headwords")
    parser.add_argument("--model", action="append", default=[], help="Approved STEM=MODEL:POS absent from Apertium")
    parser.add_argument("--headwords", type=Path, default=Path(__file__).resolve().parent / "Resources/yudakhin_headwords.txt",
                        help="Headword list used to verify lexical derivatives that are absent from Apertium")
    parser.add_argument("--inflection-only", action="store_true", help="Skip derivational suffixes")
    parser.add_argument("--explain", action="store_true", help="Print matched readings to stderr")
    args = parser.parse_args()
    try:
        lemma_specs = args.lemma
        if args.lemmas_file:
            lemma_specs += [
                spec for line in args.lemmas_file.read_text(encoding="utf-8-sig").splitlines()
                if (spec := line.partition("#")[0].strip())
            ]
        lemmas = set(map(parse_lemma, lemma_specs))
        models = dict(map(parse_model, args.model))
        if len(models) != len(args.model):
            raise ValueError("Supply only one model per approved stem.")
        if (args.words or args.reviewed_lemmas) and not args.decisions:
            raise ValueError("A current --decisions log is required for a full queue scan or reviewed stems.")
        words = queue_words(args.words) if args.words else pending_words(args.pending)
        decisions = read_decisions(args.decisions) if args.decisions else {}
        analyzer = analyzer_for(args.analyzer)
        generator = analyzer_for(args.generator)
        if args.reviewed_lemmas:
            lemmas.update(reviewed_lemmas(decisions, analyzer))
        if not lemmas and not models:
            raise ValueError("Supply at least one approved stem.")
        for model, pos in set(models.values()):
            readings = [reading for reading, _ in analyzer.lookup(model)]
            if not verified_reading(model, {(model, pos)}, readings, generator):
                raise ValueError(f"Apertium does not recognize the model: {model}:{pos}")
        if args.inflection_only:
            native = {root: root[0] for root in lemmas}
            templates = {(stem, *model): stem for stem, model in models.items()}
        else:
            headwords = read_headwords(args.headwords) | ATTESTED_DERIVATIVES
            native, templates = expand_lemmas(lemmas, models, headwords, decisions, analyzer, generator)
        keep = []
        for word, reason in approved_forms(words, native, templates, decisions, analyzer, generator):
            keep.append(word)
            if args.explain:
                print(f"{word}\t{reason}", file=sys.stderr)
    except (ValueError, OSError, RuntimeError, ImportError) as error:
        parser.error(str(error))

    json.dump({"keep": keep}, sys.stdout, ensure_ascii=False)
    print()


if __name__ == "__main__":
    main()
