-- Songs a learner wants to find again. No foreign key to the song: that table belongs to another module.
CREATE TABLE learning.favourite (
    learner_id UUID        NOT NULL REFERENCES learning.learner (account_id) ON DELETE CASCADE,
    song_id    UUID        NOT NULL,
    added_at   TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (learner_id, song_id)
);
