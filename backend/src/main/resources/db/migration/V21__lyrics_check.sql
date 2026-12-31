-- An AI reads the lyrics of a new song and marks lines to listen to (ADR-0016). The song waits as a DRAFT meanwhile.
CREATE TABLE catalog.lyrics_check (
    song_id    UUID PRIMARY KEY REFERENCES catalog.song (id) ON DELETE CASCADE
        DEFERRABLE INITIALLY DEFERRED, -- JPA writes a new song only at the end of its transaction
    id         UUID        NOT NULL, -- a new one for every check, so a late answer isn't taken for the current one
    state      VARCHAR(12) NOT NULL CHECK (state IN ('WAITING', 'RUNNING', 'DONE', 'UNAVAILABLE')),
    started_at TIMESTAMPTZ NOT NULL
);

-- A mark belongs to a text, not to one line: a chorus is corrected everywhere at once.
CREATE TABLE catalog.lyrics_mark (
    id          UUID PRIMARY KEY,
    song_id     UUID    NOT NULL REFERENCES catalog.song (id) ON DELETE CASCADE,
    line_text   TEXT    NOT NULL,
    char_start  INTEGER NOT NULL CHECK (char_start >= 0),
    wrong       TEXT    NOT NULL,
    suggestions TEXT[]  NOT NULL,
    reason      TEXT    NOT NULL,
    decision    VARCHAR(8) CHECK (decision IN ('ACCEPTED', 'IGNORED')), -- NULL: open
    correction  TEXT,
    whole_line  BOOLEAN NOT NULL DEFAULT false, -- the correction replaces the line, not only the wrong words
    CHECK ((decision IS NOT DISTINCT FROM 'ACCEPTED') = (correction IS NOT NULL))
);
CREATE INDEX lyrics_mark_song ON catalog.lyrics_mark (song_id);
