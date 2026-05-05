package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;

import bigleagues.betting.Bet;
import bigleagues.betting.BetRepository;
import bigleagues.betting.BetStatus;
import bigleagues.betting.BetType;
import bigleagues.betting.StatDirection;
import bigleagues.games.Game;
import bigleagues.games.GameRepository;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import bigleagues.users.Password;
import bigleagues.auth.RefreshTokenRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
public class BetEntitySystemTest {

    @Autowired
    private BetRepository betRepository;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    private User dixieRect;
    private User mikeRotch;
    private Game theShowdown;

    @BeforeEach
    void setup() {
        refreshTokenRepository.deleteAll();
        betRepository.deleteAll();
        gameRepository.deleteAll();
        userRepository.deleteAll();

        dixieRect = seedUser("Dixie_Rect", "dixie@rect.com");
        mikeRotch = seedUser("Mike_Rotch", "mike@rotch.com");
        theShowdown = seedGame(100L, 200L, "The Salty Spitoon Octagon");
    }

    @Test
    @Order(1)
    void testFourArgConstructor_setsDefaults() {
        Bet bet = new Bet(dixieRect, theShowdown, BetType.TEAM_WIN, new BigDecimal("50.00"));

        assertEquals(dixieRect, bet.getUser(), "User should be set");
        assertEquals(theShowdown, bet.getGame(), "Game should be set");
        assertEquals(BetType.TEAM_WIN, bet.getBetType(), "BetType should be set");
        assertEquals(new BigDecimal("50.00"), bet.getAmount(), "Amount should be set");
        assertEquals(BetStatus.PENDING, bet.getStatus(), "Constructor should default to PENDING");
        assertNotNull(bet.getPlacedAt(), "placedAt should be auto-populated");
        assertNull(bet.getSettledAt(), "settledAt should be null on a fresh bet");
        assertNull(bet.getPayout(), "payout should be null on a fresh bet");
    }

    @Test
    @Order(2)
    void testTeamWinBet_persists() {
        Bet bet = new Bet(dixieRect, theShowdown, BetType.TEAM_WIN, new BigDecimal("100.00"));
        bet.setTargetTeamId(100L);

        Bet saved = betRepository.saveAndFlush(bet);

        assertNotNull(saved.getId(), "ID should be generated on save");
        assertEquals(100L, saved.getTargetTeamId());
        assertNull(saved.getTargetPlayer(), "TEAM_WIN bets should not have a player");
        assertNull(saved.getStatName(), "TEAM_WIN bets should not have a stat name");
        assertNull(saved.getStatDirection(), "TEAM_WIN bets should not have a stat direction");
    }

    @Test
    @Order(3)
    void testPlayerStatBet_persistsAllFields() {
        Bet bet = new Bet(dixieRect, theShowdown, BetType.PLAYER_STAT, new BigDecimal("25.00"));
        bet.setTargetPlayer(mikeRotch);
        bet.setStatName("points");
        bet.setStatLine(22.5);
        bet.setStatDirection(StatDirection.OVER);

        Bet saved = betRepository.saveAndFlush(bet);

        assertNotNull(saved.getId());
        assertEquals(mikeRotch.getId(), saved.getTargetPlayer().getId());
        assertEquals("points", saved.getStatName());
        assertEquals(22.5, saved.getStatLine());
        assertEquals(StatDirection.OVER, saved.getStatDirection());
        assertNull(saved.getTargetTeamId(), "PLAYER_STAT bets should not have a team id");
    }

    @Test
    @Order(4)
    void testSettledBet_recordsPayoutAndTime() {
        Bet bet = new Bet(dixieRect, theShowdown, BetType.TEAM_WIN, new BigDecimal("75.00"));
        bet.setTargetTeamId(100L);
        Bet saved = betRepository.save(bet);

        // Simulate a settlement
        saved.setStatus(BetStatus.WON);
        saved.setPayout(new BigDecimal("150.00"));
        saved.setSettledAt(Instant.now());
        Bet settled = betRepository.saveAndFlush(saved);

        Bet refetched = betRepository.findById(settled.getId()).orElseThrow();
        assertEquals(BetStatus.WON, refetched.getStatus());
        assertEquals(new BigDecimal("150.00"), refetched.getPayout());
        assertNotNull(refetched.getSettledAt(), "settledAt should be persisted");
    }

    @Test
    @Order(5)
    void testNullUserConstraint() {
        Bet ghost = new Bet();
        ghost.setGame(theShowdown);
        ghost.setBetType(BetType.TEAM_WIN);
        ghost.setAmount(new BigDecimal("10.00"));
        ghost.setStatus(BetStatus.PENDING);
        ghost.setPlacedAt(Instant.now());

        assertThrows(DataIntegrityViolationException.class,
                () -> betRepository.saveAndFlush(ghost),
                "Bet with null user should violate FK constraint");
    }

