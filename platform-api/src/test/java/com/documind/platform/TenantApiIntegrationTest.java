package com.documind.platform;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Integration tests: full application against a real PostgreSQL container. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class TenantApiIntegrationTest {

    @Autowired MockMvc mockMvc;

    private ResultActions register(String email, String password) throws Exception {
        String body = """
                {"tenantName":"Acme","adminEmail":"%s","adminPassword":"%s"}
                """.formatted(email, password);
        return mockMvc.perform(post("/api/v1/tenants")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    @Test
    void registersTenant() throws Exception {
        register("first@acme.com", "a-long-password")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tenantId").isNotEmpty())
                .andExpect(jsonPath("$.adminUserId").isNotEmpty());
    }

    @Test
    void rejectsDuplicateEmailIgnoringCase() throws Exception {
        register("dup@acme.com", "a-long-password").andExpect(status().isCreated());
        register("DUP@acme.com", "a-long-password").andExpect(status().isConflict());
    }

    @Test
    void rejectsShortPassword() throws Exception {
        register("short@acme.com", "short").andExpect(status().isBadRequest());
    }
}
