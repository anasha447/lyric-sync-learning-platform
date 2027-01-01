-- "Latest" sorts by the day a song first appeared. published_at is empty while a song is offline and new after that,
-- so a song that was offline for an hour would look like a new one.
ALTER TABLE catalog.song ADD COLUMN first_published_at TIMESTAMPTZ;
UPDATE catalog.song SET first_published_at = published_at;
