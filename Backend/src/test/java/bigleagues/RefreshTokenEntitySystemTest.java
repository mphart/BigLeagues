package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;

import bigleagues.auth.RefreshTokenEntity;
import bigleagues.auth.RefreshTokenRepository;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import bigleagues.users.Password;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
public class RefreshTokenEntitySystemTest {

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private bigleagues.leagues.LeagueMemberRepository rtLeagueMemberRepository;

    @Autowired
    private bigleagues.leagues.LeagueRepository rtLeagueRepository;

    @Autowired
    private bigleagues.teams.TeamMemberRepository rtTeamMemberRepository;

    @Autowired
    private bigleagues.teams.TeamRepository rtTeamRepository;

    private User mossOver;

    @BeforeEach
    void setup() {
        refreshTokenRepository.deleteAll();
        rtTeamMemberRepository.deleteAll();
        rtTeamRepository.deleteAll();
        rtLeagueMemberRepository.deleteAll();
        rtLeagueRepository.deleteAll();
        userRepository.deleteAll();
        mossOver = seedUser("Moss_Over", "moss@over.com");
    }

    @Test
    @Order(1)
    void testThreeArgConstructor_setsFields() {
        Instant exp = Instant.now().plusSeconds(86400);
        RefreshTokenEntity rt = new RefreshTokenEntity("abc.def.ghi", mossOver, exp);

        assertEquals("abc.def.ghi", rt.getToken());
        assertEquals(mossOver, rt.getUser());
        assertEquals(exp, rt.getExpiryDate());
        assertNull(rt.getId(), "ID should be null until persisted");
    }

    @Test
    @Order(2)
    void testRefreshToken_persists() {
        RefreshTokenEntity rt = new RefreshTokenEntity(
                "persist-me-jwt", mossOver, Instant.now().plusSeconds(60));
        RefreshTokenEntity saved = refreshTokenRepository.saveAndFlush(rt);

        assertNotNull(saved.getId(), "ID should be generated on save");
        assertEquals(mossOver.getId(), saved.getUser().getId());
    }

    @Test
    @Order(3)
    void testFindByToken_present() {
        RefreshTokenEntity rt = new RefreshTokenEntity(
                "lookup-token", mossOver, Instant.now().plusSeconds(60));
        refreshTokenRepository.saveAndFlush(rt);

        RefreshTokenEntity found = refreshTokenRepository.findByToken("lookup-token");
        assertNotNull(found, "Should find token by exact match");
        assertEquals(mossOver.getId(), found.getUser().getId());
    }

    @Test
    @Order(4)
    void testFindByToken_absent() {
        RefreshTokenEntity found = refreshTokenRepository.findByToken("never-existed");
        assertNull(found, "Should return null for unknown token strings");
    }

    @Test
    @Order(5)
    void testDeleteByToken_removes() {
        refreshTokenRepository.saveAndFlush(new RefreshTokenEntity(
                "to-be-deleted", mossOver, Instant.now().plusSeconds(60)));

        assertNotNull(refreshTokenRepository.findByToken("to-be-deleted"));

        refreshTokenRepository.deleteByToken("to-be-deleted");
        refreshTokenRepository.flush();

        assertNull(refreshTokenRepository.findByToken("to-be-deleted"),
                "deleteByToken should remove the row");
    }

    @Test
    @Order(6)
    void testUniqueTokenConstraint() {
        RefreshTokenEntity first = new RefreshTokenEntity(
                "duplicate-jwt", mossOver, Instant.now().plusSeconds(60));
        refreshTokenRepository.saveAndFlush(first);

        RefreshTokenEntity dup = new RefreshTokenEntity(
                "duplicate-jwt", mossOver, Instant.now().plusSeconds(120));

        assertThrows(DataIntegrityViolationException.class,
                () -> refreshTokenRepository.saveAndFlush(dup),
                "token column has a UNIQUE constraint");
    }

    @Test
    @Order(7)
    void testNullUserConstraint() {
        RefreshTokenEntity ghost = new RefreshTokenEntity();
        ghost.setToken("orphan-token");
        ghost.setExpiryDate(Instant.now().plusSeconds(60));
        // user is null

        assertThrows(DataIntegrityViolationException.class,
                () -> refreshTokenRepository.saveAndFlush(ghost),
                "user_id is NOT NULL");
    }

    @Test
    @Order(8)
    void testNullTokenConstraint() {
        RefreshTokenEntity ghost = new RefreshTokenEntity();
        ghost.setUser(mossOver);
        ghost.setExpiryDate(Instant.now().plusSeconds(60));
        // token is null

        assertThrows(DataIntegrityViolationException.class,
                () -> refreshTokenRepository.saveAndFlush(ghost),
                "token is NOT NULL");
    }

    @Test
    @Order(9)
    void testNullExpiryConstraint() {
        RefreshTokenEntity ghost = new RefreshTokenEntity();
        ghost.setToken("no-expiry");
        ghost.setUser(mossOver);
        // expiryDate is null

        assertThrows(DataIntegrityViolationException.class,
                () -> refreshTokenRepository.saveAndFlush(ghost),
                "expiryDate is NOT NULL");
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