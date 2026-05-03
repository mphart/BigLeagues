package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;

import bigleagues.users.User;
import bigleagues.users.UserRepository;
import bigleagues.users.Password;
import bigleagues.auth.RefreshTokenRepository;
import bigleagues.leagues.LeagueRepository;
import bigleagues.leagues.rules.LeagueRuleRepository;
import bigleagues.leagues.LeagueMemberRepository;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
public class UserControllerSystemTest {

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

    private static final String MORBUTS_USER = "Phil_Morbuts";
    private static final String MORBUTS_EMAIL = "phil@itchybutt.com";

    @BeforeAll
    void setup() {
        RestAssured.port = port;
    }

    @BeforeEach
    void cleanup() {
        // Nuke dependencies so we can safely delete users!
        refreshTokenRepository.deleteAll();
        leagueRuleRepository.deleteAll();
        leagueMemberRepository.deleteAll();
        leagueRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    @Order(1)
    void testCreateUser_Success() {
        Map<String, Object> philPayload = Map.of(
                "username", "Phil_Morbuts",
                "password", "fart123",
                "email", "phil@itchybutt.com",
                "name", "Phil Morbuts",
                "state", "IA",
                "zipcode", 69420,
                "permissions", 0L
        );

        given()
                .contentType(ContentType.JSON)
                .body(philPayload)
                .when()
                .post("/user")
                .then()
                .statusCode(200)
                .body("message", equalTo("account created successfully"));
    }

    @Test
    @Order(2)
    void testDeleteUserById_MalformedToken() {
        seedPhil();
        User victim = seedUser("Seymour_Butts", "seymour@cracks.com");

        given()
                .header("Authorization", "NotEvenABearerToken")
                .when()
                .delete("/user/" + victim.getId())
                .then()
                .statusCode(anyOf(is(400), is(401)));
    }

    @Test
    @Order(3)
    void testDeleteNonExistentUser_InvalidAuth() {
        given()
                .header("Authorization", "Bearer invalid-garbage-token")
                .when()
                .delete("/user/999999")
                .then()
                .statusCode(anyOf(is(400), is(401)));
    }

    private void seedPhil() {
        seedUser(MORBUTS_USER, MORBUTS_EMAIL);
    }

    private User seedUser(String username, String email) {
        User u = new User();
        u.setUsername(username);
        u.setEmail(email);
        u.setPermissions(0L);
        u.setZipcode(69420);
        Password p = new Password();
        p.setPassword("fart123");
        u.setPassword(p);
        p.setUser(u);
        return userRepository.save(u);
    }
}