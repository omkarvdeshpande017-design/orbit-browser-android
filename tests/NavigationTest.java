package io.github.omkarvdeshpande017.orbit;
public class NavigationTest {
    public static void main(String[] args) {
        for (String s : new String[]{"http://example.com", "file:///etc/hosts", "data:text/html,hi",
                "javascript:alert(1)", "https://user:secret@a.com", "https://a.com\\@bad.com",
                "content://test", "https://", "a@b.test", "//bad.com", "https://test:65536", ""}) {
            if (Navigation.allowed(s) || Navigation.destination(s, 0, true) != null)
                throw new AssertionError(s);
        }
        if (!"https://example.org/q?a=5".equals(Navigation.destination(" example.org/q?a=5 ", 0, true))
                || Navigation.destination("two words", 1, false) != null
                || !Navigation.destination("two words", 1, true).equals("https://duckduckgo.com/?q=two+words")
                || !Navigation.destination("café", 2, true).endsWith("caf%C3%A9"))
            throw new AssertionError("Search or HTTPS navigation failed");
        System.out.println("Navigation tests passed.");
    }
}
