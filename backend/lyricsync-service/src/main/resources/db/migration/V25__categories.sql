-- Groups of songs for one situation, such as "Before sleep". The admin fills them (PROJECT_SPEC 7.12).
CREATE TABLE catalog.category (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    slug       VARCHAR(100) NOT NULL CONSTRAINT category_slug_unique UNIQUE, -- stays when the name changes, so links keep working
    name       VARCHAR(40)  NOT NULL CONSTRAINT category_name_not_blank CHECK (btrim(name) <> ''),
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX category_name_ignoring_case ON catalog.category (lower(name));

CREATE TABLE catalog.song_category (
    song_id     UUID NOT NULL REFERENCES catalog.song (id) ON DELETE CASCADE,
    category_id UUID NOT NULL REFERENCES catalog.category (id) ON DELETE CASCADE,
    PRIMARY KEY (song_id, category_id)
);
CREATE INDEX idx_song_category_category ON catalog.song_category (category_id);
