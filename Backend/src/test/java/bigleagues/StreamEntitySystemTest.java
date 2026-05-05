package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import bigleagues.games.Game;
import bigleagues.games.GameRepository;
import bigleagues.leagues.League;
import bigleagues.leagues.LeagueRepository;
import bigleagues.leagues.stream.Stream;
import bigleagues.leagues.stream.StreamDTO;
import bigleagues.leagues.stream.StreamRepository;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import bigleagues.users.Password;
import bigleagues.auth.RefreshTokenRepository;

import com.github.f4b6a3.ulid.Ulid;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
public class StreamEntitySystemTest {

    @Autowired
    private StreamRepository streamRepository;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private LeagueRepository leagueRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    private League saltyLeague;
    private Game showdownGame;

    @BeforeEach
    void setup() {
        refreshTokenRepository.deleteAll();
        streamRepository.deleteAll();
        gameRepository.deleteAll();
        leagueRepository.deleteAll();
        userRepository.deleteAll();

        User commish = seedUser("StreamerSteve_Reams", "steve@stream.com");
        saltyLeague = seedLeague("Salty Streams", commish);
        showdownGame = gameRepository.save(
                new Game(1L, 100L, 200L, Instant.now().plusSeconds(3600), "Stream Stadium"));
    }

    @Test
    @Order(1)
    void testBuilder_setsAllFields() {
        Ulid id = Ulid.fast();
        Instant start = Instant.now();
        Instant end = start.plusSeconds(7200);

        Stream s = Stream.builder()
                .id(id)
                .league(saltyLeague)
                .status(Stream.GameStatus.IN_PROGRESS)
                .game(showdownGame)
                .clockTime(1234L)
                .actualStartTime(start)
                .endTime(end)
                .build();

        assertEquals(id, s.getId());
        assertEquals(saltyLeague, s.getLeague());
        assertEquals(Stream.GameStatus.IN_PROGRESS, s.getStatus());
        assertEquals(showdownGame, s.getGame());
        assertEquals(1234L, s.getClockTime());
        assertEquals(start, s.getActualStartTime());
        assertEquals(end, s.getEndTime());
    }

    @Test
    @Order(2)
    void testStream_persistsViaRepository() {
        Ulid id = Ulid.fast();
        Stream s = Stream.builder()
                .id(id)
                .league(saltyLeague)
                .game(showdownGame)
                .status(Stream.GameStatus.SCHEDULED)
                .build();

        streamRepository.saveAndFlush(s);
        Stream found = streamRepository.findById(id).orElseThrow();
        assertEquals(Stream.GameStatus.SCHEDULED, found.getStatus());
        assertEquals(showdownGame.getGameID(), found.getGame().getGameID());
    }

    @Test
    @Order(3)
    void testToDto_populatesFields() {
        Ulid id = Ulid.fast();
        Instant start = Instant.now();
        Stream s = Stream.builder()
                .id(id)
                .league(saltyLeague)
                .game(showdownGame)
                .status(Stream.GameStatus.WARMUP)
                .clockTime(60L)
                .actualStartTime(start)
                .build();

        StreamDTO dto = s.toDto();
        assertEquals(id.toString(), dto.id());
        assertEquals(saltyLeague.getId().toString(), dto.leagueId());
        assertEquals(showdownGame.getGameID().toString(), dto.gameId());
        assertEquals(Stream.GameStatus.WARMUP, dto.status());
        assertEquals(60L, dto.clockTime());
        assertEquals(start, dto.actualStartTime());
    }

    @Test
    @Order(4)
    void testToDto_handlesNullGame() {
        Ulid id = Ulid.fast();
        Stream s = Stream.builder()
                .id(id)
                .league(saltyLeague)
                .game(null)
                .status(Stream.GameStatus.SCHEDULED)
                .build();

        StreamDTO dto = s.toDto();
        assertNull(dto.gameId(), "gameId should be null when no game is attached");
        assertEquals(saltyLeague.getId().toString(), dto.leagueId());
    }

    @Test
    @Order(5)
    void testToDto_handlesNullId() {
        Stream s = Stream.builder()
                .league(saltyLeague)
                .game(showdownGame)
                .status(Stream.GameStatus.SCHEDULED)
                .build();

        StreamDTO dto = s.toDto();
        assertNull(dto.id(), "Null Ulid should map to null DTO id");
    }

    @Test
    @Order(6)
    void testFindByGameGameID_returnsAllForGame() {
        Stream s1 = Stream.builder()
                .id(Ulid.fast())
                .league(saltyLeague)
                .game(showdownGame)
                .status(Stream.GameStatus.SCHEDULED).build();
        Stream s2 = Stream.builder()
                .id(Ulid.fast())
                .league(saltyLeague)
                .game(showdownGame)
                .status(Stream.GameStatus.IN_PROGRESS).build();

        streamRepository.save(s1);
        streamRepository.save(s2);
        streamRepository.flush();

        List<Stream> found = streamRepository.findByGameGameID(showdownGame.getGameID());
        assertEquals(2, found.size());
    }

    @Test
    @Order(7)
    void testFindByGameGameID_emptyForUnknown() {
        List<Stream> found = streamRepository.findByGameGameID(99999999L);
        assertTrue(found.isEmpty());
    }

    @Test
    @Order(8)
    void testGameStatusEnum_hasAllExpectedValues() {
        // Sanity check
        assertEquals(7, Stream.GameStatus.values().length,
                "Stream.GameStatus should have exactly 7 values");
        assertNotNull(Stream.GameStatus.valueOf("SCHEDULED"));
        assertNotNull(Stream.GameStatus.valueOf("WARMUP"));
        assertNotNull(Stream.GameStatus.valueOf("IN_PROGRESS"));
        assertNotNull(Stream.GameStatus.valueOf("HALFTIME"));
        assertNotNull(Stream.GameStatus.valueOf("DELAYED"));
        assertNotNull(Stream.GameStatus.valueOf("FINAL"));
        assertNotNull(Stream.GameStatus.valueOf("CANCELLED"));
    }

    @Test
    @Order(9)
    void testUlidConverter_convertToDatabaseColumn() {
        Stream.UlidConverter c = new Stream.UlidConverter();
        Ulid u = Ulid.fast();
        assertEquals(u.toString(), c.convertToDatabaseColumn(u));
        assertNull(c.convertToDatabaseColumn(null));
    }

    @Test
    @Order(10)
    void testUlidConverter_convertToEntityAttribute() {
        Stream.UlidConverter c = new Stream.UlidConverter();
        Ulid u = Ulid.fast();
        Ulid roundTrip = c.convertToEntityAttribute(u.toString());
        assertEquals(u, roundTrip);

        assertNull(c.convertToEntityAttribute(null));
        assertNull(c.convertToEntityAttribute(""));
        assertNull(c.convertToEntityAttribute("   "));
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

    private League seedLeague(String name, User commissioner) {
        String uniqueName = name + " " + UUID.randomUUID().toString().substring(0, 5);
        League l = new League(uniqueName, commissioner, commissioner, 69420, "TX", true, "Stream");
        return leagueRepository.save(l);
    }
}