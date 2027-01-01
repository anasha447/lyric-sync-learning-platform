package de.anashabib.lyricsync.learning.application.port.out.exception;

/** The identity-service doesn't answer. Half an export would look like a whole one, so there is none. */
public class AccountServiceDownException extends RuntimeException {

    public AccountServiceDownException(Throwable cause) {
        super("The identity-service didn't give the account's data", cause);
    }
}
