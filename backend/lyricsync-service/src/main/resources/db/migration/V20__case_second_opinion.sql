-- What an AI says about the same words, without knowing our answer. NULL: not asked, or no answer.
-- It decides nothing: it only shows the admin where to look (ADR-0016).
ALTER TABLE catalog.case_group ADD COLUMN second_opinion VARCHAR(10)
    CHECK (second_opinion IN ('AKKUSATIV', 'DATIV', 'OTHER', 'UNSURE'));
