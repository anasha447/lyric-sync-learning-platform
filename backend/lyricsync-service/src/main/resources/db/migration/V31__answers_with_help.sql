-- In which exercise a word comes when it waits in both: they take turns, a day each, so it never comes twice on one day.
ALTER TABLE learning.review_card ADD COLUMN turn SMALLINT NOT NULL DEFAULT 0 CHECK (turn IN (0, 1));
UPDATE learning.review_card c SET turn = numbered.place % 2
FROM (SELECT id, row_number() OVER (PARTITION BY learner_id ORDER BY created_at, id) AS place FROM learning.review_card) AS numbered
WHERE numbered.id = c.id;
ALTER TABLE learning.review_card ALTER COLUMN turn DROP DEFAULT;

-- What was difficult, never what was typed.
ALTER TABLE learning.review_log
    ADD COLUMN helped  BOOLEAN NOT NULL DEFAULT false,
    ADD COLUMN mistake VARCHAR(8) CHECK (mistake IN ('SPELLING', 'ARTICLE', 'FORM', 'MEANING', 'OTHER')),
    ADD CHECK (NOT (known AND (helped OR mistake IS NOT NULL)));
