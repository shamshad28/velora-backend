package com.velora;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import com.velora.auth.PasswordResetToken;
import com.velora.auth.PasswordResetTokenRepository;
import com.velora.file.FileRecord;
import com.velora.file.FileRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * The most important tests in the project: they prove one agency can never touch another agency's data.
 * Uses Testcontainers (Postgres 16) when Docker is available, and falls back to EmbeddedPostgres when Docker is unavailable.
 */
@SpringBootTest
@AutoConfigureMockMvc
class TenantIsolationTest {

    static {
        VeloraApplication.normalizeTimeZone();
    }

    private record TestDatabase(String url, String username, String password) {}

    private static final TestDatabase DB = startDatabase();

    private static TestDatabase startDatabase() {
        TestDatabase docker = startDockerPostgresIfAvailable();
        return docker != null ? docker : startEmbeddedPostgres();
    }

    @SuppressWarnings("resource") // Closed on startup failure or via JVM shutdown hook
    private static TestDatabase startDockerPostgresIfAvailable() {
        PostgreSQLContainer<?> container = null;
        try {
            if (!DockerClientFactory.instance().isDockerAvailable()) {
                return null;
            }
            container = new PostgreSQLContainer<>("postgres:16");
            container.start();
            PostgreSQLContainer<?> started = container;
            Runtime.getRuntime().addShutdownHook(new Thread(started::stop));
            return new TestDatabase(started.getJdbcUrl(), started.getUsername(), started.getPassword());
        } catch (Throwable ignored) {
            if (container != null) {
                try {
                    container.close();
                } catch (Exception closeIgnored) {
                }
            }
            return null;
        }
    }

