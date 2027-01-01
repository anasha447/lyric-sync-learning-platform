package de.anashabib.lyricsync.identity.domain.model;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** An email address in the one spelling we store: trimmed and in lower case. */
public record EmailAddress(String value) {

    private static final int MAX_LENGTH = 254;
    // only a check for typing mistakes; whether the address exists is proven by the confirmation mail
    private static final Pattern SHAPE = Pattern.compile("[^\\s@]+@[^\\s@.]+(\\.[^\\s@.]+)+");

    public EmailAddress {
        if (!isValid(value) || !value.equals(value.toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("Not a normalised email address");
        }
    }

    /** Empty if this can't be an email address. */
    public static Optional<EmailAddress> of(String text) {
        String normalised = text.strip().toLowerCase(Locale.ROOT);
        return isValid(normalised) ? Optional.of(new EmailAddress(normalised)) : Optional.empty();
    }

    /** What stands before the "@", whole and in its parts: "anna.schmidt" gives anna.schmidt, anna and schmidt. */
    public Stream<String> names() {
        String name = value.substring(0, value.indexOf('@'));
        return Stream.concat(Stream.of(name), Arrays.stream(name.split("[^\\p{L}]+"))).distinct();
    }

    private static boolean isValid(String text) {
        return text.length() <= MAX_LENGTH && SHAPE.matcher(text).matches();
    }
}
