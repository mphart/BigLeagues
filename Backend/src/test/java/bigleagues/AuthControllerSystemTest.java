package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import io.restassured.RestAssured;

import bigleagues.users.User;
import bigleagues.users.UserRepository;
import bigleagues.users.Password;
import bigleagues.admin.keys.KeyService;
import bigleagues.auth.RefreshTokenRepository;

// Included for safe database cascading cleanup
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
public class AuthControllerSystemTest {

    @LocalServerPort
    private int port;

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

    @Autowired
    private KeyService keyService;

    private static final String VALID_USERNAME = "Bill";
    private static final String VALID_PASSWORD = "yes";

    @BeforeAll
    void setupAll() {
        RestAssured.baseURI = "http://localhost";
        RestAssured.port = port;
    }

    @BeforeEach
    void setup() {
        // Nuke dependencies in correct order to avoid Foreign Key violations
        refreshTokenRepository.deleteAll();
        leagueRuleRepository.deleteAll();
        leagueMemberRepository.deleteAll();
        leagueRepository.deleteAll();
        userRepository.deleteAll();

        // Initialize keys for token generation
        keyService.getActiveKey("accessToken");
        keyService.getActiveKey("refreshToken");

        seedUser(VALID_USERNAME, VALID_PASSWORD);
    }

    @Test
    @Order(1)
    void testSuccessfulLogin_GET() {
        String basicAuthPayload = Base64.getEncoder()
                .encodeToString((VALID_USERNAME + ":" + VALID_PASSWORD).getBytes());

        given()
                .header("Authorization", "Basic " + basicAuthPayload)
                .when()
                .get("/auth/tok")
                .then()
                .statusCode(200)
                .body("accessToken", notNullValue())
                .body("refreshToken", notNullValue());

        // Verify token was actually saved to DB
        assertEquals(1, refreshTokenRepository.count(), "A refresh token entity should be saved to the database");
    }

    @Test
    @Order(2)
    void testSuccessfulLogin_POST() {
        // Your controller maps both GET and POST, let's verify POST works too
        String basicAuthPayload = Base64.getEncoder()
                .encodeToString((VALID_USERNAME + ":" + VALID_PASSWORD).getBytes());

        given()
                .header("Authorization", "Basic " + basicAuthPayload)
                .when()
                .post("/auth/tok")
                .then()
                .statusCode(200)
                .body("accessToken", notNullValue());
    }

    @Test
    @Order(3)
    void testMissingAuthorizationHeader() {
        given()
                .when()
                .get("/auth/tok")
                .then()
                .statusCode(401)
                .body(equalTo("Missing or invalid Authorization header"));
    }

    @Test
    @Order(4)
    void testInvalidAuthorizationScheme() {
        String basicAuthPayload = Base64.getEncoder()
                .encodeToString((VALID_USERNAME + ":" + VALID_PASSWORD).getBytes());

        given()
                .header("Authorization", "Bearer " + basicAuthPayload) // Wrong scheme
                .when()
                .get("/auth/tok")
                .then()
                .statusCode(401)
                .body(equalTo("Missing or invalid Authorization header"));
    }

    @Test
    @Order(5)
    void testMalformedBase64String() {
        given()
                .header("Authorization", "Basic !@#$%^&*()_not_base64")
                .when()
                .get("/auth/tok")
                .then()
                // Depending on how Java's Base64 Decoder throws, this might be a 500 or caught as 400
                // Assuming your global exception handler or try/catch handles the decode exception:
                .statusCode(anyOf(is(400), is(500)));
    }

    @Test
    @Order(6)
    void testMissingColonInDecodedCredentials() {
        String missingColonPayload = Base64.getEncoder()
                .encodeToString((VALID_USERNAME + VALID_PASSWORD).getBytes());

        given()
                .header("Authorization", "Basic " + missingColonPayload)
                .when()
                .get("/auth/tok")
                .then()
                .statusCode(400)
                .body(equalTo("Invalid Basic Auth format"));
    }

    @Test
    @Order(7)
    void testIncorrectPassword() {
        String wrongPasswordPayload = Base64.getEncoder()
                .encodeToString((VALID_USERNAME + ":wrongpassword123").getBytes());

        given()
                .header("Authorization", "Basic " + wrongPasswordPayload)
                .when()
                .get("/auth/tok")
                .then()
                .statusCode(anyOf(is(400), is(401), is(403)));
    }

    // --- Helpers ---
    private void seedUser(String username, String password) {
        User u = new User();
        u.setUsername(username);
        u.setEmail(username.toLowerCase() + "@test.com");
        u.setPermissions(0L);
        u.setIfActive(true);
        u.setState("IA");
        u.setZipcode(50010);

        Password p = new Password();
        p.setPassword(password);
        u.setPassword(p);
        p.setUser(u); // Bidirectional link

        userRepository.save(u);
    }
}