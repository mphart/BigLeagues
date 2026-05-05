package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import bigleagues.betting.GameLine;
import bigleagues.betting.GameLineRepository;
import bigleagues.games.Game;
import bigleagues.games.GameRepository;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
public class GameLineSystemTest {

    @Autowired
    private GameLineRepository gameLineRepository;

    @Autowired
    private GameRepository gameRepository;

    private Game theBigGame;

    @BeforeEach
    void setup() {
        gameLineRepository.deleteAll();
        gameRepository.deleteAll();

        theBigGame = new Game(1L, 100L, 200L, Instant.now(), "Bikini Bottom Bowl");
        theBigGame = gameRepository.save(theBigGame);
    }

    @Test
    @Order(1)
    void testFourArgConstructor_setsFields() {
        GameLine line = new GameLine(theBigGame, -3.5, -150, 130);

        assertEquals(theBigGame, line.getGame(), "Game should be set");
        assertEquals(-3.5, line.getTeam1Spread(), "team1Spread should be set");
        assertEquals(-150, line.getTeam1MoneyLine(), "team1MoneyLine should be set");
        assertEquals(130, line.getTeam2MoneyLine(), "team2MoneyLine should be set");
        assertNotNull(line.getGeneratedAt(), "generatedAt should be auto-populated");
        assertNotNull(line.getPlayerStatLines(), "playerStatLines map should be initialized");
        assertTrue(line.getPlayerStatLines().isEmpty(),
                "playerStatLines map should start empty");
    }

    @Test
    @Order(2)
    void testGameLine_persistsWithMap() {
        GameLine line = new GameLine(theBigGame, -7.0, -250, 200);
        line.getPlayerStatLines().put("42_points", 22.5);
        line.getPlayerStatLines().put("42_assists", 5.5);

        GameLine saved = gameLineRepository.saveAndFlush(line);

        assertNotNull(saved.getId(), "Line ID should be generated on save");

        GameLine refetched = gameLineRepository.findById(saved.getId()).orElseThrow();
        assertEquals(2, refetched.getPlayerStatLines().size(),
                "Both player stat entries should round-trip from the DB");
        assertEquals(22.5, refetched.getPlayerStatLines().get("42_points"));
        assertEquals(5.5, refetched.getPlayerStatLines().get("42_assists"));
    }

    @Test
    @Order(3)
    void testFindByGame_GameID_present() {
        GameLine line = new GameLine(theBigGame, -1.5, -110, -110);
        gameLineRepository.saveAndFlush(line);

        Optional<GameLine> found = gameLineRepository.findByGame_GameID(theBigGame.getGameID());
        assertTrue(found.isPresent(), "Line should be findable by game ID");
        assertEquals(-1.5, found.get().getTeam1Spread());
    }

    @Test
    @Order(4)
    void testFindByGame_GameID_absent() {
        Optional<GameLine> found = gameLineRepository.findByGame_GameID(99999999L);
        assertTrue(found.isEmpty(), "Unknown game id should give an empty optional");
    }

    @Test
    @Order(5)
    void testStatKey_formatsCorrectly() {
        // userId 42 + statName "Points" should normalize to "42_points"
        String key = GameLine.statKey(42L, "Points");
        assertEquals("42_points", key, "statKey should lowercase and underscore-join");
    }

    @Test
    @Order(6)
    void testStatKey_trimsAndLowercases() {
        String key = GameLine.statKey(7L, "  ASSISTS  ");
        assertEquals("7_assists", key, "statKey should trim whitespace and lowercase");
    }

    @Test
    @Order(7)
    void testStatKey_handlesMixedCase() {
        String key1 = GameLine.statKey(13L, "ReBounDs");
        String key2 = GameLine.statKey(13L, "rebounds");
        assertEquals(key1, key2, "Mixed-case stat name should normalize to same key");
    }

    @Test
    @Order(8)
    void testGameLine_canMutateMap() {
        GameLine line = new GameLine(theBigGame, 0.0, 100, 100);
        GameLine saved = gameLineRepository.saveAndFlush(line);

        // Append entries on subsequent calls
        saved.getPlayerStatLines().put(GameLine.statKey(99L, "goals"), 1.5);
        gameLineRepository.saveAndFlush(saved);

        GameLine refetched = gameLineRepository.findById(saved.getId()).orElseThrow();
        assertEquals(1, refetched.getPlayerStatLines().size());
        assertEquals(1.5, refetched.getPlayerStatLines().get("99_goals"));
    }

    @Test
    @Order(9)
    void testNoArgsConstructor() {
        GameLine empty = new GameLine();
        assertNull(empty.getId());
        assertNull(empty.getGame());
        assertNull(empty.getTeam1Spread());
        assertNotNull(empty.getPlayerStatLines(),
                "Map should still be initialized via field default");
        assertTrue(empty.getPlayerStatLines().isEmpty());
    }

    @Test
    @Order(10)
    void testGeneratedAt_setOnConstruction() {
        Instant before = Instant.now().minusSeconds(1);
        GameLine line = new GameLine(theBigGame, -3.5, -110, -110);
        Instant after = Instant.now().plusSeconds(1);

        assertTrue(line.getGeneratedAt().isAfter(before),
                "generatedAt should be set right around construction time");
        assertTrue(line.getGeneratedAt().isBefore(after));
    }
}