package et.edu.aau.hotel.auth.controller;

import et.edu.aau.hotel.auth.dto.AuthResponse;
import et.edu.aau.hotel.auth.dto.UserResponse;
import et.edu.aau.hotel.auth.entity.Role;
import et.edu.aau.hotel.auth.entity.User;
import et.edu.aau.hotel.auth.exception.EmailAlreadyExistsException;
import et.edu.aau.hotel.auth.exception.GlobalExceptionHandler;
import et.edu.aau.hotel.auth.security.CustomUserDetailsService;
import et.edu.aau.hotel.auth.security.JwtAuthenticationFilter;
import et.edu.aau.hotel.auth.security.JwtService;
import et.edu.aau.hotel.auth.security.ProblemDetailSecurityHandlers;
import et.edu.aau.hotel.auth.security.SecurityConfig;
import et.edu.aau.hotel.auth.service.AuthService;
import et.edu.aau.hotel.auth.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = {AuthController.class, UserController.class},
        properties = {
                "spring.cloud.config.enabled=false",
                "spring.cloud.config.fail-fast=false",
                "spring.cloud.config.import-check.enabled=false",
                "spring.config.import=",
                "eureka.client.enabled=false"
        }
)
@Import({
        SecurityConfig.class,
        ProblemDetailSecurityHandlers.class,
        JwtService.class,
        JwtAuthenticationFilter.class,
        GlobalExceptionHandler.class
})
@ActiveProfiles("test")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private CustomUserDetailsService userDetailsService;

    private String tokenFor(UUID id, String email, Role role) {
        User user = new User("Test User", email, "$2a$10$hash", role);
        ReflectionTestUtils.setField(user, "id", id);
        return jwtService.generateToken(user);
    }

    @Test
    void register_returns400ProblemDetailOnInvalidInput() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "",
                                  "email": "not-an-email",
                                  "password": "short"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors.fullName").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void register_returns409ProblemDetailOnDuplicateEmail() throws Exception {
        when(authService.register(any()))
                .thenThrow(new EmailAlreadyExistsException("dup@example.com"));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Duplicate User",
                                  "email": "dup@example.com",
                                  "password": "StrongPassword1!"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Email already registered"));
    }

    @Test
    void register_returns201AndIgnoresAdminRoleInPayload() throws Exception {
        UUID id = UUID.randomUUID();
        UserResponse userResponse = new UserResponse(id, "Guest User", "guest@example.com", Role.USER, Instant.now());
        when(authService.register(any()))
                .thenReturn(AuthResponse.bearer("jwt-token", 3600L, userResponse));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Guest User",
                                  "email": "guest@example.com",
                                  "password": "StrongPassword1!",
                                  "role": "ADMIN"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.role").value("USER"))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());
    }

    @Test
    void me_returns401ProblemDetailWithoutToken() throws Exception {
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Unauthorized"));
    }

    @Test
    void me_returns401ProblemDetailOnMalformedJwt() throws Exception {
        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.jwt.value"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Invalid JWT"));
    }

    @Test
    void listUsers_returns403ForUserRole() throws Exception {
        String userToken = tokenFor(UUID.randomUUID(), "user@example.com", Role.USER);

        mockMvc.perform(get("/api/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userToken))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Access denied"));
    }

    @Test
    void listUsers_returns200ForAdminRole() throws Exception {
        UUID adminId = UUID.randomUUID();
        String adminToken = tokenFor(adminId, "admin@example.com", Role.ADMIN);
        UserResponse admin = new UserResponse(adminId, "Admin User", "admin@example.com", Role.ADMIN, Instant.now());
        when(userService.listUsers(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(admin)));

        mockMvc.perform(get("/api/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].email").value("admin@example.com"))
                .andExpect(jsonPath("$.content[0].passwordHash").doesNotExist());
    }
}
