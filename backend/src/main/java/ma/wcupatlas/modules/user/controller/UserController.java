package ma.wcupatlas.modules.user.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import ma.wcupatlas.modules.auth.security.UserPrincipal;
import ma.wcupatlas.modules.user.dto.ChangeEmailRequest;
import ma.wcupatlas.modules.user.dto.ChangePasswordRequest;
import ma.wcupatlas.modules.user.dto.DeleteUser;
import ma.wcupatlas.modules.user.dto.UserDto;
import ma.wcupatlas.modules.user.dto.UserUpdateRequest;
import ma.wcupatlas.modules.user.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class UserController {

    private final UserService userService;
    private final HttpSessionSecurityContextRepository securityContextRepository =
        new HttpSessionSecurityContextRepository();

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/users/me")
    public UserDto getCurrentUser(@AuthenticationPrincipal UserPrincipal principal) {
        return userService.getCurrentUser(principal.userId());
    }

    @PatchMapping("/users/me")
    public UserDto updateCurrentUser(@AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody UserUpdateRequest request) {
        return userService.updateCurrentUser(principal.userId(), request);
    }

    @PatchMapping("/users/me/email")
    public UserDto changeEmail(@AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody ChangeEmailRequest request) {
        return userService.changeEmail(principal.userId(), request);
    }

    @PatchMapping("/users/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody ChangePasswordRequest request,
        HttpServletRequest servletRequest, HttpServletResponse servletResponse) {
        keepSignedIn(userService.changePassword(principal.userId(), request), servletRequest, servletResponse);
    }

    /**
     * Stores the new identity in this session, so only the user's other sessions are signed out.
     * The session id changes too, so a copy of the old cookie stops working.
     */
    private void keepSignedIn(UserPrincipal principal, HttpServletRequest request, HttpServletResponse response) {
        request.getSession(true);
        request.changeSessionId();
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
            principal, null, principal.getAuthorities()));
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
    }

    @DeleteMapping("/users/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCurrentUser(@AuthenticationPrincipal UserPrincipal principal, @Valid @RequestBody ma.wcupatlas.modules.user.dto.DeleteUser request) {
        userService.deleteCurrentUser(principal.userId(), request);
    }
}
