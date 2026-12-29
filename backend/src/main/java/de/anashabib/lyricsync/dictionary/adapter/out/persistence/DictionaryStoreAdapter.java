package de.anashabib.lyricsync.dictionary.adapter.out.persistence;

import de.anashabib.lyricsync.dictionary.application.port.in.dto.ImportSummary;
import de.anashabib.lyricsync.dictionary.application.port.out.DictionaryStorePort;
import de.anashabib.lyricsync.dictionary.domain.model.DictionaryEntry;
import de.anashabib.lyricsync.dictionary.domain.model.SourceWord;
import de.anashabib.lyricsync.dictionary.domain.model.SourceWord.Headword;
import de.anashabib.lyricsync.dictionary.domain.model.SourceWord.Variant;
import de.anashabib.lyricsync.dictionary.domain.model.WordForm;
import de.anashabib.lyricsync.dictionary.domain.model.enums.Gender;
import de.anashabib.lyricsync.dictionary.domain.model.enums.PartOfSpeech;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.PreparedStatement;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Plain SQL instead of JPA: an import writes over a million rows. The words first go into temporary
 * tables, then a few statements merge them, so entries keep their ids and nothing is half done.
 */
@Repository
@RequiredArgsConstructor
class DictionaryStoreAdapter implements DictionaryStorePort {

    private static final int BATCH = 5_000;
    /** Separates list items inside one text column of the temporary tables; it never occurs in the data. */
    private static final String SEPARATOR = "\u001F";

    private final JdbcTemplate jdbc;

    @Override
    @Transactional
    public ImportSummary replaceImported(Stream<SourceWord> words) {
        jdbc.execute("SET LOCAL statement_timeout = 0"); // merging a whole dictionary takes longer than a page may
        createStagingTables();
        if (stage(words) == 0) {
            throw new IllegalArgumentException("The file has no German words, so the dictionary stays as it is");
        }
        mergeEntries();
        replaceForms();
        return new ImportSummary(count("dictionary_entry"), count("dictionary_form"));
    }

    private void createStagingTables() {
        jdbc.execute("""
                CREATE TEMPORARY TABLE staged_entry (
                    position BIGINT, lemma TEXT, part_of_speech TEXT, gender TEXT, meanings TEXT
                ) ON COMMIT DROP
                """);
        jdbc.execute("""
                CREATE TEMPORARY TABLE staged_form (
                    form TEXT, tags TEXT, lemma TEXT, part_of_speech TEXT, gender TEXT, is_variant BOOLEAN
                ) ON COMMIT DROP
                """);
    }

    private long stage(Stream<SourceWord> words) {
        List<DictionaryEntry> entries = new ArrayList<>(BATCH);
        List<StagedForm> forms = new ArrayList<>(BATCH);
        long staged = 0;
        for (Iterator<SourceWord> all = words.iterator(); all.hasNext(); ) {
            switch (all.next()) {
                case Headword(DictionaryEntry entry, List<WordForm> ofWord) -> {
                    entries.add(entry);
                    ofWord.forEach(form -> forms.add(new StagedForm(
                            form, entry.lemma(), entry.partOfSpeech(), entry.gender(), false)));
                }
                case Variant(String lemma, PartOfSpeech partOfSpeech, List<WordForm> ofWord) ->
                        ofWord.forEach(form -> forms.add(new StagedForm(form, lemma, partOfSpeech, null, true)));
            }
            if (entries.size() >= BATCH) {
                staged += flushEntries(entries, staged);
            }
            if (forms.size() >= BATCH) {
                flushForms(forms);
            }
        }
        staged += flushEntries(entries, staged);
        flushForms(forms);
        return staged;
    }

    private int flushEntries(List<DictionaryEntry> entries, long firstPosition) {
        int size = entries.size();
        insertColumns("""
                INSERT INTO staged_entry
                SELECT %d + row, lemma, part_of_speech, gender, meanings
                FROM unnest(?::text[], ?::text[], ?::text[], ?::text[])
                     WITH ORDINALITY AS t (lemma, part_of_speech, gender, meanings, row)
                """.formatted(firstPosition),
                entries.stream().map(DictionaryEntry::lemma).toArray(),
                entries.stream().map(e -> e.partOfSpeech().name()).toArray(),
                entries.stream().map(e -> nameOf(e.gender())).toArray(),
                entries.stream().map(e -> String.join(SEPARATOR, e.meanings())).toArray());
        entries.clear();
        return size;
    }

