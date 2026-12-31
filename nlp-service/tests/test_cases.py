"""Akkusativ and Dativ, proven twice: by the model and by a fixed grammar rule."""

import re
from pathlib import Path

import pytest

from nlp.analysis import analyse_lines
from nlp.models import AnalyzedLine, LineIn

MARKED = re.compile(r"\{(\w) ([^}]*)\}")
NAMES = {"A": "AKKUSATIV", "D": "DATIV"}


def analyse(german, *texts: str) -> list[AnalyzedLine]:
    return analyse_lines(german, [LineIn(index=i, text=text) for i, text in enumerate(texts)])


def cases_of(german, text: str) -> list[tuple[str, str, str, str]]:
    """(words, case, rule, the word that settles it)"""
    [line] = analyse(german, text)
    return [
        (
            " ".join(token.text for token in line.tokens[group.first_token : group.last_token + 1]),
            group.case,
            group.rule,
            line.tokens[group.decided_by].text,
        )
        for group in line.cases
    ]


@pytest.mark.parametrize(
    ("text", "expected"),
    [
        ("Ich hab dich gesehen", ("dich", "AKKUSATIV", "FORM", "dich")),
        ("Ich folge dem Licht", ("dem Licht", "DATIV", "FORM", "dem")),
        (
            "Ich lauf durch diese leeren Straßen",
            ("durch diese leeren Straßen", "AKKUSATIV", "PREPOSITION", "durch"),
        ),
        ("Ich spiele mit den Kindern", ("mit den Kindern", "DATIV", "PREPOSITION", "mit")),
        ("Wir tanzen im Regen", ("im Regen", "DATIV", "JOINED_PREPOSITION", "im")),
        ("Ich geh in die Stadt", ("in die Stadt", "AKKUSATIV", "TWO_WAY_PREPOSITION", "die")),
        ("Ich wohne in der Stadt", ("in der Stadt", "DATIV", "TWO_WAY_PREPOSITION", "der")),
        ("Diese Stadt gehört uns", ("uns", "DATIV", "VERB", "gehört")),
        ("Ich verstehe deine Sprache", ("deine Sprache", "AKKUSATIV", "OBJECT", "verstehe")),
        ("Ich will deine Hand halten", ("deine Hand", "AKKUSATIV", "OBJECT", "halten")),
    ],
)
def test_each_rule_says_what_proves_the_case(german, text, expected):
    assert cases_of(german, text) == [expected]


@pytest.mark.parametrize(
    "text",
    [
        "Ich bin zu müde, um zu tanzen",
        "Du bist die Sonne",
        "Ich will die Sonne sein",
        "Du strahlst wie die Sterne",
        "Die Nacht vergeht",
        "Wir drehen uns",
        "Wir fahren in den Süden",  # could be the plural of a word like Wagen; the ending doesn't tell
        "Oh la la la",
        "",
    ],
)
def test_without_proof_there_is_no_answer(german, text):
    assert cases_of(german, text) == []


def test_positions_count_words_not_punctuation(german):
    [line] = analyse(german, "Oh, la la, ich lauf ... durch diese Straßen!")
    [group] = line.cases
    assert [token.text for token in line.tokens[group.first_token : group.last_token + 1]] == [
        "durch",
        "diese",
        "Straßen",
    ]


# --- how good it is ---


def test_no_wrong_case_in_lines_the_rules_were_not_written_for(german):
    """First run: 163 of 229 words, none wrong. The stricter object rule for run-on lines cost 10 of them."""
    source = (Path(__file__).parent / "cases.txt").read_text(encoding="utf-8").splitlines()
    marked = [line for line in source if line and not line.startswith("#")]
    known = found = 0
    wrong = []
    for text, line in zip(
        marked, analyse(german, *(MARKED.sub(r"\2", text) for text in marked)), strict=True
    ):
        answers = _answers(text)
        known += sum(case in NAMES for case in answers.values())
        for group in line.cases:
            for token in line.tokens[group.first_token : group.last_token + 1]:
                if token.pos == "ADP":
                    continue
                if NAMES.get(answers.get(token.start)) == group.case:
                    found += 1
                else:
                    wrong.append(f"{token.text} in: {MARKED.sub(r'\2', text)}")
    assert wrong == []
    assert known == 229
    assert found >= 150


def _answers(text: str) -> dict[int, str]:
    """Where each marked word starts in the plain line → its case."""
    answers, plain_start, position = {}, 0, 0
    for mark in MARKED.finditer(text):
        plain_start += mark.start() - position
        for word in re.finditer(r"\S+", mark[2]):
            answers[plain_start + word.start()] = mark[1]
        plain_start += len(mark[2])
        position = mark.end()
    return answers


