-- What an admin decided about a word. Tokens are deleted and written again with every analysis, so the decision
-- is kept apart from them, at a place that stays: the line and where the word starts in it.
CREATE TABLE catalog.word_correction (
    line_id             UUID NOT NULL REFERENCES catalog.song_line (id) ON DELETE CASCADE,
    char_start          INT  NOT NULL,
    surface             TEXT NOT NULL,
    dictionary_entry_id UUID,           -- NULL: a word without an entry, such as a name or a sound
    lemma               TEXT,
    gender              VARCHAR(4) CHECK (gender IN ('Masc', 'Fem', 'Neut')),
    meanings            TEXT[] CHECK (cardinality(meanings) BETWEEN 1 AND 3),   -- NULL: the dictionary's first ones
    PRIMARY KEY (line_id, char_start),
    CHECK ((dictionary_entry_id IS NULL) = (lemma IS NULL)),
    CHECK (meanings IS NULL OR dictionary_entry_id IS NOT NULL)
);

-- IGNORED: an admin looked at it, and it needs no meaning
ALTER TABLE catalog.token DROP CONSTRAINT token_match_status_check;
ALTER TABLE catalog.token ADD CONSTRAINT token_match_status_check CHECK (match_status IN ('MATCHED', 'UNMATCHED', 'IGNORED'));
ALTER TABLE catalog.token ADD COLUMN meanings TEXT[];   -- chosen for this line; NULL: the dictionary's first ones
