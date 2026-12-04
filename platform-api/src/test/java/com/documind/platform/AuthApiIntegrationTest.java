package com.documind.platform;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Integration tests for login, roles and tenant isolation. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AuthApiIntegrationTest {

    private static final String PASSWORD = "a-long-password";

    @Autowired MockMvc mockMvc;

    @Test
    void rejectsWrongPassword() throws Exception {
        String admin = registerTenant();
        login(admin, "wrong-password").andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsMissingOrInvalidToken() throws Exception {
        mockMvc.perform(get("/api/v1/users")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/users").header(HttpHeaders.AUTHORIZATION, "Bearer not-a-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void memberCannotManageUsers() throws Exception {
        String adminToken = token(registerTenant());
        String member = uniqueEmail();
        createUser(adminToken, member).andExpect(status().isCreated());

        createUser(token(member), uniqueEmail()).andExpect(status().isForbidden());
    }

    @Test
    void adminSeesOnlyOwnTenant() throws Exception {
        String firstAdmin = registerTenant();
        registerTenant(); // a second tenant whose users must stay invisible

        mockMvc.perform(get("/api/v1/users").header(HttpHeaders.AUTHORIZATION, "Bearer " + token(firstAdmin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].email", contains(firstAdmin)));
    }

    private static String uniqueEmail() {
        return UUID.randomUUID() + "@example.com";
    }

    /** Registers a new tenant and returns the administrator's email. */
    private String registerTenant() throws Exception {
        String email = uniqueEmail();
        postJson("/api/v1/tenants", """
                {"tenantName":"Acme","adminEmail":"%s","adminPassword":"%s"}
                """.formatted(email, PASSWORD)).andExpect(status().isCreated());
        return email;
    }

    private ResultActions login(String email, String password) throws Exception {
        return postJson("/api/v1/auth/login", """
                {"email":"%s","password":"%s"}
                """.formatted(email, password));
    }

    private String token(String email) throws Exception {
        String body = login(email, PASSWORD).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }

    private ResultActions createUser(String token, String email) throws Exception {
        return mockMvc.perform(post("/api/v1/users")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s","role":"MEMBER"}
                        """.formatted(email, PASSWORD)));
    }

    private ResultActions postJson(String url, String body) throws Exception {
        return mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
