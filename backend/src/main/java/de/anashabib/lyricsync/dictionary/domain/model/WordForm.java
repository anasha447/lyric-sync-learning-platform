package de.anashabib.lyricsync.dictionary.domain.model;

import java.util.Collections;
import java.util.Set;
import java.util.TreeSet;

/**
 * A spelling that points to a dictionary entry: ging → gehen.
 *
 * @param tags grammar that holds for every use of this form, such as "diminutive" and "neuter" for
 *             Häuslein. "Haus" can be nominative, dative or accusative, so it carries no case.
 */
public record WordForm(String form, Set<String> tags) {

    public WordForm {
        if (form == null || form.isBlank()) {
            throw new IllegalArgumentException("A form can't be blank");
        }
        tags = Collections.unmodifiableSet(new TreeSet<>(tags)); // sorted, so equal tags always look the same
    }
}