    @SuppressWarnings("resource") // Closed via JVM shutdown hook
    private static TestDatabase startEmbeddedPostgres() {
        try {
            EmbeddedPostgres pg = EmbeddedPostgres.builder().start();
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try {
                    pg.close();
                } catch (Exception ignored) {
                }
            }));
            return new TestDatabase(pg.getJdbcUrl("postgres", "postgres"), "postgres", "postgres");
        } catch (Exception e) {
            throw new IllegalStateException("Failed to start embedded PostgreSQL for tests", e);
        }
    }

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("velora.storage.local-dir", () -> System.getProperty("java.io.tmpdir") + "/velora-test-uploads");
        r.add("spring.datasource.url", DB::url);
        r.add("spring.datasource.username", DB::username);
        r.add("spring.datasource.password", DB::password);
    }

    @Autowired MockMvc mvc;
    @Autowired FileRepository fileRepository;
    @Autowired PasswordResetTokenRepository resetTokenRepository;
    private final ObjectMapper json = new ObjectMapper();

    @Test
    void otherTenantCannotSeeOrChangeMyProject() throws Exception {
        String tokenA = registerAgency();
        String projectId = createProject(tokenA, "Secret project");
        String tokenB = registerAgency();

        call(get("/api/projects/" + projectId), tokenB, null, 404);
        call(delete("/api/projects/" + projectId), tokenB, null, 404);
        call(get("/api/projects/" + projectId + "/tasks"), tokenB, null, 404);
        call(post("/api/projects/" + projectId + "/tasks"), tokenB, Map.of("title", "hack"), 404);
        call(get("/api/projects/" + projectId + "/comments"), tokenB, null, 404);
        assertEquals(0, ((List<?>) JsonPath.read(call(get("/api/projects"), tokenB, null, 200), "$")).size());
    }

    @Test
    void otherTenantCannotDownloadMyFile() throws Exception {
        String tokenA = registerAgency();
        String projectId = createProject(tokenA, "Files");
        String res = mvc.perform(multipart("/api/projects/" + projectId + "/files")
                        .file(new MockMultipartFile("file", "hello.txt", "text/plain", "hi".getBytes()))
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String fileId = JsonPath.read(res, "$.id");

        call(get("/api/projects/" + projectId + "/files/" + fileId + "/download"), tokenA, null, 200);
        call(get("/api/projects/" + projectId + "/files/" + fileId + "/download"), registerAgency(), null, 404);
    }

    @Test
    void clientOnlySeesProjectsTheyWereInvitedTo() throws Exception {
        String admin = registerAgency();
        String p1 = createProject(admin, "Visible");
        String p2 = createProject(admin, "Hidden");

        String invite = call(post("/api/projects/" + p1 + "/invitations"), admin, Map.of("email", "client@example.com"), 201);
        String inviteToken = ((String) JsonPath.read(invite, "$.inviteLink")).split("token=")[1];
        String client = JsonPath.read(
                call(post("/api/auth/accept-invite"), null,
                        Map.of("token", inviteToken, "name", "Client", "password", "password123"), 200),
                "$.token");

        assertEquals(1, ((List<?>) JsonPath.read(call(get("/api/projects"), client, null, 200), "$")).size());
        call(get("/api/projects/" + p1), client, null, 200);
        call(get("/api/projects/" + p2), client, null, 404);
        call(post("/api/projects"), client, Map.of("title", "nope"), 403);
        call(post("/api/projects/" + p1 + "/tasks"), client, Map.of("title", "nope"), 403);
        call(post("/api/projects/" + p1 + "/comments"), client, Map.of("body", "Looks good"), 201);
    }

    @Test
    void protectedEndpointsNeedLogin() throws Exception {
        call(get("/api/projects"), null, null, 401);
        call(get("/api/users/me"), "not-a-real-token", null, 401);
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        String slug = "agency-" + UUID.randomUUID().toString().substring(0, 8);
        register(slug);
        call(post("/api/auth/login"), null,
                Map.of("tenantSlug", slug, "email", "owner@" + slug + ".test", "password", "wrong-password"), 401);
        call(post("/api/auth/login"), null,
                Map.of("tenantSlug", slug, "email", "owner@" + slug + ".test", "password", "password123"), 200);
    }

    @Test
    void deletingProjectRemovesUploadedFilesFromStorage() throws Exception {
        String token = registerAgency();
        String projectId = createProject(token, "Cleanup");
        String res = mvc.perform(multipart("/api/projects/" + projectId + "/files")
                        .file(new MockMultipartFile("file", "doc.txt", "text/plain", "hello".getBytes()))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String fileId = JsonPath.read(res, "$.id");
        FileRecord record = fileRepository.findById(fileId).orElseThrow();
        Path stored = Path.of(System.getProperty("java.io.tmpdir"), "velora-test-uploads", record.getStorageKey());
        assertTrue(Files.exists(stored));

        call(delete("/api/projects/" + projectId), token, null, 204);
        assertFalse(Files.exists(stored));
    }

    @Test
    void tenantLogoUrlMustBeHttpOrHttps() throws Exception {
        String token = registerAgency();
        call(put("/api/tenant"), token, Map.of("name", "Agency", "logoUrl", "javascript:alert(1)"), 400);
        call(put("/api/tenant"), token, Map.of("name", "Agency", "logoUrl", "https://example.com/logo.png"), 200);
    }

    @Test
    void disallowedFileTypesAreRejected() throws Exception {
        String token = registerAgency();
        String projectId = createProject(token, "Uploads");

        mvc.perform(multipart("/api/projects/" + projectId + "/files")
                        .file(new MockMultipartFile("file", "payload.html", "text/html", "<script>".getBytes()))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());

        mvc.perform(multipart("/api/projects/" + projectId + "/files")
                        .file(new MockMultipartFile("file", "brief.pdf", "application/pdf", "%PDF-1.4".getBytes()))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated());
    }

    @Test
    void passwordResetFlowWorksAndPreventsReuse() throws Exception {
        String slug = "agency-" + UUID.randomUUID().toString().substring(0, 8);
        register(slug);
        String email = "owner@" + slug + ".test";

        call(post("/api/auth/forgot-password"), null, Map.of("tenantSlug", slug, "email", email), 200);
        List<PasswordResetToken> tokens = resetTokenRepository.findAll();
        PasswordResetToken created = tokens.get(tokens.size() - 1);

        call(post("/api/auth/reset-password"), null,
                Map.of("token", created.getToken(), "newPassword", "newpass123"), 200);

        // Old password rejected, new password accepted
        call(post("/api/auth/login"), null,
                Map.of("tenantSlug", slug, "email", email, "password", "password123"), 401);
        call(post("/api/auth/login"), null,
                Map.of("tenantSlug", slug, "email", email, "password", "newpass123"), 200);

        // Reusing token rejected
        call(post("/api/auth/reset-password"), null,
                Map.of("token", created.getToken(), "newPassword", "another123"), 400);
    }

    // ---------- helpers ----------

    private String registerAgency() throws Exception {
        return register("agency-" + UUID.randomUUID().toString().substring(0, 8));
    }

    private String register(String slug) throws Exception {
        String res = call(post("/api/auth/register"), null,
                Map.of("agencyName", slug, "slug", slug, "name", "Owner",
                        "email", "owner@" + slug + ".test", "password", "password123"), 201);
        return JsonPath.read(res, "$.token");
    }

    private String createProject(String token, String title) throws Exception {
        return JsonPath.read(call(post("/api/projects"), token, Map.of("title", title), 201), "$.id");
    }

    private String call(MockHttpServletRequestBuilder req, String token, Object body, int expected) throws Exception {
        if (token != null) {
            req = req.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            req = req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }
        return mvc.perform(req).andExpect(status().is(expected)).andReturn().getResponse().getContentAsString();
    }
}
