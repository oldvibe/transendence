package ma.wcupatlas.modules.chat.entity;

/**
 * A conversation is either a one-to-one exchange ({@code DIRECT}) or a
 * multi-participant group ({@code GROUP}).
 */
public enum ConversationType {
    DIRECT,
    GROUP
}
