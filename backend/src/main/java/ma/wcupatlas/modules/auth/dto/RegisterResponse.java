package ma.wcupatlas.modules.auth.dto;

import java.util.UUID;

public record RegisterResponse(UUID userId, String email, String displayName) {}
