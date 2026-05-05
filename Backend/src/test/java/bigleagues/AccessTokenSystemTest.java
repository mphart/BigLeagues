package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import bigleagues.admin.keys.KeyEntity;
import bigleagues.admin.keys.KeyRepository;
import bigleagues.admin.keys.KeyService;
import bigleagues.auth.AccessToken;
import bigleagues.auth.RefreshTokenRepository;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import bigleagues.users.Password;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
public class AccessTokenSystemTest {

    @Autowired
    private KeyService keyService;

    @Autowired
    private KeyRepository keyRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    private KeyEntity activeKey;
    private User mosesAlot;

    @BeforeEach
    void setup() {
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
        keyRepository.deleteAll();

        activeKey = keyService.getActiveKey("accessToken");
        mosesAlot = seedUser("Moses_Alot", "moses@alot.com");
    }

    @Test
    @Order(1)
    void testTokenRoundTrip_signAndParse() {
        AccessToken issued = new AccessToken(mosesAlot.getId(), 0L, activeKey);
        String tokenStr = issued.toBase64String();

        // Format check: header.payload.signature
        String[] parts = tokenStr.split("\\.");
        assertEquals(3, parts.length, "JWT should have exactly 3 dot-separated parts");

        AccessToken parsed = AccessToken.parse(tokenStr, keyService);
        assertNotNull(parsed, "Round-tripped token should parse cleanly");
        assertEquals(mosesAlot.getId(), parsed.getRequiredContent().getSub(),
                "Subject should survive the round trip");
    }

    @Test
    @Order(2)
    void testParse_invalidFormatThrows() {
        // Garbage input with wrong number of segments
        assertThrows(IllegalArgumentException.class,
                () -> AccessToken.parse("this.is.not.a.real.jwt", keyService),
                "Token with wrong segment count should throw IllegalArgumentException");
    }

    @Test
    @Order(3)
    void testParse_singleSegmentThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> AccessToken.parse("justOneBigBlob", keyService),
                "Single-segment input is not a valid JWT");
    }

    @Test
    @Order(4)
    void testParse_unknownKidThrowsSecurity() {
        // Build a JWT signed with a key that we then forcibly remove from the DB
        AccessToken issued = new AccessToken(mosesAlot.getId(), 0L, activeKey);
        String tokenStr = issued.toBase64String();

        // Wipe the key, simulating a restart / rotation
        keyRepository.deleteAll();

        assertThrows(SecurityException.class,
                () -> AccessToken.parse(tokenStr, keyService),
                "Token signed with an unknown/missing kid should fail signature lookup");
    }

    @Test
    @Order(5)
    void testParse_tamperedSignatureThrows() {
        AccessToken issued = new AccessToken(mosesAlot.getId(), 0L, activeKey);
        String tokenStr = issued.toBase64String();

        // Tamper with the signature segment
        String[] parts = tokenStr.split("\\.");
        String tampered = parts[0] + "." + parts[1] + "." + "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA";

        // Either SecurityException directly or wrapped in RuntimeException
        assertThrows(Exception.class, () -> AccessToken.parse(tampered, keyService),
                "Tampered signature should be rejected");
    }

    @Test
    @Order(6)
    void testGetUser_validHeader() {
        AccessToken issued = new AccessToken(mosesAlot.getId(), 0L, activeKey);
        String header = "Bearer " + issued.toBase64String();

        User found = AccessToken.getUser(userRepository, header, keyService);
        assertNotNull(found, "Valid Bearer header should resolve to a user");
        assertEquals(mosesAlot.getId(), found.getId());
        assertEquals("Moses_Alot", found.getUsername());
    }

    @Test
    @Order(7)
    void testGetUser_nullHeaderReturnsNull() {
        User found = AccessToken.getUser(userRepository, null, keyService);
        assertNull(found, "Null Authorization header should return null");
    }

    @Test
    @Order(8)
    void testGetUser_subPointsToMissingUserReturnsNull() {
        // Issue a token for an arbitrary user id that does not exist in the DB
        AccessToken issued = new AccessToken(99999999L, 0L, activeKey);
        String header = "Bearer " + issued.toBase64String();

        User found = AccessToken.getUser(userRepository, header, keyService);
        assertNull(found, "If sub points at a non-existent user, getUser should return null");
    }

    @Test
    @Order(9)
    void testRequiredContent_payloadFieldsPopulated() {
        long scope = 42L;
        AccessToken issued = new AccessToken(mosesAlot.getId(), scope, activeKey);
        String tokenStr = issued.toBase64String();

        AccessToken parsed = AccessToken.parse(tokenStr, keyService);

        assertEquals(mosesAlot.getId(), parsed.getRequiredContent().getSub(), "sub should match");
        assertEquals(scope, parsed.getRequiredContent().getScope(), "scope should match");
        assertTrue(parsed.getRequiredContent().getExp() > parsed.getRequiredContent().getIat(),
                "exp must be after iat");
    }

    // --- Helpers ---

    private User seedUser(String username, String email) {
        User u = new User();
        u.setUsername(username);
        u.setEmail(email);
        u.setPermissions(0L);
        Password p = new Password();
        p.setPassword("fart123");
        u.setPassword(p);
        p.setUser(u);
        return userRepository.save(u);
    }
}