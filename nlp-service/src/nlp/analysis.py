"""Turning lyric lines into tokens. Pure: takes a loaded spaCy pipeline, knows nothing about HTTP."""

from collections.abc import Sequence

from spacy.language import Language
from spacy.tokens import Doc
from spacy.tokens import Token as SpacyToken

from nlp.cases import prove_cases
from nlp.models import AnalyzedLine, CaseGroup, LineIn, Token
from nlp.pipeline import STRAIGHT_APOSTROPHES
from nlp.verbs import VERBS, infinitive, pair_separable_verbs

# All at once, the longest allowed song needs 1.2 GB; in groups of 50 it's half of that, and faster.
LINES_AT_ONCE = 50


def analyse_lines(nlp: Language, lines: Sequence[LineIn]) -> list[AnalyzedLine]:
    """Each line's word tokens, in the order the lines came in.

    `nlp.pipe` processes the lines in batches, which is much faster than one call per line.
    """
    texts = (line.text.translate(STRAIGHT_APOSTROPHES) for line in lines)
    docs = nlp.pipe(texts, batch_size=LINES_AT_ONCE)
    return [
        AnalyzedLine(index=line.index, tokens=_tokens(line.text, doc), cases=_cases(nlp, doc))
        for line, doc in zip(lines, docs, strict=True)
    ]


def is_word(token: SpacyToken) -> bool:
    """Has a letter or digit: not punctuation, spaces or an emoji."""
    return any(char.isalnum() for char in token.text)


def _cases(nlp: Language, doc: Doc) -> list[CaseGroup]:
    index_of = {token.i: index for index, token in enumerate(filter(is_word, doc))}
    return [
        CaseGroup(
            case=proven.case,
            rule=proven.rule,
            first_token=index_of[proven.group[0]],
            last_token=index_of[proven.group[-1]],
            decided_by=index_of[proven.decided_by],
        )
        for proven in prove_cases(nlp, doc)
    ]


def _tokens(text: str, doc: Doc) -> list[Token]:
    words = [token for token in doc if is_word(token)]
    index_of = {token.i: index for index, token in enumerate(words)}
    pairs = pair_separable_verbs(doc)

    tokens = [_token(text, token, index, split=token.i in pairs) for index, token in enumerate(words)]
    for verb_position, prefix_position in pairs.items():
        verb, prefix = tokens[index_of[verb_position]], tokens[index_of[prefix_position]]
        verb.partner_index, prefix.partner_index = prefix.index, verb.index
        verb.separable_lemma = prefix.separable_lemma = prefix.text.lower() + verb.lemma
    return tokens


def _token(text: str, token: SpacyToken, index: int, *, split: bool) -> Token:
    start, end = token.idx, token.idx + len(token)
    # a word with a split-off prefix is a verb, whatever the model took it for
    corrected = split and token.pos_ not in VERBS
    is_verb = split or token.pos_ in VERBS
    is_participle = "Part" in token.morph.get("VerbForm")
    return Token(
        index=index,
        text=text[start:end],
        start=_utf16_length(text[:start]),
        end=_utf16_length(text[:end]),
        lemma=infinitive(token.text, token.lemma_) if is_verb and not is_participle else token.lemma_,
        pos="VERB" if corrected else token.pos_,
        # the grammar of the noun it was mistaken for would be wrong for the verb
        morph={} if corrected else token.morph.to_dict(),
    )


def _utf16_length(text: str) -> int:
    """Length as Java and JavaScript count it, where an emoji is two units, not one."""
    return len(text.encode("utf-16-le")) // 2
