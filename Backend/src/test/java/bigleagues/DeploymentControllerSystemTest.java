package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import io.restassured.RestAssured;

import bigleagues.users.User;
import bigleagues.users.UserRepository;
import bigleagues.users.Password;
import bigleagues.admin.keys.KeyService;
import bigleagues.auth.RefreshTokenRepository;

import java.util.Base64;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
@TestPropertySource(properties = {"deploy.env.path=target/test-config.env"})
public class DeploymentControllerSystemTest {

    @LocalServerPort
    private int port;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private KeyService keyService;

    private String adminToken;
    private String normalToken;
    
    private final Path testEnvFile = Paths.get("target/test-config.env");

    @BeforeAll
    void setupAll() {
        RestAssured.port = port;
    }

    @BeforeEach
    void setup() throws Exception {
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();

        Files.deleteIfExists(testEnvFile);

        keyService.getActiveKey("accessToken");

        seedUser("DevOps_Dave", "dave@deploy.com", Long.MAX_VALUE);
        seedUser("Basic_Bob", "bob@builder.com", 0L);

        adminToken = getRealToken("DevOps_Dave", "fart123");
        normalToken = getRealToken("Basic_Bob", "fart123");
    }

    @Test
    @Order(1)
    void testDeploy_AsAdmin_Success() throws Exception {
        given()
            .header("Authorization", "Bearer " + adminToken)
            .queryParam("branch", "feature-branch-42")
        .when()
            .post("/admin/deploy")
        .then()
            .statusCode(200)
            .body(containsString("Pulling branch 'feature-branch-42'"));

        assertTrue(Files.exists(testEnvFile), "The environment file should have been created");
        String fileContent = Files.readString(testEnvFile);
        assertEquals("GIT_BRANCH=feature-branch-42\n", fileContent);
    }

    @Test
    @Order(2)
    void testDeploy_DefaultBranch_Success() throws Exception {
        given()
            .header("Authorization", "Bearer " + adminToken)
        .when()
            .post("/admin/deploy")
        .then()
            .statusCode(200)
            .body(containsString("Pulling branch 'main'"));

        String fileContent = Files.readString(testEnvFile);
        assertEquals("GIT_BRANCH=main\n", fileContent);
    }

    @Test
    @Order(3)
    void testDeploy_InvalidBranchName_BadRequest() {
        given()
            .header("Authorization", "Bearer " + adminToken)
            .queryParam("branch", "rm -rf /")
        .when()
            .post("/admin/deploy")
        .then()
            .statusCode(400)
            .body(equalTo("Invalid branch name format."));
            
        assertFalse(Files.exists(testEnvFile), "File should not be written on bad request");
    }

    @Test
    @Order(4)
    void testDeploy_AsNormalUser_Forbidden() {
        given()
            .header("Authorization", "Bearer " + normalToken)
            .queryParam("branch", "main")
        .when()
            .post("/admin/deploy")
        .then()
            .statusCode(403)
            .body(containsString("do not have permission"));
    }

    @Test
    @Order(5)
    void testDeploy_MissingToken_Unauthorized() {
        given()
        .when()
            .post("/admin/deploy")
        .then()
            .statusCode(anyOf(is(400), is(401)));
    }

    private User seedUser(String username, String email, Long permissions) {
        User u = new User();
        u.setUsername(username);
        u.setEmail(email);
        u.setPermissions(permissions);
        u.setIfActive(true); 
        Password p = new Password();
        p.setPassword("fart123");
        u.setPassword(p);
        p.setUser(u);
        return userRepository.save(u);
    }

    private String getRealToken(String username, String password) {
        String basicAuthPayload = Base64.getEncoder().encodeToString((username + ":" + password).getBytes());
        String rawResponse = given()
            .header("Authorization", "Basic " + basicAuthPayload)
        .when()
            .get("/auth/tok")
        .then()
            .statusCode(200)
            .extract().asString();
            
        Pattern jwtPattern = Pattern.compile("(eyJ[a-zA-Z0-9_-]+\\.[a-zA-Z0-9_-]+\\.[a-zA-Z0-9_-]+)");
        Matcher matcher = jwtPattern.matcher(rawResponse);
        
        if (matcher.find()) {
            return matcher.group(1);
        }
        return rawResponse.replaceAll("\"", "").trim();
    }
}
