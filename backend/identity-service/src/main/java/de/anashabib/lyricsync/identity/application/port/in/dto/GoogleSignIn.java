package de.anashabib.lyricsync.identity.application.port.in.dto;

public sealed interface GoogleSignIn {

    record Done(SignedIn signedIn) implements GoogleSignIn {
    }

    /**
     * The address already has an account, and only its password shows that both belong to the same person.
     *
     * @param proof says for some minutes which Google user and which account are meant
     */
    record PasswordNeeded(String proof) implements GoogleSignIn {

        @Override
        public String toString() {
            return "PasswordNeeded[]";
        }
    }
}
