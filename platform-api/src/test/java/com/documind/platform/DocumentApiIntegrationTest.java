package com.documind.platform;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Integration tests for document upload and access control. */
@SpringBootTest(properties = "documind.storage.dir=target/test-storage")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class DocumentApiIntegrationTest {

    private static final String PASSWORD = "a-long-password";

    @Autowired MockMvc mockMvc;

    private record Member(String id, String token) {
    }

    @Test
    void ownerCanUploadAndRead() throws Exception {
        Member owner = createMember(newTenantAdmin());
        String id = uploadedId(owner.token(), "RESTRICTED");

        perform(get("/api/v1/documents/" + id), owner.token())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UPLOADED"));
    }

    @Test
    void restrictedDocumentIsHiddenUntilGranted() throws Exception {
        String admin = newTenantAdmin();
        Member owner = createMember(admin);
        Member other = createMember(admin);
        String id = uploadedId(owner.token(), "RESTRICTED");

        perform(get("/api/v1/documents/" + id), other.token()).andExpect(status().isNotFound());
        perform(get("/api/v1/documents"), other.token()).andExpect(jsonPath("$.totalElements").value(0));

        grant(owner.token(), id, other.id()).andExpect(status().isOk());

        perform(get("/api/v1/documents/" + id), other.token()).andExpect(status().isOk());
        perform(get("/api/v1/documents"), other.token()).andExpect(jsonPath("$.totalElements").value(1));
        // Read access does not include the right to delete
        perform(delete("/api/v1/documents/" + id), other.token()).andExpect(status().isForbidden());
    }

    @Test
    void tenantWideDocumentIsReadableByColleagues() throws Exception {
        String admin = newTenantAdmin();
        String id = uploadedId(admin, "TENANT");

        perform(get("/api/v1/documents/" + id), createMember(admin).token()).andExpect(status().isOk());
    }

    @Test
    void otherTenantCannotSeeDocument() throws Exception {
        String id = uploadedId(newTenantAdmin(), "TENANT");
        String outsider = newTenantAdmin();

        perform(get("/api/v1/documents/" + id), outsider).andExpect(status().isNotFound());
        perform(delete("/api/v1/documents/" + id), outsider).andExpect(status().isNotFound());
        perform(get("/api/v1/documents"), outsider).andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void cannotGrantAccessToUserOfAnotherTenant() throws Exception {
        String admin = newTenantAdmin();
        String id = uploadedId(admin, "RESTRICTED");
        Member outsider = createMember(newTenantAdmin());

        grant(admin, id, outsider.id()).andExpect(status().isBadRequest());
    }

    @Test
    void ownerCanDelete() throws Exception {
        Member owner = createMember(newTenantAdmin());
        String id = uploadedId(owner.token(), "RESTRICTED");

        perform(delete("/api/v1/documents/" + id), owner.token()).andExpect(status().isNoContent());
        perform(get("/api/v1/documents/" + id), owner.token()).andExpect(status().isNotFound());
    }

    @Test
    void rejectsUnsupportedFileType() throws Exception {
        upload(newTenantAdmin(), "virus.exe", "RESTRICTED").andExpect(status().isBadRequest());
    }

    private ResultActions perform(MockHttpServletRequestBuilder request, String token) throws Exception {
        return mockMvc.perform(request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
    }

    private ResultActions upload(String token, String filename, String visibility) throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", filename, "text/plain", "hello".getBytes());
        return mockMvc.perform(multipart("/api/v1/documents")
                .file(file)
                .param("visibility", visibility)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
    }

    private String uploadedId(String token, String visibility) throws Exception {
        String body = upload(token, "notes.txt", visibility).andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private ResultActions grant(String token, String documentId, String userId) throws Exception {
        return perform(put("/api/v1/documents/" + documentId + "/access")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"visibility":"RESTRICTED","userIds":["%s"]}
                        """.formatted(userId)), token);
    }

    private ResultActions postJson(String url, String body) throws Exception {
        return mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private String login(String email) throws Exception {
        String body = postJson("/api/v1/auth/login", """
                {"email":"%s","password":"%s"}
                """.formatted(email, PASSWORD))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }

    /** Registers a tenant and returns its administrator's token. */
    private String newTenantAdmin() throws Exception {
        String email = UUID.randomUUID() + "@example.com";
        postJson("/api/v1/tenants", """
                {"tenantName":"Acme","adminEmail":"%s","adminPassword":"%s"}
                """.formatted(email, PASSWORD)).andExpect(status().isCreated());
        return login(email);
    }

    private Member createMember(String adminToken) throws Exception {
        String email = UUID.randomUUID() + "@example.com";
        String body = perform(post("/api/v1/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s","role":"MEMBER"}
                        """.formatted(email, PASSWORD)), adminToken)
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return new Member(JsonPath.read(body, "$.id"), login(email));
    }
}
