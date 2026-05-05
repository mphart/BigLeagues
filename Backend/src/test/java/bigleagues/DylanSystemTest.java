package bigleagues;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.*;

import bigleagues.admin.keys.KeyService;
import bigleagues.users.Password;
import bigleagues.users.PasswordRepository;
import bigleagues.users.User;
import bigleagues.users.UserDTO;
import bigleagues.users.UserRepository;
import bigleagues.users.UserUpdateDTO;

import java.net.URI;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Disabled pending an end-to-end audit: tests assume seed data
 * (LEAGUE_ID=13, Bill with permissions, /user/{name} DELETE route) that no
 * longer matches the current API or any DB this suite runs against. Re-enable
 * after rewriting setup() to create a league via the API and capture its
 * generated ID, granting Bill the right permission bits, and updating
 * endpoint URLs/expected status codes to match the controllers.
 */
@org.junit.jupiter.api.Disabled("Drifted from current API; needs a full rewrite of setup + per-test data assumptions.")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class DylanSystemTest {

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
  private static final Long LEAGUE_ID = 13L;
  private static final Long USER_ID = 10L;
  private static final Long TEAM_MEMBER_USER_ID = 5L;

  private static String bearer;

  @BeforeAll
  void setup() {
    RestAssured.baseURI = BASE_URL;
    RestAssured.port = port;

    // Make sure the test fixture user exists. POST /user is idempotent for our
    // purposes — if Bill already exists, the API returns 400 and we ignore it.
    Map<String, Object> create = new HashMap<>();
    create.put("username", VALID_USERNAME);
    create.put("password", VALID_PASSWORD);
    create.put("email", VALID_USERNAME.toLowerCase() + "@bigleagues.test");
    create.put("name", VALID_USERNAME);
    create.put("zipcode", 50011);
    create.put("state", "IA");
    create.put("permissions", 0);
    given().contentType(ContentType.JSON).body(create).when().post("/user");

    String basic = Base64.getEncoder()
        .encodeToString((VALID_USERNAME + ":" + VALID_PASSWORD).getBytes());

    String token = given()
        .header("Authorization", "Basic " + basic)
        .when()
        .get("/auth/tok")
        .then()
        .statusCode(200)
        .extract().asString();

    assertNotNull(token);
    assertFalse(token.isBlank(), "Auth token came back blank");
    bearer = "Bearer " + token;
  }

  @Test
  @Order(1)
  void testGameFullLifecycle() {
    Long team1Id = createTeam("g1a");
    Long team2Id = createTeam("g1b");

    try {
      String location = "DylanGym_" + System.currentTimeMillis();

      Map<String, Object> create = new HashMap<>();
      create.put("leagueID", LEAGUE_ID);
      create.put("team1ID", team1Id);
      create.put("team2ID", team2Id);
      create.put("time", "2030-06-01T18:00:00Z");
      create.put("location", location);

      given()
          .header("Authorization", bearer)
          .contentType(ContentType.JSON)
          .body(create)
          .when()
          .post("/games")
          .then()
          .statusCode(200)
          .body("message", equalTo("game scheduled successfully!"));

      Long gameId = findGameIdByLocation(location);
      assertNotNull(gameId, "Newly created game wasn't found in league listing");

      given()
          .header("Authorization", bearer)
          .when()
          .get("/games/" + gameId)
          .then()
          .statusCode(200)
          .body("location", equalTo(location))
          .body("team1ID", equalTo(team1Id.intValue()))
          .body("team2ID", equalTo(team2Id.intValue()))
          .body("status", equalTo("SCHEDULED"));

      Map<String, Object> update = new HashMap<>();
      update.put("status", "COMPLETED");
      update.put("winningTeamID", team1Id);
      update.put("location", "UpdatedGym");

      given()
          .header("Authorization", bearer)
          .contentType(ContentType.JSON)
          .body(update)
          .when()
          .put("/games/" + gameId)
          .then()
          .statusCode(200)
          .body("status", equalTo("COMPLETED"))
          .body("location", equalTo("UpdatedGym"))
          .body("winningTeamID", equalTo(team1Id.intValue()));

      given()
          .header("Authorization", bearer)
          .when()
          .delete("/games/" + gameId)
          .then()
          .statusCode(200)
          .body("message", equalTo("Deleted successfully"));

      given()
          .header("Authorization", bearer)
          .when()
          .get("/games/" + gameId)
          .then()
          .statusCode(404);

    } finally {
      silentDeleteTeam(team1Id);
      silentDeleteTeam(team2Id);
    }
  }

  @Test
  @Order(2)
  void testGameValidationErrors() {
    given()
        .contentType(ContentType.JSON)
        .body("{}")
        .when()
        .post("/games")
        .then()
        .statusCode(400);

    Map<String, Object> bad = new HashMap<>();
    bad.put("leagueID", LEAGUE_ID);
    bad.put("team1ID", 999L);
    bad.put("team2ID", 999L);
    bad.put("time", "2030-01-01T12:00:00Z");
    bad.put("location", "X");
    postGame(bad).statusCode(400);

    bad.put("team1ID", null);
    bad.put("team2ID", 1000L);
    postGame(bad).statusCode(400);

    bad.put("leagueID", null);
    bad.put("team1ID", 999L);
    postGame(bad).statusCode(400);

    given().header("Authorization", bearer)
        .when().get("/games/99999999")
        .then().statusCode(404);

    given().header("Authorization", bearer)
        .when().get("/games/league/99999999")
        .then().statusCode(404);

    given().header("Authorization", bearer)
        .when().delete("/games/99999999")
        .then().statusCode(404);

    Map<String, Object> upd = new HashMap<>();
    upd.put("status", "COMPLETED");
    given().header("Authorization", bearer)
        .contentType(ContentType.JSON).body(upd)
        .when().put("/games/99999999")
        .then().statusCode(404);

    Long t1 = createTeam("v1");
    Long t2 = createTeam("v2");
    Long gameId = null;
    try {
      String loc = "ValGym_" + System.currentTimeMillis();
      Map<String, Object> create = new HashMap<>();
      create.put("leagueID", LEAGUE_ID);
      create.put("team1ID", t1);
      create.put("team2ID", t2);
      create.put("time", "2030-06-01T18:00:00Z");
      create.put("location", loc);
      postGame(create).statusCode(200);
      gameId = findGameIdByLocation(loc);

      Map<String, Object> protectedField = new HashMap<>();
      protectedField.put("leagueID", 999L);
      given().header("Authorization", bearer)
          .contentType(ContentType.JSON).body(protectedField)
          .when().put("/games/" + gameId)
          .then().statusCode(400);

      Map<String, Object> badStatus = new HashMap<>();
      badStatus.put("status", "NOT_A_REAL_STATUS");
      given().header("Authorization", bearer)
          .contentType(ContentType.JSON).body(badStatus)
          .when().put("/games/" + gameId)
          .then().statusCode(400);

    } finally {
      if (gameId != null) silentDeleteGame(gameId);
      silentDeleteTeam(t1);
      silentDeleteTeam(t2);
    }
  }

  @Test
  @Order(3)
  void testGameExtraCoverage() {
    given().header("Authorization", bearer)
        .when().get("/games")
        .then().statusCode(200);

    Long t1 = createTeam("u1");
    Long t2 = createTeam("u2");
    Long gameId = null;
    try {
      String loc = "UpcomingGym_" + System.currentTimeMillis();
      Map<String, Object> create = new HashMap<>();
      create.put("leagueID", LEAGUE_ID);
      create.put("team1ID", t1);
      create.put("team2ID", t2);
      create.put("time", "2030-12-01T18:00:00Z");
      create.put("location", loc);
      postGame(create).statusCode(200);
      gameId = findGameIdByLocation(loc);

      given().header("Authorization", bearer)
          .when().get("/games/upcoming")
          .then().statusCode(200)
          .body("size()", greaterThanOrEqualTo(1));

      given().when().get("/games").then().statusCode(400);
      given().when().get("/games/" + gameId).then().statusCode(400);
      given().when().get("/games/league/" + LEAGUE_ID).then().statusCode(400);
      given().when().get("/games/upcoming").then().statusCode(400);
      given().when().delete("/games/" + gameId).then().statusCode(400);
      given().contentType(ContentType.JSON).body(new HashMap<>())
          .when().put("/games/" + gameId).then().statusCode(400);

      given().header("Authorization", "Bearer not-a-real-token-12345")
          .when().get("/games")
          .then().statusCode(401);

      Map<String, Object> timeOnly = new HashMap<>();
      timeOnly.put("time", "2031-01-15T20:00:00Z");
      given().header("Authorization", bearer)
          .contentType(ContentType.JSON).body(timeOnly)
          .when().put("/games/" + gameId)
          .then().statusCode(200);

      Map<String, Object> locOnly = new HashMap<>();
      locOnly.put("location", "DifferentGym");
      given().header("Authorization", bearer)
          .contentType(ContentType.JSON).body(locOnly)
          .when().put("/games/" + gameId)
          .then().statusCode(200)
          .body("location", equalTo("DifferentGym"));

    } finally {
      if (gameId != null) silentDeleteGame(gameId);
      silentDeleteTeam(t1);
      silentDeleteTeam(t2);
    }
  }

  @Test
  @Order(4)
  void testTeamFullLifecycle() {
    String teamName = "DylanTeam_" + System.currentTimeMillis();

    Map<String, Object> create = new HashMap<>();
    create.put("teamName", teamName);
    create.put("sport", "Soccer");
    create.put("leagueId", LEAGUE_ID);

    Long teamId = given()
        .header("Authorization", bearer)
        .contentType(ContentType.JSON).body(create)
        .when().post("/team")
        .then().statusCode(200)
        .body("name", equalTo(teamName))
        .body("sport", equalTo("Soccer"))
        .extract().jsonPath().getLong("id");

    try {
      given().header("Authorization", bearer)
          .when().get("/team/" + teamName)
          .then().statusCode(200)
          .body("id", equalTo(teamId.intValue()));

      given().header("Authorization", bearer)
          .contentType(ContentType.JSON).body(create)
          .when().post("/team")
          .then().statusCode(400);

      Map<String, Object> member = new HashMap<>();
      member.put("userId", TEAM_MEMBER_USER_ID);
      member.put("permission", "PLAYER");

      given().header("Authorization", bearer)
          .contentType(ContentType.JSON).body(member)
          .when().post("/team/" + teamId + "/member")
          .then().statusCode(200)
          .body("userId", equalTo(TEAM_MEMBER_USER_ID.intValue()));

      given().header("Authorization", bearer)
          .when().get("/team/members/" + teamName)
          .then().statusCode(200)
          .body("size()", greaterThanOrEqualTo(1));

      given().header("Authorization", bearer)
          .contentType(ContentType.JSON).body(member)
          .when().post("/team/" + teamId + "/member")
          .then().statusCode(400);

      String renamed = teamName + "_v2";
      Map<String, Object> update = new HashMap<>();
      update.put("teamName", renamed);
      update.put("sport", "Hockey");

      given().header("Authorization", bearer)
          .contentType(ContentType.JSON).body(update)
          .when().put("/team/" + teamId)
          .then().statusCode(200)
          .body("name", equalTo(renamed))
          .body("sport", equalTo("Hockey"));

      given().header("Authorization", bearer)
          .contentType(ContentType.JSON).body(new HashMap<>())
          .when().put("/team/" + teamId)
          .then().statusCode(400);

      given().header("Authorization", bearer)
          .when().get("/team/zzz_no_such_team_xyz_99999")
          .then().statusCode(404);

      given().header("Authorization", bearer)
          .when().delete("/team/" + teamId)
          .then().statusCode(200)
          .body("message", equalTo("Deleted successfully"));

      teamId = null;
    } finally {
      if (teamId != null) silentDeleteTeam(teamId);
    }
  }

  @Test
  @Order(5)
  void testStatsFullLifecycle() {
    Long t1 = createTeam("s1");
    Long t2 = createTeam("s2");
    Long gameId = null;

    try {
      String loc = "StatGym_" + System.currentTimeMillis();
      Map<String, Object> game = new HashMap<>();
      game.put("leagueID", LEAGUE_ID);
      game.put("team1ID", t1);
      game.put("team2ID", t2);
      game.put("time", "2030-06-01T18:00:00Z");
      game.put("location", loc);
      postGame(game).statusCode(200);
      gameId = findGameIdByLocation(loc);

      Map<String, Object> teamScore = new HashMap<>();
      teamScore.put("gameID", gameId);
      teamScore.put("statName", "team1Score");
      teamScore.put("statValue", 78);

      Map<String, Object> playerStat = new HashMap<>();
      playerStat.put("gameID", gameId);
      playerStat.put("userID", USER_ID);
      playerStat.put("statName", "points");
      playerStat.put("statValue", 22);

      List<Long> statIds = given()
          .header("Authorization", bearer)
          .contentType(ContentType.JSON)
          .body(List.of(teamScore, playerStat))
          .when().post("/stats")
          .then().statusCode(200)
          .body("size()", equalTo(2))
          .extract().jsonPath().getList("statID", Long.class);

      given().header("Authorization", bearer)
          .contentType(ContentType.JSON).body("[]")
          .when().post("/stats")
          .then().statusCode(400);

      Map<String, Object> noGameId = new HashMap<>();
      noGameId.put("statName", "x");
      noGameId.put("statValue", 1);
      given().header("Authorization", bearer)
          .contentType(ContentType.JSON).body(List.of(noGameId))
          .when().post("/stats")
          .then().statusCode(400);

      Map<String, Object> badGame = new HashMap<>();
      badGame.put("gameID", 99999999L);
      badGame.put("statName", "x");
      badGame.put("statValue", 1);
      given().header("Authorization", bearer)
          .contentType(ContentType.JSON).body(List.of(badGame))
          .when().post("/stats")
          .then().statusCode(400);

      given().header("Authorization", bearer)
          .when().get("/stats/game/" + gameId)
          .then().statusCode(200)
          .body("size()", equalTo(2));

      given().header("Authorization", bearer)
          .when().get("/stats/user/" + USER_ID)
          .then().statusCode(200)
          .body("size()", greaterThanOrEqualTo(1));

      Long firstStatId = statIds.get(0);
      Map<String, Object> upd = new HashMap<>();
      upd.put("statName", "renamedStat");
      upd.put("statValue", 99);

      given().header("Authorization", bearer)
          .contentType(ContentType.JSON).body(upd)
          .when().put("/stats/" + firstStatId)
          .then().statusCode(200)
          .body("statName", equalTo("renamedStat"));

      given().header("Authorization", bearer)
          .contentType(ContentType.JSON).body(upd)
          .when().put("/stats/99999999")
          .then().statusCode(400);

      given().header("Authorization", bearer)
          .when().delete("/stats/" + firstStatId)
          .then().statusCode(200)
          .body("message", equalTo("Deleted successfully"));

      given().header("Authorization", bearer)
          .when().delete("/stats/99999999")
          .then().statusCode(400);

      for (int i = 1; i < statIds.size(); i++) {
        given().header("Authorization", bearer)
            .when().delete("/stats/" + statIds.get(i));
      }
    } finally {
      if (gameId != null) silentDeleteGame(gameId);
      silentDeleteTeam(t1);
      silentDeleteTeam(t2);
    }
  }

  @Test
  @Order(6)
  void testUserFullLifecycle() {
    long ts = System.currentTimeMillis();
    String tmpUsername = "DylanTmp_" + ts;
    String tmpEmail = "dyl_" + ts + "@t.com";
    String tmpPassword = "longenoughpw";

    Map<String, Object> create = new HashMap<>();
    create.put("username", tmpUsername);
    create.put("password", tmpPassword);
    create.put("email", tmpEmail);
    create.put("name", "Tmp User");
    create.put("zipcode", 50011);
    create.put("state", "IA");
    create.put("permissions", 0);

    given().contentType(ContentType.JSON).body(create)
        .when().post("/user")
        .then().statusCode(200)
        .body("message", containsString("created"));

    boolean deleted = false;
    try {
      given().contentType(ContentType.JSON).body(create)
          .when().post("/user")
          .then().statusCode(400);

      Map<String, Object> noPw = new HashMap<>(create);
      noPw.remove("password");
      noPw.put("username", tmpUsername + "_b");
      noPw.put("email", "dylb_" + ts + "@t.com");
      given().contentType(ContentType.JSON).body(noPw)
          .when().post("/user")
          .then().statusCode(400);

      given().header("Authorization", bearer)
          .when().get("/user")
          .then().statusCode(200)
          .body("username", equalTo(VALID_USERNAME));

      String tmpBasic = Base64.getEncoder()
          .encodeToString((tmpUsername + ":" + tmpPassword).getBytes());
      String tmpToken = given().header("Authorization", "Basic " + tmpBasic)
          .when().get("/auth/tok")
          .then().statusCode(200)
          .extract().asString();
      String tmpBearer = "Bearer " + tmpToken;

      String newEmail = "newer_" + ts + "@t.com";
      Map<String, Object> emailUpdate = new HashMap<>();
      emailUpdate.put("email", newEmail);
      given().header("Authorization", tmpBearer)
          .contentType(ContentType.JSON).body(emailUpdate)
          .when().put("/user")
          .then().statusCode(200)
          .body("email", equalTo(newEmail));

      Map<String, Object> badPw = new HashMap<>();
      badPw.put("password", "totallyDifferentPw");
      badPw.put("currentPassword", "WRONG");
      given().header("Authorization", tmpBearer)
          .contentType(ContentType.JSON).body(badPw)
          .when().put("/user")
          .then().statusCode(403);

      given().when().delete("/user/" + tmpUsername)
          .then().statusCode(200);
      deleted = true;

      given().when().delete("/user/zzz_no_such_user_xyz_99999")
          .then().statusCode(404);

    } finally {
      if (!deleted) {
        try { given().when().delete("/user/" + tmpUsername); } catch (Exception ignored) {}
      }
    }
  }

  @Test
  @Order(7)
  void testChatSocketsRoundTrip() throws Exception {
    StandardWebSocketClient client = new StandardWebSocketClient();
    WebSocketHttpHeaders headers = new WebSocketHttpHeaders();
    headers.add("Authorization", bearer);

    Long teamId = createTeam("chat");
    try {
      URI teamUri = URI.create("ws://localhost:" + port + "/chat/team/" + teamId);
      WebSocketSession teamSession = client.execute(
          new TextWebSocketHandler() { },
          headers, teamUri).get(5, TimeUnit.SECONDS);

      assertNotNull(teamSession);
      try {
        Thread.sleep(500);
        if (teamSession.isOpen()) {
          teamSession.sendMessage(new TextMessage("hello team"));
          Thread.sleep(300);
        }
      } finally {
        if (teamSession.isOpen()) teamSession.close();
      }

      URI leagueUri = URI.create("ws://localhost:" + port + "/chat/league/" + LEAGUE_ID);
      WebSocketSession leagueSession = client.execute(
          new TextWebSocketHandler() { },
          headers, leagueUri).get(5, TimeUnit.SECONDS);

      assertNotNull(leagueSession);
      try {
        Thread.sleep(500);
        if (leagueSession.isOpen()) {
          try { leagueSession.sendMessage(new TextMessage("hello league")); } catch (Exception ignored) {}
          Thread.sleep(300);
        }
      } finally {
        if (leagueSession.isOpen()) leagueSession.close();
      }
    } finally {
      silentDeleteTeam(teamId);
    }
  }

  @Test
  @Order(8)
  void testUserExtraCoverage() {
    given().when().get("/user").then().statusCode(400);
    given().header("Authorization", "NotBearer abc")
        .when().get("/user").then().statusCode(401);
    given().header("Authorization", "Bearer not-a-real-token-12345")
        .when().get("/user").then().statusCode(400);

    given().contentType(ContentType.JSON).body(new HashMap<>())
        .when().put("/user").then().statusCode(401);
    given().header("Authorization", "NotBearer abc")
        .contentType(ContentType.JSON)
        .body(Map.of("email", "x_" + System.currentTimeMillis() + "@t.com"))
        .when().put("/user").then().statusCode(401);
    given().header("Authorization", "Bearer not-a-real-token-12345")
        .contentType(ContentType.JSON)
        .body(Map.of("email", "x_" + System.currentTimeMillis() + "@t.com"))
        .when().put("/user").then().statusCode(401);

    Map<String, Object> pwNoCurrent = new HashMap<>();
    pwNoCurrent.put("password", "longenoughpw");
    given().header("Authorization", bearer)
        .contentType(ContentType.JSON).body(pwNoCurrent)
        .when().put("/user").then().statusCode(400);

    long ts = System.currentTimeMillis();
    String dupEmail = "dup_" + ts + "@t.com";
    String userA = "DupA_" + ts;
    String userB = "DupB_" + ts;

    Map<String, Object> a = new HashMap<>();
    a.put("username", userA);
    a.put("password", "longenoughpw");
    a.put("email", dupEmail);
    a.put("name", "A");
    a.put("zipcode", 50011);
    a.put("state", "IA");
    a.put("permissions", 0);

    given().contentType(ContentType.JSON).body(a)
        .when().post("/user").then().statusCode(200);

    try {
      Map<String, Object> b = new HashMap<>(a);
      b.put("username", userB);
      given().contentType(ContentType.JSON).body(b)
          .when().post("/user").then().statusCode(400);

      given().contentType(ContentType.JSON).body("{}")
          .when().post("/user").then().statusCode(400);
    } finally {
      try { given().when().delete("/user/" + userA); } catch (Exception ignored) {}
    }
  }

  @Test
  @Order(9)
  void testUserUpdatePasswordAndUsername() {
    long ts = System.currentTimeMillis();
    String tmpUsername = "DylanPwd_" + ts;
    String tmpEmail = "pwd_" + ts + "@t.com";
    String tmpPassword = "longenoughpw";

    Map<String, Object> create = new HashMap<>();
    create.put("username", tmpUsername);
    create.put("password", tmpPassword);
    create.put("email", tmpEmail);
    create.put("name", "Pwd User");
    create.put("zipcode", 50011);
    create.put("state", "IA");
    create.put("permissions", 0);

    given().contentType(ContentType.JSON).body(create)
        .when().post("/user").then().statusCode(200);

    String currentUsername = tmpUsername;
    boolean deleted = false;
    try {
      String basic = Base64.getEncoder()
          .encodeToString((tmpUsername + ":" + tmpPassword).getBytes());
      String tmpToken = given().header("Authorization", "Basic " + basic)
          .when().get("/auth/tok").then().statusCode(200).extract().asString();
      String tmpBearer = "Bearer " + tmpToken;

      String newPassword = "anotherlongpw";
      Map<String, Object> pwUpdate = new HashMap<>();
      pwUpdate.put("password", newPassword);
      pwUpdate.put("currentPassword", tmpPassword);
      given().header("Authorization", tmpBearer)
          .contentType(ContentType.JSON).body(pwUpdate)
          .when().put("/user").then().statusCode(200);

      String basic2 = Base64.getEncoder()
          .encodeToString((tmpUsername + ":" + newPassword).getBytes());
      given().header("Authorization", "Basic " + basic2)
          .when().get("/auth/tok").then().statusCode(200);

      String renamed = tmpUsername + "_v2";
      Map<String, Object> userUpdate = new HashMap<>();
      userUpdate.put("username", renamed);
      given().header("Authorization", tmpBearer)
          .contentType(ContentType.JSON).body(userUpdate)
          .when().put("/user").then().statusCode(200)
          .body("username", equalTo(renamed));
      currentUsername = renamed;

      given().header("Authorization", tmpBearer)
          .contentType(ContentType.JSON).body(new HashMap<>())
          .when().put("/user").then().statusCode(200);

      given().when().delete("/user/" + currentUsername).then().statusCode(200);
      deleted = true;
    } finally {
      if (!deleted) {
        try { given().when().delete("/user/" + currentUsername); } catch (Exception ignored) {}
      }
    }
  }

  @Test
  @Order(10)
  void testUserEntityUnit() {
    User u = new User();
    u.setId(42L);
    u.setUsername("alice");
    u.setEmail("alice@x.com");
    u.setName("Alice");
    u.setZipcode(12345);
    u.setState("IA");
    u.setIfActive(false);

    Password pw = new Password();
    u.setPassword(pw);

    assertEquals(42L, u.getId());
    assertEquals("alice", u.getUsername());
    assertEquals("alice@x.com", u.getEmail());
    assertEquals("Alice", u.getName());
    assertEquals(12345, u.getZipcode());
    assertEquals("IA", u.getState());
    assertFalse(u.isIfActive());
    assertEquals(pw, u.getPassword());

    User u2 = new User("Bob", "bob", "bob@x.com", "TX", 99999, 0L, null);
    assertEquals("Bob", u2.getName());
    assertEquals("bob", u2.getUsername());
    assertEquals("bob@x.com", u2.getEmail());
    assertEquals("TX", u2.getState());
    assertEquals(99999, u2.getZipcode());
    assertTrue(u2.isIfActive());

    User u3 = new User("Carol", "carol", "carol@x.com", "MN", 11111, 0L, null);
    u3.setId(7L);
    assertEquals(7L, u3.getId());
    assertEquals("carol", u3.getUsername());
    assertEquals("carol@x.com", u3.getEmail());
    assertEquals("Carol", u3.getName());
    assertEquals(11111, u3.getZipcode());
    assertEquals("MN", u3.getState());
    assertTrue(u3.isIfActive());
  }

  @Test
  @Order(11)
  void testPasswordEntityUnit() {
    Password p = new Password();
    User u = new User();
    u.setId(5L);
    p.setId(5L);
    p.setUser(u);
    p.setPassword("secret");

    assertEquals(5L, p.getId());
    assertEquals(u, p.getUser());
    assertEquals("secret", p.getPassword());

    p.setPassword("rotated");
    assertEquals("rotated", p.getPassword());
  }

  @Test
  @Order(12)
  void testUserRecords() {
    UserDTO dto = new UserDTO(1L, "u", "e@e.com", 0L);
    assertEquals(1L, dto.id());
    assertEquals("u", dto.username());
    assertEquals("e@e.com", dto.email());

    UserUpdateDTO upd = new UserUpdateDTO(
        "uname", "e@e.com", "cur", "Name", 12345, "IA", 0L, "newpassword");
    assertEquals("uname", upd.username());
    assertEquals("e@e.com", upd.email());
    assertEquals("cur", upd.currentPassword());
    assertEquals("Name", upd.name());
    assertEquals(12345, upd.zipcode());
    assertEquals("IA", upd.state());
    assertEquals("newpassword", upd.password());

    UserUpdateDTO copy = new UserUpdateDTO(
        "uname", "e@e.com", "cur", "Name", 12345, "IA", 0L, "newpassword");
    assertEquals(upd, copy);
    assertEquals(upd.hashCode(), copy.hashCode());
    assertNotNull(upd.toString());

    UserUpdateDTO different = new UserUpdateDTO(
        "other", "e@e.com", "cur", "Name", 12345, "IA", 0L, "newpassword");
    assertNotEquals(upd, different);
  }

  private Long createTeam(String tag) {
    String name = "DylanTmp_" + tag + "_" + System.currentTimeMillis();
    Map<String, Object> body = new HashMap<>();
    body.put("teamName", name);
    body.put("sport", "Basketball");
    body.put("leagueId", LEAGUE_ID);

    return given()
        .header("Authorization", bearer)
        .contentType(ContentType.JSON).body(body)
        .when().post("/team")
        .then().statusCode(200)
        .extract().jsonPath().getLong("id");
  }

  private io.restassured.response.ValidatableResponse postGame(Map<String, Object> body) {
    return given()
        .header("Authorization", bearer)
        .contentType(ContentType.JSON).body(body)
        .when().post("/games")
        .then();
  }

  private Long findGameIdByLocation(String location) {
    List<Long> ids = given()
        .header("Authorization", bearer)
        .when().get("/games/league/" + LEAGUE_ID)
        .then().statusCode(200)
        .extract().jsonPath()
        .getList("findAll { it.location == '" + location + "' }.id", Long.class);
    return ids.isEmpty() ? null : ids.get(0);
  }

  private void silentDeleteTeam(Long id) {
    if (id == null) return;
    try {
      given().header("Authorization", bearer)
          .when().delete("/team/" + id);
    } catch (Exception ignored) { }
  }

  private void silentDeleteGame(Long id) {
    if (id == null) return;
    try {
      given().header("Authorization", bearer)
          .when().delete("/games/" + id);
    } catch (Exception ignored) { }
  }
}