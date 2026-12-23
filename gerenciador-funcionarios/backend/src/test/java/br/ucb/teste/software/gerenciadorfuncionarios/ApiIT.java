package br.ucb.teste.software.gerenciadorfuncionarios;

import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ApiIT {
    private static final String SETUP = UUID.randomUUID().toString();
    private static final String EMPLOYEES = "/api/funcionarios";
    private static final String SECRET = UUID.randomUUID().toString();
    private static final String ROOT = "root-" + UUID.randomUUID().toString().substring(0, 10);
    private static final String ADMIN = "admin-" + UUID.randomUUID().toString().substring(0, 10);
    private final JsonMapper json = JsonMapper.builder().build();
    private final HttpClient root = client();
    private final HttpClient admin = client();
    private final String prefix = "00" + System.currentTimeMillis();
    @LocalServerPort int port;
    @Autowired JdbcTemplate db;

    @DynamicPropertySource
    static void isolated(DynamicPropertyRegistry settings) {
        String password = System.getenv("TEST_DB_PASSWORD");
        if (password == null || password.isBlank()) {
            throw new IllegalStateException("Set TEST_DB_PASSWORD for the isolated staff_test database");
        }
        int port = Integer.parseInt(System.getenv().getOrDefault("TEST_DB_PORT", "3306"));
        String key = Base64.getEncoder().encodeToString(Jwts.SIG.HS256.key().build().getEncoded());
        settings.add("spring.datasource.url", () -> "jdbc:mysql://127.0.0.1:" + port + "/staff_test");
        settings.add("spring.datasource.username", () -> "staff_test");
        settings.add("spring.datasource.password", () -> password);
        settings.add("app.bootstrap-key", () -> SETUP);
        settings.add("app.jwt-secret", () -> key);
    }

    @BeforeAll
    void accounts() throws Exception {
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM _user", Integer.class), "Use an empty staff_test database");
        call(root, "POST", "/auth/register", credentials(ROOT), 403);
        var first = send(root, "POST", "/auth/register", credentials(ROOT), SETUP, true);
        assertEquals(201, first.statusCode());
        assertEquals("ROLE_ADMIN_ROOT", json.readTree(first.body()).get("role").asString());
        var login = send(root, "POST", "/auth/login", credentials(ROOT), null, true);
        assertEquals(200, login.statusCode());
        assertFalse(login.body().contains("token"));
        assertTrue(login.headers().allValues("Set-Cookie").stream()
                .anyMatch(v -> v.startsWith("staff_session=") && v.contains("HttpOnly") && v.contains("SameSite=Strict")));
        assertEquals("ROLE_ADMIN", call(root, "POST", "/auth/register", credentials(ADMIN), 201).get("role").asString());
        call(admin, "POST", "/auth/login", credentials(ADMIN), 200);
    }

    @AfterAll
    void removeOnlyThisRunsFixtures() {
        db.update("DELETE FROM funcionario WHERE matricula IN (?, ?, ?)", prefix + "1", prefix + "2", prefix + "3");
        db.update("DELETE FROM _user WHERE username IN (?, ?)", ROOT, ADMIN);
    }

    @Test
    void authBoundaries() throws Exception {
        var guest = client();
        call(guest, "GET", EMPLOYEES, null, 401);
        call(guest, "POST", "/auth/login", credentials(ROOT).replace(SECRET, UUID.randomUUID().toString()), 401);
        assertEquals(403, send(guest, "POST", "/auth/login", credentials(ROOT), null, false).statusCode());
        assertEquals(403, send(guest, "POST", "/auth/register", credentials("newuser"), SETUP, true).statusCode());
        call(admin, "POST", "/auth/register", credentials("newuser"), 403);
        call(root, "POST", "/auth/register", credentials(ADMIN), 409);
        assertEquals(2, db.queryForObject("SELECT COUNT(*) FROM _user", Integer.class));
        assertTrue(db.queryForObject("SELECT password FROM _user WHERE username=?", String.class, ADMIN).startsWith("$2"));
    }

    @Test
    void logoutClearsBrowserSession() throws Exception {
        var session = client();
        call(session, "POST", "/auth/login", credentials(ADMIN), 200);
        assertEquals(ADMIN, call(session, "GET", "/auth/me", null, 200).get("username").asString());
        call(session, "POST", "/auth/logout", "", 204);
        call(session, "GET", EMPLOYEES, null, 401);
    }

    @Test
    void createEditDeactivateAndRejectStaleUpdate() throws Exception {
        String number = prefix + "1";
        String body = employee(number);
        var saved = call(admin, "POST", EMPLOYEES, body, 201);
        String url = EMPLOYEES + "/" + saved.get("id").asLong();
        assertEquals(number, saved.get("matricula").asString());
        assertTrue(saved.get("ativo").asBoolean());
        call(admin, "POST", EMPLOYEES, body, 409);
        String changed = body.replace("Analista", "Diretora").replace("}", ",\"version\":0}");
        var edited = call(admin, "PUT", url, changed, 200);
        assertEquals(1, edited.get("version").asLong());
        call(admin, "PUT", url, changed.replace(":0}", ":1}").replace("true", "false"), 200);
        call(admin, "PUT", url, changed, 409);
        var actual = call(root, "GET", url, null, 200);
        assertEquals("Diretora", actual.get("cargo").asString());
        assertFalse(actual.get("ativo").asBoolean());
        assertEquals(2, actual.get("version").asLong());
        assertEquals(1, db.queryForObject("SELECT COUNT(*) FROM funcionario WHERE matricula=? AND ativo=0 AND cargo='Diretora'",
                Integer.class, number));
    }

    @Test
    void refusesObsoleteOrIncompleteContract() throws Exception {
        String number = prefix + "2";
        String body = employee(number);
        call(admin, "POST", EMPLOYEES, body.replace("ativo", "setAtivo"), 400);
        call(admin, "POST", EMPLOYEES, body.replace("true", "null"), 400);
        call(admin, "POST", EMPLOYEES, body.replace(number, "12-A"), 400);
        call(admin, "POST", EMPLOYEES, body.replace("\"" + number + "\"", "123"), 400);
        call(admin, "POST", EMPLOYEES, body.replace("Analista", "  "), 400);
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM funcionario WHERE matricula=?", Integer.class, number));
    }

    @Test
    void onlyRootCanPermanentlyDelete() throws Exception {
        String body = employee(prefix + "3");
        var id = call(root, "POST", EMPLOYEES, body, 201).get("id").asLong();
        String path = EMPLOYEES + "/" + id;
        call(admin, "DELETE", path, "", 403);
        call(admin, "PUT", path, body.replace(prefix, "9").replace("}", ",\"version\":0}"), 400);
        assertEquals(prefix + "3", call(root, "GET", path, null, 200).get("matricula").asString());
        call(root, "DELETE", path, "", 204);
        call(root, "GET", path, null, 404);
    }

    @Test
    void publishesApiForActualRoutes() throws Exception {
        var spec = call(client(), "GET", "/v3/api-docs", null, 200);
        assertTrue(spec.get("openapi").asString().startsWith("3.1"));
        assertTrue(spec.get("paths").get("/auth/logout").get("post").get("responses").has("204"));
        assertTrue(spec.get("paths").get(EMPLOYEES).get("post").get("responses").has("409"));
        assertTrue(spec.get("paths").get(EMPLOYEES + "/{id}").has("put"));
        assertTrue(spec.at("/components/schemas/FuncionarioResponseDTO/properties").has("ativo"));
    }

    private static HttpClient client() {
        return HttpClient.newBuilder().cookieHandler(new CookieManager()).build();
    }

    private static String credentials(String user) {
        return "{\"username\":\"" + user + "\",\"password\":\"" + SECRET + "\"}";
    }

    private String employee(String number) {
        return "{\"nome\":\"Lia Sol\",\"cargo\":\"Analista\",\"matricula\":\"" + number + "\",\"ativo\":true}";
    }

    private JsonNode call(HttpClient client, String method, String path, String body, int expected) throws Exception {
        var result = send(client, method, path, body, null, body != null);
        assertEquals(expected, result.statusCode(), method + " " + path);
        return result.body().isEmpty() ? null : json.readTree(result.body());
    }

    private HttpResponse<String> send(HttpClient client, String method, String path, String body, String setup,
                                      boolean csrf) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path)).timeout(Duration.ofSeconds(15));
        if (csrf) {
            var token = call(client, "GET", "/auth/csrf", null, 200).get("token").asString();
            builder.header("X-XSRF-TOKEN", token);
        }
        if (setup != null) builder.header("X-Setup-Key", setup);
        if (body != null) builder.header("Content-Type", "application/json");
        return client.send(builder.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
    }
}
