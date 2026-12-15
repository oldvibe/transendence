package ma.wcupatlas.modules.auth.controller;

import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.time.Duration;
import java.util.Map;
import ma.wcupatlas.modules.auth.dto.AuthResponse;
import ma.wcupatlas.modules.auth.dto.GoogleLoginRequest;
import ma.wcupatlas.modules.auth.dto.LoginRequest;
import ma.wcupatlas.modules.auth.dto.RegisterRequest;
import ma.wcupatlas.modules.auth.dto.RegisterResponse;
import ma.wcupatlas.modules.auth.dto.TwoFactorCodeRequest;
import ma.wcupatlas.modules.auth.dto.TwoFactorDisableRequest;
import ma.wcupatlas.modules.auth.dto.TwoFactorEnableResponse;
import ma.wcupatlas.modules.auth.dto.TwoFactorSetupResponse;
import ma.wcupatlas.modules.auth.dto.TwoFactorVerifyRequest;
import ma.wcupatlas.modules.auth.security.UserPrincipal;
import ma.wcupatlas.modules.auth.service.AuthService;
import ma.wcupatlas.modules.auth.service.AuthService.LoginResult;
import ma.wcupatlas.shared.exception.ErrorCode;
import ma.wcupatlas.shared.exception.UnauthorizedException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private static final String PENDING_TWO_FACTOR_USER = AuthController.class.getName() + ".pendingTwoFactorUser";
    private static final SecurityContextHolderStrategy SECURITY_CONTEXT_HOLDER_STRATEGY =
        SecurityContextHolder.getContextHolderStrategy();

    private final AuthService authService;
    private final CookieCsrfTokenRepository csrfTokenRepository;
    private final boolean sessionCookieSecure;
    private final String sessionCookieSameSite;
    private final HttpSessionSecurityContextRepository securityContextRepository =
        new HttpSessionSecurityContextRepository();

    public AuthController(
        AuthService authService,
        CookieCsrfTokenRepository csrfTokenRepository,
        @Value("${server.servlet.session.cookie.secure:false}") boolean sessionCookieSecure,
        @Value("${server.servlet.session.cookie.same-site:lax}") String sessionCookieSameSite
    ) {
        this.authService = authService;
        this.csrfTokenRepository = csrfTokenRepository;
        this.sessionCookieSecure = sessionCookieSecure;
        this.sessionCookieSameSite = sessionCookieSameSite;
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
    public AuthResponse login(
        @Valid @RequestBody LoginRequest request,
        HttpServletRequest servletRequest,
        HttpServletResponse response
    ) {
        return completeLogin(authService.login(request, clientIpAddress(servletRequest)), servletRequest, response);
    }

    @PostMapping("/google")
    public AuthResponse google(
        @Valid @RequestBody GoogleLoginRequest request,
        HttpServletRequest servletRequest,
        HttpServletResponse response
    ) {
        return completeLogin(authService.googleLogin(request), servletRequest, response);
    }

    @GetMapping("/csrf")
    public Map<String, String> csrf(
        @RequestAttribute("_csrf") CsrfToken csrfToken,
        HttpServletRequest request,
        HttpServletResponse response
    ) {
        csrfTokenRepository.saveToken(csrfToken, request, response);
        return Map.of("token", csrfToken.getToken());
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
    public AuthResponse verifyTwoFactor(
        @Valid @RequestBody TwoFactorVerifyRequest request,
        HttpServletRequest servletRequest,
        HttpServletResponse response
    ) {
        HttpSession session = servletRequest.getSession(false);
        if (session == null || !(session.getAttribute(PENDING_TWO_FACTOR_USER) instanceof UserPrincipal pending)) {
            throw new UnauthorizedException(ErrorCode.AUTH_REQUIRED, "Please sign in again.");
        }
        Authentication authentication = authService.verifyTwoFactor(pending, request.code());
        session.removeAttribute(PENDING_TWO_FACTOR_USER);
        saveAuthentication(authentication, servletRequest, response);
        return AuthResponse.authenticated();
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletRequest request, HttpServletResponse response) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SECURITY_CONTEXT_HOLDER_STRATEGY.clearContext();
        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from("JSESSIONID", "")
            .path("/")
            .maxAge(Duration.ZERO)
            .httpOnly(true)
            .secure(sessionCookieSecure)
            .sameSite(sessionCookieSameSite)
            .build()
            .toString());
    }

    private AuthResponse completeLogin(
        LoginResult result,
        HttpServletRequest request,
        HttpServletResponse response
    ) {
        if (result.twoFactorUser() != null) {
            HttpSession session = request.getSession(true);
            request.changeSessionId();
            session.setAttribute(PENDING_TWO_FACTOR_USER, result.twoFactorUser());
            return AuthResponse.twoFactorChallenge();
        }
        saveAuthentication(result.authentication(), request, response);
        return AuthResponse.authenticated();
    }

    private void saveAuthentication(
        Authentication authentication,
        HttpServletRequest request,
        HttpServletResponse response
    ) {
        request.getSession(true);
        request.changeSessionId();
        SecurityContext context = SECURITY_CONTEXT_HOLDER_STRATEGY.createEmptyContext();
        context.setAuthentication(authentication);
        SECURITY_CONTEXT_HOLDER_STRATEGY.setContext(context);
        securityContextRepository.saveContext(context, request, response);
    }
}
