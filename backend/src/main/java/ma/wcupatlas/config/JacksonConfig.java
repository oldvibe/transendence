package ma.wcupatlas.config;

import java.time.ZoneOffset;
import java.util.TimeZone;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.DeserializationFeature;

/**
 * JSON contract from docs/api-conventions.md: camelCase fields, ISO-8601
 * timestamps rendered in UTC ({@code 2026-06-14T18:00:00Z}), lowercase UUIDs,
 * nulls serialized, unknown request fields tolerated, BigDecimal scales
 * preserved. Boot/Jackson already provide most of this; this customizer pins
 * the two behaviours that are configuration, not defaults: UTC rendering and
 * tolerant reads.
 */
@Configuration
public class JacksonConfig {

	@Bean
	public JsonMapperBuilderCustomizer atlasJsonCustomizer() {
		return builder -> builder
				.defaultTimeZone(TimeZone.getTimeZone(ZoneOffset.UTC))
				.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
	}
}
