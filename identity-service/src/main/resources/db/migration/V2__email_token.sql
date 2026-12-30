-- Links that we mailed to somebody. The rows of the last hour are also the limit of mails for each account.
CREATE TABLE identity.email_token (
    id         UUID PRIMARY KEY,             -- the request for the mail; sending it again keeps the id
    account_id UUID NOT NULL REFERENCES identity.account (id) ON DELETE CASCADE,
    purpose    VARCHAR(20) NOT NULL CHECK (purpose IN ('CONFIRM_EMAIL', 'RESET_PASSWORD')),
    token_hash BYTEA NOT NULL UNIQUE,        -- SHA-256; the token itself is only in the mail
    created_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    used_at    TIMESTAMPTZ
);
CREATE INDEX email_token_account_idx ON identity.email_token (account_id, created_at);
CREATE INDEX email_token_created_idx ON identity.email_token (created_at);
