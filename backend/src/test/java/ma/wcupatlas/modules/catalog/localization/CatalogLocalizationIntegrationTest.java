package ma.wcupatlas.modules.catalog.localization;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import ma.wcupatlas.modules.PostgresProperties;
import ma.wcupatlas.modules.TestData;
import ma.wcupatlas.modules.cities.entity.City;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.restaurants.entity.PriceRange;
import ma.wcupatlas.modules.restaurants.entity.Restaurant;
import ma.wcupatlas.modules.restaurants.repository.RestaurantRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

/** End-to-end language selection, translation persistence, and fallback tests. */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresProperties.class)
class CatalogLocalizationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private CityRepository cityRepository;
    @Autowired
    private RestaurantRepository restaurantRepository;
    @Autowired
    private CatalogTranslationRepository catalogTranslationRepository;
    @Autowired
    private TransactionTemplate transactionTemplate;
    @Autowired
    private JdbcTemplate jdbc;

    private City casablanca;
    private Restaurant translatedRestaurant;
    private Restaurant untranslatedRestaurant;

    @BeforeEach
    void seed() {
        casablanca = transactionTemplate.execute(status -> cityRepository.saveAndFlush(TestData.city("Casablanca", "casablanca")));
        translatedRestaurant = transactionTemplate.execute(status -> restaurantRepository.saveAndFlush(
                TestData.restaurant(casablanca, "Dar Dada", "Moroccan", PriceRange.MODERATE, "4.50", "1.00")));
        untranslatedRestaurant = transactionTemplate.execute(status -> restaurantRepository.saveAndFlush(
                TestData.restaurant(casablanca, "Fallback Cafe", "Moroccan", PriceRange.BUDGET, "3.50", "2.00")));

        transactionTemplate.executeWithoutResult(status -> {
            catalogTranslationRepository.save(translation(TranslatableResource.CITY, casablanca.getId(), "fr",
                    "Casablanca française", "Ville portuaire sur l'Atlantique.", "Stade de Casablanca", null));
            catalogTranslationRepository.save(translation(TranslatableResource.CITY, casablanca.getId(), "ar",
                    "الدار البيضاء", "مدينة ساحلية على المحيط الأطلسي.", "ملعب الدار البيضاء", null));
            catalogTranslationRepository.save(translation(TranslatableResource.RESTAURANT, translatedRestaurant.getId(), "fr",
                    "Maison Dada", "Tagines marocains faits maison.", null, "Marocaine"));
            catalogTranslationRepository.save(translation(TranslatableResource.RESTAURANT, translatedRestaurant.getId(), "ar",
                    "دار دادا", "طواجن مغربية منزلية.", null, "مغربية"));
        });
    }

    @AfterEach
    void cleanTables() {
        jdbc.update("DELETE FROM catalog_translations");
        jdbc.update("DELETE FROM restaurants");
        jdbc.update("DELETE FROM hotels");
        jdbc.update("DELETE FROM transport");
        jdbc.update("DELETE FROM places");
        jdbc.update("DELETE FROM matches");
        jdbc.update("DELETE FROM cities");
    }

    @Test
    void acceptLanguageRegionalVariantReturnsFrenchDisplayValues() throws Exception {
        mockMvc.perform(get("/api/v1/restaurants/{id}", translatedRestaurant.getId())
                        .header("Accept-Language", "fr-MA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Maison Dada"))
                .andExpect(jsonPath("$.description").value("Tagines marocains faits maison."))
				.andExpect(jsonPath("$.cuisine").value("MOROCCAN"))
				.andExpect(header().string("Content-Language", "fr"));
    }

    @Test
    void queryLanguageTakesPrecedenceOverAcceptLanguage() throws Exception {
        mockMvc.perform(get("/api/v1/restaurants/{id}", translatedRestaurant.getId())
                        .param("lang", "ar")
                        .header("Accept-Language", "fr"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("دار دادا"))
				.andExpect(jsonPath("$.description").value("طواجن مغربية منزلية."))
				.andExpect(header().string("Content-Language", "ar"));
    }

    @Test
    void searchesTranslatedAndOriginalNamesWithFiltersAndPagination() throws Exception {
        mockMvc.perform(get("/api/v1/restaurants")
                        .param("lang", "ar")
                        .param("search", "دادا")
                        .param("cityId", casablanca.getId().toString())
                        .param("cuisine", "MOROCCAN")
                        .param("sort", "name,asc")
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].name").value("دار دادا"));

        mockMvc.perform(get("/api/v1/restaurants").param("lang", "fr").param("search", "FALLBACK"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Fallback Cafe"));
    }

    @Test
    void defaultAndMissingTranslationsFallBackToEnglishWithoutChangingPaginationOrFilters() throws Exception {
        mockMvc.perform(get("/api/v1/restaurants/{id}", untranslatedRestaurant.getId()).param("lang", "fr"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Fallback Cafe"))
                .andExpect(jsonPath("$.description").value("Restaurant Fallback Cafe"));

        mockMvc.perform(get("/api/v1/restaurants")
                        .param("lang", "fr")
                        .param("cuisine", "moroccan")
                        .param("page", "0")
                        .param("size", "1")
						.param("sort", "ratingAvg,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].name").value("Maison Dada"));

        mockMvc.perform(get("/api/v1/restaurants/{id}", translatedRestaurant.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Dar Dada"));
    }

    @Test
    void invalidLanguageIsRejectedAndErrorResponsesUseRequestedSupportedLocale() throws Exception {
        mockMvc.perform(get("/api/v1/restaurants").param("lang", "de"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_LANGUAGE"))
                .andExpect(jsonPath("$.message").value("Choose English, French, or Arabic."));

        mockMvc.perform(get("/api/v1/restaurants/{id}", UUID.randomUUID()).param("lang", "fr"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Nous n'avons trouvé aucun résultat correspondant."));
    }

    private static CatalogTranslation translation(TranslatableResource resourceType, UUID resourceId, String language,
            String name, String description, String stadiumName, String cuisine) {
        CatalogTranslation translation = new CatalogTranslation();
        translation.setResourceType(resourceType);
        translation.setResourceId(resourceId);
        translation.setLanguage(language);
        translation.setName(name);
        translation.setDescription(description);
        translation.setStadiumName(stadiumName);
        translation.setCuisine(cuisine);
        return translation;
    }
}
