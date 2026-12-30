package de.anashabib.lyricsync.dictionary.adapter.out.persistence;

import de.anashabib.lyricsync.dictionary.WordMeanings;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** A plain read without any rules, so there is no use case in between. */
@Repository
@RequiredArgsConstructor
class WordMeaningsAdapter implements WordMeanings {

    private final JdbcTemplate jdbc;

    @Override
    public Map<UUID, Word> of(Collection<UUID> entryIds) {
        Map<UUID, Word> words = new HashMap<>();
        jdbc.query("""
                SELECT id, lemma, gender, part_of_speech, meanings[1:3] AS meanings, plural, present_tense, past_tense, perfect_tense
                FROM dictionary.dictionary_entry WHERE id = ANY (?)
                """,
                statement -> statement.setArray(1, statement.getConnection().createArrayOf("uuid", entryIds.toArray())),
                row -> {
                    words.put(row.getObject("id", UUID.class),
                            new Word(row.getString("lemma"), row.getString("gender"), row.getString("part_of_speech"), List.of((String[]) row.getArray("meanings").getArray()),
                                    new Forms(row.getString("plural"), row.getString("present_tense"),
                                            row.getString("past_tense"), row.getString("perfect_tense"))));
                });
        return words;
    }
}
