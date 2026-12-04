package ma.wcupatlas.modules.auth.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import ma.wcupatlas.modules.auth.service.JwtService;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.UserRepository;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

    public static final String INVALID_TOKEN_ATTRIBUTE = JwtAuthenticationFilter.class.getName() + ".invalidToken";

    private final JwtService jwtService;
    private final UserRepository userRepository;

    public JwtAuthenticationFilter(JwtService jwtService, UserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
        throws ServletException, IOException {

        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authorization != null && authorization.startsWith("Bearer ")) {
            String token = authorization.substring(7);
            if (jwtService.validateToken(token) && "ACCESS".equals(jwtService.extractTokenType(token))) {
                try {
                    UUID userId = jwtService.extractUserId(token);
                    User user = userRepository.findById(userId).orElse(null);
                    if (user == null) {
                        request.setAttribute(INVALID_TOKEN_ATTRIBUTE, true);
                    } else {
                        UserPrincipal principal = UserPrincipal.from(user);
                        var authentication = new UsernamePasswordAuthenticationToken(
                            principal,
                            null,
                            principal.getAuthorities()
                        );
                        SecurityContextHolder.getContext().setAuthentication(authentication);
                    }
                } catch (IllegalArgumentException exception) {
                    request.setAttribute(INVALID_TOKEN_ATTRIBUTE, true);
                }
            } else {
                request.setAttribute(INVALID_TOKEN_ATTRIBUTE, true);
            }
        }

        filterChain.doFilter(request, response);
    }
}
