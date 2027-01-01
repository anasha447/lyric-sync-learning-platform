package de.anashabib.lyricsync.dictionary.domain.model;

import de.anashabib.lyricsync.dictionary.domain.model.enums.Auxiliary;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The forms a learner should know with the word, ready to read. Each is null when it isn't known for sure.
 *
 * @param plural  "die Bäume", only for nouns
 * @param present "er ruft an", only for verbs, like the next two
 * @param past    "er rief an"
 * @param perfect "er hat angerufen"
 */
public record KeyForms(String plural, String present, String past, String perfect) {

    public static final KeyForms NONE = new KeyForms(null, null, null, null);

    public static KeyForms ofNoun(String plural) {
        return plural == null ? NONE : new KeyForms("die " + plural, null, null, null);
    }

    /**
     * @param impersonal  only "es" can do it: es regnet
     * @param reflexive   it needs "sich": er beeilt sich
     * @param present     third person singular; a separable verb is written apart: "ruft an"
     * @param auxiliaries both for a verb that can take either: er hat / ist gefahren
     */
    public static KeyForms ofVerb(boolean impersonal, boolean reflexive, String present, String past,
                                  String participle, Set<Auxiliary> auxiliaries) {
        String subject = impersonal ? "es " : "er ";
        String oneself = reflexive ? " sich" : "";
        // a reflexive verb always takes haben
        List<Auxiliary> possible = reflexive ? List.of(Auxiliary.HABEN) : auxiliaries.stream().sorted().toList();
        String perfect = participle == null || auxiliaries.isEmpty() ? null
                : subject + possible.stream().map(Auxiliary::thirdPerson).collect(Collectors.joining(" / "))
                + oneself + " " + participle;
        return new KeyForms(null, sentence(subject, present, oneself), sentence(subject, past, oneself), perfect);
    }

    /** "sich" stands right after the verb, before a split prefix: er meldet sich an. */
    private static String sentence(String subject, String verb, String oneself) {
        if (verb == null) {
            return null;
        }
        int prefix = verb.indexOf(' ');
        return prefix < 0 ? subject + verb + oneself
                : subject + verb.substring(0, prefix) + oneself + verb.substring(prefix);
    }
}
