package de.anashabib.lyricsync.identity;

import de.anashabib.lyricsync.identity.application.port.out.MailSender;
import de.anashabib.lyricsync.identity.domain.model.EmailAddress;
import de.anashabib.lyricsync.identity.domain.model.enums.MailPurpose;

import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/** An inbox for every address. */
public class FakeMails implements MailSender {

    public record Mail(MailPurpose purpose, String secret) {
    }

    private final Map<String, BlockingQueue<Mail>> inboxes = new ConcurrentHashMap<>();
    public volatile RuntimeException failure;

    @Override
    public void send(EmailAddress to, MailPurpose purpose, String secret) {
        if (failure != null) {
            throw failure;
        }
        inbox(to.value()).add(new Mail(purpose, secret));
    }

    /** Null if none arrives. */
    public Mail next(String email, long seconds) throws InterruptedException {
        return inbox(email).poll(seconds, TimeUnit.SECONDS);
    }

    private BlockingQueue<Mail> inbox(String email) {
        return inboxes.computeIfAbsent(email, any -> new LinkedBlockingQueue<>());
    }
}
