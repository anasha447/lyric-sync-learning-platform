-- "Continue listening": songs a learner started but didn't complete, ten at most (PROJECT_SPEC 7.12).
CREATE TABLE learning.started_song (
    learner_id  UUID        NOT NULL REFERENCES learning.learner (account_id) ON DELETE CASCADE,
    song_id     UUID        NOT NULL,
    position_ms INT         NOT NULL CHECK (position_ms >= 0),
    played_at   TIMESTAMPTZ NOT NULL,
    removed_at  TIMESTAMPTZ, -- kept for 24 hours, so the song doesn't come back too early
    PRIMARY KEY (learner_id, song_id)
);
