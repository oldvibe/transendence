package ma.wcupatlas.modules.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import ma.wcupatlas.modules.user.entity.Role;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.RoleRepository;
import ma.wcupatlas.modules.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AdminAccountSeederTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    private AdminAccountSeeder seeder;

    @BeforeEach
    void setUp() {
        seeder = new AdminAccountSeeder(
            userRepository, roleRepository, passwordEncoder, "admin@example.com", "StrongAdminPass123!");
    }

    @Test
    void createsHashedAdminWhenNoAdminExists() throws Exception {
        Role adminRole = new Role("ADMIN");
        when(userRepository.existsByRoles_Name("ADMIN")).thenReturn(false);
        when(userRepository.existsByEmailIgnoreCase("admin@example.com")).thenReturn(false);
        when(roleRepository.findByName("ADMIN")).thenReturn(Optional.of(adminRole));
        when(passwordEncoder.encode("StrongAdminPass123!")).thenReturn("encoded-admin-password");

        seeder.run();

        ArgumentCaptor<User> admin = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(admin.capture());
        assertThat(admin.getValue().getEmail()).isEqualTo("admin@example.com");
        assertThat(admin.getValue().getPasswordHash()).isEqualTo("encoded-admin-password");
        assertThat(admin.getValue().getRoles()).containsExactly(adminRole);
    }

    @Test
    void doesNotModifyAccountsWhenAnAdminAlreadyExists() throws Exception {
        when(userRepository.existsByRoles_Name("ADMIN")).thenReturn(true);

        seeder.run();

        verify(userRepository, never()).save(any(User.class));
        verify(roleRepository, never()).findByName("ADMIN");
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void requiresEmailAndPasswordToBeConfiguredTogether() {
        AdminAccountSeeder incompleteSeeder = new AdminAccountSeeder(
            userRepository, roleRepository, passwordEncoder, "admin@example.com", "");
        when(userRepository.existsByRoles_Name("ADMIN")).thenReturn(false);

        assertThatThrownBy(incompleteSeeder::run)
            .isInstanceOf(IllegalStateException.class)
            .hasMessage("Both APP_ADMIN_EMAIL and APP_ADMIN_PASSWORD must be configured together");
    }
}
