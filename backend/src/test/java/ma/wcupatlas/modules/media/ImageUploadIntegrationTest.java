package ma.wcupatlas.modules.media;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.UUID;
import javax.imageio.ImageIO;
import ma.wcupatlas.modules.PostgresProperties;
import ma.wcupatlas.modules.TestData;
import ma.wcupatlas.modules.auth.service.JwtService;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.user.entity.Role;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.RoleRepository;
import ma.wcupatlas.modules.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@Import(PostgresProperties.class)
@Transactional
class ImageUploadIntegrationTest {
    @Autowired WebApplicationContext context;
    @Autowired UserRepository users;
    @Autowired RoleRepository roles;
    @Autowired CityRepository cities;
    @Autowired JwtService jwt;
    @Autowired UploadedImageRepository images;
    private MockMvc mvc;
    private final ObjectMapper json = new ObjectMapper();

    @BeforeEach void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(SecurityMockMvcConfigurers.springSecurity()).build();
    }

    @Test void avatarUploadStoresValidImageAndReturnsPublicContent() throws Exception {
        User user = user("USER");
        String auth = "Bearer " + jwt.generateAccessToken(user);
        byte[] image = png();
        MockMultipartFile file = new MockMultipartFile("file", "avatar.png", "image/png", image);
        mvc.perform(multipart("/api/v1/users/me/avatar").file(file)).andExpect(status().isUnauthorized());
        String response = mvc.perform(multipart("/api/v1/users/me/avatar").file(file).header("Authorization", auth))
            .andExpect(status().isOk()).andExpect(jsonPath("$.image").isNotEmpty()).andReturn().getResponse().getContentAsString();
        String url = json.readTree(response).get("image").asText();
        assertThat(users.findById(user.getId()).orElseThrow().getImage()).isEqualTo(url);
        byte[] returned = mvc.perform(get(url)).andExpect(status().isOk()).andExpect(content().contentType("image/png"))
            .andExpect(header().string("X-Content-Type-Options", "nosniff")).andReturn().getResponse().getContentAsByteArray();
        assertThat(returned).isEqualTo(image);
        String replacedResponse = mvc.perform(multipart("/api/v1/users/me/avatar").file(file).header("Authorization", auth))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String replacedUrl = json.readTree(replacedResponse).get("image").asText();
        assertThat(replacedUrl).isNotEqualTo(url);
        mvc.perform(get(url)).andExpect(status().isNotFound());
        mvc.perform(delete("/api/v1/users/me/avatar").header("Authorization", auth))
            .andExpect(status().isOk()).andExpect(jsonPath("$.image").doesNotExist());
        mvc.perform(get(replacedUrl)).andExpect(status().isNotFound());
    }

    @Test void rejectsInvalidImageAndEnforcesAdminForCatalog() throws Exception {
        User user = user("USER"); User admin = user("ADMIN");
        String userAuth = "Bearer " + jwt.generateAccessToken(user);
        String adminAuth = "Bearer " + jwt.generateAccessToken(admin);
        var city = cities.saveAndFlush(TestData.city("Upload city", "upload-" + UUID.randomUUID()));
        MockMultipartFile image = new MockMultipartFile("file", "picture.png", "image/png", png());
        MockMultipartFile bad = new MockMultipartFile("file", "picture.png", "image/png", "not an image".getBytes());
        MockMultipartFile tooLarge = new MockMultipartFile("file", "large.png", "image/png", new byte[5 * 1024 * 1024 + 1]);
        mvc.perform(multipart("/api/v1/users/me/avatar").header("Authorization", userAuth)).andExpect(status().isBadRequest());
        mvc.perform(multipart("/api/v1/users/me/avatar").file(bad).header("Authorization", userAuth)).andExpect(status().isBadRequest());
        mvc.perform(multipart("/api/v1/users/me/avatar").file(tooLarge).header("Authorization", userAuth)).andExpect(status().isBadRequest());
        mvc.perform(multipart("/api/v1/admin/media/cities/{id}", city.getId()).file(image).header("Authorization", userAuth))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.code").value("FORBIDDEN"))
            .andExpect(jsonPath("$.status").value(403));
        String response = mvc.perform(multipart("/api/v1/admin/media/cities/{id}", city.getId()).file(image).header("Authorization", adminAuth))
            .andExpect(status().isOk()).andExpect(jsonPath("$.imageUrl").isNotEmpty()).andReturn().getResponse().getContentAsString();
        String url = json.readTree(response).get("imageUrl").asText();
        mvc.perform(get("/api/v1/cities/{id}", city.getId())).andExpect(status().isOk()).andExpect(jsonPath("$.imageUrl").value(url));
        mvc.perform(get(url)).andExpect(status().isOk()).andExpect(content().contentType("image/png"));
        assertThat(images.count()).isEqualTo(1);
        mvc.perform(delete("/api/v1/admin/media/cities/{id}", city.getId()).header("Authorization", userAuth)).andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/admin/media/cities/{id}", city.getId()).header("Authorization", adminAuth)).andExpect(status().isNoContent());
        mvc.perform(get(url)).andExpect(status().isNotFound());
    }

    private User user(String roleName) {
        Role role = roles.findByName(roleName).orElseGet(() -> roles.saveAndFlush(new Role(roleName)));
        User user = new User(); user.setEmail(UUID.randomUUID() + "@example.test"); user.setDisplayName("Test"); user.setPasswordHash("unused"); user.getRoles().add(role);
        return users.saveAndFlush(user);
    }
    private byte[] png() throws Exception {
        var buffer = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", buffer);
        return buffer.toByteArray();
    }
}
