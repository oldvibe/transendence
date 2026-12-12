package ma.wcupatlas.config;

import static org.assertj.core.api.Assertions.assertThat;

import ma.wcupatlas.modules.auth.security.CustomUserDetailsService;
import ma.wcupatlas.modules.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.mockito.Mockito;

class SecurityConfigTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(SecurityConfig.class)
            .withBean(UserRepository.class, () -> Mockito.mock(UserRepository.class))
            .withBean(CustomUserDetailsService.class, () -> new CustomUserDetailsService(null))
            .withBean(CorsConfigurationSource.class, UrlBasedCorsConfigurationSource::new)
            .withBean(BCryptPasswordEncoder.class, BCryptPasswordEncoder::new);

    @Test
    void securityConfigLoadsWithSessionAuthentication() {
        contextRunner.run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).hasSingleBean(SecurityConfig.class);
        });
    }
}
