package ma.wcupatlas.modules.auth.dto;

import java.util.List;

public record TwoFactorEnableResponse(List<String> recoveryCodes) {}
