package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import bigleagues.stats.GameStat;
import bigleagues.stats.GameStatRepository;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import bigleagues.users.Password;
import bigleagues.games.Game;
import bigleagues.games.GameRepository;
import bigleagues.auth.RefreshTokenRepository;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
public class GameStatRepositorySystemTest {

    @Autowired
    private GameStatRepository gameStatRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    private User holdenTudiks;
    private User gabeItch;
    private Game theToiletBowl;

    private GameStat holdenStat1;
    private GameStat holdenStat2;
    private GameStat gabeStat;
    private GameStat teamStat;

    @BeforeEach
    void setup() {
        refreshTokenRepository.deleteAll();
        gameStatRepository.deleteAll();
        gameRepository.deleteAll();
        userRepository.deleteAll();

        // Seed Users
        holdenTudiks = seedUser("Holden_Tudiks", "holden@tudiks.com");
        gabeItch = seedUser("Gabe_Itch", "gabe@itch.com");

        // Seed Game
        theToiletBowl = seedGame(69L, 420L, "The Salty Spitoon");

        // Seed Stats
        holdenStat1 = seedStat(theToiletBowl, holdenTudiks, "Wedgies Given");
        holdenStat2 = seedStat(theToiletBowl, holdenTudiks, "Wet Willies Received");
        gabeStat = seedStat(theToiletBowl, gabeItch, "Wedgies Given");
        teamStat = seedStat(theToiletBowl, null, "Total Beers Chugged"); // Team stat
    }

    @Test
    @Order(1)
    void testFindAllByGameGameID() {
        List<GameStat> stats = gameStatRepository.findAllByGame_GameID(theToiletBowl.getGameID());
        assertEquals(4, stats.size(), "Should find all 4 stats for the game");
    }

    @Test
    @Order(2)
    void testFindAllByUserId() {
        List<GameStat> stats = gameStatRepository.findAllByUser_Id(holdenTudiks.getId());
        assertEquals(2, stats.size(), "Holden Tudiks should have exactly 2 stats");
    }

    @Test
    @Order(3)
    void testFindAllByGameAndUser() {
        List<GameStat> stats = gameStatRepository.findAllByGame_GameIDAndUser_Id(theToiletBowl.getGameID(), gabeItch.getId());
        assertEquals(1, stats.size());
        assertEquals("Wedgies Given", stats.get(0).getStatName());
    }

    @Test
    @Order(4)
    void testFindAllByGameAndUserIsNull() {
        List<GameStat> nullUserStats = gameStatRepository.findAllByGame_GameIDAndUserIsNull(theToiletBowl.getGameID());
        assertEquals(1, nullUserStats.size());
        assertNull(nullUserStats.get(0).getUser());
    }

    @Test
    @Order(5)
    void testExistsByGameAndUserAndStatName() {
        assertTrue(gameStatRepository.existsByGame_GameIDAndUser_IdAndStatName(
                theToiletBowl.getGameID(), holdenTudiks.getId(), "Wedgies Given"
        ));
    }

    // --- Helpers ---

    private User seedUser(String username, String email) {
        User u = new User();
        u.setUsername(username);
        u.setEmail(email);
        Password p = new Password();
        p.setPassword("fart123");
        u.setPassword(p);
        p.setUser(u);
        return userRepository.save(u);
    }

    private Game seedGame(Long team1, Long team2, String location) {
        Game g = new Game(1L, team1, team2, Instant.now(), location);
        return gameRepository.save(g);
    }

    private GameStat seedStat(Game game, User user, String statName) {
        GameStat stat = new GameStat();
        stat.setGame(game);
        stat.setUser(user);
        stat.setStatName(statName);
        stat.setStatValue(69.0);
        return gameStatRepository.save(stat);
    }
}