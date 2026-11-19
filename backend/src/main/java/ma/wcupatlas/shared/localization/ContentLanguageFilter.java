package ma.wcupatlas.shared.localization;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Locale;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Applies the resolved API language to every versioned API response, including errors. */
@Component
public class ContentLanguageFilter extends OncePerRequestFilter {

	private final ApiLanguageResolver languageResolver;

	public ContentLanguageFilter(ApiLanguageResolver languageResolver) {
		this.languageResolver = languageResolver;
	}

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		return !request.getRequestURI().startsWith("/api/v1/");
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		String language = languageResolver.resolveForMessage(request);
		response.setHeader(HttpHeaders.CONTENT_LANGUAGE, Locale.forLanguageTag(language).toLanguageTag());
		filterChain.doFilter(request, response);
	}
}
