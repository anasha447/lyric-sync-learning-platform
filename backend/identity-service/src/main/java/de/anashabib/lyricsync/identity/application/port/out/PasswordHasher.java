package de.anashabib.lyricsync.identity.application.port.out;

public interface PasswordHasher {

    String hash(String password);

    /**
     * @param hash null if there is no account or no password. That takes just as long, so the time of the
     *             answer doesn't tell whether an address has an account
     */
    boolean matches(String password, String hash);
}