# Lyrics leave out commas, so a subject can stand where an object usually does. On the right: words that
# are no object, whatever it looks like.
TRAPS = {
    "Du die Sonne und ich der Mond": "Sonne Mond",
    "Ich bin hier und die Sonne scheint": "Sonne",
    "Ich weiß die Antwort kommt": "Antwort",
    "Ich singe meine Stimme bricht": "Stimme",
    "Wir lachen die Sterne funkeln": "Sterne",
    "Ich schlafe die Stadt ist still": "Stadt",
    "Wir tanzen die Lichter gehen aus": "Lichter",
    "Du lachst mein Herz bricht": "Herz",
    "Er scheint die Antwort zu sein": "Antwort",
    "Ich will die Sonne sein": "Sonne",
    "Du kannst mein Zuhause werden": "Zuhause",
    "Ich war einmal das Kind": "Kind",
    "Wir sind geblieben die Kinder der Nacht": "Kinder Nacht",
    "Ich höre die Musik spielt": "Musik",
    "Ich seh die Welt dreht sich": "Welt",
    "Wir zwei die Könige der Nacht": "Könige Nacht",
    "Ich rufe Mama komm nach Haus": "Mama",
    "Du bist gegangen die Nacht bleibt": "Nacht",
    "Ich geh und die Nacht geht mit": "Nacht",
    "Ich allein die Straße leer": "Straße",
    "Ich fühle die Liebe ist da": "Liebe",
    "Du sagst Liebe tut weh": "Liebe",
    "Wir wissen die Zeit vergeht": "Zeit",
    "Ich glaube die Leute lügen": "Leute",
    "Er nennt sich der König der Stadt": "König Stadt",
    "Du bist wie die Sonne für mich": "Sonne",
    "Ich bin so müde heute Nacht": "Nacht",
    "Wir sind wieder da die alte Band": "Band",
    "Ich träum die Sterne tanzen mit mir": "Sterne",
    "Ich warte bis die Sonne kommt": "Sonne",
    "Ich weine weil die Rosen welken": "Rosen",
    "Ich hab Angst um zu springen": "springen",
    "Ich denke an damals als die Welt noch klein war": "Welt",
    "Wie heißt du mein Kind": "Kind",
    "Du fehlst mir mein Schatz": "Schatz",
    "Ich liebe dich mein Engel": "Engel",
    "Ich brauche dich Baby": "Baby",
    "Ich hör dich Mama": "Mama",
    "Wir gehören zusammen die Nacht und ich": "Nacht",
    "Ich such dich überall meine Königin": "Königin",
    "Komm wir gehen die Nacht ist jung": "Nacht",
    "Ich atme deine Liebe trägt mich": "Liebe",
    "Ich falle deine Hand hält mich": "Hand",
    "Ich verliere mich deine Stimme ruft": "Stimme",
    "Ich vermisse dich meine Heimat": "Heimat",
    "Ich sehe die Stadt schläft": "Stadt",
    "Du weißt die Wahrheit tut weh": "Wahrheit",
    "Wir laufen die Straßen glänzen": "Straßen",
    "Ich träume die Welt steht still": "Welt",
    "Er singt die Leute klatschen": "Leute",
    "Ich lüge deine Augen lügen nicht": "Augen",
    "Wir trinken die Gläser klirren": "Gläser",
    "Ich spüre mein Puls rast": "Puls",
    "Ich hoffe die Tür geht auf": "Tür",
    "Du schweigst deine Blicke reden": "Blicke",
    "Ich renne die Angst rennt mit": "Angst",
    "Wir küssen uns die Lichter flackern": "Lichter",
    "Ich gebe dir alles meine Liebe": "Liebe",
    "Ich bleibe deine Frau": "Frau",
    "Du warst mein Leben": "Leben",
    "Du wirst die Liebe meines Lebens": "Liebe Lebens",
    "Ich wäre gern deine Nummer eins": "Nummer",
    "Wir waren jung die Nacht war lang": "Nacht",
    "Ich habe recht die Sonne lacht": "Sonne",
    "Du hörst mich nicht die Musik ist zu laut": "Musik",
    "Ich sag es dir die Zeit ist um": "Zeit",
    "Ich frage mich ob die Liebe bleibt": "Liebe",
    "Wir schreien Freiheit ist alles": "Freiheit",
    "Ich stehe hier das Haus ist leer": "Haus",
    "Du gehst fort die Tränen kommen": "Tränen",
    "Wir haben Zeit die Nacht gehört uns": "Nacht",
    "Ich will tanzen die Band spielt laut": "Band",
    "Du bist mir so nah mein Herz": "Herz",
    "Ich danke dir Mutter": "Mutter",
    "Er liebt sie nicht mehr die Frau weint": "Frau",
    "Ich hab gewartet die Uhr tickt": "Uhr",
    "Man sagt die Liebe macht blind": "Liebe",
    "Wir glauben die Erde dreht sich für uns": "Erde",
}


def test_run_on_lines_do_not_turn_subjects_into_objects(german):
    fooled = []
    for (text, subjects), line in zip(TRAPS.items(), analyse(german, *TRAPS), strict=True):
        for group in line.cases:
            words = {token.text for token in line.tokens[group.first_token : group.last_token + 1]}
            if words & set(subjects.split()):
                fooled.append(text)
    assert fooled == []
