package com.iams.announcement;

import com.iams.announcement.entity.Announcement;
import com.iams.announcement.entity.Role;
import com.iams.announcement.entity.User;
import com.iams.announcement.repository.AnnouncementRepository;
import com.iams.announcement.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class AnnouncementSystemApplicationTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private AnnouncementRepository announcementRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();

        announcementRepository.deleteAll();
        userRepository.findAll().stream()
                .filter(u -> u.getRole() != Role.ADMIN)
                .forEach(userRepository::delete);

        if (!userRepository.existsByEmail("admin@test.local")) {
            userRepository.save(new User(
                    "Test Admin",
                    "admin@test.local",
                    passwordEncoder.encode("AdminPass123!"),
                    Role.ADMIN
            ));
        }
    }

    @Test
    void unauthenticatedRequestsToProtectedEndpointsReturn401() throws Exception {
        mockMvc.perform(get("/api/announcements/active"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/announcements"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/announcements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Test\",\"description\":\"Desc\",\"expiryDate\":\"2030-01-01\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void employeeCanRegisterLoginAndViewOnlyActiveNonExpiredVisibleAnnouncements() throws Exception {
        // 1. Register Employee
        String registerBody = """
                {
                  "fullName": "Jane Employee",
                  "email": "jane@company.com",
                  "password": "Password123"
                }
                """;
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("EMPLOYEE"))
                .andExpect(jsonPath("$.token").isNotEmpty());

        // Duplicate registration returns 409
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isConflict());

        // 2. Login Employee
        String employeeToken = loginAndGetToken("jane@company.com", "Password123");

        // 3. Seed announcements as Admin directly in DB (one active, one hidden, one expired)
        User admin = userRepository.findByEmail("admin@test.local").orElseThrow();

        Announcement active = new Announcement();
        active.setTitle("Active Policy Update");
        active.setDescription("Visible and future expiry");
        active.setExpiryDate(LocalDate.now().plusDays(5));
        active.setVisible(true);
        active.setCreatedBy(admin);
        announcementRepository.save(active);

        Announcement hidden = new Announcement();
        hidden.setTitle("Hidden Draft");
        hidden.setDescription("Future expiry but hidden");
        hidden.setExpiryDate(LocalDate.now().plusDays(5));
        hidden.setVisible(false);
        hidden.setCreatedBy(admin);
        announcementRepository.save(hidden);

        Announcement expired = new Announcement();
        expired.setTitle("Expired Notice");
        expired.setDescription("Past expiry date");
        expired.setExpiryDate(LocalDate.now().minusDays(1));
        expired.setVisible(true);
        expired.setCreatedBy(admin);
        announcementRepository.save(expired);

        // 4. Employee sees ONLY active announcement
        mockMvc.perform(get("/api/announcements/active")
                        .header("Authorization", "Bearer " + employeeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Active Policy Update"))
                .andExpect(jsonPath("$[0].status").value("ACTIVE"));

        // 5. Employee cannot access Admin endpoints (403 Forbidden)
        mockMvc.perform(get("/api/announcements")
                        .header("Authorization", "Bearer " + employeeToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/announcements")
                        .header("Authorization", "Bearer " + employeeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Hack\",\"description\":\"Desc\",\"expiryDate\":\"2030-01-01\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanCreateUpdateToggleVisibilityDeleteAndManageExpiredAnnouncements() throws Exception {
        String adminToken = loginAndGetToken("admin@test.local", "AdminPass123!");

        // Create active announcement
        String createActiveJson = """
                {
                  "title": "Quarterly All-Hands",
                  "description": "Join the town hall on Friday.",
                  "expiryDate": "%s",
                  "visible": true
                }
                """.formatted(LocalDate.now().plusDays(7));

        MvcResult createResult = mockMvc.perform(post("/api/announcements")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createActiveJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Quarterly All-Hands"))
                .andExpect(jsonPath("$.visible").value(true))
                .andExpect(jsonPath("$.expired").value(false))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andReturn();

        Long activeId = extractId(createResult.getResponse().getContentAsString());

        // Create expired announcement - Admin can still see and manage it
        String createExpiredJson = """
                {
                  "title": "Old Holiday Notice",
                  "description": "Already expired notice",
                  "expiryDate": "%s",
                  "visible": true
                }
                """.formatted(LocalDate.now().minusDays(2));

        MvcResult expiredResult = mockMvc.perform(post("/api/announcements")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createExpiredJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.expired").value(true))
                .andExpect(jsonPath("$.status").value("EXPIRED"))
                .andReturn();

        Long expiredId = extractId(expiredResult.getResponse().getContentAsString());

        // Admin sees both announcements
        mockMvc.perform(get("/api/announcements")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        // Toggle visibility to false
        mockMvc.perform(patch("/api/announcements/" + activeId + "/visibility")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"visible\": false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.visible").value(false))
                .andExpect(jsonPath("$.status").value("HIDDEN"));

        // Active listing is now empty (one hidden, one expired)
        mockMvc.perform(get("/api/announcements/active")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Admin updates expired announcement's title & expiry date to reactivate it
        String updateJson = """
                {
                  "title": "Updated Holiday Notice",
                  "description": "Extended deadline",
                  "expiryDate": "%s",
                  "visible": true
                }
                """.formatted(LocalDate.now().plusDays(3));

        mockMvc.perform(put("/api/announcements/" + expiredId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated Holiday Notice"))
                .andExpect(jsonPath("$.expired").value(false))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        // Delete announcement
        mockMvc.perform(delete("/api/announcements/" + activeId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/announcements")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        String loginBody = """
                {
                  "email": "%s",
                  "password": "%s"
                }
                """.formatted(email, password);

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        String json = result.getResponse().getContentAsString();
        String marker = "\"token\":\"";
        int start = json.indexOf(marker) + marker.length();
        int end = json.indexOf("\"", start);
        return json.substring(start, end);
    }

    private Long extractId(String json) {
        String marker = "\"id\":";
        int start = json.indexOf(marker) + marker.length();
        int end = start;
        while (end < json.length() && Character.isDigit(json.charAt(end))) {
            end++;
        }
        return Long.parseLong(json.substring(start, end));
    }
}
