package de.anashabib.lyricsync.dictionary.adapter.out.persistence;

import de.anashabib.lyricsync.dictionary.DictionarySearch;
import de.anashabib.lyricsync.dictionary.domain.model.Candidate;
import de.anashabib.lyricsync.dictionary.domain.model.WordForm;
import de.anashabib.lyricsync.dictionary.domain.model.enums.Gender;
import de.anashabib.lyricsync.dictionary.domain.model.enums.PartOfSpeech;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** A plain read without any rules, so there is no use case in between. */
@Repository
@RequiredArgsConstructor
class DictionarySearchAdapter implements DictionarySearch {

    private static final int MOST = 50;

    private final JdbcTemplate jdbc;

    @Override
    public List<FoundEntry> find(String spelling) {
        return jdbc.query("""
                SELECT id, lemma, part_of_speech, gender, meanings
                FROM dictionary.dictionary_entry
                WHERE id IN (SELECT entry_id FROM dictionary.dictionary_form WHERE lower(form) = lower(?))
                ORDER BY cardinality(meanings) DESC, lemma, id LIMIT ?
                """, (row, number) -> entry(row, row.getString("gender")), spelling, MOST);
    }

    @Override
    public Optional<FoundEntry> entry(UUID id, String spelling) {
        return jdbc.query("""
                SELECT e.id, e.lemma, e.part_of_speech, e.gender, e.meanings,
                       coalesce((SELECT f.tags FROM dictionary.dictionary_form f
                                 WHERE f.entry_id = e.id AND lower(f.form) = lower(?) ORDER BY f.form LIMIT 1), '{}') AS tags
                FROM dictionary.dictionary_entry e WHERE e.id = ?
                """, (row, number) -> {
            String gender = row.getString("gender");
            Gender ofSpelling = new Candidate(id, new WordForm(spelling, Set.of((String[]) row.getArray("tags").getArray())),
                    row.getString("lemma"), PartOfSpeech.valueOf(row.getString("part_of_speech")),
                    gender == null ? null : Gender.valueOf(gender), 0).genderOfForm();
            return entry(row, ofSpelling == null ? null : ofSpelling.name());
        }, spelling, id).stream().findFirst();
    }

    private static FoundEntry entry(ResultSet row, String gender) throws SQLException {
        return new FoundEntry(row.getObject("id", UUID.class), row.getString("lemma"), row.getString("part_of_speech"),
                gender, List.of((String[]) row.getArray("meanings").getArray()));
    }
}
