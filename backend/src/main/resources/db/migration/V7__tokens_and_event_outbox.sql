-- The words of each line, as the nlp-service found them.
CREATE TABLE catalog.token (
    id               UUID PRIMARY KEY,
    line_id          UUID NOT NULL REFERENCES catalog.song_line (id) ON DELETE CASCADE,
    token_index      INT  NOT NULL CHECK (token_index >= 0),
    surface          TEXT NOT NULL CHECK (surface <> ''),
    lemma            TEXT NOT NULL,
    part_of_speech   VARCHAR(10) NOT NULL,   -- Universal POS tag: NOUN, VERB, …
    morph            JSONB NOT NULL,
    char_start       INT  NOT NULL CHECK (char_start >= 0),
    char_end         INT  NOT NULL,
    separable_lemma  TEXT,
    -- the other half of a split verb; checked at commit, because both halves point at each other
    partner_token_id UUID REFERENCES catalog.token (id) DEFERRABLE INITIALLY DEFERRED,
    UNIQUE (line_id, token_index),
    CONSTRAINT token_end_after_start CHECK (char_end > char_start),
    CONSTRAINT token_partner_has_separable_lemma CHECK ((partner_token_id IS NULL) = (separable_lemma IS NULL))
);

-- The outbox: an event is stored in the same transaction as the change it reports, and removed once
-- RabbitMQ has it. The layout is Spring Modulith's (events/jdbc/schemas/v2/schema-postgresql.sql).
CREATE SCHEMA events;
CREATE TABLE events.event_publication (
    id                     UUID NOT NULL PRIMARY KEY,
    listener_id            TEXT NOT NULL,
    event_type             TEXT NOT NULL,
    serialized_event       TEXT NOT NULL,
    publication_date       TIMESTAMPTZ NOT NULL,
    completion_date        TIMESTAMPTZ,
    status                 TEXT,
    completion_attempts    INT,
    last_resubmission_date TIMESTAMPTZ
);
CREATE INDEX event_publication_serialized_event_hash_idx ON events.event_publication USING hash (serialized_event);
CREATE INDEX event_publication_by_completion_date_idx ON events.event_publication (completion_date);
