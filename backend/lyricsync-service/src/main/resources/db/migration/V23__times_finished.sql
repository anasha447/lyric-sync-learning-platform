-- How often a learner finished a song. Repeats before today weren't counted, so everybody starts at 1.
ALTER TABLE learning.song_completion ADD COLUMN times INT NOT NULL DEFAULT 1 CHECK (times > 0);
