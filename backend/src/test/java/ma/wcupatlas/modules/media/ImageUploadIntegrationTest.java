package ma.wcupatlas.modules.media;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.UUID;
import javax.imageio.ImageIO;
import ma.wcupatlas.modules.PostgresProperties;
import ma.wcupatlas.modules.auth.security.UserPrincipal;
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
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

@SpringBootTest
@Import(PostgresProperties.class)
@Transactional
class ImageUploadIntegrationTest {
    @Autowired WebApplicationContext context;
    @Autowired UserRepository users;
    @Autowired RoleRepository roles;
    @Autowired UploadedImageRepository images;
    private MockMvc mvc;
    private final ObjectMapper json = new ObjectMapper();

    @BeforeEach void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(SecurityMockMvcConfigurers.springSecurity()).build();
    }

    @Test void avatarUploadStoresValidImageAndReturnsPublicContent() throws Exception {
        User user = user("USER");
        byte[] image = png();
        MockMultipartFile file = new MockMultipartFile("file", "avatar.png", "image/png", image);
        mvc.perform(multipart("/api/v1/users/me/avatar").file(file).with(csrf())).andExpect(status().isUnauthorized());
        String response = mvc.perform(multipart("/api/v1/users/me/avatar").file(file)
            .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(user))).with(csrf()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.image").isNotEmpty()).andReturn().getResponse().getContentAsString();
        String url = json.readTree(response).get("image").asText();
        assertThat(users.findById(user.getId()).orElseThrow().getImage()).isEqualTo(url);
        byte[] returned = mvc.perform(get(url)).andExpect(status().isOk()).andExpect(content().contentType("image/png"))
            .andExpect(header().string("X-Content-Type-Options", "nosniff")).andReturn().getResponse().getContentAsByteArray();
        assertThat(returned).isEqualTo(image);
        String replacedResponse = mvc.perform(multipart("/api/v1/users/me/avatar").file(file)
            .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(user))).with(csrf()))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String replacedUrl = json.readTree(replacedResponse).get("image").asText();
        assertThat(replacedUrl).isNotEqualTo(url);
        mvc.perform(get(url)).andExpect(status().isNotFound());
        mvc.perform(delete("/api/v1/users/me/avatar")
            .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(user))).with(csrf()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.image").doesNotExist());
        mvc.perform(get(replacedUrl)).andExpect(status().isNotFound());
    }

    @Test void profileUpdateCannotPointThePhotoAtAnotherSite() throws Exception {
        User user = user("USER");
        mvc.perform(patch("/api/v1/users/me").contentType("application/json")
            .content("{\"displayName\":\"Fan\",\"image\":\"https://tracker.example/pixel.png\"}")
            .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(user))).with(csrf()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.displayName").value("Fan"));
        assertThat(users.findById(user.getId()).orElseThrow().getImage()).isNull();
    }

    @Test void rejectsInvalidFilesAndKeepsLegacyCatalogImagesReadable() throws Exception {
        User user = user("USER");
        MockMultipartFile bad = new MockMultipartFile("file", "picture.png", "image/png", "not an image".getBytes());
        MockMultipartFile tooLarge = new MockMultipartFile("file", "large.png", "image/png", new byte[5 * 1024 * 1024 + 1]);
        mvc.perform(multipart("/api/v1/users/me/avatar")
            .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(user))).with(csrf()))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.code").value("MISSING_FIELDS"));
        mvc.perform(multipart("/api/v1/users/me/avatar").file(bad)
            .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(user))).with(csrf()))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.code").value("UNSUPPORTED_IMAGE_FORMAT"));
        mvc.perform(multipart("/api/v1/users/me/avatar").file(tooLarge)
            .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(user))).with(csrf()))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.code").value("IMAGE_TOO_LARGE"));
        UUID legacyId = UUID.randomUUID();
        images.saveAndFlush(new UploadedImage(legacyId, "image/png", png(), "cities", UUID.randomUUID()));
        mvc.perform(get("/api/v1/media/uploads/{id}", legacyId)).andExpect(status().isOk());
        mvc.perform(multipart("/api/v1/admin/media/cities/{id}", UUID.randomUUID()).file(bad)
            .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(user))).with(csrf()))
            .andExpect(status().isForbidden());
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
