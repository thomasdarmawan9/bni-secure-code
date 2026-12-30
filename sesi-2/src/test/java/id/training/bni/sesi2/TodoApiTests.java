package id.training.bni.sesi2;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.imageio.ImageIO;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = {
    "S2_ALICE_PASSWORD=fixture-alice-only",
    "S2_BOB_PASSWORD=fixture-bob-only",
    "S2_ADMIN_PASSWORD=fixture-admin-only"
})
@AutoConfigureMockMvc
class TodoApiTests {
    private static final Map<String, String> FIXTURES = Map.of(
        "alice", "fixture-alice-only", "bob", "fixture-bob-only", "admin", "fixture-admin-only"
    );

    @TempDir
    static Path uploads;

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    @Autowired
    JwtEncoder testIssuer;

    @Autowired
    JdbcClient jdbc;

    @DynamicPropertySource
    static void uploadDirectory(DynamicPropertyRegistry registry) {
        registry.add("lab.upload-directory", () -> uploads.toString());
    }

    @Test
    void loginReturnsTokensWithoutCookiesAndStoresAHash() throws Exception {
        JsonNode response = login("alice");
        assertThat(response.path("accessToken").asText()).isNotBlank();
        assertThat(response.path("refreshToken").asText()).hasSize(43);
        assertThat(response.path("expiresIn").asInt()).isEqualTo(600);

        String stored = jdbc.sql("SELECT password_hash FROM users WHERE username = :name")
            .param("name", "alice").query(String.class).single();
        assertThat(stored).startsWith("{bcrypt}").doesNotContain(FIXTURES.get("alice"));
    }

