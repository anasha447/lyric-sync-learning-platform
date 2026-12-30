package de.anashabib.lyricsync.identity.domain.password;

import de.anashabib.lyricsync.identity.domain.model.EmailAddress;

import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/** What a new password needs. Every message says what to change. */
public final class PasswordRule {

    private static final int LETTERS = 6;
    private static final int NUMBERS = 2;
    /** BCrypt ignores everything after this, so a longer password would be weaker than it looks. */
    public static final int MAX_BYTES = 72;
    /** Shorter parts of an address, like "li" or "ana", are inside too many good passwords (banana). */
    private static final int SHORTEST_NAME_PART = 4;
    private static final int SHORTEST_NAME = 3;

    private final Set<String> common;

    /** @param common very common passwords in lower case */
    public PasswordRule(Set<String> common) {
        this.common = Set.copyOf(common);
    }

    /** The same password from every keyboard: some send "ä" as one character, others as "a" and two dots. */
    public static String normalise(String password) {
        return Normalizer.normalize(password, Normalizer.Form.NFC);
    }

    public static boolean isTooLong(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES;
    }

    /** @param email null if the address itself is wrong */
    public List<String> problemsOf(String password, EmailAddress email) {
        List<String> problems = new ArrayList<>();
        missing(LETTERS - password.codePoints().filter(Character::isLetter).count(), "letter").ifPresent(problems::add);
        missing(NUMBERS - password.codePoints().filter(Character::isDigit).count(), "number").ifPresent(problems::add);
        if (isTooLong(password)) {
            problems.add("This password is too long. Use at most 72 characters; ä, ö, ü and emoji count as more than one.");
        }
        if (isCommon(password)) {
            problems.add("This password is very common and easy to guess. Choose another one.");
        }
        if (email != null) {
            nameIn(password, email).ifPresent(name ->
                    problems.add("Your password contains \"" + name + "\" from your email address. Choose one without it."));
        }
        return problems;
    }

    private static Optional<String> missing(long count, String what) {
        return count <= 0 ? Optional.empty() : Optional.of("Add " + count + " more " + what + (count == 1 ? "." : "s."));
    }

    private boolean isCommon(String password) {
        String lower = password.toLowerCase(Locale.ROOT);
        return common.contains(lower) || common.contains(withoutSignsAround(lower));
    }

    private static String withoutSignsAround(String text) {
        int start = 0;
        int end = text.length();
        while (start < end && !Character.isLetter(text.charAt(start))) {
            start++;
        }
        while (end > start && !Character.isLetter(text.charAt(end - 1))) {
            end--;
        }
        return text.substring(start, end);
    }

    private static Optional<String> nameIn(String password, EmailAddress email) {
        String lower = password.toLowerCase(Locale.ROOT);
        String whole = email.value().substring(0, email.value().indexOf('@'));
        return email.names()
                .filter(name -> name.length() >= (name.equals(whole) ? SHORTEST_NAME : SHORTEST_NAME_PART))
                .filter(lower::contains)
                .findFirst();
    }
}
