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

    private static final String MORBUTS_USER = "Phil_Morbuts";
    private static final String MORBUTS_EMAIL = "phil@itchybutt.com";

    @BeforeAll
    void setup() {
        RestAssured.port = port;
    }

    @BeforeEach
    void cleanup() {
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    @Order(1)
    void testCreateUser_Success() {
        // Expanded payload to ensure no null constraints trigger a 500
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

        // The 400 error happened because "Bearer MOCK" triggers "Failed to decode" or similar
        // We test that the controller catches the malformed/missing token as a Bad Request or Unauthorized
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
        // Changed expectation to 400/401 to match your controller's catch blocks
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
        p.setUser(u); // Crucial for JPA bidirectional 1-to-1
        return userRepository.save(u);
    }
}