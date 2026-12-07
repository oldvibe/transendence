package ma.wcupatlas.modules.auth.controller;

import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import ma.wcupatlas.modules.auth.dto.AuthResponse;
import ma.wcupatlas.modules.auth.dto.GoogleLoginRequest;
import ma.wcupatlas.modules.auth.dto.LoginRequest;
import ma.wcupatlas.modules.auth.dto.RefreshTokenRequest;
import ma.wcupatlas.modules.auth.dto.RegisterRequest;
import ma.wcupatlas.modules.auth.dto.RegisterResponse;
import ma.wcupatlas.modules.auth.dto.TwoFactorCodeRequest;
import ma.wcupatlas.modules.auth.dto.TwoFactorDisableRequest;
import ma.wcupatlas.modules.auth.dto.TwoFactorEnableResponse;
import ma.wcupatlas.modules.auth.dto.TwoFactorSetupResponse;
import ma.wcupatlas.modules.auth.dto.TwoFactorVerifyRequest;
import ma.wcupatlas.modules.auth.security.UserPrincipal;
import ma.wcupatlas.modules.auth.dto.TokenResponse;
import ma.wcupatlas.modules.auth.service.AuthService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisterResponse register(@Valid @RequestBody RegisterRequest request, HttpServletRequest servletRequest) {
        return authService.register(request, clientIpAddress(servletRequest));
    }

    private String clientIpAddress(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            String clientAddress = forwardedFor.split(",", 2)[0].trim();
            if (!clientAddress.isEmpty()) {
                return clientAddress;
            }
        }
        return request.getRemoteAddr();
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/google")
    public AuthResponse google(@Valid @RequestBody GoogleLoginRequest request) {
        return authService.googleLogin(request);
    }

    @PostMapping("/2fa/setup")
    public TwoFactorSetupResponse setupTwoFactor(@AuthenticationPrincipal UserPrincipal principal) {
        return authService.setupTwoFactor(principal.userId());
    }

    @PostMapping("/2fa/enable")
    public TwoFactorEnableResponse enableTwoFactor(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody TwoFactorCodeRequest request
    ) {
        return authService.enableTwoFactor(principal.userId(), request.code());
    }

    @PostMapping("/2fa/disable")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void disableTwoFactor(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody TwoFactorDisableRequest request
    ) {
        authService.disableTwoFactor(principal.userId(), request);
    }

    @PostMapping("/2fa/verify")
    public AuthResponse verifyTwoFactor(@Valid @RequestBody TwoFactorVerifyRequest request) {
        return authService.verifyTwoFactor(request.twoFactorToken(), request.code());
    }

    @PostMapping("/refresh")
    public TokenResponse refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return authService.refresh(request);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody RefreshTokenRequest request) {
        authService.logout(request);
    }
}
