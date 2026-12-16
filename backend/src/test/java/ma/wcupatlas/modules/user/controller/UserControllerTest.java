package ma.wcupatlas.modules.user.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;
import ma.wcupatlas.modules.auth.security.UserPrincipal;
import ma.wcupatlas.modules.user.dto.UserDto;
import ma.wcupatlas.modules.user.service.UserService;
import ma.wcupatlas.shared.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.web.servlet.MockMvc;
import ma.wcupatlas.modules.user.dto.DeleteUser;

@WebMvcTest(UserController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({GlobalExceptionHandler.class, UserControllerTest.UserDetailsConfig.class, ma.wcupatlas.shared.localization.ApiLanguageResolver.class})
class UserControllerTest {

    private static final UUID USER_ID = UUID.randomUUID();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @Test
    @WithUserDetails("alice@example.com")
    void getMeReturnsCurrentUserDto() throws Exception {
        when(userService.getCurrentUser(USER_ID))
            .thenReturn(new UserDto(USER_ID, "alice@example.com", "Alice", null, false, false, false, false,
                java.util.List.of("USER")));

        mockMvc.perform(get("/api/v1/users/me"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value("alice@example.com"));
    }

    @Test
    @WithUserDetails("alice@example.com")
    void patchMeRejectsDisplayNameThatIsTooLong() throws Exception {
        mockMvc.perform(patch("/api/v1/users/me")
                .contentType(APPLICATION_JSON)
                .content("{\"displayName\":\"" + "a".repeat(121) + "\"}"))
            .andExpect(status().isBadRequest());
    }

    /** Same minimum as registration, counted without the surrounding spaces that are not saved. */
    @Test
    @WithUserDetails("alice@example.com")
    void patchMeRejectsDisplayNameThatIsTooShort() throws Exception {
        for (String displayName : java.util.List.of("ab", " a ", "   ")) {
            mockMvc.perform(patch("/api/v1/users/me")
                    .contentType(APPLICATION_JSON)
                    .content("{\"displayName\":\"" + displayName + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.displayName").exists());
        }
    }

    @Test
    @WithUserDetails("alice@example.com")
    void deleteMeReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/v1/users/me")
                .contentType(APPLICATION_JSON)
                .content("{\"password\":\"password\"}"))
            .andExpect(status().isNoContent());

        verify(userService).deleteCurrentUser(USER_ID, new DeleteUser("password"));
    }

    @Test
    @WithUserDetails("alice@example.com")
    void deleteMeWithNoPasswordDeletesGoogleUser() throws Exception {
        mockMvc.perform(delete("/api/v1/users/me")
                .contentType(APPLICATION_JSON)
                .content("{\"password\":null}"))
            .andExpect(status().isNoContent());

        verify(userService).deleteCurrentUser(USER_ID, new DeleteUser(null));
    }

    @TestConfiguration
    static class UserDetailsConfig {

        @Bean
        UserDetailsService testUserDetailsService() {
            UserPrincipal principal = new UserPrincipal(
                USER_ID,
                "alice@example.com",
                "password",
                List.of(new SimpleGrantedAuthority("ROLE_USER")));
            return username -> principal;
        }
    }
}
