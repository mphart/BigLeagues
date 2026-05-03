package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;

import bigleagues.leagues.rules.LeagueRule;
import bigleagues.leagues.rules.LeagueRuleRepository;
import bigleagues.leagues.rules.LeagueRule.LeagueRuleDTO;
import bigleagues.leagues.League;
import bigleagues.leagues.LeagueRepository;
import bigleagues.leagues.LeagueMember;
import bigleagues.leagues.LeagueMemberRepository;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import bigleagues.users.Password;
import bigleagues.admin.keys.KeyService;
import bigleagues.auth.RefreshTokenRepository;

import java.util.Base64;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
public class LeagueRuleControllerSystemTest {

    @LocalServerPort
    private int port;

    @Autowired
    private LeagueRuleRepository leagueRuleRepository;

    @Autowired
    private LeagueRepository leagueRepository;

    @Autowired
    private LeagueMemberRepository leagueMemberRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private KeyService keyService;

    private User adminHugh;
    private User normalAnita;
    private User nobodyBen;
    private League saltySpitoon;

    private String adminToken;
    private String anitaToken;
    private String benToken;

    @BeforeAll
    void setupAll() {
        RestAssured.port = port;
    }

    @BeforeEach
    void setup() {
        // Nuke the database in correct foreign-key order
        refreshTokenRepository.deleteAll();
        leagueRuleRepository.deleteAll();
        leagueMemberRepository.deleteAll();
        leagueRepository.deleteAll();
        userRepository.deleteAll();

        // Initialize the JWT keys (Added refreshToken key based on your AuthController)
        keyService.getActiveKey("accessToken");
        keyService.getActiveKey("refreshToken");

        // Seed Users
        adminHugh = seedUser("Hugh_Jass", "hugh@jass.com", 1L);
        normalAnita = seedUser("Anita_Bath", "anita@bath.com", 0L);
        nobodyBen = seedUser("Ben_Dover", "ben@dover.com", 0L);

        // Seed League and Members
        saltySpitoon = seedLeague("The Salty Spitoon", adminHugh);
        seedLeagueMember(saltySpitoon, normalAnita, 64L);

        // Generate Real Tokens using JSON Path extraction
        adminToken = getRealToken("Hugh_Jass", "fart123");
        anitaToken = getRealToken("Anita_Bath", "fart123");
        benToken = getRealToken("Ben_Dover", "fart123");
    }

    @Test
    @Order(1)
    void testPostLeagueRule_AsGlobalAdmin_Success() {
        LeagueRuleDTO newRule = new LeagueRuleDTO(null, saltySpitoon.getId(), "No Weenies Allowed");

        given()
                .header("Authorization", "Bearer " + adminToken)
                .contentType(ContentType.JSON)
                .body(newRule)
                .when()
                .post("/league/" + saltySpitoon.getId() + "/rule")
                .then()
                .statusCode(200)
                .body("rule", equalTo("No Weenies Allowed"));
    }

    @Test
    @Order(2)
    void testPostLeagueRule_AsLeagueMemberAdmin_Success() {
        LeagueRuleDTO newRule = new LeagueRuleDTO(null, saltySpitoon.getId(), "Must eat bowl of nails for breakfast");

        given()
                .header("Authorization", "Bearer " + anitaToken)
                .contentType(ContentType.JSON)
                .body(newRule)
                .when()
                .post("/league/" + saltySpitoon.getId() + "/rule")
                .then()
                .statusCode(200);
    }

    @Test
    @Order(3)
    void testPostLeagueRule_Forbidden() {
        LeagueRuleDTO newRule = new LeagueRuleDTO(null, saltySpitoon.getId(), "Super Weenie Hut Jr rules apply");

        given()
                .header("Authorization", "Bearer " + benToken)
                .contentType(ContentType.JSON)
                .body(newRule)
                .when()
                .post("/league/" + saltySpitoon.getId() + "/rule")
                .then()
                .statusCode(403);
    }

    @Test
    @Order(4)
    void testGetLeagueRules_Success() {
        LeagueRule rule = new LeagueRule(saltySpitoon, "No crying on Thursdays");
        leagueRuleRepository.save(rule);

        given()
                .header("Authorization", "Bearer " + anitaToken)
                .when()
                .get("/league/" + saltySpitoon.getId() + "/rules")
                .then()
                .statusCode(200)
                .body("size()", greaterThanOrEqualTo(1))
                .body("[0].rule", equalTo("No crying on Thursdays"));
    }

    @Test
    @Order(5)
    void testUpdateLeagueRule_Success() {
        LeagueRule rule = new LeagueRule(saltySpitoon, "Old Rule");
        LeagueRule savedRule = leagueRuleRepository.save(rule);

        LeagueRuleDTO updatedRule = new LeagueRuleDTO(savedRule.getId(), saltySpitoon.getId(), "New Hotness Rule");

        given()
                .header("Authorization", "Bearer " + adminToken)
                .contentType(ContentType.JSON)
                .body(updatedRule)
                .when()
                .put("/league/" + saltySpitoon.getId() + "/rule/" + savedRule.getId())
                .then()
                .statusCode(200)
                .body("rule", equalTo("New Hotness Rule"));
    }

    @Test
    @Order(6)
    void testDeleteLeagueRule_Success() {
        LeagueRule rule = new LeagueRule(saltySpitoon, "Rule to be deleted");
        LeagueRule savedRule = leagueRuleRepository.save(rule);

        given()
                .header("Authorization", "Bearer " + adminToken)
                .when()
                .delete("/league/" + saltySpitoon.getId() + "/rule/" + savedRule.getId())
                .then()
                .statusCode(200);
    }

    // --- Helpers ---

    private User seedUser(String username, String email, Long permissions) {
        User u = new User();
        u.setUsername(username);
        u.setEmail(email);
        u.setPermissions(permissions);
        u.setIfActive(true);
        u.setState("IA");
        u.setZipcode(50010);
        Password p = new Password();
        p.setPassword("fart123");
        u.setPassword(p);
        p.setUser(u);
        return userRepository.save(u);
    }

    private League seedLeague(String name, User commissioner) {
        String uniqueName = name + " " + UUID.randomUUID().toString().substring(0, 5);
        League l = new League(uniqueName, commissioner, commissioner, 69420, "TX", true, "Tough Guy Stuff");
        return leagueRepository.save(l);
    }

    private LeagueMember seedLeagueMember(League league, User user, Long localPermissions) {
        LeagueMember lm = new LeagueMember();
        lm.setLeague(league);
        lm.setUser(user);
        lm.setPermissions(localPermissions);
        return leagueMemberRepository.save(lm);
    }

    private String getRealToken(String username, String password) {
        String basicAuthPayload = Base64.getEncoder().encodeToString((username + ":" + password).getBytes());
        return given()
                .header("Authorization", "Basic " + basicAuthPayload)
                .when()
                .get("/auth/tok")
                .then()
                .statusCode(200)
                .extract().jsonPath().getString("accessToken"); // <-- The clean, 100% reliable extraction method
    }
}