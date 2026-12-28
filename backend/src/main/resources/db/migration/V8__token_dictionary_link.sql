-- Which dictionary entry a word means. Entries live in another module's schema, so this is a plain id
-- without a foreign key (ADR-0002).
ALTER TABLE catalog.token
    ADD COLUMN dictionary_entry_id UUID,
    ADD COLUMN match_status VARCHAR(10) NOT NULL DEFAULT 'UNMATCHED'
        CHECK (match_status IN ('MATCHED', 'UNMATCHED')),
    ADD CONSTRAINT token_matched_has_entry CHECK ((match_status = 'MATCHED') = (dictionary_entry_id IS NOT NULL));

-- the default was only for the words stored before linking existed
ALTER TABLE catalog.token ALTER COLUMN match_status DROP DEFAULT;
