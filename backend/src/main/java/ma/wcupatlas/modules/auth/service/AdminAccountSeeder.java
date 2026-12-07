package ma.wcupatlas.modules.auth.service;

import java.util.Locale;
import ma.wcupatlas.modules.user.entity.Role;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.RoleRepository;
import ma.wcupatlas.modules.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AdminAccountSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminAccountSeeder.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;

    public AdminAccountSeeder(
        UserRepository userRepository,
        RoleRepository roleRepository,
        PasswordEncoder passwordEncoder,
        @Value("${app.admin.email:}") String adminEmail,
        @Value("${app.admin.password:}") String adminPassword
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.existsByRoles_Name("ADMIN")) {
            return;
        }
        if (adminEmail.isBlank() && adminPassword.isBlank()) {
            log.warn("No ADMIN account exists; set APP_ADMIN_EMAIL and APP_ADMIN_PASSWORD to seed the first admin");
            return;
        }
        if (adminEmail.isBlank() || adminPassword.isBlank()) {
            throw new IllegalStateException("Both APP_ADMIN_EMAIL and APP_ADMIN_PASSWORD must be configured together");
        }

        String normalizedEmail = adminEmail.trim().toLowerCase(Locale.ROOT);
        if (!normalizedEmail.contains("@")) {
            throw new IllegalStateException("APP_ADMIN_EMAIL must be a valid email address");
        }
        if (adminPassword.length() < 8) {
            throw new IllegalStateException("APP_ADMIN_PASSWORD must contain at least 8 characters");
        }
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new IllegalStateException("APP_ADMIN_EMAIL already belongs to a non-admin account");
        }

        Role adminRole = roleRepository.findByName("ADMIN")
            .orElseGet(() -> roleRepository.save(new Role("ADMIN")));
        User admin = new User();
        admin.setEmail(normalizedEmail);
        admin.setDisplayName(normalizedEmail.substring(0, normalizedEmail.indexOf('@')));
        admin.setPasswordHash(passwordEncoder.encode(adminPassword));
        admin.getRoles().add(adminRole);
        userRepository.save(admin);
        log.info("Seeded initial ADMIN account for {}", normalizedEmail);
    }
}
