package ma.wcupatlas.modules.auth.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record AuthResponse(
    String accessToken,
    String refreshToken,
    Long expiresIn,
    Boolean twoFactorRequired,
    String twoFactorToken
) {
    public static AuthResponse tokens(TokenResponse response) {
        return new AuthResponse(response.accessToken(), response.refreshToken(), response.expiresIn(), null, null);
    }

    public static AuthResponse twoFactor(String token) {
        return new AuthResponse(null, null, null, true, token);
    }
}
