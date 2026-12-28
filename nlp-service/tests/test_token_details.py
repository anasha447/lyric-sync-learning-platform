"""Offsets, morphology, contractions and separable verbs, on the kind of lines songs really have."""

import pytest

from nlp.analysis import analyse_lines
from nlp.models import LineIn, Token


def tokens_of(german, text: str) -> list[Token]:
    [line] = analyse_lines(german, [LineIn(index=0, text=text)])
    return line.tokens


def pairs_of(german, text: str) -> list[tuple[str, str, str]]:
    """(verb, prefix, separable lemma) for each pair, after checking that both halves agree."""
    tokens = tokens_of(german, text)
    pairs = []
    for token in tokens:
        if token.partner_index is None:
            assert token.separable_lemma is None
            continue
        partner = tokens[token.partner_index]
        assert partner.partner_index == token.index
        assert partner.separable_lemma == token.separable_lemma
        if token.index < partner.index:
            pairs.append((token.text, partner.text, token.separable_lemma))
    return pairs


# --- offsets ---


@pytest.mark.parametrize(
    "text",
    ["Am Brunnen, vor dem Tore!", "  Ich träumt' in seinem Schatten", "Wenn's regnet, geht's mir gut"],
)
def test_offsets_cut_the_token_out_of_the_line(german, text):
    for token in tokens_of(german, text):
        assert text[token.start : token.end] == token.text


def test_offsets_count_like_java_and_javascript(german):
    # an emoji is one character in Python but two UTF-16 units in Java and the browser
    [ich, *_] = [t for t in tokens_of(german, "🎵 Ich singe") if t.text == "Ich"]
    assert (ich.start, ich.end) == (3, 6)


# --- morphology ---


def test_nouns_carry_gender_number_and_case(german):
    brunnen = tokens_of(german, "Am Brunnen vor dem Tore")[1]
    assert brunnen.morph == {"Case": "Dat", "Gender": "Masc", "Number": "Sing"}


def test_words_without_grammar_have_an_empty_morph(german):
    morgen = tokens_of(german, "Ich rufe dich morgen an")[3]
    assert (morgen.text, morgen.morph) == ("morgen", {})


# --- contractions ---


@pytest.mark.parametrize("apostrophe", ["'", "’"])
def test_an_attached_es_is_its_own_token(german, apostrophe):
    tokens = tokens_of(german, f"Wie geht{apostrophe}s dir")
    assert [(t.text, t.lemma, t.pos) for t in tokens[1:3]] == [
        ("geht", "gehen", "VERB"),
        (f"{apostrophe}s", "es", "PRON"),
    ]


def test_a_merged_article_stays_one_token(german):
    am = tokens_of(german, "Am Brunnen vor dem Tore")[0]
    assert (am.text, am.lemma) == ("Am", "an")


# --- separable verbs ---


@pytest.mark.parametrize(
    ("text", "pairs"),
    [
        ("Ich rufe dich an", [("rufe", "an", "anrufen")]),
        ("Ich rufe dich morgen wieder an", [("rufe", "an", "anrufen")]),
        ("Sie machte die Augen zu", [("machte", "zu", "zumachen")]),
        ("Er fängt an und hört nicht auf", [("fängt", "an", "anfangen"), ("hört", "auf", "aufhören")]),
        # songs drop endings: the lemma must still be a dictionary word
        ("Ich steh auf und geh weg", [("steh", "auf", "aufstehen"), ("geh", "weg", "weggehen")]),
        # commands, which spaCy takes for nouns, names or adverbs at the start of a line
        ("Ruf mich an, wenn du kommst", [("Ruf", "an", "anrufen")]),
        ("Wach auf, mein Herzens Schöne", [("Wach", "auf", "aufwachen")]),
        ("Komm herein und setz dich hin", [("Komm", "herein", "hereinkommen"), ("setz", "hin", "hinsetzen")]),
        ("Nimm mich mit", [("Nimm", "mit", "mitnehmen")]),
        ("Gib nicht auf", [("Gib", "auf", "aufgeben")]),
    ],
)
def test_a_split_verb_is_paired_with_its_prefix(german, text, pairs):
    assert pairs_of(german, text) == pairs


@pytest.mark.parametrize(
    "text",
    [
        "Ich möchte dich anrufen",  # not split
        "Am Brunnen vor dem Tore",  # prepositions, not prefixes
        "Die Gedanken sind frei",
        "Das Licht geht auf der Straße",
    ],
)
def test_nothing_is_paired_without_a_split_verb(german, text):
    assert pairs_of(german, text) == []


def test_a_command_mistaken_for_a_noun_becomes_a_verb(german):
    ruf = tokens_of(german, "Ruf mich an, wenn du kommst")[0]
    assert (ruf.lemma, ruf.pos) == ("rufen", "VERB")
    assert "Gender" not in ruf.morph  # or it would be coloured like a noun


def test_weisst_du_is_about_knowing_not_whitening(german):
    assert tokens_of(german, "Weißt du noch, wie wir uns fanden?")[0].lemma == "wissen"
