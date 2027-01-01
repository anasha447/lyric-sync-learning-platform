-- Flyway creates the schema "identity" itself and keeps its history there, apart from the backend's.
CREATE TABLE identity.account (
    id                UUID PRIMARY KEY,
    email             VARCHAR(254) NOT NULL UNIQUE CHECK (email = lower(email)),
    password_hash     TEXT,                  -- empty for an account that only uses Google (ID-5.9)
    role              VARCHAR(10) NOT NULL CHECK (role IN ('MEMBER', 'ADMIN')),
    email_verified_at TIMESTAMPTZ,
    created_at        TIMESTAMPTZ NOT NULL
);

-- One sign-in in one browser. Ending a login deletes the row, and its tokens with it.
CREATE TABLE identity.login (
    id             UUID PRIMARY KEY,
    account_id     UUID NOT NULL REFERENCES identity.account (id) ON DELETE CASCADE,
    keep_signed_in BOOLEAN NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL,
    expires_at     TIMESTAMPTZ NOT NULL      -- moves with every visit
);
CREATE INDEX login_account_idx ON identity.login (account_id);
CREATE INDEX login_expires_idx ON identity.login (expires_at);

-- Every refresh token a login has had. The used ones stay, so that using one again is noticed.
CREATE TABLE identity.refresh_token (
    token_hash  BYTEA PRIMARY KEY,           -- SHA-256; the token itself is only in the browser
    login_id    UUID NOT NULL REFERENCES identity.login (id) ON DELETE CASCADE,
    created_at  TIMESTAMPTZ NOT NULL,
    replaced_at TIMESTAMPTZ
);
CREATE INDEX refresh_token_login_idx ON identity.refresh_token (login_id);

-- Counted for every address somebody tries, also for one without an account: otherwise the waiting time
-- would tell which addresses have one. Hence a hash, and no reference to the account.
CREATE TABLE identity.login_attempt (
    email_hash  BYTEA PRIMARY KEY,
    tries       INT NOT NULL CHECK (tries >= 0),
    next_try_at TIMESTAMPTZ NOT NULL
);

-- The outbox. The layout is Spring Modulith's (events/jdbc/schemas/v2/schema-postgresql.sql).
CREATE TABLE identity.event_publication (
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
CREATE INDEX event_publication_serialized_event_hash_idx ON identity.event_publication USING hash (serialized_event);
CREATE INDEX event_publication_by_completion_date_idx ON identity.event_publication (completion_date);
