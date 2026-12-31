"""Finding words that are surely Akkusativ or Dativ, and what proves it (PROJECT_SPEC 6.7).

A learner believes what we mark, so a case needs two witnesses: the model's analysis and a fixed grammar
rule. Where they disagree, or no rule applies, there is no answer. That is often: "die Nacht" looks the
same as subject and object.
"""

from collections.abc import Iterator
from dataclasses import dataclass

from spacy.language import Language
from spacy.tokens import Doc
from spacy.tokens import Token as SpacyToken

from nlp.models import Case, CaseRule

AKK, DAT = Case.AKKUSATIV, Case.DATIV
MODEL_CASE = {"Acc": AKK, "Dat": DAT}

FIXED_PREPOSITIONS = {
    **dict.fromkeys(("durch", "für", "gegen", "ohne", "um"), AKK),
    **dict.fromkeys(("aus", "außer", "bei", "mit", "nach", "seit", "von", "zu"), DAT),
}
JOINED_PREPOSITIONS = {
    **dict.fromkeys(
        ("ans", "aufs", "durchs", "fürs", "ins", "ums", "übers", "unters", "vors", "hinters"), AKK
    ),
    **dict.fromkeys(("am", "beim", "im", "vom", "zum", "zur", "überm", "unterm", "vorm", "hinterm"), DAT),
}
TWO_WAY_PREPOSITIONS = {"an", "auf", "hinter", "in", "neben", "über", "unter", "vor", "zwischen"}

CLEAR_PRONOUNS = {
    **dict.fromkeys(("mich", "dich", "ihn", "wen"), AKK),
    **dict.fromkeys(("mir", "dir", "ihm", "ihnen", "wem"), DAT),
}
UNCLEAR_PRONOUNS = {"uns", "euch"}
# "ihr", "sie" and "es" can also be subjects
CLEAR_SUBJECTS = {"ich", "du", "er", "wir", "man"}

DATIVE_VERBS = {
    *("ähneln", "antworten", "begegnen", "danken", "dienen", "fehlen", "folgen", "gefallen", "gehorchen"),
    *("gehören", "gratulieren", "helfen", "misstrauen", "nützen", "schaden", "vertrauen", "verzeihen"),
}
# what follows them is the subject again: "Du bist die Sonne"
LINKING_VERBS = {"sein", "werden", "bleiben", "heißen"}
FINITE = {"VVFIN", "VAFIN", "VMFIN", "VVIMP", "VAIMP"}
# "Wir tanzen die ganze Nacht": Akkusativ, but not because something is done to the night
TIMES = {
    "abend",
    "augenblick",
    "jahr",
    "leben",
    "minute",
    "moment",
    "monat",
    "morgen",
    "nacht",
    "sekunde",
} | {
    *("sommer", "stunde", "tag", "weile", "winter", "woche", "zeit"),
}
NAME = "Peter"
ONLY_SINGULAR = {"einen", "jeden"}


@dataclass(frozen=True)
class ProvenCase:
    """Positions in the doc. The group includes its preposition: "durch diese Straßen"."""

    case: Case
    rule: CaseRule
    group: tuple[int, ...]
    decided_by: int


def prove_cases(nlp: Language, doc: Doc) -> Iterator[ProvenCase]:
    for token in doc:
        words = _group_of(token)
        proof = _proof(words) if words else None
        if proof is None:
            continue
        case, rule, decided_by = proof
        if not all(_model_agrees(word, case) for word in words):
            continue
        if rule is CaseRule.OBJECT and not _survives_a_swap(nlp, words):
            continue
        preposition = _preposition_before(words)
        whole = [preposition, *words] if preposition is not None else words
        yield ProvenCase(case, rule, tuple(word.i for word in whole), decided_by.i)


def _group_of(token: SpacyToken) -> list[SpacyToken] | None:
    """A pronoun, or a noun with the article and the adjectives right before it."""
    if token.lower_ in CLEAR_PRONOUNS or token.lower_ in UNCLEAR_PRONOUNS:
        return [token] if token.pos_ == "PRON" else None
    if token.pos_ not in {"NOUN", "PROPN"}:
        return None
    first = token.i
    while (
        first > 0
        and token.doc[first - 1].head == token
        and token.doc[first - 1].pos_ in {"DET", "ADJ", "NUM"}
    ):
        first -= 1
    return list(token.doc[first : token.i + 1])


def _model_agrees(word: SpacyToken, case: Case) -> bool:
    found = word.morph.get("Case")
    if not found:  # numbers have none; a noun or an article always should
        return word.pos_ == "NUM"
    return MODEL_CASE.get(found[0]) == case


def _proof(words: list[SpacyToken]) -> tuple[Case, CaseRule, SpacyToken] | None:
    possible = _cases_by_form(words)
    preposition = _preposition_before(words)
    if preposition is not None:
        proof = _by_preposition(preposition, words, possible)
    elif len(possible) == 1:
        proof = (next(iter(possible)), CaseRule.FORM, words[0])
    else:
        proof = _by_verb(words)
    # "mit die" is a mistake in the lyrics or in the analysis
    return proof if proof and proof[0] in possible else None


