package de.anashabib.lyricsync.catalog.application.port.in.dto;

import de.anashabib.lyricsync.catalog.domain.model.KeyForms;
import de.anashabib.lyricsync.catalog.domain.model.Token;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * A word as a learner sees it: where it stands in the line, and what it means.
 *
 * @param partnerId    the other half of a split separable verb, or null
 * @param partOfSpeech the entry's word type; null for an unmatched word
 * @param meanings     empty for an unmatched word
 * @param forms        its plural or tenses, where known
 */
public record PublishedToken(UUID id, UUID partnerId, Token token, String partOfSpeech, List<String> meanings,
                             KeyForms forms) {

    private static final Set<String> NOUNS = Set.of("NOUN", "PROPER_NOUN", "PROPN"); // the last is the analysis's name
    private static final Map<String, String> GENDERS = Map.of("Masc", "MASCULINE", "Fem", "FEMININE", "Neut", "NEUTER");

    /** MASCULINE, FEMININE or NEUTER for a noun. The analysis gives articles and adjectives one too, but it isn't theirs. */
    public String gender() {
        String wordType = partOfSpeech == null ? token.partOfSpeech() : partOfSpeech;
        String gender = token.morph().get("Gender");
        return gender != null && NOUNS.contains(wordType) ? GENDERS.get(gender) : null;
    }
}
