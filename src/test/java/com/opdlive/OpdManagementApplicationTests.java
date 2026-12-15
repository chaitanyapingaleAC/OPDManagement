package com.opdlive;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.opdlive.entity.ClinicService;
import com.opdlive.repository.ClinicServiceRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OpdManagementApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ClinicServiceRepository serviceRepository;

    @Test
    void contextLoads() {
    }

    @Test
    void publicPagesRenderWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/")).andExpect(status().isOk()).andExpect(content().string(containsString("OPD Live")));
        mockMvc.perform(get("/services")).andExpect(status().isOk());
        mockMvc.perform(get("/login")).andExpect(status().isOk()).andExpect(content().string(containsString("Sign In")));
        mockMvc.perform(get("/register")).andExpect(status().isOk()).andExpect(content().string(containsString("Patient Registration")));
        mockMvc.perform(get("/access-denied")).andExpect(status().isOk());
    }

    @Test
    void adminSeededLoginRedirectsToAdminDashboard() throws Exception {
        mockMvc.perform(formLogin("/login")
                        .userParameter("email")
                        .user("admin@opdlive.com")
                        .password("Admin@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/dashboard"));
    }

    @Test
    void patientRegistrationLoginBookingAndHistoryFlowWorks() throws Exception {
        ClinicService activeService = createTempActiveService("Test General OPD");

        String uniqueEmail = "patient." + System.nanoTime() + "@example.com";
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("name", "Test Patient")
                        .param("email", uniqueEmail)
                        .param("mobile", "9876543210")
                        .param("password", "Secret@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        mockMvc.perform(formLogin("/login")
                        .userParameter("email")
                        .user(uniqueEmail)
                        .password("Secret@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/patient/dashboard"));

        mockMvc.perform(get("/patient/dashboard").with(user(uniqueEmail).roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Test Patient")));

        mockMvc.perform(get("/patient/services").with(user(uniqueEmail).roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Test General OPD")));

        mockMvc.perform(get("/patient/book").with(user(uniqueEmail).roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Book OPD Token")));

        MvcResult bookResult = mockMvc.perform(post("/patient/book")
                        .with(csrf())
                        .with(user(uniqueEmail).roles("USER"))
                        .param("serviceId", String.valueOf(activeService.getId()))
                        .param("visitDate", LocalDate.now().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/patient/booking-confirmation/*"))
                .andReturn();

        String confirmationUrl = bookResult.getResponse().getRedirectedUrl();
        mockMvc.perform(get(confirmationUrl).with(user(uniqueEmail).roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("OPD Live Token Slip")));

        mockMvc.perform(get("/patient/history").with(user(uniqueEmail).roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Test General OPD")));

        mockMvc.perform(get("/patient/dashboard").with(user(uniqueEmail).roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Expected Waiting Time:")));
    }

    @Test
    void adminPagesAndQueueManagementWork() throws Exception {
        ClinicService activeService = createTempActiveService("Test Ortho OPD");

        mockMvc.perform(get("/admin/dashboard").with(user("admin@opdlive.com").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Admin Dashboard")));

        mockMvc.perform(get("/admin/services").with(user("admin@opdlive.com").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Test Ortho OPD")));

        mockMvc.perform(get("/admin/services/add").with(user("admin@opdlive.com").roles("ADMIN")))
                .andExpect(status().isOk());

        mockMvc.perform(get("/admin/services/edit/" + activeService.getId()).with(user("admin@opdlive.com").roles("ADMIN")))
                .andExpect(status().isOk());

        mockMvc.perform(get("/admin/queue").with(user("admin@opdlive.com").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("OPD Queue Management")));

        mockMvc.perform(get("/admin/tokens").with(user("admin@opdlive.com").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("All OPD Tokens")));
    }

    @Test
    void jwtRestApisWorkEndToEnd() throws Exception {
        ClinicService activeService = createTempActiveService("Test Dental OPD");
        String patientEmail = "api.patient." + System.nanoTime() + "@example.com";

        String registerPayload = """
                {
                  "name": "API Patient",
                  "email": "%s",
                  "password": "Password@123",
                  "mobile": "9123456789"
                }
                """.formatted(patientEmail);

        MvcResult regRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.role").value("USER"))
                .andReturn();

        String patientJwt = objectMapper.readTree(regRes.getResponse().getContentAsString()).get("token").asText();

        // Unauthenticated token booking fails with 401
        mockMvc.perform(get("/api/tokens/my"))
                .andExpect(status().isUnauthorized());

        // Public services REST endpoint works
        mockMvc.perform(get("/api/services"))
                .andExpect(status().isOk());

        // Patient books token via JWT
        String bookPayload = """
                {
                  "serviceId": %d,
                  "visitDate": "%s"
                }
                """.formatted(activeService.getId(), LocalDate.now());

        MvcResult bookRes = mockMvc.perform(post("/api/tokens")
                        .header("Authorization", "Bearer " + patientJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tokenNumber").value(1))
                .andExpect(jsonPath("$.status").value("WAITING"))
                .andReturn();

        long tokenId = objectMapper.readTree(bookRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/tokens/my")
                        .header("Authorization", "Bearer " + patientJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(tokenId));

        // Patient cannot access admin endpoint
        mockMvc.perform(get("/api/tokens")
                        .header("Authorization", "Bearer " + patientJwt))
                .andExpect(status().isForbidden());

        // Admin logs in via JWT
        String adminLoginPayload = """
                {
                  "email": "admin@opdlive.com",
                  "password": "Admin@123"
                }
                """;
        MvcResult adminLoginRes = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(adminLoginPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andReturn();

        JsonNode adminJson = objectMapper.readTree(adminLoginRes.getResponse().getContentAsString());
        String adminJwt = adminJson.get("token").asText();

        // Admin calls next patient and completes token
        mockMvc.perform(put("/api/tokens/call-next")
                        .param("serviceId", String.valueOf(activeService.getId()))
                        .header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CALLED"));

        mockMvc.perform(put("/api/tokens/" + tokenId + "/status")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        mockMvc.perform(delete("/api/tokens/" + tokenId)
                        .header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isNoContent());
    }

    private ClinicService createTempActiveService(String name) {
        ClinicService svc = new ClinicService();
        svc.setServiceName(name + " " + System.nanoTime());
        svc.setDescription("Temporary test service");
        svc.setActive(true);
        return serviceRepository.save(svc);
    }
}
