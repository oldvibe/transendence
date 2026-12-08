package ma.wcupatlas.modules.auth.service;

import java.util.Set;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ErrorCode;
import ma.wcupatlas.shared.exception.LocalizedMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Service;

@Service
public class GoogleIdentityService {
    private final String clientId;
    private final JwtDecoder jwtDecoder;

    public GoogleIdentityService(@Value("${app.google.client-id:}") String clientId) {
        this.clientId = clientId;
        NimbusJwtDecoder decoder = NimbusJwtDecoder
            .withJwkSetUri("https://www.googleapis.com/oauth2/v3/certs")
            .build();
        OAuth2TokenValidator<Jwt> issuerValidator = jwt ->
            jwt.getIssuer() != null
                && Set.of("https://accounts.google.com", "accounts.google.com").contains(jwt.getIssuer().toString())
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Invalid Google issuer", null));
        OAuth2TokenValidator<Jwt> audienceValidator = jwt ->
            jwt.getAudience().size() == 1 && jwt.getAudience().contains(clientId) && !clientId.isBlank()
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Invalid Google audience", null));
        decoder.setJwtValidator(new org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator<>(
            JwtValidators.createDefault(), issuerValidator, audienceValidator));
        this.jwtDecoder = decoder;
    }

    public Jwt verify(String idToken) {
        if (clientId.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_GOOGLE_TOKEN,
                LocalizedMessage.of("error.auth.googleNotConfigured"));
        }
        try {
            Jwt jwt = jwtDecoder.decode(idToken);
            if (!Boolean.TRUE.equals(jwt.getClaim("email_verified"))
                || jwt.getSubject() == null || jwt.getSubject().isBlank()
                || jwt.getClaimAsString("email") == null || jwt.getClaimAsString("email").isBlank()) {
                throw new BusinessException(ErrorCode.INVALID_GOOGLE_TOKEN,
                    LocalizedMessage.of("error.auth.googleInvalid"));
            }
            return jwt;
        } catch (JwtException exception) {
            throw new BusinessException(ErrorCode.INVALID_GOOGLE_TOKEN,
                LocalizedMessage.of("error.auth.googleInvalid"));
        }
    }
}
