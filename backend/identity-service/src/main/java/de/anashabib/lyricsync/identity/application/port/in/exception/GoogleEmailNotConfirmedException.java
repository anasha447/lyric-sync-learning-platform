package de.anashabib.lyricsync.identity.application.port.in.exception;

/** Google doesn't know whether the address belongs to this person, so we don't either. */
public class GoogleEmailNotConfirmedException extends RuntimeException {
}