    @Test
    void loginRejectsInvalidInputAndUsesGenericAuthErrors() throws Exception {
        loginRequest("alice", "").andExpect(status().isBadRequest());
        mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":123,\"password\":\"fixture-wrong\"}"))
            .andExpect(status().isBadRequest());
        loginRequest("alice", "fixture-wrong")
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.detail").value("Kredensial tidak valid."))
            .andExpect(content().string(not(containsString("fixture-wrong"))));
        loginRequest("unknown", "fixture-wrong")
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.detail").value("Kredensial tidak valid."));
    }

    @Test
    void refreshRotatesAndRejectsThePreviouslyUsedToken() throws Exception {
        String first = login("alice").path("refreshToken").asText();
        String second = response(refresh(first).andExpect(status().isOk())).path("refreshToken").asText();
        assertThat(second).isNotEqualTo(first);
        refresh(first).andExpect(status().isUnauthorized());
        refresh(second).andExpect(status().isOk());
    }

    @Test
    void resourceServerRequiresAnUnexpiredTokenWithTheCorrectAudience() throws Exception {
        mvc.perform(get("/todos")).andExpect(status().isUnauthorized());
        Instant now = Instant.now();
        String expired = encode("bni-todo-api", now.minusSeconds(240), now.minusSeconds(120));
        String wrongAudience = encode("different-service", now, now.plusSeconds(300));
        mvc.perform(get("/todos").header(HttpHeaders.AUTHORIZATION, bearer(expired)))
            .andExpect(status().isUnauthorized());
        mvc.perform(get("/todos").header(HttpHeaders.AUTHORIZATION, bearer(wrongAudience)))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void listsAreScopedToTheOwnerOrAdministrator() throws Exception {
        String alice = access("alice");
        String bob = access("bob");
        String admin = access("admin");
        long aliceTodo = create(alice, "Prepare Alice report");
        long bobTodo = create(bob, "Prepare Bob report");

        mvc.perform(get("/todos").header(HttpHeaders.AUTHORIZATION, bearer(alice)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].id", hasItem((int) aliceTodo)))
            .andExpect(jsonPath("$[*].id", not(hasItem((int) bobTodo))));
        mvc.perform(get("/todos").header(HttpHeaders.AUTHORIZATION, bearer(admin)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].id", hasItem((int) aliceTodo)))
            .andExpect(jsonPath("$[*].id", hasItem((int) bobTodo)));
    }

    @Test
    void writeAccessRequiresCustomerRoleAndOwnership() throws Exception {
        String alice = access("alice");
        String bob = access("bob");
        String admin = access("admin");
        long todo = create(alice, "Original task");

        postTodo(admin, "{\"activity\":\"Admin task\",\"startDate\":\"2030-01-01\"}")
            .andExpect(status().isForbidden());
        mvc.perform(put("/todos/{id}", todo).header(HttpHeaders.AUTHORIZATION, bearer(bob))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"activity\":\"Updated\",\"startDate\":\"2030-01-01\"}"))
            .andExpect(status().isNotFound());
        mvc.perform(delete("/todos/{id}", todo).header(HttpHeaders.AUTHORIZATION, bearer(bob)))
            .andExpect(status().isNotFound());
        mvc.perform(delete("/todos/{id}", todo).header(HttpHeaders.AUTHORIZATION, bearer(admin)))
            .andExpect(status().isForbidden());
        mvc.perform(put("/todos/{id}", todo).header(HttpHeaders.AUTHORIZATION, bearer(alice))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"activity\":\"Updated\",\"startDate\":\"2030-01-01\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.activity").value("Updated"));
        mvc.perform(delete("/todos/{id}", todo).header(HttpHeaders.AUTHORIZATION, bearer(alice)))
            .andExpect(status().isNoContent());
        mvc.perform(delete("/todos/{id}", todo).header(HttpHeaders.AUTHORIZATION, bearer(alice)))
            .andExpect(status().isNotFound());
    }

    @Test
    void rejectsInvalidDatesActivityAndUnknownFields() throws Exception {
        String alice = access("alice");
        postTodo(alice, "{\"activity\":\"Meeting\",\"startDate\":\"2030-01-05\",\"endDate\":\"2030-01-02\"}")
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value("Input tidak valid."));
        postTodo(alice, "{\"activity\":\"Meeting #1\",\"startDate\":\"2030-01-01\"}")
            .andExpect(status().isBadRequest());
        postTodo(alice, "{\"activity\":true,\"startDate\":\"2030-01-01\"}")
            .andExpect(status().isBadRequest());
        postTodo(alice, "{\"activity\":\"Meeting\",\"startDate\":\"2030-01-01\",\"userId\":2}")
            .andExpect(status().isBadRequest()).andExpect(content().string(not(containsString("UnrecognizedProperty"))));
    }

    @Test
    void uploadReencodesRealPngWithAServerGeneratedName() throws Exception {
        var buffer = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", buffer);
        var file = new MockMultipartFile("file", "training-image.png", "image/png", buffer.toByteArray());
        var result = mvc.perform(multipart("/uploads").file(file).header(HttpHeaders.AUTHORIZATION, bearer(access("alice"))))
            .andExpect(status().isCreated());
        UUID id = UUID.fromString(response(result).path("id").asText());
        Path stored = uploads.resolve(id + ".png");
        assertThat(Files.isRegularFile(stored)).isTrue();
        assertThat(ImageIO.read(stored.toFile()).getWidth()).isEqualTo(2);
        assertThat(uploads.resolve("training-image.png")).doesNotExist();
    }

    @Test
    void uploadRejectsNonPngContentAndOversizedDimensions() throws Exception {
        String alice = access("alice");
        var mislabeled = new MockMultipartFile("file", "training-image.png", "image/png", "text file".getBytes());
        mvc.perform(multipart("/uploads").file(mislabeled).header(HttpHeaders.AUTHORIZATION, bearer(alice)))
            .andExpect(status().isBadRequest());

        var buffer = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(1025, 1, BufferedImage.TYPE_INT_RGB), "png", buffer);
        var oversized = new MockMultipartFile("file", "wide.png", "image/png", buffer.toByteArray());
        mvc.perform(multipart("/uploads").file(oversized).header(HttpHeaders.AUTHORIZATION, bearer(alice)))
            .andExpect(status().isBadRequest());
    }

    private JsonNode login(String username) throws Exception {
        return response(loginRequest(username, FIXTURES.get(username))
            .andExpect(status().isOk()).andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE))
            .andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString("no-store"))));
    }

    private ResultActions loginRequest(String username, String password) throws Exception {
        return mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsBytes(Map.of("username", username, "password", password))));
    }

    private ResultActions refresh(String token) throws Exception {
        return mvc.perform(post("/refresh-token").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsBytes(Map.of("refreshToken", token))));
    }

    private String access(String username) throws Exception {
        return login(username).path("accessToken").asText();
    }

    private long create(String token, String activity) throws Exception {
        String body = json.writeValueAsString(Map.of("activity", activity, "startDate", "2030-01-01"));
        return response(postTodo(token, body).andExpect(status().isCreated())).path("id").asLong();
    }

    private ResultActions postTodo(String token, String body) throws Exception {
        return mvc.perform(post("/todos").header(HttpHeaders.AUTHORIZATION, bearer(token))
            .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private JsonNode response(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsByteArray());
    }

    private String encode(String audience, Instant issued, Instant expires) {
        var claims = JwtClaimsSet.builder().issuer("urn:bni:secure-coding:lab")
            .audience(List.of(audience)).subject("1").issuedAt(issued).expiresAt(expires)
            .claim("roles", List.of("CUSTOMER")).build();
        return testIssuer.encode(JwtEncoderParameters.from(claims)).getTokenValue();
    }

    private static String bearer(String accessToken) {
        return "Bearer " + accessToken;
    }
}
