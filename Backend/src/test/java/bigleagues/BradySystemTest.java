package bigleagues;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import io.restassured.RestAssured;
import org.junit.jupiter.api.*;

import bigleagues.admin.keys.KeyService;
import bigleagues.users.Password;
import bigleagues.users.PasswordRepository;
import bigleagues.users.User;
import bigleagues.users.UserRepository;

import java.util.Base64;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
public class BradySystemTest {

  private static final String BASE_URL = "http://localhost";

  @LocalServerPort
  private int port;

  @Autowired
  private UserRepository userRepository;

  @Autowired
  private bigleagues.auth.RefreshTokenRepository refreshTokenRepository;

  @Autowired
  private PasswordRepository passwordRepository;

  @Autowired
  private KeyService keyService;

  private static final String VALID_USERNAME = "Bill";
  private static final String VALID_PASSWORD = "yes";

  @org.springframework.beans.factory.annotation.Autowired
  private bigleagues.leagues.LeagueMemberRepository bradyLeagueMemberRepository;
  @org.springframework.beans.factory.annotation.Autowired
  private bigleagues.leagues.LeagueRepository bradyLeagueRepository;
  @org.springframework.beans.factory.annotation.Autowired
  private bigleagues.teams.TeamMemberRepository bradyTeamMemberRepository;
  @org.springframework.beans.factory.annotation.Autowired
  private bigleagues.teams.TeamRepository bradyTeamRepository;

  @BeforeAll
  void setup() {
    RestAssured.baseURI = BASE_URL;
    RestAssured.port = port;

    refreshTokenRepository.deleteAll();
    bradyTeamMemberRepository.deleteAll();
    bradyTeamRepository.deleteAll();
    bradyLeagueMemberRepository.deleteAll();
    bradyLeagueRepository.deleteAll();
    passwordRepository.deleteAll();
    userRepository.deleteAll();

    keyService.getActiveKey("accessToken");

    seedUser(VALID_USERNAME, VALID_PASSWORD);
  }

  private void seedUser(String username, String password) {
    User u = new User();
    u.setUsername(username);
    u.setEmail(username.toLowerCase() + "@test.com");
    u.setPermissions(0L);

    Password p = new Password();
    p.setPassword(password);
    u.setPassword(p);

    userRepository.save(u);
  }

  @Test
  @Order(1)
  void testSuccessfulLogin() {
    String basicAuthPayload = Base64.getEncoder()
        .encodeToString((VALID_USERNAME + ":" + VALID_PASSWORD).getBytes());

    String token = given()
        .header("Authorization", "Basic " + basicAuthPayload)
        .when()
        .get("/auth/tok")
        .then()
        .statusCode(200)
        .extract().asString();

    assertNotNull(token, "Token should not be null");
    assertFalse(token.isBlank(), "Token should not be blank");
  }

  @Test
  @Order(2)
  void testMissingAuthorizationHeader() {
    given()
        .when()
        .get("/auth/tok")
        .then()
        .statusCode(401)
        .body(equalTo("Missing or invalid Authorization header"));
  }

  @Test
  @Order(3)
  void testInvalidAuthorizationScheme() {
    String basicAuthPayload = Base64.getEncoder()
        .encodeToString((VALID_USERNAME + ":" + VALID_PASSWORD).getBytes());

    given()
        .header("Authorization", "Bearer " + basicAuthPayload)
        .when()
        .get("/auth/tok")
        .then()
        .statusCode(401)
        .body(equalTo("Missing or invalid Authorization header"));
  }

  @Test
  @Order(4)
  void testMalformedBase64String() {
    given()
        .header("Authorization", "Basic !@#$%^&*()_not_base64")
        .when()
        .get("/auth/tok")
        .then()
        .statusCode(400)
        .body(equalTo("Failed to decode Basic Auth header"));
  }

  @Test
  @Order(5)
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
  @Order(6)
  void testNonExistentUser() {
    String invalidUserPayload = Base64.getEncoder()
        .encodeToString(("GhostUser:somePassword").getBytes());

    given()
        .header("Authorization", "Basic " + invalidUserPayload)
        .when()
        .get("/auth/tok")
        .then()
        .statusCode(400)
        .body(equalTo("Incorrect username or password"));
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
        .statusCode(400)
        .body(equalTo("Incorrect username or password"));
  }
}
