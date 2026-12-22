"""How well separable verbs are found on lines the rules weren't written for.

The expected answers were fixed before the first run, which scored 35 of 40 (plain spaCy: 21).
Don't tune rules to these lines: the score would stop saying anything about new songs.
"""

from nlp.analysis import analyse_lines
from nlp.models import LineIn

LINES: dict[str, str | None] = {
    "Der Mond geht auf am Himmelszelt": "aufgehen",
    "Die Sonne geht unter hinter dem Berg": "untergehen",
    "Mach die Tür zu": "zumachen",
    "Mach das Fenster auf": "aufmachen",
    "Komm zurück zu mir": "zurückkommen",
    "Geh nicht fort": "fortgehen",
    "Bleib stehn und hör mir zu": "zuhören",
    "Hör mir zu, mein Kind": "zuhören",
    "Sieh mich an": "ansehen",
    "Schau mich nicht so an": "anschauen",
    "Ich denk an dich": None,
    "Ich gebe niemals auf": "aufgeben",
    "Wir ziehen in die weite Welt hinaus": "hinausziehen",
    "Der Wind weht die Blätter weg": "wegwehen",
    "Du lachst mich aus": "auslachen",
    "Er kehrt nie wieder heim": "heimkehren",
    "Die Zeit läuft uns davon": "davonlaufen",
    "Steh auf, die Vögel singen": "aufstehen",
    "Zieh dich warm an": "anziehen",
    "Lass mich los": "loslassen",
    "Halt mich fest": "festhalten",
    "Wir tanzen und die Welt dreht sich weiter": "weiterdrehen",
    "Sie lädt mich zum Tanzen ein": "einladen",
    "Das Lied hört niemals auf": "aufhören",
    "Schalt das Licht aus": "ausschalten",
    "Ich lauf dir hinterher": "hinterherlaufen",
    "Fang noch einmal von vorne an": "anfangen",
    "Ich schlafe heute nicht ein": "einschlafen",
    "Da kommt der Frühling an": "ankommen",
    "Pass auf dich auf": "aufpassen",
    "Auf der Mauer auf der Lauer": None,
    "Ich warte auf den Zug": None,
    "Mit dem Rad fahr ich nach Haus": None,
    "Wir sind zu zweit allein": None,
    "Das Haus ist zu groß für mich": None,
    "Er ist aus Holz gemacht": None,
    "An der Saale hellem Strande": None,
    "Ein Männlein steht im Walde": None,
    "Weißt du, wie viel Sternlein stehen": None,
    "Hoch auf dem gelben Wagen": None,
}


def test_separable_verbs_on_unseen_lines(german):
    analysed = analyse_lines(german, [LineIn(index=i, text=text) for i, text in enumerate(LINES)])
    found = [{token.separable_lemma for token in line.tokens} - {None} for line in analysed]
    expected = [{lemma} - {None} for lemma in LINES.values()]

    misses = [text for text, f, e in zip(LINES, found, expected, strict=True) if f != e]
    assert len(misses) <= 5, misses

    # a wrong pair shows a learner a wrong word, which is worse than a missing one
    false_pairs = [text for text, f, e in zip(LINES, found, expected, strict=True) if f and not e]
    assert false_pairs == []
