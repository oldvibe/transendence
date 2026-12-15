package ma.wcupatlas.shared.localization;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Locale;
import java.util.Set;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ErrorCode;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

/**
 * Shared API language policy: explicit {@code lang}, then Accept-Language,
 * then English. Catalog endpoints use this for localized display values and
 * the shared error handler uses it for localized user-facing messages.
 */
@Component
public class ApiLanguageResolver {

    public static final String DEFAULT_LANGUAGE = "en";
    private static final Set<String> SUPPORTED = Set.of(DEFAULT_LANGUAGE, "fr", "ar");

    /**
     * Language for the current request: {@code requestedLanguage} when sent,
     * otherwise the Accept-Language header, otherwise English.
     */
    public String resolve(String requestedLanguage) {
        return resolve(requestedLanguage, LocaleContextHolder.getLocale());
    }

    /**
     * Resolves to {@code en}, {@code fr} or {@code ar}; regional tags use their base
     * language ({@code fr-MA} → {@code fr}). An unsupported header falls back to English.
     *
     * @param requestedLanguage the {@code lang} parameter, or null when it was not sent
     * @throws BusinessException 400 INVALID_LANGUAGE for a blank or unsupported {@code lang}
     */
    public String resolve(String requestedLanguage, Locale headerLocale) {
        if (requestedLanguage != null) {
            if (requestedLanguage.isBlank()) {
                throw new BusinessException(ErrorCode.INVALID_LANGUAGE, "Choose a language.");
            }
            String language = Locale.forLanguageTag(requestedLanguage.trim()).getLanguage().toLowerCase(Locale.ROOT);
            if (!SUPPORTED.contains(language)) {
                throw new BusinessException(ErrorCode.INVALID_LANGUAGE, "Choose English, French, or Arabic.");
            }
            return language;
        }

        String headerLanguage = headerLocale == null ? "" : headerLocale.getLanguage().toLowerCase(Locale.ROOT);
        return SUPPORTED.contains(headerLanguage) ? headerLanguage : DEFAULT_LANGUAGE;
    }

    /** Error handling must never mask the original error because {@code lang} is invalid. */
    public String resolveForMessage(HttpServletRequest request) {
        String requestedLanguage;
        try {
            requestedLanguage = request.getParameter("lang");
        }
        catch (IllegalStateException ex) {
            // Reading a parameter also reads an uploaded file, which fails when it is too large.
            // The controller meets the same failure and answers with the standard error.
            requestedLanguage = null;
        }
        try {
            return resolve(requestedLanguage, request.getLocale());
        }
        catch (BusinessException ex) {
            return DEFAULT_LANGUAGE;
        }
    }
}
