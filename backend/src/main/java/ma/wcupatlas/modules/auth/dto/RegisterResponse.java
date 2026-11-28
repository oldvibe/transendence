package ma.wcupatlas.modules.auth.dto;

import java.util.UUID;

/** Public registration result; resource identifiers consistently use {@code id}. */
public record RegisterResponse(UUID id, String email, String displayName) {}
