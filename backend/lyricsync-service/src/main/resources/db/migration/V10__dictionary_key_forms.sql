-- What the word card shows next to the meanings, ready to read: "die Bäume", and "er geht", "er ging",
-- "er ist gegangen". Null when the dictionary has no form we can be sure of.
ALTER TABLE dictionary.dictionary_entry
    ADD COLUMN plural TEXT,
    ADD COLUMN present_tense TEXT,
    ADD COLUMN past_tense TEXT,
    ADD COLUMN perfect_tense TEXT,
    ADD CONSTRAINT dictionary_entry_only_nouns_have_a_plural
        CHECK (plural IS NULL OR part_of_speech IN ('NOUN', 'PROPER_NOUN')),
    ADD CONSTRAINT dictionary_entry_only_verbs_have_tenses
        CHECK (num_nonnulls(present_tense, past_tense, perfect_tense) = 0 OR part_of_speech = 'VERB');
