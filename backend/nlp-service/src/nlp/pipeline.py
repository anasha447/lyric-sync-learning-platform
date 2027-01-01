"""Loading the spaCy pipeline, tuned for how songs are written."""

import spacy
from spacy.language import Language
from spacy.util import compile_suffix_regex

MODEL = "de_core_news_md"

# The model was trained on newspapers, which use straight apostrophes. One character for one
# character, so offsets stay the same.
STRAIGHT_APOSTROPHES = str.maketrans({"’": "'", "‘": "'", "´": "'", "`": "'"})


def load_pipeline() -> Language:
    """The German model, also splitting an attached "es" off its word: geht's → geht + 's.

    As one token the model has never seen "geht's", and no dictionary has an entry for it.
    """
    nlp = spacy.load(MODEL)
    nlp.tokenizer.suffix_search = compile_suffix_regex([*nlp.Defaults.suffixes, "'s"]).search
    return nlp
