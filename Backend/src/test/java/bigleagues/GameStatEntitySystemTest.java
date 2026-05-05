package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;

import bigleagues.stats.GameStat;
import bigleagues.stats.GameStatDTO;
import bigleagues.stats.GameStatRepository;
import bigleagues.games.Game;
import bigleagues.games.GameRepository;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import bigleagues.users.Password;
import bigleagues.auth.RefreshTokenRepository;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
public class GameStatEntitySystemTest {

    @Autowired
    private GameStatRepository gameStatRepository;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    private Game biggerBowl;
    private User holdenTudiks;

    @BeforeEach
    void setup() {
        refreshTokenRepository.deleteAll();
        gameStatRepository.deleteAll();
        gameRepository.deleteAll();
        userRepository.deleteAll();

        holdenTudiks = seedUser("Holden_Tudiks", "holden@tudiks.com");
        biggerBowl = gameRepository.save(
                new Game(1L, 100L, 200L, Instant.now(), "Bikini Bottom Bowl"));
    }

    @Test
    @Order(1)
    void testFourArgConstructor_setsFields() {
        GameStat stat = new GameStat(biggerBowl, holdenTudiks, "points", 22.0);

        assertEquals(biggerBowl, stat.getGame());
        assertEquals(holdenTudiks, stat.getUser());
        assertEquals("points", stat.getStatName());
        assertEquals(22.0, stat.getStatValue());
        assertNull(stat.getStatID(), "ID should be null until persisted");
    }

    @Test
    @Order(2)
    void testGameStat_persistsForPlayer() {
        GameStat stat = new GameStat(biggerBowl, holdenTudiks, "assists", 5.0);
        GameStat saved = gameStatRepository.saveAndFlush(stat);

        assertNotNull(saved.getStatID(), "ID should be generated on save");
        GameStat refetched = gameStatRepository.findById(saved.getStatID()).orElseThrow();
        assertEquals("assists", refetched.getStatName());
        assertEquals(5.0, refetched.getStatValue());
        assertEquals(holdenTudiks.getId(), refetched.getUser().getId());
    }

    @Test
    @Order(3)
    void testGameStat_persistsForTeamLevelStat() {
        // user = null indicates a team-level stat (e.g. team1Score)
        GameStat teamStat = new GameStat(biggerBowl, null, "team1Score", 78.0);
        GameStat saved = gameStatRepository.saveAndFlush(teamStat);

        assertNotNull(saved.getStatID());
        assertNull(saved.getUser(), "Team-level stat should have null user");
        assertEquals("team1Score", saved.getStatName());
    }

    @Test
    @Order(4)
    void testNullGameConstraint() {
        GameStat orphan = new GameStat();
        orphan.setUser(holdenTudiks);
        orphan.setStatName("points");
        orphan.setStatValue(10.0);
        // game is null

        assertThrows(DataIntegrityViolationException.class,
                () -> gameStatRepository.saveAndFlush(orphan),
                "Stat with null game should violate FK constraint");
    }

    @Test
    @Order(5)
    void testNullStatNameConstraint() {
        GameStat broken = new GameStat();
        broken.setGame(biggerBowl);
        broken.setUser(holdenTudiks);
        broken.setStatValue(10.0);
        // statName is null

        assertThrows(DataIntegrityViolationException.class,
                () -> gameStatRepository.saveAndFlush(broken),
                "statName is NOT NULL");
    }

    @Test
    @Order(6)
    void testNullStatValueConstraint() {
        GameStat broken = new GameStat();
        broken.setGame(biggerBowl);
        broken.setUser(holdenTudiks);
        broken.setStatName("points");
        // statValue is null

        assertThrows(DataIntegrityViolationException.class,
                () -> gameStatRepository.saveAndFlush(broken),
                "statValue is NOT NULL");
    }

    @Test
    @Order(7)
    void testGameStatDTORecordAccessors() {
        GameStatDTO dto = new GameStatDTO(1L, 2L, 3L, "rebounds", 12.5);
        assertEquals(1L, dto.statID());
        assertEquals(2L, dto.gameID());
        assertEquals(3L, dto.userID());
        assertEquals("rebounds", dto.statName());
        assertEquals(12.5, dto.statValue());
    }

    @Test
    @Order(8)
    void testGameStatDTORecordEquality() {
        GameStatDTO a = new GameStatDTO(1L, 2L, 3L, "x", 1.0);
        GameStatDTO b = new GameStatDTO(1L, 2L, 3L, "x", 1.0);
        GameStatDTO c = new GameStatDTO(1L, 2L, 3L, "x", 9.0);

        assertEquals(a, b);
        assertNotEquals(a, c);
        assertEquals(a.hashCode(), b.hashCode());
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