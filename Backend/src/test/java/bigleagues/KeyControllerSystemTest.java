package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import io.restassured.RestAssured;

import bigleagues.admin.keys.KeyRepository;
import bigleagues.admin.keys.KeyService;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import bigleagues.users.Password;
import bigleagues.auth.RefreshTokenRepository;

import bigleagues.leagues.LeagueRepository;
import bigleagues.leagues.rules.LeagueRuleRepository;
import bigleagues.leagues.LeagueMemberRepository;

import java.util.Base64;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
public class KeyControllerSystemTest {

    @LocalServerPort
    private int port;

    @Autowired
    private KeyRepository keyRepository;

    @Autowired
    private KeyService keyService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private LeagueRuleRepository leagueRuleRepository;

    @Autowired
    private LeagueMemberRepository leagueMemberRepository;

    @Autowired
    private LeagueRepository leagueRepository;

    private String adminToken;
    private String nobodyToken;

    @BeforeAll
    void setupAll() {
        RestAssured.port = port;
    }

    @BeforeEach
    void setup() {
        // Nuke dependencies in correct order to avoid Foreign Key violations
        refreshTokenRepository.deleteAll();
        leagueRuleRepository.deleteAll();
        leagueMemberRepository.deleteAll();
        leagueRepository.deleteAll();
        keyRepository.deleteAll();
        userRepository.deleteAll();

        // Seed a known active key into the database for the "accessToken" domain
        keyService.getActiveKey("accessToken");

        // Seed Users
        // Long.MAX_VALUE flips all bits to 1, ensuring they have MANAGE_KEYS
        seedUser("KeyMaster_Kevin", "kevin@keys.com", Long.MAX_VALUE); 
        // 0L means they have no permissions
        seedUser("Basic_Bob", "bob@builder.com", 0L); 

        // Generate Real Tokens using the JSON Path extractor
        adminToken = getRealToken("KeyMaster_Kevin", "fart123");
        nobodyToken = getRealToken("Basic_Bob", "fart123");
    }

    @Test
    @Order(1)
    void testGetActiveKeyDetails_Success() {
        given()
            .header("Authorization", "Bearer " + adminToken)
        .when()
            .get("/admin/keys/accessToken/latest")
        .then()
            .statusCode(200)
            .body("domain", equalTo("accessToken"))
            .body("status", equalTo("ACTIVE"))
            .body("keyHash", notNullValue());
    }

    @Test
    @Order(2)
    void testAuditKeyByHash_Success() {
        // Fetch the currently active key hash dynamically so we survive the @BeforeEach database wipe
        String currentHash = given()
            .header("Authorization", "Bearer " + adminToken)
        .when()
            .get("/admin/keys/accessToken/latest")
        .then()
            .statusCode(200)
            .extract().jsonPath().getString("keyHash");

        assertNotNull(currentHash, "Should have extracted a valid key hash");

        given()
            .header("Authorization", "Bearer " + adminToken)
            // Using pathParam ensures the Base64 hash is safely URL-encoded!
            .pathParam("hash", currentHash)
        .when()
            .get("/admin/keys/accessToken/key/{hash}")
        .then()
            .statusCode(200)
            .body("keyHash", equalTo(currentHash))
            .body("status", equalTo("VALID"));
    }

    @Test
    @Order(3)
    void testAuditKeyByHash_NotFound() {
        given()
            .header("Authorization", "Bearer " + adminToken)
            .pathParam("hash", "fake-garbage-hash-12345")
        .when()
            .get("/admin/keys/accessToken/key/{hash}")
        .then()
            .statusCode(404)
            .body(equalTo("Key fingerprint not found."));
    }

    @Test
    @Order(4)
    void testRotateKey_Success() {
        // Grab the old hash to ensure it actually changes
        String oldHash = given()
            .header("Authorization", "Bearer " + adminToken)
        .when()
            .get("/admin/keys/accessToken/latest")
        .then()
            .extract().jsonPath().getString("keyHash");

        String newKeyHash = given()
            .header("Authorization", "Bearer " + adminToken)
        .when()
            .post("/admin/keys/accessToken/rotate")
        .then()
            .statusCode(200)
            .body("message", equalTo("Key successfully rotated."))
            .body("domain", equalTo("accessToken"))
            .body("newKeyHash", notNullValue())
            .extract().jsonPath().getString("newKeyHash");

        assertNotEquals(oldHash, newKeyHash, "The newly rotated key hash should be different from the old one");
    }

    @Test
    @Order(5)
    void testGetAllKeysForDomain_Success() {
        given()
            .header("Authorization", "Bearer " + adminToken)
        .when()
            .get("/admin/keys/accessToken")
        .then()
            .statusCode(200)
            .body("size()", greaterThanOrEqualTo(1))
            .body("[0].keyHash", notNullValue())
            .body("[0].status", notNullValue());
    }

    @Test
    @Order(6)
    void testGetAllDomainsAndKeys_Success() {
        // Seed a second domain to ensure grouping logic holds up
        keyService.getActiveKey("refreshToken");

        given()
            .header("Authorization", "Bearer " + adminToken)
        .when()
            .get("/admin/keys")
        .then()
            .statusCode(200)
            .body("accessToken", notNullValue())
            .body("refreshToken", notNullValue())
            .body("accessToken.size()", greaterThanOrEqualTo(1));
    }

    @Test
    @Order(7)
    void testForbiddenAccess_BasicUser() {
        given()
            .header("Authorization", "Bearer " + nobodyToken)
        .when()
            .get("/admin/keys/accessToken/latest")
        .then()
            .statusCode(403);

        given()
            .header("Authorization", "Bearer " + nobodyToken)
        .when()
            .post("/admin/keys/accessToken/rotate")
        .then()
            .statusCode(403);
    }

    // --- Helpers ---

    private User seedUser(String username, String email, Long permissions) {
        User u = new User();
        u.setUsername(username);
        u.setEmail(email);
        u.setPermissions(permissions);
        u.setIfActive(true); 
        Password p = new Password();
        p.setPassword("fart123");
        u.setPassword(p);
        p.setUser(u);
        return userRepository.save(u);
    }

    private String getRealToken(String username, String password) {
        String basicAuthPayload = Base64.getEncoder().encodeToString((username + ":" + password).getBytes());
        return given()
            .header("Authorization", "Basic " + basicAuthPayload)
        .when()
            .get("/auth/tok")
        .then()
            .statusCode(200)
            .extract().jsonPath().getString("accessToken"); 
    }
}
