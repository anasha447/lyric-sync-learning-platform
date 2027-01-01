package de.anashabib.lyricsync.statistics.domain.model;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/** What a person searched for, written so that "Mondlicht!" and " mondlicht" count as one. */
public record SearchedText(String value) {

    private static final Pattern BETWEEN_WORDS = Pattern.compile("[^\\p{L}\\p{N}]+");
    private static final int SHORTEST = 2;
    private static final int DIGITS_OF_A_PHONE_NUMBER = 6;

    /** Empty for a text that says nothing, and for one that looks like an email address or a phone number. */
    public static Optional<SearchedText> of(String typed) {
        if (typed.contains("@") || typed.chars().filter(Character::isDigit).count() >= DIGITS_OF_A_PHONE_NUMBER) {
            return Optional.empty();
        }
        String text = BETWEEN_WORDS.matcher(Normalizer.normalize(typed, Normalizer.Form.NFC)).replaceAll(" ").strip().toLowerCase(Locale.ROOT);
        return text.length() < SHORTEST ? Optional.empty() : Optional.of(new SearchedText(text));
    }
}
