package ma.wcupatlas.config;

import java.time.ZoneOffset;
import java.util.TimeZone;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JacksonConfig {

	@Bean
	public JsonMapperBuilderCustomizer atlasMatchJsonCustomizer() {
		return builder -> builder.defaultTimeZone(TimeZone.getTimeZone(ZoneOffset.UTC));
	}
}