    @Test
    @Order(6)
    void testNullGameConstraint() {
        Bet ghost = new Bet();
        ghost.setUser(dixieRect);
        ghost.setBetType(BetType.TEAM_WIN);
        ghost.setAmount(new BigDecimal("10.00"));
        ghost.setStatus(BetStatus.PENDING);
        ghost.setPlacedAt(Instant.now());

        assertThrows(DataIntegrityViolationException.class,
                () -> betRepository.saveAndFlush(ghost),
                "Bet with null game should violate FK constraint");
    }

    @Test
    @Order(7)
    void testRepository_findAllByUserOrderByPlacedAtDesc() {
        Bet older = new Bet(dixieRect, theShowdown, BetType.TEAM_WIN, new BigDecimal("10.00"));
        older.setTargetTeamId(100L);
        older.setPlacedAt(Instant.now().minusSeconds(3600));
        betRepository.save(older);

        Bet newer = new Bet(dixieRect, theShowdown, BetType.TEAM_WIN, new BigDecimal("20.00"));
        newer.setTargetTeamId(200L);
        // placedAt is "now" via constructor, so it's after `older`
        betRepository.save(newer);

        List<Bet> bets = betRepository.findAllByUser_IdOrderByPlacedAtDesc(dixieRect.getId());
        assertEquals(2, bets.size());
        assertEquals(new BigDecimal("20.00"), bets.get(0).getAmount(),
                "Newest bet should be first");
    }

    @Test
    @Order(8)
    void testRepository_findAllByGame() {
        Bet b1 = new Bet(dixieRect, theShowdown, BetType.TEAM_WIN, new BigDecimal("10.00"));
        b1.setTargetTeamId(100L);
        Bet b2 = new Bet(mikeRotch, theShowdown, BetType.TEAM_WIN, new BigDecimal("20.00"));
        b2.setTargetTeamId(200L);
        betRepository.saveAll(List.of(b1, b2));

        List<Bet> onGame = betRepository.findAllByGame_GameID(theShowdown.getGameID());
        assertEquals(2, onGame.size(), "Both bets should be associated with the game");
    }

    @Test
    @Order(9)
    void testRepository_findAllByGameAndStatus() {
        Bet pending = new Bet(dixieRect, theShowdown, BetType.TEAM_WIN, new BigDecimal("10.00"));
        pending.setTargetTeamId(100L);
        betRepository.save(pending);

        Bet won = new Bet(mikeRotch, theShowdown, BetType.TEAM_WIN, new BigDecimal("20.00"));
        won.setTargetTeamId(200L);
        won.setStatus(BetStatus.WON);
        betRepository.save(won);

        List<Bet> pendingBets = betRepository.findAllByGame_GameIDAndStatus(
                theShowdown.getGameID(), BetStatus.PENDING);
        assertEquals(1, pendingBets.size());
        assertEquals(BetStatus.PENDING, pendingBets.get(0).getStatus());
    }

    @Test
    @Order(10)
    void testRepository_existsByDuplicateTeamWin() {
        Bet bet = new Bet(dixieRect, theShowdown, BetType.TEAM_WIN, new BigDecimal("10.00"));
        bet.setTargetTeamId(100L);
        betRepository.saveAndFlush(bet);

        boolean exists = betRepository.existsByUser_IdAndGame_GameIDAndBetTypeAndTargetTeamId(
                dixieRect.getId(), theShowdown.getGameID(), BetType.TEAM_WIN, 100L);
        assertTrue(exists, "Duplicate-detection query should find existing TEAM_WIN bet");

        boolean missing = betRepository.existsByUser_IdAndGame_GameIDAndBetTypeAndTargetTeamId(
                dixieRect.getId(), theShowdown.getGameID(), BetType.TEAM_WIN, 999L);
        assertFalse(missing, "Should not match a different targetTeamId");
    }

    @Test
    @Order(11)
    void testRepository_existsByDuplicatePlayerStat() {
        Bet bet = new Bet(dixieRect, theShowdown, BetType.PLAYER_STAT, new BigDecimal("25.00"));
        bet.setTargetPlayer(mikeRotch);
        bet.setStatName("points");
        bet.setStatLine(22.5);
        bet.setStatDirection(StatDirection.OVER);
        betRepository.saveAndFlush(bet);

        boolean exists = betRepository
                .existsByUser_IdAndGame_GameIDAndBetTypeAndTargetPlayer_IdAndStatNameAndStatDirection(
                        dixieRect.getId(), theShowdown.getGameID(), BetType.PLAYER_STAT,
                        mikeRotch.getId(), "points", StatDirection.OVER);
        assertTrue(exists, "Should find existing PLAYER_STAT OVER bet");

        boolean differentDirection = betRepository
                .existsByUser_IdAndGame_GameIDAndBetTypeAndTargetPlayer_IdAndStatNameAndStatDirection(
                        dixieRect.getId(), theShowdown.getGameID(), BetType.PLAYER_STAT,
                        mikeRotch.getId(), "points", StatDirection.UNDER);
        assertFalse(differentDirection,
                "OVER and UNDER on the same line should be considered different bets");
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

    private Game seedGame(Long team1, Long team2, String location) {
        Game g = new Game(1L, team1, team2, Instant.now(), location);
        return gameRepository.save(g);
    }
}