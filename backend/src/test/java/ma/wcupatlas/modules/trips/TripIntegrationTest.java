package ma.wcupatlas.modules.trips;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import ma.wcupatlas.modules.PostgresProperties;
import ma.wcupatlas.modules.TestData;
import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;
import ma.wcupatlas.modules.catalog.localization.CatalogTranslationRepository;
import ma.wcupatlas.modules.catalog.localization.TranslatableResource;
import ma.wcupatlas.modules.auth.security.UserPrincipal;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.hotels.entity.HotelType;
import ma.wcupatlas.modules.hotels.repository.HotelRepository;
import ma.wcupatlas.modules.restaurants.repository.RestaurantRepository;
import ma.wcupatlas.modules.restaurants.entity.PriceRange;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.transaction.annotation.Transactional;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

@SpringBootTest
@Import(PostgresProperties.class)
@Transactional
class TripIntegrationTest {
    @Autowired WebApplicationContext context;
    @Autowired UserRepository users;
    @Autowired CityRepository cities;
    @Autowired HotelRepository hotels;
    @Autowired RestaurantRepository restaurants;
    @Autowired CatalogTranslationRepository translations;
    private final ObjectMapper json = new ObjectMapper();
    private MockMvc mvc;

    @BeforeEach void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context)
            .apply(SecurityMockMvcConfigurers.springSecurity()).build();
    }

    @Test void protectedTripFlowsEnforceOwnershipAndValidation() throws Exception {
        String suffix = UUID.randomUUID().toString();
        User alice = user("alice-" + suffix + "@example.com");
        User bob = user("bob-" + suffix + "@example.com");
        var city = cities.saveAndFlush(TestData.city("City", "city-" + suffix));
        var otherCity = cities.saveAndFlush(TestData.city("Other", "other-" + suffix));
        var hotel = hotels.saveAndFlush(TestData.hotel(otherCity, "Hotel", HotelType.HOTEL, 3, "100", "4", "1"));
        CatalogTranslation translation = new CatalogTranslation();
        translation.setResourceType(TranslatableResource.CITY);
        translation.setResourceId(city.getId());
        translation.setLanguage("fr");
        translation.setName("Ville traduite");
        translations.saveAndFlush(translation);

        mvc.perform(get("/api/v1/trips")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/reviews").with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(alice))))
            .andExpect(status().isNotFound());
        String create = "{\"title\":\"Trip\",\"cityId\":\"" + city.getId() + "\",\"startDate\":\"2030-06-01\",\"endDate\":\"2030-06-03\"}";
        String body = mvc.perform(post("/api/v1/trips")
            .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(alice))).with(csrf())
            .contentType(APPLICATION_JSON).content(create))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.days.length()").value(3)).andReturn().getResponse().getContentAsString();
        String id = json.readTree(body).get("id").asText();
        mvc.perform(get("/api/v1/trips/{id}", id).param("lang", "fr")
            .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(alice))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.cityName").value("Ville traduite"));
        mvc.perform(get("/api/v1/trips/{id}", id).param("lang", "ar")
            .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(alice))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.cityName").value("City"));
        var restaurant = restaurants.saveAndFlush(TestData.restaurant(city, "Restaurant", "MOROCCAN", PriceRange.BUDGET, "4", "1"));
        CatalogTranslation restaurantTranslation = new CatalogTranslation();
        restaurantTranslation.setResourceType(TranslatableResource.RESTAURANT);
        restaurantTranslation.setResourceId(restaurant.getId());
        restaurantTranslation.setLanguage("fr");
        restaurantTranslation.setName("Restaurant traduit");
        translations.saveAndFlush(restaurantTranslation);
        mvc.perform(post("/api/v1/trips/{id}/items", id).param("lang", "fr")
            .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(alice))).with(csrf())
            .contentType(APPLICATION_JSON).content("{\"type\":\"RESTAURANT\",\"refId\":\"" + restaurant.getId() + "\",\"date\":\"2030-06-02\"}"))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.title").value("Restaurant traduit"));
        // A row hidden later stays in the trips that saved it, but cannot be added again.
        restaurant.setListed(false);
        restaurants.saveAndFlush(restaurant);
        mvc.perform(get("/api/v1/trips/{id}", id).param("lang", "fr")
            .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(alice))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.days[1].items[0].title").value("Restaurant traduit"));
        mvc.perform(post("/api/v1/trips/{id}/items", id)
            .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(alice))).with(csrf())
            .contentType(APPLICATION_JSON).content("{\"type\":\"RESTAURANT\",\"refId\":\"" + restaurant.getId() + "\",\"date\":\"2030-06-02\"}"))
            .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/trips/{id}", id)
            .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(bob)))).andExpect(status().isNotFound());
        String wrongCity = "{\"type\":\"HOTEL\",\"refId\":\"" + hotel.getId() + "\",\"date\":\"2030-06-01\"}";
        mvc.perform(post("/api/v1/trips/{id}/items", id)
            .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(alice))).with(csrf())
            .contentType(APPLICATION_JSON).content(wrongCity)).andExpect(status().isBadRequest());

        String note = "{\"type\":\"NOTE\",\"date\":\"2030-06-01\",\"time\":\"12:30\",\"note\":\"First\"}";
        String first = mvc.perform(post("/api/v1/trips/{id}/items", id)
            .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(alice))).with(csrf())
            .contentType(APPLICATION_JSON).content(note)).andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        String second = mvc.perform(post("/api/v1/trips/{id}/items", id)
            .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(alice))).with(csrf())
            .contentType(APPLICATION_JSON).content(note.replace("First", "Second"))).andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        String firstId = json.readTree(first).get("id").asText();
        String secondId = json.readTree(second).get("id").asText();
        mvc.perform(patch("/api/v1/trips/{id}/items/{item}", id, secondId)
            .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(alice))).with(csrf())
            .contentType(APPLICATION_JSON).content("{\"position\":0}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.note").value("Second"));
        mvc.perform(get("/api/v1/trips/{id}", id)
            .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(alice))))
            .andExpect(jsonPath("$.days[0].items[0].id").value(secondId))
            .andExpect(jsonPath("$.days[0].items[1].id").value(firstId));
        mvc.perform(patch("/api/v1/trips/{id}/items/{item}", id, firstId)
            .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(alice))).with(csrf())
            .contentType(APPLICATION_JSON).content("{\"time\":null,\"note\":null}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.time").doesNotExist())
            .andExpect(jsonPath("$.note").doesNotExist());
        mvc.perform(delete("/api/v1/trips/{id}/items/{item}", id, secondId)
            .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(alice))).with(csrf()))
            .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/trips/{id}", id)
            .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(alice))))
            .andExpect(jsonPath("$.days[0].items[0].position").value(0))
            .andExpect(jsonPath("$.days[0].items[0].id").value(firstId));
    }

    private User user(String email) {
        User user = new User(); user.setEmail(email); user.setDisplayName("Test user"); user.setPasswordHash("unused");
        return users.saveAndFlush(user);
    }
}
