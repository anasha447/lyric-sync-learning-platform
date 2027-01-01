-- Which analysis a PROCESSING song waits for, and since when. The id tells a late answer to an
-- earlier request from the one the song waits for; the time finds songs that never got an answer.
ALTER TABLE catalog.song
    ADD COLUMN analysis_run_id     UUID,
    ADD COLUMN analysis_started_at TIMESTAMPTZ;

-- Songs that are stuck today get an hour from now, then they fail and can be analysed again.
UPDATE catalog.song SET analysis_run_id = gen_random_uuid(), analysis_started_at = now() WHERE status = 'PROCESSING';

ALTER TABLE catalog.song
    ADD CONSTRAINT song_analysis_run_only_when_processing
        CHECK ((status = 'PROCESSING') = (analysis_run_id IS NOT NULL)
           AND (status = 'PROCESSING') = (analysis_started_at IS NOT NULL));
