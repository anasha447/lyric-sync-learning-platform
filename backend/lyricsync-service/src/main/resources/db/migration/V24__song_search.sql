-- Search in titles and artists. pg_trgm compares words by their groups of three letters, so it also finds
-- "lindenbaum" for "linenbaum". It is part of PostgreSQL.
CREATE EXTENSION IF NOT EXISTS pg_trgm WITH SCHEMA catalog;

-- One spelling for stored and typed text: small letters, no accents, and "ä", "ae" and "a" are the same.
-- That changes some other words too ("neue" becomes "neu"), which does no harm, because both sides change.
CREATE FUNCTION catalog.search_text(original TEXT) RETURNS TEXT
    LANGUAGE sql IMMUTABLE STRICT PARALLEL SAFE
AS $$
    SELECT replace(replace(replace(translate(replace(lower(original), 'ß', 'ss'),
                                             'äöüáàâéèêëíìîïóòôúùûñç', 'aouaaaeeeeiiiiooouuunc'),
                                   'ae', 'a'), 'oe', 'o'), 'ue', 'u')
$$;
