package de.anashabib.lyricsync.identity.application.port.in.exception;

import java.time.Duration;

public class TooManyAttemptsException extends RuntimeException {

    private final Duration wait;

    public TooManyAttemptsException(Duration wait) {
        super("Too many wrong passwords");
        this.wait = wait;
    }

    public Duration waitingTime() {
        return wait;
    }
}
