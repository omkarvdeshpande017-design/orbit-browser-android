package io.github.omkarvdeshpande017.orbit;

import java.net.URI;
import java.net.URLEncoder;

final class Navigation {
    static final String[] ENGINES = {"Google", "DuckDuckGo", "Bing"};
    private static final String[] SEARCH = {"https://www.google.com/search?q=",
            "https://duckduckgo.com/?q=", "https://www.bing.com/search?q="};

    static boolean allowed(String value) {
        if (value == null || value.length() > 8192) return false;
        try {
            URI u = new URI(value);
            return "https".equalsIgnoreCase(u.getScheme()) && u.getHost() != null
                    && u.getPort() <= 65535 && u.getRawUserInfo() == null;
        } catch (Exception invalid) {
            return false;
        }
    }

    static String destination(String input, int engine, boolean search) {
        String s = input.trim();
        if (s.isEmpty() || s.length() > 4096 || s.matches("(?s).*\\p{Cntrl}.*")) return null;
        if (s.matches("(?i)https?://.*") || s.matches("[^\\s/:?#@]+\\.[^\\s/:?#@]+(:\\d+)?([/?#].*)?")) {
            String url = s.matches("(?i)https?://.*") ? s : "https://" + s;
            return allowed(url) ? URI.create(url).toASCIIString() : null;
        }
        if (!search || s.matches("(?i)[a-z][\\w+.\\-]*:.*") || s.matches("[^\\s/]+@[^\\s/]+")
                || s.startsWith("/") || s.startsWith("\\")) return null;
        try {
            String url = SEARCH[engine] + URLEncoder.encode(s, "UTF-8");
            return allowed(url) ? url : null;
        } catch (Exception invalid) { return null; }
    }
}
