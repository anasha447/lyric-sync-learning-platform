-- The dictionary module: German headwords with English meanings, and every spelling that leads to them.

CREATE SCHEMA dictionary;

CREATE TABLE dictionary.dictionary_entry (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    lemma          TEXT NOT NULL CHECK (btrim(lemma) <> ''),
    part_of_speech VARCHAR(20) NOT NULL
        CHECK (part_of_speech IN ('NOUN', 'PROPER_NOUN', 'VERB', 'ADJECTIVE', 'ADVERB', 'PREPOSITION', 'CONJUNCTION',
                                  'PRONOUN', 'DETERMINER', 'NUMERAL', 'PARTICLE', 'INTERJECTION', 'CONTRACTION')),
    gender         VARCHAR(10) CHECK (gender IN ('MASCULINE', 'FEMININE', 'NEUTER')),
    meanings       TEXT[] NOT NULL CHECK (cardinality(meanings) > 0),
    source         VARCHAR(20) NOT NULL CHECK (source IN ('wiktionary', 'manual', 'deepl')),
    CONSTRAINT dictionary_entry_only_nouns_have_gender
        CHECK (gender IS NULL OR part_of_speech IN ('NOUN', 'PROPER_NOUN')),
    -- das, der and die Band are three entries; without a gender there is only one
    CONSTRAINT dictionary_entry_identity UNIQUE NULLS NOT DISTINCT (lemma, part_of_speech, gender)
);

CREATE TABLE dictionary.dictionary_form (
    form     TEXT NOT NULL,
    entry_id UUID NOT NULL REFERENCES dictionary.dictionary_entry (id) ON DELETE CASCADE,
    tags     TEXT[] NOT NULL,
    PRIMARY KEY (form, entry_id)
);

-- lookups ignore case: a line starts with a capital letter
CREATE INDEX idx_dictionary_form_lower ON dictionary.dictionary_form (lower(form));
-- deleting an entry, and listing its forms
CREATE INDEX idx_dictionary_form_entry ON dictionary.dictionary_form (entry_id);