    private void flushForms(List<StagedForm> forms) {
        insertColumns("""
                INSERT INTO staged_form
                SELECT form, tags, lemma, part_of_speech, gender, is_variant::boolean
                FROM unnest(?::text[], ?::text[], ?::text[], ?::text[], ?::text[], ?::text[])
                     AS t (form, tags, lemma, part_of_speech, gender, is_variant)
                """,
                forms.stream().map(f -> f.form().form()).toArray(),
                forms.stream().map(f -> String.join(SEPARATOR, f.form().tags())).toArray(),
                forms.stream().map(StagedForm::lemma).toArray(),
                forms.stream().map(f -> f.partOfSpeech().name()).toArray(),
                forms.stream().map(f -> nameOf(f.gender())).toArray(),
                forms.stream().map(f -> String.valueOf(f.isVariant())).toArray());
        forms.clear();
    }

    /** One round trip per batch: each column travels as one array. */
    private void insertColumns(String sql, Object[]... columns) {
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(sql);
            for (int i = 0; i < columns.length; i++) {
                statement.setArray(i + 1, connection.createArrayOf("text", columns[i]));
            }
            return statement;
        });
    }

    /** Wiktionary splits a word by origin; for a learner the same word with the same gender is one entry. */
    private void mergeEntries() {
        jdbc.update("""
                INSERT INTO dictionary.dictionary_entry (lemma, part_of_speech, gender, meanings, source)
                SELECT lemma, part_of_speech, gender, (array_agg(meaning ORDER BY first_seen))[1:10], 'wiktionary'
                FROM (SELECT lemma, part_of_speech, gender, meaning, min(position * 1000 + row) AS first_seen
                      FROM staged_entry, unnest(string_to_array(meanings, ?)) WITH ORDINALITY AS t (meaning, row)
                      GROUP BY lemma, part_of_speech, gender, meaning) AS meanings
                GROUP BY lemma, part_of_speech, gender
                ON CONFLICT ON CONSTRAINT dictionary_entry_identity DO UPDATE SET meanings = excluded.meanings
                WHERE dictionary_entry.source = 'wiktionary' AND dictionary_entry.meanings <> excluded.meanings
                """, SEPARATOR);
    }

    private void replaceForms() {
        jdbc.execute("ANALYZE staged_form");
        jdbc.execute("ANALYZE dictionary.dictionary_entry");
        // the forms of entries written by hand stay
        jdbc.update("""
                DELETE FROM dictionary.dictionary_form f USING dictionary.dictionary_entry e
                WHERE e.id = f.entry_id AND e.source = 'wiktionary'
                """);
        jdbc.update("""
                INSERT INTO dictionary.dictionary_form (form, entry_id, tags)
                SELECT s.form, e.id,
                       string_to_array(CASE WHEN count(DISTINCT s.tags) = 1 THEN min(s.tags) ELSE '' END, ?)
                FROM staged_form s
                JOIN dictionary.dictionary_entry e ON e.lemma = s.lemma AND e.part_of_speech = s.part_of_speech
                                                  AND e.gender IS NOT DISTINCT FROM s.gender
                WHERE NOT s.is_variant
                GROUP BY s.form, e.id
                ON CONFLICT (form, entry_id) DO NOTHING
                """, SEPARATOR);
        // A variant doesn't say which entry it means: "Tore, plural of Tor" fits das Tor (gate), not der Tor
        // (fool). If an inflection table has already placed the form, that wins; if not, it leads to them all.
        jdbc.update("""
                INSERT INTO dictionary.dictionary_form (form, entry_id, tags)
                SELECT s.form, e.id,
                       string_to_array(CASE WHEN count(DISTINCT s.tags) = 1 THEN min(s.tags) ELSE '' END, ?)
                FROM staged_form s
                JOIN dictionary.dictionary_entry e ON e.lemma = s.lemma AND e.part_of_speech = s.part_of_speech
                WHERE s.is_variant AND NOT EXISTS (
                    SELECT FROM dictionary.dictionary_form placed
                    JOIN dictionary.dictionary_entry same ON same.id = placed.entry_id
                    WHERE placed.form = s.form AND same.lemma = s.lemma AND same.part_of_speech = s.part_of_speech)
                GROUP BY s.form, e.id
                ON CONFLICT (form, entry_id) DO NOTHING
                """, SEPARATOR);
    }

    private long count(String table) {
        return jdbc.queryForObject("SELECT count(*) FROM dictionary." + table, Long.class);
    }

    private static String nameOf(Gender gender) {
        return gender == null ? null : gender.name();
    }

    private record StagedForm(WordForm form, String lemma, PartOfSpeech partOfSpeech, Gender gender, boolean isVariant) {
    }
}
