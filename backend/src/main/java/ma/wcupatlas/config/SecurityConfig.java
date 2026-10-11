package ma.wcupatlas.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Minimal security chain so the infrastructure works on a fresh clone.
 *
 * Only the health endpoint is public. Everything else keeps Spring Security's
 * default behaviour (all requests authenticated) until the auth module lands
 * its filter chain — exactly the hook point described in docs/team/.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		http
			.authorizeHttpRequests(authorize -> authorize
				.requestMatchers("/actuator/health").permitAll()
				.anyRequest().authenticated())
			.httpBasic(basic -> {});
		return http.build();
	}
}
