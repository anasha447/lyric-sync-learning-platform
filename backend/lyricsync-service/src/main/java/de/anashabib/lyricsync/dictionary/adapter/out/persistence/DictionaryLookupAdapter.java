package de.anashabib.lyricsync.dictionary.adapter.out.persistence;

import de.anashabib.lyricsync.dictionary.application.port.out.DictionaryLookupPort;
import de.anashabib.lyricsync.dictionary.domain.model.Candidate;
import de.anashabib.lyricsync.dictionary.domain.model.WordForm;
import de.anashabib.lyricsync.dictionary.domain.model.enums.Gender;
import de.anashabib.lyricsync.dictionary.domain.model.enums.PartOfSpeech;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
class DictionaryLookupAdapter implements DictionaryLookupPort {

    private final JdbcTemplate jdbc;

    @Override
    public Map<String, List<Candidate>> findByForms(Collection<String> spellings) {
        Map<String, List<Candidate>> found = new HashMap<>();
        // Postgres lowers both sides, so Java and the index can't disagree about a letter
        jdbc.query("""
                SELECT s.spelling, f.form, f.tags, e.id, e.lemma, e.part_of_speech, e.gender, cardinality(e.meanings) AS meanings
                FROM unnest(?::text[]) AS s (spelling)
                JOIN dictionary.dictionary_form f ON lower(f.form) = lower(s.spelling)
                JOIN dictionary.dictionary_entry e ON e.id = f.entry_id
                """,
                statement -> statement.setArray(1,
                        statement.getConnection().createArrayOf("text", spellings.toArray())),
                row -> {
                    String gender = row.getString("gender");
                    found.computeIfAbsent(row.getString("spelling"), spelling -> new ArrayList<>()).add(new Candidate(
                            row.getObject("id", UUID.class),
                            new WordForm(row.getString("form"), Set.of((String[]) row.getArray("tags").getArray())),
                            row.getString("lemma"),
                            PartOfSpeech.valueOf(row.getString("part_of_speech")),
                            gender == null ? null : Gender.valueOf(gender),
                            row.getInt("meanings")));
                });
        return found;
    }
}
