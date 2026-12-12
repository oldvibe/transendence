package ma.wcupatlas.modules.community;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import ma.wcupatlas.modules.PostgresProperties;
import ma.wcupatlas.modules.auth.security.UserPrincipal;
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
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

@SpringBootTest
@Import(PostgresProperties.class)
@Transactional
class CommunityIntegrationTest {
    @Autowired WebApplicationContext context;
    @Autowired UserRepository users;
    private final ObjectMapper json = new ObjectMapper();
    private MockMvc mvc;

    @BeforeEach void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(SecurityMockMvcConfigurers.springSecurity()).build();
    }

    @Test void channelsAndDiscussionsRequireMembership() throws Exception {
        User alice = user("Alice");
        User bob = user("Bob");
        mvc.perform(get("/api/v1/community/channels")).andExpect(status().isUnauthorized());
        String channelResponse = mvc.perform(post("/api/v1/community/channels")
            .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(alice))).with(csrf())
            .contentType(APPLICATION_JSON).content("{\"name\":\"Fans\"}"))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.joined").value(true)).andReturn().getResponse().getContentAsString();
        String channel = json.readTree(channelResponse).get("id").asText();
        mvc.perform(get("/api/v1/community/channels/{id}/discussions", channel)
            .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(bob))))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/community/channels/{id}/members", channel)
            .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(bob))).with(csrf()))
            .andExpect(status().isNoContent());
        String discussionResponse = mvc.perform(post("/api/v1/community/channels/{id}/discussions", channel)
            .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(alice))).with(csrf())
            .contentType(APPLICATION_JSON).content("{\"title\":\"Match day\",\"body\":\"Hello fans\"}"))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String discussion = json.readTree(discussionResponse).get("id").asText();
        mvc.perform(post("/api/v1/community/discussions/{id}/replies", discussion)
            .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(bob))).with(csrf())
            .contentType(APPLICATION_JSON).content("{\"body\":\"See you there\"}"))
            .andExpect(status().isCreated());
        mvc.perform(get("/api/v1/community/discussions/{id}", discussion)
            .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(alice))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.replies[0].body").value("See you there"));
        mvc.perform(delete("/api/v1/community/channels/{id}/members/me", channel)
            .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(bob))).with(csrf()))
            .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/community/discussions/{id}", discussion)
            .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(bob))))
            .andExpect(status().isForbidden());
    }

    private User user(String name) {
        User user = new User(); user.setEmail(UUID.randomUUID() + "@example.com"); user.setDisplayName(name); user.setPasswordHash("unused");
        return users.saveAndFlush(user);
    }
}
