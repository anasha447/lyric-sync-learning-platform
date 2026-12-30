package de.anashabib.lyricsync.identity.adapter.out.mail;

import de.anashabib.lyricsync.identity.domain.model.enums.MailPurpose;

/** Short, with one button. Everything in it is ours, so nothing has to be escaped. */
record MailText(String subject, String text, String html) {

    private static final String HTML = """
            <!doctype html>
            <html lang="en"><body style="margin:0;padding:32px 16px;background:#12081F;font-family:Arial,sans-serif;color:#F5F3F7">
            <div style="max-width:440px;margin:0 auto;padding:32px;background:#1E1030;border-radius:16px">
            <p style="margin:0 0 24px;font-weight:bold">lyricsync</p>
            <h1 style="margin:0 0 12px;font-size:22px">%s</h1>
            <p style="margin:0 0 24px;line-height:1.5">%s</p>
            <a href="%s" style="display:inline-block;padding:14px 24px;background:#8A37D2;color:#F5F3F7;border-radius:999px;text-decoration:none;font-weight:bold">%s</a>
            <p style="margin:24px 0 0;line-height:1.5;font-size:14px;color:#B9AEC6">%s</p>
            </div></body></html>
            """;

    /** The token comes after a "#": browsers keep that part to themselves, so it reaches no server log. */
    static MailText of(MailPurpose purpose, String site, String secret) {
        return switch (purpose) {
            case CONFIRM_EMAIL -> mail("Confirm your email", "Confirm your email",
                    "One tap, and your lyricsync account is complete.",
                    site + "/verify-email#token=" + secret, "Confirm my email",
                    "The link works for 3 days. If you didn't sign up, you can ignore this mail.");
            case RESET_PASSWORD -> mail("Set a new password", "Set a new password",
                    "You can choose a new password for lyricsync now.",
                    site + "/reset-password#token=" + secret, "Choose a new password",
                    "The link works once, for 1 hour. If you didn't ask for it, you can ignore this mail. Your password stays the same.");
        };
    }

    private static MailText mail(String subject, String title, String sentence, String link, String button, String note) {
        return new MailText(subject, title + "\n\n" + sentence + "\n\n" + link + "\n\n" + note + "\n\nlyricsync\n",
                HTML.formatted(title, sentence, link, button, note));
    }
}
