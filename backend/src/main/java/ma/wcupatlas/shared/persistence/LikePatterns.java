package ma.wcupatlas.shared.persistence;

/** Text typed by a user, made safe for a SQL {@code LIKE} pattern. */
public final class LikePatterns {

    /** Escape character that every {@code LIKE} using {@link #escape} must declare. */
    public static final char ESCAPE = '\\';

    private LikePatterns() {
    }

    /** Escapes the escape character first, then the {@code %} and {@code _} wildcards. */
    public static String escape(String text) {
        return text
            .replace("\\", "\\\\")
            .replace("%", "\\%")
            .replace("_", "\\_");
    }
}
