-- The days on which a learner finished a song. song_completion keeps only the first time of each song.
CREATE TABLE learning.song_day (
    learner_id UUID NOT NULL REFERENCES learning.learner (account_id) ON DELETE CASCADE,
    day        DATE NOT NULL,       -- the learner's day
    PRIMARY KEY (learner_id, day)
);

INSERT INTO learning.song_day (learner_id, day)
SELECT DISTINCT c.learner_id, (c.completed_at AT TIME ZONE l.timezone)::date
FROM learning.song_completion c JOIN learning.learner l ON l.account_id = c.learner_id;

-- One goal for everybody now: a song or three words
ALTER TABLE learning.learner DROP COLUMN daily_goal;
