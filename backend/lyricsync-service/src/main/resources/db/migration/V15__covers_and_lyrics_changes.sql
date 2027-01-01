-- A cover is stored like the audio, under the hash of its content. No song has had one yet.
ALTER TABLE catalog.song DROP COLUMN cover_image_url;
ALTER TABLE catalog.song ADD COLUMN cover_key TEXT;
ALTER TABLE catalog.song ADD COLUMN cover_note TEXT;
ALTER TABLE catalog.song ADD CONSTRAINT song_cover_note_check CHECK (cover_note IS NULL OR cover_key IS NOT NULL);

-- New lyrics keep the lines that stay and move them. Checked at the end of the transaction, because
-- line 5 becomes line 6 while the old line 6 is still there.
DO $$
DECLARE
    old_name TEXT;
BEGIN
    SELECT conname INTO STRICT old_name FROM pg_constraint WHERE conrelid = 'catalog.song_line'::regclass AND contype = 'u';
    EXECUTE format('ALTER TABLE catalog.song_line DROP CONSTRAINT %I', old_name);
END $$;
ALTER TABLE catalog.song_line
    ADD CONSTRAINT song_line_index_unique UNIQUE (song_id, line_index) DEFERRABLE INITIALLY DEFERRED;
