package ma.wcupatlas.modules.auth.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record AuthResponse(Boolean twoFactorRequired) {
    public static AuthResponse authenticated() {
        return new AuthResponse(null);
    }

    public static AuthResponse twoFactorChallenge() {
        return new AuthResponse(true);
    }
}
