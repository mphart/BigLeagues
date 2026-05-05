package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;

import bigleagues.games.Game;
import bigleagues.games.GameRepository;
import bigleagues.games.GameStatus;
import bigleagues.games.GameDTO;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
public class GameEntitySystemTest {

    @Autowired
    private GameRepository gameRepository;

    @BeforeEach
    void setup() {
        gameRepository.deleteAll();
    }

    @Test
    @Order(1)
    void testConstructorSetsDefaultStatus() {
        Instant gameTime = Instant.now();
        Game newGame = new Game(1L, 69L, 420L, gameTime, "Weenie Hut General");

        // Verify the constructor logic
        assertEquals(GameStatus.SCHEDULED, newGame.getStatus(), "Constructor should default to SCHEDULED");
        assertEquals(1L, newGame.getLeagueID());
        assertEquals("Weenie Hut General", newGame.getLocation());

        Game savedGame = gameRepository.save(newGame);
        assertNotNull(savedGame.getGameID(), "Game should persist and generate an ID");
    }

    @Test
    @Order(2)
    void testToDTOConversion() {
        Instant gameTime = Instant.now();
        Game game = new Game(1L, 69L, 420L, gameTime, "State Pen");
        game.setStatus(GameStatus.IN_PROGRESS);
        game.setWinningTeamID(69L); // Premature celebration

        Game savedGame = gameRepository.save(game);
        GameDTO dto = savedGame.toDTO();

        assertNotNull(dto);
        assertEquals(savedGame.getGameID(), dto.id());
        assertEquals(1L, dto.leagueID());
        assertEquals(69L, dto.team1ID());
        assertEquals(420L, dto.team2ID());
        assertEquals(69L, dto.winningTeamID());
        assertEquals("IN_PROGRESS", dto.status());
        assertEquals(gameTime.toString(), dto.time());
        assertEquals("State Pen", dto.location());
    }

    @Test
    @Order(3)
    void testNullStatusConstraint() {
        Game brokenGame = new Game();
        // The no-args constructor doesn't set a default status, meaning it's null
        brokenGame.setLeagueID(1L);
        brokenGame.setLocation("Nowhere");

        assertThrows(DataIntegrityViolationException.class, () -> {
            gameRepository.saveAndFlush(brokenGame);
        }, "Saving a Game with a null status should trigger a database constraint violation");
    }

    @Test
    @Order(4)
    void testUpdateGameStatus() {
        Game game = new Game(1L, 69L, 420L, Instant.now(), "The Mud Pit");
        Game savedGame = gameRepository.saveAndFlush(game);

        assertEquals(GameStatus.SCHEDULED, savedGame.getStatus());

        savedGame.setStatus(GameStatus.COMPLETED);
        savedGame.setWinningTeamID(420L);
        gameRepository.saveAndFlush(savedGame);

        Game fetchedGame = gameRepository.findById(savedGame.getGameID()).orElseThrow();
        assertEquals(GameStatus.COMPLETED, fetchedGame.getStatus(), "Should be able to update status to COMPLETED");
        assertEquals(420L, fetchedGame.getWinningTeamID(), "Winning team should be recorded");
    }
}