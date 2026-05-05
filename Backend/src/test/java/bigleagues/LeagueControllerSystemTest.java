package bigleagues;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.restassured.RestAssured;
import io.restassured.filter.log.RequestLoggingFilter;
import io.restassured.filter.log.ResponseLoggingFilter;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import bigleagues.admin.keys.KeyService;
import bigleagues.auth.RefreshTokenRepository; // Adjust this package if needed
import bigleagues.leagues.League;
import bigleagues.leagues.LeagueMember;
import bigleagues.leagues.LeagueMemberRepository;
import bigleagues.leagues.LeagueRepository;
import bigleagues.users.Permissions;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import bigleagues.users.Password;
import bigleagues.users.PasswordRepository;

import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
public class LeagueControllerSystemTest {

  /*
   * @LocalServerPort
   * private int port;
   * 
   * @Autowired
   * private UserRepository userRepository;
   * 
   * @Autowired
   * private PasswordRepository passwordRepository;
   * 
   * @Autowired
   * private RefreshTokenRepository refreshTokenRepository;
   * 
   * @Autowired
   * private KeyService keyService;
   * 
   * @Autowired
   * private LeagueRepository leagueRepository;
   * 
   * @Autowired
   * private LeagueMemberRepository leagueMemberRepository;
   * 
   * private static final String PASSWORD_STR = "yes";
   * private static long billUserId;
   * private static long createdLeagueId;
   * private final ObjectMapper objectMapper = new ObjectMapper();
   * 
   * // Cache to prevent DB constraint crashes from generating 30 tokens for the
   * same
   * // user
   * private Map<String, String> tokenCache = new HashMap<>();
   * 
   * @BeforeAll
   * void setup() {
   * RestAssured.baseURI = "http://localhost";
   * RestAssured.port = port;
   * 
   * RestAssured.filters(new RequestLoggingFilter(), new ResponseLoggingFilter());
   * // 1. Wipe database (Strict Order: Child tables -> Parent tables)
   * leagueMemberRepository.deleteAll();
   * leagueRepository.deleteAll();
   * refreshTokenRepository.deleteAll(); // Prevents the Foreign Key Violation!
   * userRepository.deleteAll(); // Cascade wipes the Password table
   * 
   * // 2. Initialize Keys for JWT generation
   * keyService.getActiveKey("accessToken");
   * 
   * // 3. Seed users with the required Email field
   * User bill = seedUser("Bill", Permissions.requires(
   * Permissions.Role.CREATE_LEAGUE,
   * Permissions.Role.LIST_LEAGUES,
   * Permissions.Role.MODIFY_LEAGUE).toBits());
   * billUserId = bill.getId();
   * 
   * seedUser("Admin", Permissions.requires(Permissions.Role.ADMIN).toBits());
   * seedUser("Viewer",
   * Permissions.requires(Permissions.Role.LIST_LEAGUES).toBits());
   * seedUser("Nobody", 0L);
   * seedUser("LeagueMod", 0L);
   * }
   * 
   * private User seedUser(String username, long perms) {
   * User u = new User();
   * u.setUsername(username);
   * u.setEmail(username.toLowerCase() + "@bigleagues.com");
   * u.setPermissions(perms);
   * 
   * Password p = new Password();
   * p.setPassword(PASSWORD_STR);
   * u.setPassword(p);
   * 
   * return userRepository.save(u);
   * }
   * 
   * private String bearerToken(String username, String password) {
   * // Return cached token if we already logged this user in
   * if (tokenCache.containsKey(username)) {
   * return tokenCache.get(username);
   * }
   * 
   * String basicPayload = Base64.getEncoder()
   * .encodeToString((username + ":" + password).getBytes());
   * 
   * String token = "Bearer " + given()
   * .header("Authorization", "Basic " + basicPayload)
   * .when()
   * .get("/auth/tok")
   * .then()
   * .statusCode(200)
   * .extract().asString();
   * 
   * tokenCache.put(username, token);
   * return token;
   * }
   * 
   * private String leagueJson(String name, long commissionerId, int zipcode,
   * String state, String sport) {
   * return String.format(
   * "{\"name\":\"%s\",\"commissionerId\":%d,\"zipcode\":%d,\"state\":\"%s\",\"sport\":\"%s\"}",
   * name, commissionerId, zipcode, state, sport);
   * }
   * 
   * //
   * ===========================================================================
   * // TEST SUITE
   * //
   * ===========================================================================
   * 
   * @Test
   * 
   * @Order(1)
   * void test01_createLeague_success() {
   * String body = leagueJson("Test League", billUserId, 50010, "IA", "Baseball");
   * 
   * String responseBody = given()
   * .header("Authorization", bearerToken("Bill", PASSWORD_STR))
   * .contentType(ContentType.JSON)
   * .body(body)
   * .when()
   * .post("/league")
   * .then()
   * .statusCode(200)
   * .extract().asString();
   * 
   * try {
   * createdLeagueId = objectMapper.readTree(responseBody).get("id").asLong();
   * User mod = userRepository.findByUsername("LeagueMod");
   * League league = leagueRepository.findById(createdLeagueId).orElseThrow();
   * LeagueMember lm = new LeagueMember();
   * lm.setLeague(league);
   * lm.setUser(mod);
   * lm.setPermissions(Permissions.requires(Permissions.Role.MODIFY_LEAGUE).toBits
   * ());
   * leagueMemberRepository.save(lm);
   * } catch (Exception e) {
   * Assertions.fail("Setup failed: " + e.getMessage());
   * }
   * }
   * 
   * @Test
   * 
   * @Order(2)
   * void test02_createLeague_missingAuthHeader() {
   * given().contentType(ContentType.JSON).body(leagueJson("Fail", billUserId, 0,
   * "IA", "X"))
   * .when().post("/league").then().statusCode(400);
   * }
   * 
   * @Test
   * 
   * @Order(3)
   * void test03_createLeague_insufficientPermissions() {
   * given().header("Authorization", bearerToken("Viewer", PASSWORD_STR))
   * .contentType(ContentType.JSON).body(leagueJson("Fail", billUserId, 0, "IA",
   * "X"))
   * .when().post("/league").then().statusCode(400);
   * }
   * 
   * @Test
   * 
   * @Order(4)
   * void test04_createLeague_adminBypass() {
   * given().header("Authorization", bearerToken("Admin", PASSWORD_STR))
   * .contentType(ContentType.JSON).body(leagueJson("AdminL", billUserId, 1, "NY",
   * "Golf"))
   * .when().post("/league").then().statusCode(200);
   * }
   * 
   * @Test
   * 
   * @Order(5)
   * void test05_createLeague_nonExistentCommissioner() {
   * given().header("Authorization", bearerToken("Bill", PASSWORD_STR))
   * .contentType(ContentType.JSON).body(leagueJson("Fail", 9999L, 0, "IA", "X"))
   * .when().post("/league").then().statusCode(400);
   * }
   * 
   * @Test
   * 
   * @Order(6)
   * void test06_getLeague_success() {
   * given().header("Authorization", bearerToken("Bill", PASSWORD_STR))
   * .when().get("/league/" + createdLeagueId).then().statusCode(200);
   * }
   * 
   * @Test
   * 
   * @Order(7)
   * void test07_getLeague_missingAuthHeader() {
   * given().when().get("/league/" + createdLeagueId).then().statusCode(400);
   * }
   * 
   * @Test
   * 
   * @Order(8)
   * void test08_getLeague_insufficientPermissions() {
   * given().header("Authorization", bearerToken("Nobody", PASSWORD_STR))
   * .when().get("/league/" + createdLeagueId).then().statusCode(400);
   * }
   * 
   * @Test
   * 
   * @Order(9)
   * void test09_getLeague_notFound() {
   * given().header("Authorization", bearerToken("Bill", PASSWORD_STR))
   * .when().get("/league/999999").then().statusCode(404);
   * }
   * 
   * @Test
   * 
   * @Order(10)
   * void test10_getLeagues_success_noFilter() {
   * given().header("Authorization", bearerToken("Bill", PASSWORD_STR))
   * .when().get("/leagues").then().statusCode(200);
   * }
   * 
   * @Test
   * 
   * @Order(11)
   * void test11_getLeagues_filterByState() {
   * given().header("Authorization", bearerToken("Bill",
   * PASSWORD_STR)).queryParam("state", "IA")
   * .when().get("/leagues").then().statusCode(200);
   * }
   * 
   * @Test
   * 
   * @Order(12)
   * void test12_getLeagues_filterBySportCaseInsensitive() {
   * given().header("Authorization", bearerToken("Bill",
   * PASSWORD_STR)).queryParam("sport", "baseball")
   * .when().get("/leagues").then().statusCode(200);
   * }
   * 
   * @Test
   * 
   * @Order(13)
   * void test13_getLeagues_viewerCanList() {
   * given().header("Authorization", bearerToken("Viewer",
   * PASSWORD_STR)).when().get("/leagues").then().statusCode(200);
   * }
   * 
   * @Test
   * 
   * @Order(14)
   * void test14_getLeagues_insufficientPermissions() {
   * given().header("Authorization", bearerToken("Nobody",
   * PASSWORD_STR)).when().get("/leagues").then().statusCode(400);
   * }
   * 
   * @Test
   * 
   * @Order(15)
   * void test15_addMember_success_globalPermission() {
   * long viewerId = userRepository.findByUsername("Viewer").getId();
   * given().header("Authorization", bearerToken("Bill", PASSWORD_STR))
   * .queryParam("userId", viewerId).queryParam("permission", 4L)
   * .when().post("/league/" + createdLeagueId +
   * "/member").then().statusCode(200);
   * }
   * 
   * @Test
   * 
   * @Order(16)
   * void test16_addMember_duplicateMember() {
   * long viewerId = userRepository.findByUsername("Viewer").getId();
   * given().header("Authorization", bearerToken("Bill", PASSWORD_STR))
   * .queryParam("userId", viewerId).queryParam("permission", 4L)
   * .when().post("/league/" + createdLeagueId +
   * "/member").then().statusCode(409);
   * }
   * 
   * @Test
   * 
   * @Order(17)
   * void test17_addMember_success_leaguePermission() {
   * long nobodyId = userRepository.findByUsername("Nobody").getId();
   * given().header("Authorization", bearerToken("LeagueMod", PASSWORD_STR))
   * .queryParam("userId", nobodyId).queryParam("permission", 4L)
   * .when().post("/league/" + createdLeagueId +
   * "/member").then().statusCode(200);
   * }
   * 
   * @Test
   * 
   * @Order(18)
   * void test18_addMember_insufficientPermissions() {
   * given().header("Authorization", bearerToken("Viewer", PASSWORD_STR))
   * .queryParam("userId", 99L).queryParam("permission", 4L)
   * .when().post("/league/" + createdLeagueId +
   * "/member").then().statusCode(400);
   * }
   * 
   * @Test
   * 
   * @Order(19)
   * void test19_addMember_leagueNotFound() {
   * given().header("Authorization", bearerToken("Bill", PASSWORD_STR))
   * .queryParam("userId", billUserId).queryParam("permission", 4L)
   * .when().post("/league/999999/member").then().statusCode(400);
   * }
   * 
   * @Test
   * 
   * @Order(20)
   * void test20_putLeague_success_globalPermission() {
   * String body = leagueJson("Updated", billUserId, 50010, "IA", "Football");
   * given().header("Authorization", bearerToken("Bill",
   * PASSWORD_STR)).contentType(ContentType.JSON).body(body)
   * .when().put("/league/" + createdLeagueId).then().statusCode(200);
   * }
   * 
   * @Test
   * 
   * @Order(21)
   * void test21_putLeague_success_leaguePermission() {
   * String body = leagueJson("Mod Update", billUserId, 50010, "IA", "Football");
   * given().header("Authorization", bearerToken("LeagueMod",
   * PASSWORD_STR)).contentType(ContentType.JSON).body(body)
   * .when().put("/league/" + createdLeagueId).then().statusCode(200);
   * }
   * 
   * @Test
   * 
   * @Order(22)
   * void test22_putLeague_adminBypass() {
   * String body = leagueJson("Admin Update", billUserId, 50010, "IA", "Soccer");
   * given().header("Authorization", bearerToken("Admin",
   * PASSWORD_STR)).contentType(ContentType.JSON).body(body)
   * .when().put("/league/" + createdLeagueId).then().statusCode(200);
   * }
   * 
   * @Test
   * 
   * @Order(23)
   * void test23_putLeague_insufficientPermissions() {
   * String body = leagueJson("Fail", billUserId, 50010, "IA", "Soccer");
   * given().header("Authorization", bearerToken("Viewer",
   * PASSWORD_STR)).contentType(ContentType.JSON).body(body)
   * .when().put("/league/" + createdLeagueId).then().statusCode(400);
   * }
   * 
   * @Test
   * 
   * @Order(24)
   * void test24_putLeague_nonExistentCommissioner() {
   * String body = leagueJson("Fail", 999999L, 50010, "IA", "Soccer");
   * given().header("Authorization", bearerToken("Bill",
   * PASSWORD_STR)).contentType(ContentType.JSON).body(body)
   * .when().put("/league/" + createdLeagueId).then().statusCode(400);
   * }
   * 
   * @Test
   * 
   * @Order(25)
   * void test25_putLeague_leagueNotFound() {
   * String body = leagueJson("Fail", billUserId, 50010, "IA", "Soccer");
   * given().header("Authorization", bearerToken("Bill",
   * PASSWORD_STR)).contentType(ContentType.JSON).body(body)
   * .when().put("/league/999999").then().statusCode(400);
   * }
   * 
   * @Test
   * 
   * @Order(26)
   * void test26_deleteLeague_success_commissioner() {
   * String body = leagueJson("DelMe", billUserId, 50010, "IA", "Base");
   * String res = given().header("Authorization", bearerToken("Bill",
   * PASSWORD_STR)).contentType(ContentType.JSON)
   * .body(body)
   * .when().post("/league").then().statusCode(200).extract().asString();
   * 
   * try {
   * long tid = objectMapper.readTree(res).get("id").asLong();
   * given().header("Authorization", bearerToken("Bill", PASSWORD_STR))
   * .when().delete("/league/" + tid).then().statusCode(200);
   * } catch (Exception e) {
   * Assertions.fail("Del fail");
   * }
   * }
   * 
   * @Test
   * 
   * @Order(27)
   * void test27_deleteLeague_success_adminOverride() {
   * given().header("Authorization", bearerToken("Admin", PASSWORD_STR))
   * .when().delete("/league/" + createdLeagueId).then().statusCode(200);
   * }
   * 
   * @Test
   * 
   * @Order(28)
   * void test28_deleteLeague_notCommissioner() {
   * test01_createLeague_success();
   * given().header("Authorization", bearerToken("Viewer", PASSWORD_STR))
   * .when().delete("/league/" + createdLeagueId).then().statusCode(400);
   * }
   * 
   * @Test
   * 
   * @Order(29)
   * void test29_deleteLeague_missingAuthHeader() {
   * given().when().delete("/league/" + createdLeagueId).then().statusCode(400);
   * }
   * 
   * @Test
   * 
   * @Order(30)
   * void test30_deleteLeague_wrongAuthScheme() {
   * given().header("Authorization", "Basic QmlsbDp5ZXM=")
   * .when().delete("/league/" + createdLeagueId).then().statusCode(404);
   * }
   * 
   * @Test
   * 
   * @Order(31)
   * void test31_deleteLeague_leagueNotFound() {
   * given().header("Authorization", bearerToken("Bill", PASSWORD_STR))
   * .when().delete("/league/999999").then().statusCode(404);
   * }
   */
}
