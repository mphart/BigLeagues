package bigleagues;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import io.restassured.RestAssured;
import org.junit.jupiter.api.*;

import java.util.Base64;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class BradySystemTest {

  private static final String BASE_URL = "http://localhost";

  @LocalServerPort
  private int port;

  // Assuming "Bill" is a seeded user in the database based on your example file
  private static final String VALID_USERNAME = "Bill";
  private static final String VALID_PASSWORD = "yes";

  @BeforeAll
  void setup() {
    RestAssured.baseURI = BASE_URL;
    RestAssured.port = port;
  }

  // TEST 1: Happy Path - Valid Credentials
  // Hits: Success branch, 200 OK, returns Base64 string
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

  // TEST 2: Missing Authorization Header
  // Hits: if (authHeader == null) -> 401 UNAUTHORIZED
  @Test
  @Order(2)
  void testMissingAuthorizationHeader() {
    given()
            // Intentionally omitting the Authorization header
            .when()
            .get("/auth/tok")
            .then()
            .statusCode(401)
            .body(equalTo("Missing or invalid Authorization header"));
  }

  // TEST 3: Invalid Authorization Scheme
  // Hits: if (!authHeader.toLowerCase().startsWith("basic ")) -> 401 UNAUTHORIZED
  @Test
  @Order(3)
  void testInvalidAuthorizationScheme() {
    String basicAuthPayload = Base64.getEncoder()
            .encodeToString((VALID_USERNAME + ":" + VALID_PASSWORD).getBytes());

    given()
            // Using "Bearer" instead of "Basic"
            .header("Authorization", "Bearer " + basicAuthPayload)
            .when()
            .get("/auth/tok")
            .then()
            .statusCode(401)
            .body(equalTo("Missing or invalid Authorization header"));
  }

  // TEST 4: Invalid Base64 Encoding
  // Hits: catch (IllegalArgumentException e) -> 400 BAD_REQUEST
  @Test
  @Order(4)
  void testMalformedBase64String() {
    given()
            // Supplying an improperly formatted Base64 string to force IllegalArgumentException
            .header("Authorization", "Basic !@#$%^&*()_not_base64")
            .when()
            .get("/auth/tok")
            .then()
            .statusCode(400)
            .body(equalTo("Failed to decode Basic Auth header"));
  }

  // TEST 5: Missing Colon in Decoded Credentials
  // Hits: if (values.length != 2) -> 400 BAD_REQUEST
  @Test
  @Order(5)
  void testMissingColonInDecodedCredentials() {
    // Encoding "usernamepassword" instead of "username:password"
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

  // TEST 6: User Does Not Exist
  // Hits: if (user != null ...) evaluates to false due to null user -> 400 BAD_REQUEST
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
            .body(equalTo("Failed to decode Basic Auth header"));
  }

  // TEST 7: Correct Username, Incorrect Password
  // Hits: if (user != null && user.getPassword().getPassword().equals(password)) evaluates false -> 400 BAD_REQUEST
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
            .body(equalTo("Failed to decode Basic Auth header"));
  }
}