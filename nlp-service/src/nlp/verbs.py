"""Separable verbs (GLOSSARY.md): "Ich rufe dich an" is one verb, anrufen, in two places.

spaCy marks the split-off prefix and usually knows its verb. Songs need help in two places:
commands ("Ruf mich an") are often taken for nouns, and dropped endings ("ich steh auf") give
lemmas that aren't dictionary words.
"""

from collections.abc import Iterable

from spacy.tokens import Doc
from spacy.tokens import Token as SpacyToken

VERBS = {"VERB", "AUX"}
# what the model takes a command for when it opens a line or a clause
MISTAKEN_COMMANDS = {"NOUN", "PROPN", "ADV", "ADJ"}

# commands that change their vowel, so adding -en to them doesn't give the infinitive
IRREGULAR_COMMANDS = {
    "brich": "brechen",
    "gib": "geben",
    "hilf": "helfen",
    "iss": "essen",
    "lies": "lesen",
    "nimm": "nehmen",
    "sieh": "sehen",
    "sprich": "sprechen",
    "stich": "stechen",
    "triff": "treffen",
    "tritt": "treten",
    "wirf": "werfen",
}
# the model takes these for weißen, to whiten
FORMS_OF_WISSEN = {"weiß", "weiss", "weißt", "weisst"}
SHORT_INFINITIVES = {"gehn": "gehen", "sehn": "sehen", "stehn": "stehen"}


def infinitive(surface: str, lemma: str) -> str:
    """The verb's dictionary form, repairing lemmas of commands and dropped endings."""
    surface, lemma = surface.lower(), lemma.lower()
    if surface in IRREGULAR_COMMANDS:
        return IRREGULAR_COMMANDS[surface]
    if surface in FORMS_OF_WISSEN:
        return "wissen"
    if lemma in SHORT_INFINITIVES:
        return SHORT_INFINITIVES[lemma]
    if lemma in {"sein", "tun"} or lemma.endswith(("en", "eln", "ern")):
        return lemma
    if lemma == surface + "n" and not lemma.endswith("en"):  # hab → "habn"
        return surface + "en"
    if lemma.endswith(("e", "el", "er")):
        return lemma + "n"
    return lemma + "en"


def is_prefix(token: SpacyToken) -> bool:
    return (token.dep_ == "svp" or token.tag_ == "PTKVZ") and token.pos_ != "PRON"


def is_mistaken_command(token: SpacyToken) -> bool:
    """A "noun" that opens its clause and has a verb prefix hanging on it: Ruf … an."""
    if token.pos_ not in MISTAKEN_COMMANDS:
        return False
    opens_clause = token.i == 0 or token.nbor(-1).is_punct or token.nbor(-1).pos_ == "CCONJ"
    return opens_clause and any(is_prefix(child) for child in token.children)


def pair_separable_verbs(doc: Doc) -> dict[int, int]:
    """Verb position → prefix position in the doc. A verb has at most one prefix."""
    pairs: dict[int, int] = {}
    for prefix in filter(is_prefix, doc):
        verb = _verb_for(prefix, taken=pairs)
        if verb is not None:
            pairs[verb.i] = prefix.i
    return pairs


def _verb_for(prefix: SpacyToken, taken: Iterable[int]) -> SpacyToken | None:
    def free(token: SpacyToken) -> bool:
        return token.i < prefix.i and token.i not in taken

    head = prefix.head
    if free(head) and (head.pos_ in VERBS or is_mistaken_command(head)):
        return head
    # "ich steh auf und geh weg": the model hangs both prefixes on "steh", so take the closest verb
    before = reversed(prefix.doc[: prefix.i])
    return next((token for token in before if token.pos_ in VERBS and free(token)), None)
