-- The words that come back. A card is a saved word, or a word picked from a song the learner finished.
CREATE TABLE learning.review_card (
    id                  UUID PRIMARY KEY,
    learner_id          UUID        NOT NULL REFERENCES learning.learner (account_id) ON DELETE CASCADE,
    dictionary_entry_id UUID        NOT NULL,
    known_in_a_row      INT         NOT NULL CHECK (known_in_a_row BETWEEN 0 AND 5),
    due_on              DATE,                   -- the learner's day; empty once the word is learned
    song_id             UUID,                   -- the song it was picked from, and its line there; a saved word has sightings
    line_id             UUID,
    created_at          TIMESTAMPTZ NOT NULL,
    removed_at          TIMESTAMPTZ,            -- kept, so that no song brings the word again
    UNIQUE (learner_id, dictionary_entry_id),
    CHECK ((due_on IS NULL) = (known_in_a_row = 5)),
    CHECK ((song_id IS NULL) = (line_id IS NULL))
);

-- Every answer, with the state before it, so the last one can be undone.
CREATE TABLE learning.review_log (
    card_id      UUID        NOT NULL REFERENCES learning.review_card (id) ON DELETE CASCADE,
    day          DATE        NOT NULL,          -- the learner's day
    known        BOOLEAN     NOT NULL,
    known_before INT         NOT NULL,
    due_before   DATE        NOT NULL,
    reviewed_at  TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (card_id, day)
);

INSERT INTO learning.review_card (id, learner_id, dictionary_entry_id, known_in_a_row, due_on, created_at)
SELECT gen_random_uuid(), learner_id, dictionary_entry_id, 0, CURRENT_DATE, created_at FROM learning.saved_word;
