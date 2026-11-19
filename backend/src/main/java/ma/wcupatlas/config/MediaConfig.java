package ma.wcupatlas.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Serves public catalog media under the versioned API prefix. */
@Configuration
public class MediaConfig implements WebMvcConfigurer {

	@Override
	public void addResourceHandlers(ResourceHandlerRegistry registry) {
		registry.addResourceHandler("/api/v1/media/**")
				.addResourceLocations("classpath:/static/media/");
	}
}
