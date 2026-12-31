-- Accounts that were deleted. A login token still works for some minutes after that, and the news about a new
-- account can arrive late: neither may bring the learner back. The id alone says nothing about a person, and the
-- row is deleted after 30 days.
CREATE TABLE learning.deleted_account (
    account_id UUID PRIMARY KEY,
    deleted_at TIMESTAMPTZ NOT NULL
);
