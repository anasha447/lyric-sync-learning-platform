package de.anashabib.lyricsync.dictionary.domain.model;

import de.anashabib.lyricsync.dictionary.domain.model.enums.Gender;
import de.anashabib.lyricsync.dictionary.domain.model.enums.PartOfSpeech;
import java.util.Set;
import java.util.UUID;

/** An entry that a spelling could belong to. */
public record Candidate(UUID entryId, WordForm form, String lemma, PartOfSpeech partOfSpeech, Gender gender, int meanings) {

    /** das Röslein, although it belongs to die Rose. */
    public Gender genderOfForm() {
        Set<String> tags = form.tags();
        if (!partOfSpeech.hasGender()) {
            return null;
        }
        return tags.contains("neuter") ? Gender.NEUTER
                : tags.contains("masculine") ? Gender.MASCULINE
                : tags.contains("feminine") ? Gender.FEMININE
                : gender;
    }
}
