package ma.wcupatlas.modules.chat.entity;

/**
 * A conversation is a one-to-one exchange ({@code DIRECT}), a
 * multi-participant group ({@code GROUP}) or the single shared
 * {@code GLOBAL} thread every authenticated user can access.
 */
public enum ConversationType {
    DIRECT,
    GROUP,
    GLOBAL
}
