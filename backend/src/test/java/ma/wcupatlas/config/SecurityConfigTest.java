package ma.wcupatlas.config;

import static org.assertj.core.api.Assertions.assertThat;

import ma.wcupatlas.modules.auth.security.CustomUserDetailsService;
import ma.wcupatlas.modules.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

class SecurityConfigTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class))
            .withUserConfiguration(SecurityConfig.class)
            .withBean(UserRepository.class, () -> null)
            .withBean(CustomUserDetailsService.class, () -> new CustomUserDetailsService(null))
            .withBean(CorsConfigurationSource.class, UrlBasedCorsConfigurationSource::new)
            .withBean(BCryptPasswordEncoder.class, BCryptPasswordEncoder::new);

    @Test
    void securityConfigLoadsWithoutJwtFilterBean() {
        contextRunner.run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).hasSingleBean(SecurityConfig.class);
        });
    }
}
