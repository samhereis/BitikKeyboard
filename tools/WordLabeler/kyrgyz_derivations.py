"""Kyrgyz derivational suffixes used before Apertium inflection."""

from unicodedata import normalize


# Wide, narrow, and rounded high vowels in each harmony class.
HARMONY = {
    vowel: vowels
    for group, vowels in (
        ("аяы", "аыу"), ("эеи", "еиү"), ("оё", "оуу"),
        ("ую", "ауу"), ("өү", "өүү"),
    )
    for vowel in group
}
VOICELESS = frozenset("пфктшсхцчщ")

# L alternates л/д/т, D alternates д/т, and G alternates г/к.
# Lexical derivations require attestation. The productive set is deliberately
# small because a phonologically valid derivation is not always a real word.
PRODUCTIVE_ADJECTIVES = ("LUU", "сIз")
QUALITY_ENDINGS = ("луу", "лүү", "дуу", "дүү", "туу", "түү", "сыз", "сиз", "суз", "сүз")
# Reviewed lexical derivatives missing from the bundled headword list.
ATTESTED_DERIVATIVES = frozenset({"аныктооч", "аныктоочтук", "китепчи"})
LEXICAL_SUFFIXES = {
    "n": {
        "adj": ("LIк", "чIл", "GI", "кI", "тAк", "сымал"),
        "n": ("чI", "кер", "гAр", "DAш", "LIк", "чIлIк", "чA", "чAк"),
        "v": ("LA", "LAн", "LAш"),
    },
    "adj": {"n": ("LIк", "чIлIк"), "v": ("LA", "LAн", "LAш")},
    "adv": {"adj": ("GI", "кI"), "v": ("LA",)},
    "v": {
        "n": ("GIч", "кIч", "Iч", "GI", "кI", "GIн", "мA", "Iм", "Iк", "мAк", "GIчLIк"),
        "adj": ("чAAк",),
        "v": ("GIлA",),
    },
}

# Models for derived words absent from Apertium. Each shares the suffix's
# harmony and final sound, including nouns whose final к can voice to г.
MODELS = {
    ("adj", "уу"): ("аттуу", "adj"),
    ("adj", "үү"): ("күчтүү", "adj"),
    ("adj", "ыз"): ("кыз", "n"),
    ("adj", "из"): ("деңиз", "n"),
    ("adj", "уз"): ("туз", "n"),
    ("adj", "үз"): ("жүз", "n"),
    ("adj", "кы"): ("алдыңкы", "adj"),
    ("adj", "ки"): ("кийинки", "adj"),
    ("adj", "ку"): ("мурунку", "adj"),
    ("adj", "кү"): ("күнкү", "adj"),
    ("adj", "ак"): ("жумшак", "adj"),
    ("adj", "эк"): ("ийилчээк", "adj"),
    ("adj", "ок"): ("жок", "adj"),
    ("adj", "өк"): ("көк", "adj"),
    ("n", "ык"): ("байлык", "n"),
    ("n", "ик"): ("бирдик", "n"),
    ("n", "ук"): ("улуулук", "n"),
    ("n", "үк"): ("көркөмдүк", "n"),
    ("n", "ы"): ("малчы", "n"),
    ("n", "и"): ("элчи", "n"),
    ("n", "у"): ("окуучу", "n"),
    ("n", "ү"): ("күзгү", "n"),
    ("n", "оч"): ("тактооч", "n"),
    ("n", "өч"): ("көч", "n"),
    ("n", "ыч"): ("кылыч", "n"),
    ("n", "ич"): ("ич", "n"),
    ("n", "уч"): ("уч", "n"),
    ("n", "үч"): ("күч", "n"),
}


def attach(stem, pattern):
    """Realize a suffix against the last vowel and consonant of its stem."""
    last_vowel = next((letter for letter in reversed(stem) if letter in HARMONY), None)
    if last_vowel is None:
        return None
    final = stem[-1]
    wide, narrow, rounded = HARMONY[last_vowel]
    pattern = pattern.replace("AA", "ээ" if wide == "е" else wide * 2)
    plural_initial = "л" if final in HARMONY or final in "рй" else "д"
    return stem + pattern.translate(str.maketrans({
        "A": wide, "I": narrow, "U": rounded,
        "L": "т" if final in VOICELESS else plural_initial,
        "D": "т" if final in VOICELESS else "д",
        "G": "к" if final in VOICELESS else "г",
    }))


def derive(stem, pos):
    """Yield possible derivatives with their POS and whether attestation is required."""
    if pos == "n":
        for suffix in PRODUCTIVE_ADJECTIVES:
            yield attach(stem, suffix), "adj", False
    elif pos == "adj" and stem.endswith(QUALITY_ENDINGS):
        yield attach(stem, "LIк"), "n", False
    elif pos == "v":
        suffix = "ңкI" if stem[-1] in HARMONY else "IңкI"
        yield attach(stem, suffix), "adj", True
    for target, suffixes in LEXICAL_SUFFIXES.get(pos, {}).items():
        for suffix in suffixes:
            yield attach(stem, suffix), target, True


def contracted_agent_nouns(stem, generator):
    """Find -ооч/-өөч noun spellings using Apertium's vowel contraction."""
    for verb_class in ("tv", "iv"):
        for form, _ in generator.lookup(f"{stem}<v><{verb_class}><gpr_pot>"):
            if form.endswith(("оочу", "өөчү")):
                yield form[:-1]


def inflection_model(stem, pos):
    return MODELS.get((pos, stem[-2:])) or MODELS.get((pos, stem[-1:]))


def read_headwords(path):
    return {
        normalize("NFC", word)
        for line in path.read_text(encoding="utf-8-sig").splitlines()
        if (word := line.strip()) and not word.startswith("#")
    }
