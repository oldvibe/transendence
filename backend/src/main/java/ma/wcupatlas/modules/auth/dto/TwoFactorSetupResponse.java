package ma.wcupatlas.modules.auth.dto;

public record TwoFactorSetupResponse(String secret, String otpauthUri) {}
