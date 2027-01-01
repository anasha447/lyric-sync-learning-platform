-- Words in a proven Akkusativ or Dativ, with their preposition: "durch diese Straßen". Written again with every analysis.
CREATE TABLE catalog.case_group (
    id          UUID PRIMARY KEY,
    line_id     UUID NOT NULL REFERENCES catalog.song_line (id) ON DELETE CASCADE,
    char_start  INT  NOT NULL CHECK (char_start >= 0),
    char_end    INT  NOT NULL,
    surface     TEXT NOT NULL,
    word_case   VARCHAR(10) NOT NULL CHECK (word_case IN ('AKKUSATIV', 'DATIV')),
    rule        VARCHAR(20) NOT NULL,   -- what proves it, as in the nlp-service
    decided_by  TEXT NOT NULL,          -- the word that settles it: "durch"
    UNIQUE (line_id, char_start),
    CHECK (char_end > char_start)
);

-- What an admin decided. Kept apart, like catalog.word_correction, because the groups are deleted and written again.
-- Learners only see groups with a decision that isn't NONE.
CREATE TABLE catalog.case_decision (
    line_id     UUID NOT NULL REFERENCES catalog.song_line (id) ON DELETE CASCADE,
    char_start  INT  NOT NULL,
    surface     TEXT NOT NULL,
    decision    VARCHAR(10) NOT NULL CHECK (decision IN ('AKKUSATIV', 'DATIV', 'NONE')),
    PRIMARY KEY (line_id, char_start)
);