def _by_preposition(
    preposition: SpacyToken, words: list[SpacyToken], possible: set[Case]
) -> tuple[Case, CaseRule, SpacyToken] | None:
    name = preposition.lower_
    if name in FIXED_PREPOSITIONS:
        return FIXED_PREPOSITIONS[name], CaseRule.PREPOSITION, preposition
    if name in JOINED_PREPOSITIONS:
        return JOINED_PREPOSITIONS[name], CaseRule.JOINED_PREPOSITION, preposition
    if name in TWO_WAY_PREPOSITIONS and len(possible) == 1:
        return next(iter(possible)), CaseRule.TWO_WAY_PREPOSITION, words[0]
    return None


def _by_verb(words: list[SpacyToken]) -> tuple[Case, CaseRule, SpacyToken] | None:
    noun = words[-1]
    verb = noun.head
    if verb.pos_ not in {"VERB", "AUX"}:
        return None
    if noun.dep_ == "da" and verb.lemma_.lower() in DATIVE_VERBS:
        return DAT, CaseRule.VERB, verb
    if noun.dep_ == "oa" and noun.lower_ not in UNCLEAR_PRONOUNS and noun.lemma_.lower() not in TIMES:
        subject = _clear_subject(verb)
        if (
            subject is not None
            and not _has_linking_verb(verb)
            and _is_only_object(noun)
            and not _runs_on(noun)
        ):
            return AKK, CaseRule.OBJECT, subject
    return None


def _survives_a_swap(nlp: Language, words: list[SpacyToken]) -> bool:
    """A name looks the same in every case, so the model has to judge by the sentence alone.

    With "Ich singe, meine Stimme bricht" written without its comma, "Peter" becomes the subject.
    """
    doc, first, last = words[0].doc, words[0].i, words[-1].i
    before, after = doc[:first].text_with_ws, doc[last + 1 :].text
    swapped = nlp(f"{before}{NAME} {after}".strip())
    return any(token.idx == len(before) and token.dep_ == "oa" for token in swapped)


def _clear_subject(verb: SpacyToken) -> SpacyToken | None:
    """The subject may hang on a helper: "Ich will deine Hand halten"."""
    clause = [verb]
    while clause[-1].dep_ == "oc" and clause[-1].head.pos_ in {"VERB", "AUX"}:
        clause.append(clause[-1].head)
    subjects = [child for part in clause for child in part.children if child.dep_ == "sb"]
    return subjects[0] if len(subjects) == 1 and subjects[0].lower_ in CLEAR_SUBJECTS else None


def _is_only_object(noun: SpacyToken) -> bool:
    """ "Ich brauche dich, Baby": the second one is only spoken to."""
    return sum(child.dep_ in {"oa", "oa2"} for child in noun.head.children) == 1


def _runs_on(noun: SpacyToken) -> bool:
    """Lyrics leave out commas: in "Ich weiß die Antwort kommt" the answer isn't known, it comes."""
    for word in noun.doc[noun.i + 1 :]:
        if word.is_punct or word.tag_ in {"KON", "KOUS", "PRELS", "PWS", "PWAV"}:
            return False
        if word.tag_ in FINITE and word != noun.head and word not in noun.head.ancestors:
            return True
    return False


def _has_linking_verb(verb: SpacyToken) -> bool:
    parts = [verb, *(child for child in verb.children if child.dep_ == "oc")]
    return any(part.lemma_.lower() in LINKING_VERBS for part in parts)


def _preposition_before(words: list[SpacyToken]) -> SpacyToken | None:
    """Only a preposition that governs the group: not "zu" in "zu müde", nor "wie" in "wie die Sterne"."""
    if words[0].i == 0:
        return None
    before = words[0].nbor(-1)
    governs = words[-1].head == before and before.tag_ in {"APPR", "APPRART"}
    return before if governs else None


def _cases_by_form(words: list[SpacyToken]) -> set[Case]:
    """Which of the two cases the spelling allows. Nominative and genitive count where they matter:
    "der Stadt" is Dativ or Genitiv, but after a two-way preposition only Dativ is left."""
    first, noun = words[0], words[-1]
    if first.lower_ in CLEAR_PRONOUNS:
        return {CLEAR_PRONOUNS[first.lower_]}
    if first == noun or first.pos_ != "DET":
        return {AKK, DAT}
    article = first.lower_
    governed = _preposition_before(words) is not None
    if article.endswith("em"):
        return {DAT}
    if article.endswith("en"):
        # masculine Akkusativ, or Dativ plural, whose noun ends in -n or -s: "den Wald", "den Wäldern"
        plural = article not in ONLY_SINGULAR and noun.lower_.endswith(("n", "s"))
        return {AKK, DAT} if plural else {AKK}
    if article.endswith("er") and article not in {"unser", "euer"}:
        return {DAT} if governed else {AKK, DAT}
    # die, das, eine, mein: never Dativ, but only a preposition rules out the subject
    return {AKK} if governed else {AKK, DAT}
