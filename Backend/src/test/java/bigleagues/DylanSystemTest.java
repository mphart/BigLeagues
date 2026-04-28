package bigleagues;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.*;

import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class DylanSystemTest {

    //config
    private static final String BASE_URL  = "http://localhost";
    @LocalServerPort
    private int port;
    private static final String USERNAME  = "Bill";
    private static final String PASSWORD  = "yes";
    private static final Long   LEAGUE_ID = 13L;
    private static final Long   USER_ID   = 10L;   // used for stats (Bill himself)
    private static final Long   TEAM_MEMBER_USER_ID = 5L; // a different user, so add-to-team isn't a duplicate of the OWNER

    private static String bearer; // "Bearer <token>"

    // SETUP: log in once, reuse the bearer token across all tests
    @BeforeAll
    void authenticate() {
        RestAssured.baseURI = BASE_URL;
        RestAssured.port    = port;

        String basic = Base64.getEncoder()
                .encodeToString((USERNAME + ":" + PASSWORD).getBytes());

        String token = given()
                .header("Authorization", "Basic " + basic)
                .when()
                .get("/auth/tok")
                .then()
                .statusCode(200)
                .extract().asString();

        assertNotNull(token);
        assertEquals(false, token.isBlank(), "Auth token came back blank");
        bearer = "Bearer " + token;
    }

    // TEST 1: Full game lifecycle — create, read, update, delete
    // Hits: POST /games, GET /games/league/{id}, GET /games/{id},
    //       PUT /games/{id}, DELETE /games/{id}, GET /games/{id} (404)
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
            create.put("time",    "2030-06-01T18:00:00Z");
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
                    .body("team1ID",  equalTo(team1Id.intValue()))
                    .body("team2ID",  equalTo(team2Id.intValue()))
                    .body("status",   equalTo("SCHEDULED"));

            Map<String, Object> update = new HashMap<>();
            update.put("status",        "COMPLETED");
            update.put("winningTeamID", team1Id);
            update.put("location",      "UpdatedGym");

            given()
                    .header("Authorization", bearer)
                    .contentType(ContentType.JSON)
                    .body(update)
                    .when()
                    .put("/games/" + gameId)
                    .then()
                    .statusCode(200)
                    .body("status",        equalTo("COMPLETED"))
                    .body("location",      equalTo("UpdatedGym"))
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

    // TEST 2: Game validation & error paths
    @Test
    @Order(2)
    void testGameValidationErrors() {
        given()
                .contentType(ContentType.JSON)
                .body("{}")
                .when()
                .post("/games")
                .then()
                .statusCode(401);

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
        bad.put("team1ID",  999L);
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
    // TEST 3: Extra Game coverage
    //   - GET /games (list all)
    //   - GET /games/upcoming (success path)
    //   - 401 paths on GET /games, GET /games/{id}, GET /games/league/{id},
    //     GET /games/upcoming, PUT /games/{id}, DELETE /games/{id}
    //   - Malformed Bearer token -> 401 (IllegalArgumentException branch)
    //   - PUT branches that update only `time` and only `location`
    @Test
    @Order(3)
    void testGameExtraCoverage() {
        // GET /games (list all) — never called before
        given().header("Authorization", bearer)
                .when().get("/games")
                .then().statusCode(200);

        // GET /games/upcoming — make a future game first so we get a 200
        Long t1 = createTeam("u1");
        Long t2 = createTeam("u2");
        Long gameId = null;
        try {
            String loc = "UpcomingGym_" + System.currentTimeMillis();
            Map<String, Object> create = new HashMap<>();
            create.put("leagueID", LEAGUE_ID);
            create.put("team1ID", t1);
            create.put("team2ID", t2);
            create.put("time", "2030-12-01T18:00:00Z"); // far-future
            create.put("location", loc);
            postGame(create).statusCode(200);
            gameId = findGameIdByLocation(loc);

            // Should now find at least one upcoming game
            given().header("Authorization", bearer)
                    .when().get("/games/upcoming")
                    .then().statusCode(200)
                    .body("size()", greaterThanOrEqualTo(1));

            // --- 401 paths on GETs (no auth header) ---
            given().when().get("/games").then().statusCode(401);
            given().when().get("/games/" + gameId).then().statusCode(401);
            given().when().get("/games/league/" + LEAGUE_ID).then().statusCode(401);
            given().when().get("/games/upcoming").then().statusCode(401);
            given().when().delete("/games/" + gameId).then().statusCode(401);
            given().contentType(ContentType.JSON).body(new HashMap<>())
                    .when().put("/games/" + gameId).then().statusCode(401);

            // --- Malformed Bearer token -> 401 (hits the IllegalArgumentException catch) ---
            given().header("Authorization", "Bearer not-a-real-token-12345")
                    .when().get("/games")
                    .then().statusCode(401);

            // --- PUT updating only `time` (covers the time-only branch) ---
            Map<String, Object> timeOnly = new HashMap<>();
            timeOnly.put("time", "2031-01-15T20:00:00Z");
            given().header("Authorization", bearer)
                    .contentType(ContentType.JSON).body(timeOnly)
                    .when().put("/games/" + gameId)
                    .then().statusCode(200);

            // --- PUT updating only `location` (covers the location-only branch) ---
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

    // TEST 4: Team lifecycle
    @Test
    @Order(4)
    void testTeamFullLifecycle() {
        String teamName = "DylanTeam_" + System.currentTimeMillis();

        Map<String, Object> create = new HashMap<>();
        create.put("teamName", teamName);
        create.put("sport",    "Soccer");
        create.put("leagueId", LEAGUE_ID);

        Long teamId = given()
                .header("Authorization", bearer)
                .contentType(ContentType.JSON).body(create)
                .when().post("/team")
                .then().statusCode(200)
                .body("name",  equalTo(teamName))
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
            member.put("userId",     TEAM_MEMBER_USER_ID);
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
            update.put("sport",    "Hockey");

            given().header("Authorization", bearer)
                    .contentType(ContentType.JSON).body(update)
                    .when().put("/team/" + teamId)
                    .then().statusCode(200)
                    .body("name",  equalTo(renamed))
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

    // TEST 5: Stats lifecycle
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
            teamScore.put("gameID",    gameId);
            teamScore.put("statName",  "team1Score");
            teamScore.put("statValue", 78);

            Map<String, Object> playerStat = new HashMap<>();
            playerStat.put("gameID",    gameId);
            playerStat.put("userID",    USER_ID);
            playerStat.put("statName",  "points");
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
            badGame.put("gameID",   99999999L);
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
            upd.put("statName",  "renamedStat");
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

    //HEPLER METHODS
    private Long createTeam(String tag) {
        String name = "DylanTmp_" + tag + "_" + System.currentTimeMillis();
        Map<String, Object> body = new HashMap<>();
        body.put("teamName", name);
        body.put("sport",    "Basketball");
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