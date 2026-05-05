package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;

import bigleagues.admin.keys.KeyEntity;
import bigleagues.admin.keys.KeyRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
public class KeyEntitySystemTest {

    @Autowired
    private KeyRepository keyRepository;

    @BeforeEach
    void setup() {
        keyRepository.deleteAll();
    }

    @Test
    @Order(1)
    void testFiveArgConstructor_setsFields() {
        Instant now = Instant.now();
        Instant exp = now.plusSeconds(3600);
        byte[] keyBytes = new byte[32];
        for (int i = 0; i < 32; i++) keyBytes[i] = (byte) i;

        KeyEntity key = new KeyEntity("accessToken", "deadbeef-keyhash", keyBytes, now, exp);

        assertEquals("accessToken", key.getDomain());
        assertEquals("deadbeef-keyhash", key.getKeyId());
        assertArrayEquals(keyBytes, key.getKey());
        assertEquals(now, key.getIat());
        assertEquals(exp, key.getExp());
        assertNull(key.getId(), "ID should be null until persisted");
    }

    @Test
    @Order(2)
    void testNoArgsConstructor() {
        KeyEntity empty = new KeyEntity();
        assertNull(empty.getId());
        assertNull(empty.getDomain());
        assertNull(empty.getKeyId());
        assertNull(empty.getKey());
        assertNull(empty.getIat());
        assertNull(empty.getExp());
    }

    @Test
    @Order(3)
    void testKeyEntity_persistsCorrectly() {
        KeyEntity key = new KeyEntity(
                "refreshToken",
                "fresh-keyhash-1",
                new byte[]{1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16,
                           17, 18, 19, 20, 21, 22, 23, 24, 25, 26, 27, 28, 29, 30, 31, 32},
                Instant.now(),
                Instant.now().plusSeconds(3600));

        KeyEntity saved = keyRepository.saveAndFlush(key);

        assertNotNull(saved.getId(), "ID should be generated on save");
        assertEquals("refreshToken", saved.getDomain());
        assertEquals("fresh-keyhash-1", saved.getKeyId());
        assertEquals(32, saved.getKey().length);
    }

    @Test
    @Order(4)
    void testUniqueKeyIdConstraint() {
        Instant now = Instant.now();
        Instant exp = now.plusSeconds(3600);

        KeyEntity first = new KeyEntity("accessToken", "duplicate-hash", new byte[32], now, exp);
        keyRepository.saveAndFlush(first);

        KeyEntity duplicate = new KeyEntity("refreshToken", "duplicate-hash", new byte[32], now, exp);

        assertThrows(DataIntegrityViolationException.class,
                () -> keyRepository.saveAndFlush(duplicate),
                "keyId column has a UNIQUE constraint");
    }

    @Test
    @Order(5)
    void testFindByDomainAndKeyId_present() {
        KeyEntity saved = keyRepository.saveAndFlush(new KeyEntity(
                "accessToken", "lookup-hash", new byte[32],
                Instant.now(), Instant.now().plusSeconds(3600)));

        Optional<KeyEntity> found = keyRepository.findByDomainAndKeyId("accessToken", "lookup-hash");
        assertTrue(found.isPresent());
        assertEquals(saved.getId(), found.get().getId());
    }

    @Test
    @Order(6)
    void testFindByDomainAndKeyId_absent() {
        Optional<KeyEntity> found = keyRepository.findByDomainAndKeyId("accessToken", "ghost-hash");
        assertTrue(found.isEmpty());
    }

    @Test
    @Order(7)
    void testFindLatestByDomain_returnsNewest() {
        Instant baseTime = Instant.now().minusSeconds(7200);

        KeyEntity older = new KeyEntity("accessToken", "older-hash", new byte[32],
                baseTime, baseTime.plusSeconds(3600));
        KeyEntity newer = new KeyEntity("accessToken", "newer-hash", new byte[32],
                baseTime.plusSeconds(1800), baseTime.plusSeconds(5400));

        keyRepository.save(older);
        keyRepository.save(newer);
        keyRepository.flush();

        Optional<KeyEntity> latest = keyRepository.findLatestByDomain("accessToken");
        assertTrue(latest.isPresent());
        assertEquals("newer-hash", latest.get().getKeyId(),
                "findLatestByDomain should return the row with highest iat");
    }

    @Test
    @Order(8)
    void testFindLatestByDomain_noKeysReturnsEmpty() {
        Optional<KeyEntity> latest = keyRepository.findLatestByDomain("ghostDomain");
        assertTrue(latest.isEmpty());
    }

    @Test
    @Order(9)
    void testFindByDomainOrderByIatDesc_returnsOrdered() {
        Instant baseTime = Instant.now();

        KeyEntity middle = new KeyEntity("accessToken", "middle-hash", new byte[32],
                baseTime.minusSeconds(1800), baseTime.plusSeconds(1800));
        KeyEntity oldest = new KeyEntity("accessToken", "oldest-hash", new byte[32],
                baseTime.minusSeconds(3600), baseTime);
        KeyEntity newest = new KeyEntity("accessToken", "newest-hash", new byte[32],
                baseTime.minusSeconds(60), baseTime.plusSeconds(3540));

        keyRepository.save(oldest);
        keyRepository.save(newest);
        keyRepository.save(middle);
        keyRepository.flush();

        List<KeyEntity> ordered = keyRepository.findByDomainOrderByIatDesc("accessToken");
        assertEquals(3, ordered.size());
        assertEquals("newest-hash", ordered.get(0).getKeyId());
        assertEquals("middle-hash", ordered.get(1).getKeyId());
        assertEquals("oldest-hash", ordered.get(2).getKeyId());
    }

    @Test
    @Order(10)
    void testDeleteByExpBefore_removesExpiredOnly() {
        Instant now = Instant.now();
        KeyEntity expired = new KeyEntity("accessToken", "expired-hash", new byte[32],
                now.minusSeconds(7200), now.minusSeconds(3600));
        KeyEntity fresh = new KeyEntity("accessToken", "fresh-hash", new byte[32],
                now, now.plusSeconds(3600));
        keyRepository.save(expired);
        keyRepository.save(fresh);
        keyRepository.flush();

        keyRepository.deleteByExpBefore(now);
        keyRepository.flush();

        List<KeyEntity> remaining = keyRepository.findAll();
        assertEquals(1, remaining.size());
        assertEquals("fresh-hash", remaining.get(0).getKeyId());
    }

    @Test
    @Order(11)
    void testCountByExpBefore() {
        Instant now = Instant.now();
        keyRepository.save(new KeyEntity("a", "a-hash", new byte[32],
                now.minusSeconds(7200), now.minusSeconds(3600)));
        keyRepository.save(new KeyEntity("b", "b-hash", new byte[32],
                now.minusSeconds(8000), now.minusSeconds(60)));
        keyRepository.save(new KeyEntity("c", "c-hash", new byte[32],
                now, now.plusSeconds(3600))); // not expired

        int expiredCount = keyRepository.countByExpBefore(now);
        assertEquals(2, expiredCount, "Two of three keys are expired");
    }
}