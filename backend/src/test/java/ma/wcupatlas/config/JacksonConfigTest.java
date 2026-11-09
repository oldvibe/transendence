package ma.wcupatlas.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import tools.jackson.databind.json.JsonMapper;

/**
 * Jackson JSON configuration — docs/api-conventions.md: camelCase fields,
 * ISO-8601 UTC timestamps, lowercase UUIDs, nulls serialized, unknown request
 * fields tolerated, BigDecimal scales preserved. Boot already guarantees most
 * of this; {@link JacksonConfig} pins the UTC rendering of offset date/time
 * values.
 */
class JacksonConfigTest {

	private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
			.withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class))
			.withUserConfiguration(JacksonConfig.class);

	record Sample(
			UUID id,
			BigDecimal amount,
			Instant kickoffAt,
			OffsetDateTime timestamp,
			String note) {
	}

	@Test
	void serializesTheContractShape() {
		contextRunner.run(context -> {
			JsonMapper mapper = context.getBean(JsonMapper.class);
			Sample sample = new Sample(
					UUID.fromString("00000000-0000-4000-8000-101000100000"),
					new BigDecimal("33.573100"),
					Instant.parse("2030-06-16T18:00:00Z"),
					// Non-UTC offset must still be rendered in UTC (contract).
					OffsetDateTime.of(2026, 6, 14, 19, 0, 0, 0, ZoneOffset.ofHours(1)),
					null);

			assertThat(mapper.writeValueAsString(sample)).isEqualTo(
					"{\"id\":\"00000000-0000-4000-8000-101000100000\","
							+ "\"amount\":33.573100,"
							+ "\"kickoffAt\":\"2030-06-16T18:00:00Z\","
							+ "\"timestamp\":\"2026-06-14T18:00:00Z\","
							+ "\"note\":null}");
		});
	}

	@Test
	void readsIsoTimestampsAndToleratesUnknownFields() {
		contextRunner.run(context -> {
			JsonMapper mapper = context.getBean(JsonMapper.class);
			Sample sample = mapper.readValue(
					"{\"kickoffAt\":\"2030-06-16T18:00:00Z\",\"unknown\":\"ignored\"}",
					Sample.class);

			assertThat(sample.kickoffAt()).isEqualTo(Instant.parse("2030-06-16T18:00:00Z"));
		});
	}
}
