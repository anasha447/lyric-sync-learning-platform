package de.anashabib.lyricsync.identity.adapter.in.web;

import java.util.regex.Pattern;

/** After the login the browser goes back to where it came from, but only inside our own site. */
final class OurPages {

    // "//evil.example" and "/\\evil.example" look like a path, but browsers read them as another website
    private static final Pattern PATH = Pattern.compile("/(?![/\\\\])[\\x21-\\x7E&&[^\\\\]]{0,500}");

    private OurPages() {
    }

    static String orHome(String path) {
        return path != null && PATH.matcher(path).matches() && !path.startsWith("/api/") ? path : "/";
    }
}
