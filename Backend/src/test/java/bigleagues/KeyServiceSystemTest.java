package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import bigleagues.admin.keys.KeyEntity;
import bigleagues.admin.keys.KeyRepository;
import bigleagues.admin.keys.KeyService;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
public class KeyServiceSystemTest {

    @Autowired
    private KeyService keyService;

    @Autowired
    private KeyRepository keyRepository;

    @BeforeEach
    void setup() {
        keyRepository.deleteAll();
    }

    @Test
    @Order(1)
    void testGetActiveKey_generatesIfMissing() {
        // No keys exist yet -- getActiveKey should generate one
        assertEquals(0, keyRepository.count(), "DB should be empty before call");

        KeyEntity key = keyService.getActiveKey("accessToken");

        assertNotNull(key, "Active key should be generated");
        assertEquals("accessToken", key.getDomain(), "Domain should match the request");
        assertNotNull(key.getKeyId(), "Generated key must have a hashed keyId");
        assertEquals(32, key.getKey().length, "Key bytes should be 32 (HMAC-SHA256 size)");
        assertTrue(key.getExp().isAfter(Instant.now()), "Newly generated key must not already be expired");
        assertEquals(1, keyRepository.count(), "DB should have exactly one row after generation");
    }

    @Test
    @Order(2)
    void testGetActiveKey_returnsCachedWhenFresh() {
        KeyEntity first = keyService.getActiveKey("accessToken");
        KeyEntity second = keyService.getActiveKey("accessToken");

        assertEquals(first.getId(), second.getId(),
                "Subsequent calls within rotation window should return the same key");
        assertEquals(1, keyRepository.count(),
                "No new key should be generated when current one is still fresh");
    }

    @Test
    @Order(3)
    void testGetActiveKey_separateDomains() {
        KeyEntity accessKey = keyService.getActiveKey("accessToken");
        KeyEntity refreshKey = keyService.getActiveKey("refreshToken");

        assertNotEquals(accessKey.getId(), refreshKey.getId(),
                "Different domains should produce different keys");
        assertEquals("accessToken", accessKey.getDomain());
        assertEquals("refreshToken", refreshKey.getDomain());
        assertEquals(2, keyRepository.count(), "Two domains should yield two keys");
    }

    @Test
    @Order(4)
    void testGetKey_byKeyId_success() {
        KeyEntity active = keyService.getActiveKey("accessToken");

        KeyEntity fetched = keyService.getKey("accessToken", active.getKeyId());

        assertNotNull(fetched, "Should find key by domain + keyId");
        assertEquals(active.getId(), fetched.getId());
    }

    @Test
    @Order(5)
    void testGetKey_unknownKeyIdReturnsNull() {
        keyService.getActiveKey("accessToken"); // Make sure something exists in DB

        KeyEntity fetched = keyService.getKey("accessToken", "this-keyhash-does-not-exist");
        assertNull(fetched, "Unknown keyId should return null");
    }

    @Test
    @Order(6)
    void testGetKey_wrongDomainReturnsNull() {
        KeyEntity active = keyService.getActiveKey("accessToken");

        KeyEntity wrongDomain = keyService.getKey("refreshToken", active.getKeyId());
        assertNull(wrongDomain, "Looking up a real keyId under the wrong domain should return null");
    }

    @Test
    @Order(7)
    void testForceRotateKey_alwaysGeneratesNew() {
        KeyEntity first = keyService.getActiveKey("accessToken");
        KeyEntity rotated = keyService.forceRotateKey("accessToken");

        assertNotEquals(first.getId(), rotated.getId(),
                "forceRotateKey should always generate a brand-new key");
        assertNotEquals(first.getKeyId(), rotated.getKeyId(),
                "Rotated key should have a different hash");
        assertEquals(2, keyRepository.count(), "Both keys should now be in the DB");
    }

    @Test
    @Order(8)
    void testCleanupExpiredKeys_removesExpired() throws Exception {
        // Generate one healthy key
        keyService.getActiveKey("accessToken");

        // Inject a fake expired key directly via the constructor
        KeyEntity expired = new KeyEntity(
                "accessToken",
                "expired-fake-keyhash",
                new byte[32],
                Instant.now().minusSeconds(7200),
                Instant.now().minusSeconds(3600)); // already expired
        keyRepository.save(expired);

        assertEquals(2, keyRepository.count(), "Should have 2 keys before cleanup");

        int removed = keyService.cleanupExpiredKeys();
        assertEquals(1, removed, "cleanupExpiredKeys should report 1 row removed");
        assertEquals(1, keyRepository.count(), "Only the active key should remain");
    }

    @Test
    @Order(9)
    void testGetKey_expiredKeyReturnsNull() {
        // Inject an expired key and verify getKey filters it out
        KeyEntity expired = new KeyEntity(
                "accessToken",
                "stale-keyhash",
                new byte[32],
                Instant.now().minusSeconds(7200),
                Instant.now().minusSeconds(3600));
        keyRepository.save(expired);

        KeyEntity fetched = keyService.getKey("accessToken", "stale-keyhash");
        assertNull(fetched, "Expired key should NOT be returned even when matching by id");
    }

    @Test
    @Order(10)
    void testRepositoryMethods_findByDomainOrderByIatDesc() {
        keyService.forceRotateKey("accessToken");
        // Sleep briefly so iat differs reliably
        try { Thread.sleep(10); } catch (InterruptedException ignored) {}
        KeyEntity newer = keyService.forceRotateKey("accessToken");

        List<KeyEntity> ordered = keyRepository.findByDomainOrderByIatDesc("accessToken");
        assertEquals(2, ordered.size());
        assertEquals(newer.getId(), ordered.get(0).getId(),
                "Most recent key should be first when ordering by iat desc");
    }

    @Test
    @Order(11)
    void testRepositoryMethods_countByExpBefore() {
        // Insert one expired key, one fresh key
        KeyEntity expired = new KeyEntity(
                "accessToken",
                "ancient-key",
                new byte[32],
                Instant.now().minusSeconds(7200),
                Instant.now().minusSeconds(3600));
        keyRepository.save(expired);

        keyService.getActiveKey("accessToken"); // fresh

        int expiredCount = keyRepository.countByExpBefore(Instant.now());
        assertEquals(1, expiredCount, "Should count exactly 1 expired key");
    }
}