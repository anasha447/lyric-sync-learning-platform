package de.anashabib.lyricsync.identity.application.port.in.exception;

/** Only the short token. The login itself may go on, unlike with {@link NotSignedInException}. */
public class AccessTokenOverException extends RuntimeException {
}
