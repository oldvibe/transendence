package ma.wcupatlas.modules.trips;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import ma.wcupatlas.modules.PostgresProperties;
import ma.wcupatlas.modules.TestData;
import ma.wcupatlas.modules.auth.service.JwtService;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.hotels.entity.HotelType;
import ma.wcupatlas.modules.hotels.repository.HotelRepository;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@Import(PostgresProperties.class)
class TripReviewIntegrationTest {
    @Autowired WebApplicationContext context;
    @Autowired UserRepository users;
    @Autowired CityRepository cities;
    @Autowired HotelRepository hotels;
    @Autowired JwtService jwt;
    private final ObjectMapper json = new ObjectMapper();
    private MockMvc mvc;

    @BeforeEach void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context)
            .apply(SecurityMockMvcConfigurers.springSecurity()).build();
    }

    @Test void protectedTripAndReviewFlowsEnforceOwnershipAndValidation() throws Exception {
        String suffix = UUID.randomUUID().toString();
        User alice = user("alice-" + suffix + "@example.com");
        User bob = user("bob-" + suffix + "@example.com");
        String a = "Bearer " + jwt.generateAccessToken(alice);
        String b = "Bearer " + jwt.generateAccessToken(bob);
        var city = cities.saveAndFlush(TestData.city("City", "city-" + suffix));
        var otherCity = cities.saveAndFlush(TestData.city("Other", "other-" + suffix));
        var hotel = hotels.saveAndFlush(TestData.hotel(otherCity, "Hotel", HotelType.HOTEL, 3, "100", "4", "1"));

        mvc.perform(get("/api/v1/trips")).andExpect(status().isUnauthorized());
        String create = "{\"title\":\"Trip\",\"cityId\":\"" + city.getId() + "\",\"startDate\":\"2030-06-01\",\"endDate\":\"2030-06-03\"}";
        String body = mvc.perform(post("/api/v1/trips").header("Authorization", a).contentType(APPLICATION_JSON).content(create))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.days.length()").value(3)).andReturn().getResponse().getContentAsString();
        String id = json.readTree(body).get("id").asText();
        mvc.perform(get("/api/v1/trips/{id}", id).header("Authorization", b)).andExpect(status().isNotFound());
        String wrongCity = "{\"type\":\"HOTEL\",\"refId\":\"" + hotel.getId() + "\",\"date\":\"2030-06-01\"}";
        mvc.perform(post("/api/v1/trips/{id}/items", id).header("Authorization", a).contentType(APPLICATION_JSON).content(wrongCity)).andExpect(status().isBadRequest());

        String review = "{\"targetType\":\"CITY\",\"targetId\":\"" + city.getId() + "\",\"overallRating\":4.5}";
        mvc.perform(post("/api/v1/reviews").header("Authorization", a).contentType(APPLICATION_JSON).content(review.replace("4.5", "4.55"))).andExpect(status().isBadRequest());
        String reviewBody = mvc.perform(post("/api/v1/reviews").header("Authorization", a).contentType(APPLICATION_JSON).content(review))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String reviewId = json.readTree(reviewBody).get("id").asText();
        mvc.perform(post("/api/v1/reviews").header("Authorization", a).contentType(APPLICATION_JSON).content(review)).andExpect(status().isConflict());
        mvc.perform(delete("/api/v1/reviews/{id}", reviewId).header("Authorization", b)).andExpect(status().isNotFound());
    }

    private User user(String email) {
        User user = new User(); user.setEmail(email); user.setDisplayName("Test user"); user.setPasswordHash("unused");
        return users.saveAndFlush(user);
    }
}
