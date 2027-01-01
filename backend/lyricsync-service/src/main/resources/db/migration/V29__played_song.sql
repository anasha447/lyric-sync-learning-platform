-- Which songs give words for the review (PROJECT_SPEC 5.3). Unlike started_song it keeps completed songs too.
CREATE TABLE learning.played_song (
    learner_id UUID        NOT NULL REFERENCES learning.learner (account_id) ON DELETE CASCADE,
    song_id    UUID        NOT NULL,
    played_on  DATE        NOT NULL, -- the learner's day; a picked word that rested waits for it
    played_at  TIMESTAMPTZ NOT NULL,
    words_left INT         NOT NULL CHECK (words_left BETWEEN 0 AND 5), -- full again on the next day it is played
    PRIMARY KEY (learner_id, song_id)
);

-- Finished songs already gave their words.
INSERT INTO learning.played_song (learner_id, song_id, played_on, played_at, words_left)
SELECT learner_id, song_id, completed_at::date, completed_at, 0 FROM learning.song_completion;
