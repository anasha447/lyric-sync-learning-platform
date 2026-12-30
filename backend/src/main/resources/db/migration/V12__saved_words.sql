-- The words a learner wants to keep. Entries, songs and lines belong to other modules, so there are no
-- foreign keys to them (ADR-0002).
CREATE TABLE learning.saved_word (
    id                  UUID PRIMARY KEY,
    learner_id          UUID        NOT NULL REFERENCES learning.learner (account_id) ON DELETE CASCADE,
    dictionary_entry_id UUID        NOT NULL,
    created_at          TIMESTAMPTZ NOT NULL,
    UNIQUE (learner_id, dictionary_entry_id)
);

-- Where a word was heard. The line and not the token: a new analysis gives every token a new id, lines keep theirs.
CREATE TABLE learning.sighting (
    saved_word_id UUID        NOT NULL REFERENCES learning.saved_word (id) ON DELETE CASCADE,
    line_id       UUID        NOT NULL,
    song_id       UUID        NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (saved_word_id, line_id)
);
