-- The learning side of an account. account_id belongs to the identity-service, song_id to the catalog: other
-- modules' tables, so there are no foreign keys to them.
CREATE SCHEMA learning;

CREATE TABLE learning.learner (
    account_id        UUID PRIMARY KEY,
    display_name      VARCHAR(30),
    cefr_level        VARCHAR(2) CHECK (cefr_level IN ('A1', 'A2', 'B1', 'B2')),
    learning_reasons  TEXT[]           NOT NULL,
    daily_goal        INT              NOT NULL CHECK (daily_goal > 0),   -- reviews a day
    timezone          TEXT             NOT NULL,
    playback_speed    DOUBLE PRECISION NOT NULL,
    gender_colours    BOOLEAN          NOT NULL,
    hints_seen        TEXT[]           NOT NULL,
    created_at        TIMESTAMPTZ      NOT NULL,
    guest_imported_at TIMESTAMPTZ      -- the data of the guest is taken over only once
);

CREATE TABLE learning.song_completion (
    learner_id   UUID        NOT NULL REFERENCES learning.learner (account_id) ON DELETE CASCADE,
    song_id      UUID        NOT NULL,
    completed_at TIMESTAMPTZ NOT NULL,   -- the first time
    PRIMARY KEY (learner_id, song_id)
);
