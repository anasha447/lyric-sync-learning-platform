-- Recognising a word and writing it are different skills: word cards and "Fill the gap" keep their own progress.
CREATE TABLE learning.review_progress (
    card_id        UUID       NOT NULL REFERENCES learning.review_card (id) ON DELETE CASCADE,
    exercise       VARCHAR(4) NOT NULL CHECK (exercise IN ('CARD', 'GAP')),
    known_in_a_row INT        NOT NULL CHECK (known_in_a_row BETWEEN 0 AND 5),
    due_on         DATE,      -- the learner's day; empty once the word is learned
    removed_at     TIMESTAMPTZ, -- kept, so that no song brings the word again; the other exercise goes on
    PRIMARY KEY (card_id, exercise),
    CHECK ((due_on IS NULL) = (known_in_a_row = 5))
);

INSERT INTO learning.review_progress (card_id, exercise, known_in_a_row, due_on, removed_at)
SELECT id, 'CARD', known_in_a_row, due_on, removed_at FROM learning.review_card
UNION ALL
SELECT id, 'GAP', 0, CURRENT_DATE, removed_at FROM learning.review_card;

ALTER TABLE learning.review_card DROP COLUMN known_in_a_row, DROP COLUMN due_on, DROP COLUMN removed_at;

ALTER TABLE learning.review_log ADD COLUMN exercise VARCHAR(4) NOT NULL DEFAULT 'CARD' CHECK (exercise IN ('CARD', 'GAP'));
ALTER TABLE learning.review_log ALTER COLUMN exercise DROP DEFAULT;
ALTER TABLE learning.review_log DROP CONSTRAINT review_log_pkey, ADD PRIMARY KEY (card_id, exercise, day);
