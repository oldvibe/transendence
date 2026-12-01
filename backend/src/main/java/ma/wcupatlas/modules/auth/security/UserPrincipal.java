package ma.wcupatlas.modules.auth.security;

import java.util.Collection;
import java.util.UUID;
import ma.wcupatlas.modules.user.entity.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

public record UserPrincipal(UUID userId, String email, String password, Collection<? extends GrantedAuthority> authorities)
    implements UserDetails {

    public static UserPrincipal from(User user) {
        Collection<? extends GrantedAuthority> authorities = user.getRoles().stream()
<<<<<<< HEAD
            // Roles are stored as USER/ADMIN in PostgreSQL. `hasRole("ADMIN")`
            // deliberately checks for the Spring authority ROLE_ADMIN.
            .map(role -> new SimpleGrantedAuthority(toAuthority(role.getName())))
=======
            .map(role -> new SimpleGrantedAuthority(authorityName(role.getName())))
>>>>>>> backend_auth
            .toList();
        return new UserPrincipal(user.getId(), user.getEmail(), user.getPasswordHash(), authorities);
    }

<<<<<<< HEAD
    private static String toAuthority(String roleName) {
=======
    public static String authorityName(String roleName) {
>>>>>>> backend_auth
        return roleName.startsWith("ROLE_") ? roleName : "ROLE_" + roleName;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }
}
