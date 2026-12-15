package ma.wcupatlas.modules.auth.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Objects;
import ma.wcupatlas.modules.user.repository.UserRepository;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.web.filter.OncePerRequestFilter;

public class EnabledAccountSessionFilter extends OncePerRequestFilter {

    private final UserRepository users;
    private final SecurityContextHolderStrategy contextHolderStrategy =
        SecurityContextHolder.getContextHolderStrategy();

    public EnabledAccountSessionFilter(UserRepository users) {
        this.users = users;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        Authentication authentication = contextHolderStrategy.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof UserPrincipal principal) {
            var user = users.findById(principal.userId()).orElse(null);
            boolean passwordChanged = user != null
                && !Objects.equals(principal.password(), user.getPasswordHash());
            if (user == null || !user.isEnabled() || passwordChanged) {
                var session = request.getSession(false);
                if (session != null) {
                    session.invalidate();
                }
                contextHolderStrategy.clearContext();
            } else {
                UserPrincipal refreshed = UserPrincipal.from(user);
                if (!principal.authorities().equals(refreshed.authorities())) {
                    contextHolderStrategy.getContext().setAuthentication(
                        UsernamePasswordAuthenticationToken.authenticated(
                            refreshed, null, refreshed.getAuthorities()));
                }
            }
        }
        filterChain.doFilter(request, response);
    }
}
