package bigleagues;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.util.Base64;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

/**
 * System tests for {@code LeagueController}.
 *
 * <p>
 * <b>Assumed seeded data</b> (adjust usernames / passwords to match your
 * {@code data.sql} or equivalent seed file):
 *
 * <pre>
 *   Bill     – password "yes"  – global permissions: LIST_LEAGUES | CREATE_LEAGUE | MODIFY_LEAGUE
 *   Admin    – password "yes"  – global permissions: ADMIN  (bypasses all role checks)
 *   Viewer   – password "yes"  – global permissions: LIST_LEAGUES only
 *   Nobody   – password "yes"  – global permissions: 0  (no rights at all)
 *   LeagueMod– password "yes"  – global permissions: 0  but is a LeagueMember of league 1
 *                                 with MODIFY_LEAGUE in the member bitmask
 * </pre>
 *
 * Tests are ordered so that shared state (the league created in test 1) is
 * available to later tests. Adjust the seeded league ID constant if your
 * environment pre-seeds one.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class LeagueControllerSystemTest {

  private static final String BASE_URL = "http://localhost";

  @LocalServerPort
  private int port;

  private static final String USER_BILL = "Bill";
  private static final String USER_ADMIN = "Admin";
  private static final String USER_VIEWER = "Viewer";
  private static final String USER_NOBODY = "Nobody";
  private static final String USER_LEAGUE_MOD = "LeagueMod";
  private static final String PASSWORD = "yes";

  /**
   * ID of the seeded commissioner used when "Bill" creates a league.
   * If your seed file creates leagues, set this to a known existing ID instead.
   */
  private static final long BILL_USER_ID = 1L;

  /**
   * Populated by {@link #test01_createLeague_success()} and reused by later
   * tests.
   */
  private static long createdLeagueId;

  private final ObjectMapper objectMapper = new ObjectMapper();

  // ---------------------------------------------------------------------------
  // Helpers
  // ---------------------------------------------------------------------------

  /** Produces the "Bearer <token>" header value for a given user. */
  private String bearerToken(String username, String password) {
    String basicPayload = Base64.getEncoder()
        .encodeToString((username + ":" + password).getBytes());

    return "Bearer " + given()
        .header("Authorization", "Basic " + basicPayload)
        .when()
        .get("/auth/tok")
        .then()
        .statusCode(200)
        .extract().asString();
  }

  private String leagueJson(String name, long commissionerId, int zipcode, String state, String sport) {
    // Build JSON manually so the test has no dependency on the DTO constructor
    // signature.
    return String.format(
        "{\"name\":\"%s\",\"commissionerId\":%d,\"zipcode\":%d,\"state\":\"%s\",\"sport\":\"%s\"}",
        name, commissionerId, zipcode, state, sport);
  }

  @BeforeAll
  void setup() {
    RestAssured.baseURI = BASE_URL;
    RestAssured.port = port;
  }

  // ===========================================================================
  // POST /league – create a league
  // ===========================================================================

  // TEST 1: Happy path – user with CREATE_LEAGUE creates a league successfully.
  // Branch: permission check passes, commissioner == caller, 200 OK.
  @Test
  @Order(1)
  void test01_createLeague_success() {
    String body = leagueJson("Test League", BILL_USER_ID, 50010, "IA", "Baseball");

    String responseBody = given()
        .header("Authorization", bearerToken(USER_BILL, PASSWORD))
        .contentType(ContentType.JSON)
        .body(body)
        .when()
        .post("/league")
        .then()
        .statusCode(200)
        .body("name", equalTo("Test League"))
        .body("state", equalTo("IA"))
        .body("sport", equalTo("Baseball"))
        .extract().asString();

    try {
      createdLeagueId = objectMapper.readTree(responseBody).get("id").asLong();
    } catch (Exception e) {
      Assertions.fail("Could not parse league id from response: " + responseBody);
    }
  }

  // TEST 2: Missing Authorization header → 401.
  // Branch: token resolution returns null (no header).
  @Test
  @Order(2)
  void test02_createLeague_missingAuthHeader() {
    given()
        .contentType(ContentType.JSON)
        .body(leagueJson("Orphan League", BILL_USER_ID, 50010, "IA", "Soccer"))
        .when()
        .post("/league")
        .then()
        .statusCode(401);
  }

  // TEST 3: Valid token but user has no CREATE_LEAGUE permission → 403.
  // Branch: Permissions.check_or returns false for Viewer (LIST_LEAGUES only).
  @Test
  @Order(3)
  void test03_createLeague_insufficientPermissions() {
    given()
        .header("Authorization", bearerToken(USER_VIEWER, PASSWORD))
        .contentType(ContentType.JSON)
        .body(leagueJson("Forbidden League", BILL_USER_ID, 50010, "IA", "Soccer"))
        .when()
        .post("/league")
        .then()
        .statusCode(403)
        .body(containsString("permission"));
  }

  // TEST 4: ADMIN user bypasses CREATE_LEAGUE check → 200.
  // Branch: check_or short-circuits on ADMIN bit.
  @Test
  @Order(4)
  void test04_createLeague_adminBypass() {
    given()
        .header("Authorization", bearerToken(USER_ADMIN, PASSWORD))
        .contentType(ContentType.JSON)
        .body(leagueJson("Admin League", BILL_USER_ID, 10001, "NY", "Hockey"))
        .when()
        .post("/league")
        .then()
        .statusCode(200)
        .body("name", equalTo("Admin League"));
  }

  // TEST 5: Non-existent commissionerId → 400.
  // Branch: orElseThrow(IllegalArgumentException) inside commissioner lookup.
  @Test
  @Order(5)
  void test05_createLeague_nonExistentCommissioner() {
    given()
        .header("Authorization", bearerToken(USER_BILL, PASSWORD))
        .contentType(ContentType.JSON)
        .body(leagueJson("Bad Commissioner League", 999999L, 50010, "IA", "Soccer"))
        .when()
        .post("/league")
        .then()
        .statusCode(400)
        .body(containsString("999999"));
  }

  // ===========================================================================
  // GET /league/{id} – retrieve a single league
  // ===========================================================================

  // TEST 6: Happy path – user with LIST_LEAGUES retrieves the league created in
  // test 1.
  @Test
  @Order(6)
  void test06_getLeague_success() {
    given()
        .header("Authorization", bearerToken(USER_BILL, PASSWORD))
        .when()
        .get("/league/" + createdLeagueId)
        .then()
        .statusCode(200)
        .body("name", equalTo("Test League"));
  }

  // TEST 7: Missing auth header → 401.
  @Test
  @Order(7)
  void test07_getLeague_missingAuthHeader() {
    given()
        .when()
        .get("/league/" + createdLeagueId)
        .then()
        .statusCode(401);
  }

  // TEST 8: User with no LIST_LEAGUES permission → 403.
  @Test
  @Order(8)
  void test08_getLeague_insufficientPermissions() {
    given()
        .header("Authorization", bearerToken(USER_NOBODY, PASSWORD))
        .when()
        .get("/league/" + createdLeagueId)
        .then()
        .statusCode(403)
        .body(containsString("permission"));
  }

  // TEST 9: Valid token, valid permission, non-existent league ID → 404.
  // Branch: leagueRepository.findById returns empty → NotFoundException thrown.
  @Test
  @Order(9)
  void test09_getLeague_notFound() {
    given()
        .header("Authorization", bearerToken(USER_BILL, PASSWORD))
        .when()
        .get("/league/999999")
        .then()
        .statusCode(404);
  }

  // ===========================================================================
  // GET /leagues – list leagues with optional filters
  // ===========================================================================

  // TEST 10: Happy path – no filters applied, results returned.
  @Test
  @Order(10)
  void test10_getLeagues_success_noFilter() {
    given()
        .header("Authorization", bearerToken(USER_BILL, PASSWORD))
        .when()
        .get("/leagues")
        .then()
        .statusCode(200)
        .body("$", not(empty()));
  }

  // TEST 11: Filter by state "IA" – should include the league from test 1.
  @Test
  @Order(11)
  void test11_getLeagues_filterByState() {
    given()
        .header("Authorization", bearerToken(USER_BILL, PASSWORD))
        .queryParam("state", "IA")
        .when()
        .get("/leagues")
        .then()
        .statusCode(200)
        .body("state", everyItem(equalToIgnoringCase("IA")));
  }

  // TEST 12: Filter by sport case-insensitive – "baseball" vs "Baseball".
  @Test
  @Order(12)
  void test12_getLeagues_filterBySportCaseInsensitive() {
    given()
        .header("Authorization", bearerToken(USER_BILL, PASSWORD))
        .queryParam("sport", "baseball")
        .when()
        .get("/leagues")
        .then()
        .statusCode(200)
        .body("sport", everyItem(equalToIgnoringCase("baseball")));
  }

  // TEST 13: Caller with only LIST_LEAGUES (Viewer) can still list leagues.
  // Confirms Viewer role is sufficient for read-only access.
  @Test
  @Order(13)
  void test13_getLeagues_viewerCanList() {
    given()
        .header("Authorization", bearerToken(USER_VIEWER, PASSWORD))
        .when()
        .get("/leagues")
        .then()
        .statusCode(200);
  }

  // TEST 14: Nobody user (0 permissions) cannot list leagues → 403.
  @Test
  @Order(14)
  void test14_getLeagues_insufficientPermissions() {
    given()
        .header("Authorization", bearerToken(USER_NOBODY, PASSWORD))
        .when()
        .get("/leagues")
        .then()
        .statusCode(403)
        .body(containsString("permission"));
  }

  private static final long MEMBER_PERM_LIST = 4L;

  @Test
  @Order(15)
  void test15_addMember_success_globalPermission() {
    long viewerUserId = 3L;

    given()
        .header("Authorization", bearerToken(USER_BILL, PASSWORD))
        .queryParam("userId", viewerUserId)
        .queryParam("permission", MEMBER_PERM_LIST)
        .when()
        .post("/league/" + createdLeagueId + "/member")
        .then()
        .statusCode(200);
  }

  @Test
  @Order(16)
  void test16_addMember_duplicateMember() {
    long viewerUserId = 3L;

    given()
        .header("Authorization", bearerToken(USER_BILL, PASSWORD))
        .queryParam("userId", viewerUserId)
        .queryParam("permission", MEMBER_PERM_LIST)
        .when()
        .post("/league/" + createdLeagueId + "/member")
        .then()
        .statusCode(409)
        .body(equalTo("User already in league"));
  }

  @Test
  @Order(17)
  void test17_addMember_success_leaguePermission() {
    long nobodyUserId = 4L;

    given()
        .header("Authorization", bearerToken(USER_LEAGUE_MOD, PASSWORD))
        .queryParam("userId", nobodyUserId)
        .queryParam("permission", MEMBER_PERM_LIST)
        .when()
        .post("/league/" + createdLeagueId + "/member")
        .then()
        .statusCode(200);
  }

  @Test
  @Order(18)
  void test18_addMember_insufficientPermissions() {
    given()
        .header("Authorization", bearerToken(USER_VIEWER, PASSWORD))
        .queryParam("userId", 99L)
        .queryParam("permission", MEMBER_PERM_LIST)
        .when()
        .post("/league/" + createdLeagueId + "/member")
        .then()
        .statusCode(403)
        .body(containsString("permission"));
  }

  @Test
  @Order(19)
  void test19_addMember_leagueNotFound() {
    given()
        .header("Authorization", bearerToken(USER_BILL, PASSWORD))
        .queryParam("userId", BILL_USER_ID)
        .queryParam("permission", MEMBER_PERM_LIST)
        .when()
        .post("/league/999999/member")
        .then()
        .statusCode(400)
        .body(containsString("League not found"));
  }

  @Test
  @Order(20)
  void test20_putLeague_success_globalPermission() {
    String body = leagueJson("Updated League", BILL_USER_ID, 50010, "IA", "Football");

    given()
        .header("Authorization", bearerToken(USER_BILL, PASSWORD))
        .contentType(ContentType.JSON)
        .body(body)
        .when()
        .put("/league/" + createdLeagueId)
        .then()
        .statusCode(200)
        .body("name", equalTo("Updated League"))
        .body("sport", equalTo("Football"));
  }

  @Test
  @Order(21)
  void test21_putLeague_success_leaguePermission() {
    String body = leagueJson("League Mod Updated", BILL_USER_ID, 50010, "IA", "Football");

    given()
        .header("Authorization", bearerToken(USER_LEAGUE_MOD, PASSWORD))
        .contentType(ContentType.JSON)
        .body(body)
        .when()
        .put("/league/" + createdLeagueId)
        .then()
        .statusCode(200)
        .body("name", equalTo("League Mod Updated"));
  }

  @Test
  @Order(22)
  void test22_putLeague_adminBypass() {
    String body = leagueJson("Admin Updated", BILL_USER_ID, 50010, "IA", "Soccer");

    given()
        .header("Authorization", bearerToken(USER_ADMIN, PASSWORD))
        .contentType(ContentType.JSON)
        .body(body)
        .when()
        .put("/league/" + createdLeagueId)
        .then()
        .statusCode(200)
        .body("name", equalTo("Admin Updated"));
  }

  @Test
  @Order(23)
  void test23_putLeague_insufficientPermissions() {
    String body = leagueJson("Should Fail", BILL_USER_ID, 50010, "IA", "Soccer");

    given()
        .header("Authorization", bearerToken(USER_VIEWER, PASSWORD))
        .contentType(ContentType.JSON)
        .body(body)
        .when()
        .put("/league/" + createdLeagueId)
        .then()
        .statusCode(403)
        .body(containsString("permission"));
  }

  @Test
  @Order(24)
  void test24_putLeague_nonExistentCommissioner() {
    String body = leagueJson("Bad Commissioner", 999999L, 50010, "IA", "Soccer");

    given()
        .header("Authorization", bearerToken(USER_BILL, PASSWORD))
        .contentType(ContentType.JSON)
        .body(body)
        .when()
        .put("/league/" + createdLeagueId)
        .then()
        .statusCode(400)
        .body(containsString("999999"));
  }

  @Test
  @Order(25)
  void test25_putLeague_leagueNotFound() {
    String body = leagueJson("Ghost League", BILL_USER_ID, 50010, "IA", "Soccer");

    given()
        .header("Authorization", bearerToken(USER_BILL, PASSWORD))
        .contentType(ContentType.JSON)
        .body(body)
        .when()
        .put("/league/999999")
        .then()
        .statusCode(400);
  }

  @Test
  @Order(26)
  void test26_deleteLeague_success_commissioner() {
    String body = leagueJson("Temp To Delete", BILL_USER_ID, 50010, "IA", "Baseball");
    String createdJson = given()
        .header("Authorization", bearerToken(USER_BILL, PASSWORD))
        .contentType(ContentType.JSON)
        .body(body)
        .when()
        .post("/league")
        .then()
        .statusCode(200)
        .extract().asString();

    long tempId;
    try {
      tempId = objectMapper.readTree(createdJson).get("id").asLong();
    } catch (Exception e) {
      Assertions.fail("Could not parse temp league id: " + createdJson);
      return;
    }

    given()
        .header("Authorization", bearerToken(USER_BILL, PASSWORD))
        .when()
        .delete("/league/" + tempId)
        .then()
        .statusCode(200);
  }

  @Test
  @Order(27)
  void test27_deleteLeague_success_adminOverride() {
    String body = leagueJson("Admin Will Delete", BILL_USER_ID, 50010, "IA", "Baseball");
    String createdJson = given()
        .header("Authorization", bearerToken(USER_BILL, PASSWORD))
        .contentType(ContentType.JSON)
        .body(body)
        .when()
        .post("/league")
        .then()
        .statusCode(200)
        .extract().asString();

    long tempId;
    try {
      tempId = objectMapper.readTree(createdJson).get("id").asLong();
    } catch (Exception e) {
      Assertions.fail("Could not parse temp league id: " + createdJson);
      return;
    }

    given()
        .header("Authorization", bearerToken(USER_ADMIN, PASSWORD))
        .when()
        .delete("/league/" + tempId)
        .then()
        .statusCode(200);
  }

  @Test
  @Order(28)
  void test28_deleteLeague_notCommissioner() {
    given()
        .header("Authorization", bearerToken(USER_VIEWER, PASSWORD))
        .when()
        .delete("/league/" + createdLeagueId)
        .then()
        .statusCode(403)
        .body(containsString("permission"));
  }

  @Test
  @Order(29)
  void test29_deleteLeague_missingAuthHeader() {
    given()
        .when()
        .delete("/league/" + createdLeagueId)
        .then()
        .statusCode(401);
  }

  @Test
  @Order(30)
  void test30_deleteLeague_wrongAuthScheme() {
    String basicPayload = Base64.getEncoder()
        .encodeToString((USER_BILL + ":" + PASSWORD).getBytes());

    given()
        .header("Authorization", "Basic " + basicPayload)
        .when()
        .delete("/league/" + createdLeagueId)
        .then()
        .statusCode(401);
  }

  @Test
  @Order(31)
  void test31_deleteLeague_leagueNotFound() {
    given()
        .header("Authorization", bearerToken(USER_BILL, PASSWORD))
        .when()
        .delete("/league/999999")
        .then()
        .statusCode(404);
  }
}
