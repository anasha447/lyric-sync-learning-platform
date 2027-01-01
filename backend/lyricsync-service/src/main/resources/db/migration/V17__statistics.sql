-- How often songs are heard and which words and lines are hard, as totals per day. Nothing here says who it was:
-- no account, no guest id, no IP address and no exact time. The ids belong to the catalog and the dictionary,
-- other modules' tables, so there are no foreign keys to them.
CREATE SCHEMA statistics;

CREATE TABLE statistics.song_listens (
    day          DATE   NOT NULL,
    song_id      UUID   NOT NULL,
    listens      BIGINT NOT NULL,
    full_listens BIGINT NOT NULL,
    PRIMARY KEY (song_id, day),
    CHECK (full_listens BETWEEN 0 AND listens)
);

CREATE TABLE statistics.word_lookups (
    day      DATE   NOT NULL,
    song_id  UUID   NOT NULL,
    entry_id UUID,             -- NULL: the word had no meaning
    word     TEXT   NOT NULL,  -- the base form, or for a word without a meaning the text in the song
    times    BIGINT NOT NULL CHECK (times > 0),
    UNIQUE NULLS NOT DISTINCT (song_id, day, word, entry_id)
);

CREATE TABLE statistics.line_replays (
    day     DATE   NOT NULL,
    song_id UUID   NOT NULL,
    line_id UUID   NOT NULL,
    times   BIGINT NOT NULL CHECK (times > 0),
    PRIMARY KEY (song_id, day, line_id)
);
