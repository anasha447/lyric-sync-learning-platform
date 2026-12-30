-- Published songs of a normal size: 50 lines with 7 words each, every word with three meanings.
--   psql -v songs=600 < songs.sql
BEGIN;
INSERT INTO dictionary.dictionary_entry (lemma, part_of_speech, gender, meanings, source)
SELECT 'Wort' || n, 'NOUN', 'NEUTER',
       ARRAY['word number ' || n, 'a unit of language that has a meaning', 'something that somebody says or promises'], 'wiktionary'
FROM generate_series(1, 20000) n;
INSERT INTO catalog.artist (name) VALUES ('Testchor');
INSERT INTO catalog.song (title, artist_id, language_code, cefr_level, duration_ms, license_type, license_note,
                          audio_key, slug, status, published_at)
SELECT 'Lied ' || n, (SELECT id FROM catalog.artist WHERE name = 'Testchor'), 'de', 'A2', 200000, 'public_domain', 'test',
       'audio/' || n || '.mp3', 'lied-' || n, 'PUBLISHED', now()
FROM generate_series(1, :songs) n;
INSERT INTO catalog.song_line (song_id, line_index, raw_text, start_ms, end_ms, contextual_translation)
SELECT id, n, 'Ich rufe dich heute Abend wieder an', n * 4000, n * 4000 + 3900, 'I will call you again this evening'
FROM catalog.song, generate_series(0, 49) n;
CREATE TEMPORARY TABLE entry ON COMMIT DROP AS
SELECT id, lemma, row_number() OVER () - 1 AS n FROM dictionary.dictionary_entry WHERE lemma LIKE 'Wort%';
CREATE INDEX ON entry (n);
ANALYZE entry;
INSERT INTO catalog.token (id, line_id, token_index, surface, lemma, part_of_speech, morph, char_start, char_end,
                           dictionary_entry_id, match_status)
SELECT gen_random_uuid(), line.id, t, 'Wort', entry.lemma, 'NOUN', '{"Case": "Nom", "Gender": "Neut", "Number": "Sing"}',
       t * 5, t * 5 + 4, entry.id, 'MATCHED'
FROM (SELECT id, row_number() OVER () AS n FROM catalog.song_line) line
CROSS JOIN generate_series(0, 6) t
JOIN entry ON entry.n = (line.n * 7 + t) % 20000;
COMMIT;
ANALYZE;
