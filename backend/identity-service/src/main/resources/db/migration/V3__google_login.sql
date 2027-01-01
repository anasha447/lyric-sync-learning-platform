-- Google's permanent id of a person ("sub"). Accounts are found by it, never by the address: that can change its owner.
ALTER TABLE identity.account ADD COLUMN google_id VARCHAR(255) UNIQUE;
