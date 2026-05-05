package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import bigleagues.games.Game;
import bigleagues.games.GameRepository;
import bigleagues.games.GameStatus;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
public class GameRepositorySystemTest {

    @Autowired
    private GameRepository gameRepository;

    private static final Long LEAGUE_BARNACLE = 100L;
    private static final Long LEAGUE_BUBBLE = 200L;

    private Game pastGame;
    private Game futureGame1;
    private Game futureGame2;
    private Game completedGame;

    @BeforeEach
    void setup() {
        gameRepository.deleteAll();

        // Past game (already happened)
        pastGame = new Game(LEAGUE_BARNACLE, 1L, 2L,
                Instant.now().minus(7, ChronoUnit.DAYS), "Bikini Bottom Stadium");

        // Two future games in BARNACLE league
        futureGame1 = new Game(LEAGUE_BARNACLE, 1L, 3L,
                Instant.now().plus(3, ChronoUnit.DAYS), "Goo Lagoon");

        futureGame2 = new Game(LEAGUE_BARNACLE, 4L, 5L,
                Instant.now().plus(7, ChronoUnit.DAYS), "Jellyfish Fields");

        // Completed game in BUBBLE league
        completedGame = new Game(LEAGUE_BUBBLE, 6L, 7L,
                Instant.now().minus(2, ChronoUnit.DAYS), "Chum Bucket");
        completedGame.setStatus(GameStatus.COMPLETED);
        completedGame.setWinningTeamID(6L);

        gameRepository.saveAll(List.of(pastGame, futureGame1, futureGame2, completedGame));
    }

    @Test
    @Order(1)
    void testFindAllByLeagueID() {
        List<Game> barnacleGames = gameRepository.findAllByLeagueID(LEAGUE_BARNACLE);
        assertEquals(3, barnacleGames.size(), "Barnacle league should have 3 games");

        List<Game> bubbleGames = gameRepository.findAllByLeagueID(LEAGUE_BUBBLE);
        assertEquals(1, bubbleGames.size(), "Bubble league should have 1 game");

        List<Game> ghostGames = gameRepository.findAllByLeagueID(99999L);
        assertTrue(ghostGames.isEmpty(), "Non-existent league should return empty");
    }

    @Test
    @Order(2)
    void testFindByGameID() {
        Game found = gameRepository.findByGameID(futureGame1.getGameID());
        assertNotNull(found, "Should find game by ID");
        assertEquals("Goo Lagoon", found.getLocation());
        assertEquals(LEAGUE_BARNACLE, found.getLeagueID());
    }

    @Test
    @Order(3)
    void testFindByGameID_notFound() {
        Game found = gameRepository.findByGameID(99999999L);
        assertNull(found, "Should return null when game ID does not exist");
    }

    @Test
    @Order(4)
    void testFindAllByTimeAfter() {
        List<Game> upcoming = gameRepository.findAllByTimeAfter(Instant.now());
        assertEquals(2, upcoming.size(), "Should find exactly 2 future games");
        assertTrue(upcoming.stream().allMatch(g -> g.getTime().isAfter(Instant.now())));
    }

    @Test
    @Order(5)
    void testFindAllByTimeAfterUserId_match() {
        // userId 3L is on team2 of futureGame1
        List<Game> games = gameRepository.findAllByTimeAfterUserId(Instant.now(), 3L);
        assertEquals(1, games.size());
        assertEquals(futureGame1.getGameID(), games.get(0).getGameID());
    }

    @Test
    @Order(6)
    void testFindAllByTimeAfterUserId_noMatch() {
        // userId 999L is not on any team
        List<Game> games = gameRepository.findAllByTimeAfterUserId(Instant.now(), 999L);
        assertTrue(games.isEmpty(), "Non-participating user should have zero upcoming games");
    }

    @Test
    @Order(7)
    void testFindAllByStatus() {
        List<Game> scheduled = gameRepository.findAllByStatus(GameStatus.SCHEDULED);
        assertEquals(3, scheduled.size(), "Should find 3 SCHEDULED games (past + 2 future)");

        List<Game> completed = gameRepository.findAllByStatus(GameStatus.COMPLETED);
        assertEquals(1, completed.size(), "Should find 1 COMPLETED game");
        assertEquals(6L, completed.get(0).getWinningTeamID());

        List<Game> inProgress = gameRepository.findAllByStatus(GameStatus.IN_PROGRESS);
        assertTrue(inProgress.isEmpty(), "No games should be IN_PROGRESS");
    }
}