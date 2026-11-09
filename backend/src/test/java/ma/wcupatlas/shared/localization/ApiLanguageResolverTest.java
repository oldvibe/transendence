package ma.wcupatlas.shared.localization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Locale;
import ma.wcupatlas.shared.exception.BusinessException;
import org.junit.jupiter.api.Test;

class ApiLanguageResolverTest {

    private final ApiLanguageResolver resolver = new ApiLanguageResolver();

    @Test
    void explicitRegionalLanguageHasPriorityOverHeader() {
        assertThat(resolver.resolve("ar-MA", Locale.FRENCH)).isEqualTo("ar");
    }

    @Test
    void supportedHeaderAndUnknownHeaderResolvePredictably() {
        assertThat(resolver.resolve(null, Locale.forLanguageTag("fr-MA"))).isEqualTo("fr");
        assertThat(resolver.resolve(null, Locale.GERMAN)).isEqualTo("en");
        assertThat(resolver.resolve(null, null)).isEqualTo("en");
    }

    @Test
    void blankAndUnsupportedExplicitLanguagesAreRejected() {
        assertThatThrownBy(() -> resolver.resolve(" ", Locale.ENGLISH)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> resolver.resolve("de", Locale.ENGLISH)).isInstanceOf(BusinessException.class);
    }
}
