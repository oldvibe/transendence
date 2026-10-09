package ma.wcupatlas.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;


@Configuration
public class OpenApiConfig {

	@Bean
	public OpenAPI atlasMatchOpenAPI() {
		return new OpenAPI()
				.info(new Info()
						.title("AtlasMatch API")
						.description("AtlasMatch — World Cup 2030 Travel & Community Platform. "
								+ "Public catalog endpoints (cities, matches, hotels, restaurants, "
								+ "transport, places) need no token; everything else requires a JWT.")
						.version("v1")
						.license(new License().name("Proprietary")));
	}
}
