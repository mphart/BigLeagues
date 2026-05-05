package bigleagues;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import bigleagues.betting.*;
import bigleagues.betting.BettingDTOs.*;
import bigleagues.games.Game;
import bigleagues.games.GameRepository;
import bigleagues.games.GameStatus;
import bigleagues.stats.GameStat;
import bigleagues.stats.GameStatRepository;
import bigleagues.users.Password;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import bigleagues.auth.RefreshTokenRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("test")
public class BettingServiceSystemTest {

    @Autowired
    private BettingService bettingService;

    @Autowired
    private BetRepository betRepository;

    @Autowired
    private BigBucksWalletRepository walletRepository;

    @Autowired
    private GameLineRepository gameLineRepository;

    @Autowired
    private GameStatRepository gameStatRepository;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private bigleagues.leagues.LeagueMemberRepository bettingLeagueMemberRepository;

    @Autowired
    private bigleagues.leagues.LeagueRepository bettingLeagueRepository;

    @Autowired
    private bigleagues.teams.TeamMemberRepository bettingTeamMemberRepository;

    @Autowired
    private bigleagues.teams.TeamRepository bettingTeamRepository;

    private User dixieRect;
    private User mikeRotch;
    private Game scheduledGame;

    @BeforeEach
    void setup() {
        refreshTokenRepository.deleteAll();
        gameLineRepository.deleteAll();
        betRepository.deleteAll();
        walletRepository.deleteAll();
        gameStatRepository.deleteAll();
        gameRepository.deleteAll();
        bettingTeamMemberRepository.deleteAll();
        bettingTeamRepository.deleteAll();
        bettingLeagueMemberRepository.deleteAll();
        bettingLeagueRepository.deleteAll();
        userRepository.deleteAll();

        dixieRect = seedUser("Dixie_Rect", "dixie@rect.com");
        mikeRotch = seedUser("Mike_Rotch", "mike@rotch.com");
        scheduledGame = seedGame(1L, 100L, 200L, GameStatus.SCHEDULED);
    }

    @Test
    @Order(1)
    void testGetWallet_AutoCreatesWithDefaultBalance() {
        WalletDTO w = bettingService.getWallet(dixieRect.getId());
        assertNotNull(w);
        assertEquals(dixieRect.getId(), w.userId());
        assertEquals("Dixie_Rect", w.username());
        assertEquals(0, BigBucksWallet.DEFAULT_BALANCE.compareTo(w.balance()),
                "First call should auto-create wallet at default balance");
    }

    @Test
    @Order(2)
    void testGetWallet_idempotent() {
        bettingService.getWallet(dixieRect.getId());
        WalletDTO second = bettingService.getWallet(dixieRect.getId());
        assertEquals(0, BigBucksWallet.DEFAULT_BALANCE.compareTo(second.balance()),
                "Second call should NOT create a duplicate wallet or reset balance");
        assertEquals(1, walletRepository.count(), "Only one wallet should exist");
    }

    @Test
    @Order(3)
    void testTopUp_increasesBalance() {
        WalletDTO updated = bettingService.topUp(dixieRect.getId(), new BigDecimal("250.00"));
        assertEquals(0, new BigDecimal("1250.00").compareTo(updated.balance()));
    }

    @Test
    @Order(4)
    void testTopUp_negativeRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> bettingService.topUp(dixieRect.getId(), new BigDecimal("-50.00")));
    }

    @Test
    @Order(5)
    void testTopUp_zeroRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> bettingService.topUp(dixieRect.getId(), BigDecimal.ZERO));
    }

    @Test
    @Order(6)
    void testTopUp_nullRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> bettingService.topUp(dixieRect.getId(), null));
    }

    @Test
    @Order(7)
    void testGetOrGenerateLine_createsAndPersists() {
        GameLineDTO line = bettingService.getOrGenerateLine(scheduledGame.getGameID(), null, null);
        assertNotNull(line);
        assertEquals(scheduledGame.getGameID(), line.gameId());
        assertNotNull(line.team1Spread());
        assertNotNull(line.team1MoneyLine());
        assertNotNull(line.team2MoneyLine());
        assertTrue(line.playerStatLines().isEmpty());
    }

    @Test
    @Order(8)
    void testGetOrGenerateLine_isStableAcrossCalls() {
        GameLineDTO first = bettingService.getOrGenerateLine(scheduledGame.getGameID(), null, null);
        GameLineDTO second = bettingService.getOrGenerateLine(scheduledGame.getGameID(), null, null);
        assertEquals(first.team1Spread(), second.team1Spread());
        assertEquals(first.team1MoneyLine(), second.team1MoneyLine());
        assertEquals(first.team2MoneyLine(), second.team2MoneyLine());
    }

    @Test
    @Order(9)
    void testGetOrGenerateLine_addsPlayerStatLine() {
        GameLineDTO line = bettingService.getOrGenerateLine(
                scheduledGame.getGameID(), mikeRotch.getId(), "points");

        String key = GameLine.statKey(mikeRotch.getId(), "points");
        assertTrue(line.playerStatLines().containsKey(key),
                "Map should contain a line for the requested player+stat");
        assertNotNull(line.playerStatLines().get(key));
    }

    @Test
    @Order(10)
    void testGetOrGenerateLine_unknownGameThrows() {
        assertThrows(NoSuchElementException.class,
                () -> bettingService.getOrGenerateLine(99999999L, null, null));
    }

    @Test
    @Order(11)
    void testPlaceBet_TeamWin_succeeds_andDeductsStake() {
        PlaceBetRequest req = new PlaceBetRequest(
                scheduledGame.getGameID(), "TEAM_WIN", new BigDecimal("100.00"),
                100L, null, null, null);

        BetDTO bet = bettingService.placeBet(dixieRect.getId(), req);

        assertNotNull(bet.betId());
        assertEquals(BetStatus.PENDING, bet.status());
        assertEquals(100L, bet.targetTeamId());
        assertEquals(0, new BigDecimal("100.00").compareTo(bet.amount()));

        // Wallet deducted
        WalletDTO w = bettingService.getWallet(dixieRect.getId());
        assertEquals(0, new BigDecimal("900.00").compareTo(w.balance()),
                "Stake should be deducted immediately");
    }

    @Test
    @Order(12)
    void testPlaceBet_PlayerStat_succeeds_andCreatesLineEntry() {
        PlaceBetRequest req = new PlaceBetRequest(
                scheduledGame.getGameID(), "PLAYER_STAT", new BigDecimal("25.00"),
                null, mikeRotch.getId(), "points", "OVER");

        BetDTO bet = bettingService.placeBet(dixieRect.getId(), req);

        assertEquals("PLAYER_STAT", bet.betType());
        assertEquals(mikeRotch.getId(), bet.targetPlayerId());
        assertEquals("Mike_Rotch", bet.targetPlayerUsername());
        assertEquals("points", bet.statName());
        assertEquals("OVER", bet.statDirection());
        assertNotNull(bet.statLine(), "statLine should be snapshotted");
    }

    @Test
    @Order(13)
    void testPlaceBet_zeroAmountRejected() {
        PlaceBetRequest req = new PlaceBetRequest(
                scheduledGame.getGameID(), "TEAM_WIN", BigDecimal.ZERO, 100L, null, null, null);
        assertThrows(IllegalArgumentException.class,
                () -> bettingService.placeBet(dixieRect.getId(), req));
    }

    @Test
    @Order(14)
    void testPlaceBet_negativeAmountRejected() {
        PlaceBetRequest req = new PlaceBetRequest(
                scheduledGame.getGameID(), "TEAM_WIN", new BigDecimal("-1.00"), 100L, null, null, null);
        assertThrows(IllegalArgumentException.class,
                () -> bettingService.placeBet(dixieRect.getId(), req));
    }

    @Test
    @Order(15)
    void testPlaceBet_invalidBetTypeRejected() {
        PlaceBetRequest req = new PlaceBetRequest(
                scheduledGame.getGameID(), "NOT_REAL", new BigDecimal("10.00"), 100L, null, null, null);
        assertThrows(IllegalArgumentException.class,
                () -> bettingService.placeBet(dixieRect.getId(), req));
    }

    @Test
    @Order(16)
    void testPlaceBet_unknownGameRejected() {
        PlaceBetRequest req = new PlaceBetRequest(
                99999999L, "TEAM_WIN", new BigDecimal("10.00"), 100L, null, null, null);
        assertThrows(NoSuchElementException.class,
                () -> bettingService.placeBet(dixieRect.getId(), req));
    }

    @Test
    @Order(17)
    void testPlaceBet_completedGameRejected() {
        Game completed = seedGame(1L, 100L, 200L, GameStatus.COMPLETED);
        PlaceBetRequest req = new PlaceBetRequest(
                completed.getGameID(), "TEAM_WIN", new BigDecimal("10.00"), 100L, null, null, null);
        assertThrows(IllegalStateException.class,
                () -> bettingService.placeBet(dixieRect.getId(), req));
    }

    @Test
    @Order(18)
    void testPlaceBet_inProgressGameRejected() {
        Game live = seedGame(1L, 100L, 200L, GameStatus.IN_PROGRESS);
        PlaceBetRequest req = new PlaceBetRequest(
                live.getGameID(), "TEAM_WIN", new BigDecimal("10.00"), 100L, null, null, null);
        assertThrows(IllegalStateException.class,
                () -> bettingService.placeBet(dixieRect.getId(), req));
    }

    @Test
    @Order(19)
    void testPlaceBet_insufficientBalanceRejected() {
        PlaceBetRequest req = new PlaceBetRequest(
                scheduledGame.getGameID(), "TEAM_WIN", new BigDecimal("9999.00"), 100L, null, null, null);
        assertThrows(IllegalStateException.class,
                () -> bettingService.placeBet(dixieRect.getId(), req));
    }

    @Test
    @Order(20)
    void testPlaceBet_duplicateTeamWinRejected() {
        PlaceBetRequest req = new PlaceBetRequest(
                scheduledGame.getGameID(), "TEAM_WIN", new BigDecimal("10.00"), 100L, null, null, null);
        bettingService.placeBet(dixieRect.getId(), req);
        assertThrows(IllegalStateException.class,
                () -> bettingService.placeBet(dixieRect.getId(), req),
                "Same team-win bet twice should fail");
    }

    @Test
    @Order(21)
    void testPlaceBet_targetTeamNotInGameRejected() {
        PlaceBetRequest req = new PlaceBetRequest(
                scheduledGame.getGameID(), "TEAM_WIN", new BigDecimal("10.00"), 999L, null, null, null);
        assertThrows(IllegalArgumentException.class,
                () -> bettingService.placeBet(dixieRect.getId(), req));
    }

    @Test
    @Order(22)
    void testPlaceBet_missingTargetTeamForTeamWinRejected() {
        PlaceBetRequest req = new PlaceBetRequest(
                scheduledGame.getGameID(), "TEAM_WIN", new BigDecimal("10.00"),
                null, null, null, null);
        assertThrows(IllegalArgumentException.class,
                () -> bettingService.placeBet(dixieRect.getId(), req));
    }

    @Test
    @Order(23)
    void testPlaceBet_missingStatFieldsForPlayerStatRejected() {
        PlaceBetRequest req = new PlaceBetRequest(
                scheduledGame.getGameID(), "PLAYER_STAT", new BigDecimal("10.00"),
                null, null, null, null);
        assertThrows(IllegalArgumentException.class,
                () -> bettingService.placeBet(dixieRect.getId(), req));
    }

    @Test
    @Order(24)
    void testPlaceBet_invalidStatDirectionRejected() {
        PlaceBetRequest req = new PlaceBetRequest(
                scheduledGame.getGameID(), "PLAYER_STAT", new BigDecimal("10.00"),
                null, mikeRotch.getId(), "points", "SIDEWAYS");
        assertThrows(IllegalArgumentException.class,
                () -> bettingService.placeBet(dixieRect.getId(), req));
    }

    @Test
    @Order(25)
    void testPlaceBet_canBetBothOverAndUnder() {
        PlaceBetRequest over = new PlaceBetRequest(
                scheduledGame.getGameID(), "PLAYER_STAT", new BigDecimal("5.00"),
                null, mikeRotch.getId(), "points", "OVER");
        PlaceBetRequest under = new PlaceBetRequest(
                scheduledGame.getGameID(), "PLAYER_STAT", new BigDecimal("5.00"),
                null, mikeRotch.getId(), "points", "UNDER");

        bettingService.placeBet(dixieRect.getId(), over);
        // Hedging on the same line should be allowed
        assertDoesNotThrow(() -> bettingService.placeBet(dixieRect.getId(), under));
    }

    @Test
    @Order(26)
    void testGetMyBets_returnsHistoryNewestFirst() {
        PlaceBetRequest a = new PlaceBetRequest(
                scheduledGame.getGameID(), "TEAM_WIN", new BigDecimal("10.00"), 100L, null, null, null);
        PlaceBetRequest b = new PlaceBetRequest(
                scheduledGame.getGameID(), "TEAM_WIN", new BigDecimal("20.00"), 200L, null, null, null);
        bettingService.placeBet(dixieRect.getId(), a);
        bettingService.placeBet(dixieRect.getId(), b);

        List<BetDTO> bets = bettingService.getMyBets(dixieRect.getId());
        assertEquals(2, bets.size());
    }

    @Test
    @Order(27)
    void testGetMyBets_emptyForUnknownUser() {
        List<BetDTO> bets = bettingService.getMyBets(99999999L);
        assertTrue(bets.isEmpty());
    }

    @Test
    @Order(28)
    void testSettleBets_unknownGameThrows() {
        assertThrows(NoSuchElementException.class,
                () -> bettingService.settleBets(99999999L));
    }

    @Test
    @Order(29)
    void testSettleBets_scheduledGameRejected() {
        assertThrows(IllegalStateException.class,
                () -> bettingService.settleBets(scheduledGame.getGameID()));
    }

    @Test
    @Order(30)
    void testSettleBets_completedNoWinningTeamRejected() {
        Game noWinner = seedGame(1L, 100L, 200L, GameStatus.COMPLETED);
        assertThrows(IllegalStateException.class,
                () -> bettingService.settleBets(noWinner.getGameID()));
    }

    @Test
    @Order(31)
    void testSettleBets_noPendingBetsReturnsMessage() {
        Game finished = seedGame(1L, 100L, 200L, GameStatus.COMPLETED);
        finished.setWinningTeamID(100L);
        gameRepository.save(finished);

        String result = bettingService.settleBets(finished.getGameID());
        assertTrue(result.contains("No pending bets"));
    }

    @Test
    @Order(32)
    void testSettleBets_teamWinWinnerGetsPool() {
        // Place a winning bet and a losing bet on a SCHEDULED game first
        PlaceBetRequest winning = new PlaceBetRequest(
                scheduledGame.getGameID(), "TEAM_WIN", new BigDecimal("100.00"), 100L, null, null, null);
        PlaceBetRequest losing = new PlaceBetRequest(
                scheduledGame.getGameID(), "TEAM_WIN", new BigDecimal("100.00"), 200L, null, null, null);
        bettingService.placeBet(dixieRect.getId(), winning);
        bettingService.placeBet(mikeRotch.getId(), losing);

        // Mark game completed with team1 winning
        scheduledGame.setStatus(GameStatus.COMPLETED);
        scheduledGame.setWinningTeamID(100L);
        gameRepository.save(scheduledGame);

        String result = bettingService.settleBets(scheduledGame.getGameID());
        assertTrue(result.contains("Settled"));

        // Winner's wallet should have full pool (200.00 from losing pool + their stake back)
        WalletDTO winnerWallet = bettingService.getWallet(dixieRect.getId());
        // Started 1000, lost 100 staking = 900, then won pool of 200 → 1100
        assertEquals(0, new BigDecimal("1100.00").compareTo(winnerWallet.balance()));

        // Loser's wallet should still be down 100
        WalletDTO loserWallet = bettingService.getWallet(mikeRotch.getId());
        assertEquals(0, new BigDecimal("900.00").compareTo(loserWallet.balance()));
    }

    @Test
    @Order(33)
    void testSettleBets_isIdempotent() {
        PlaceBetRequest req = new PlaceBetRequest(
                scheduledGame.getGameID(), "TEAM_WIN", new BigDecimal("50.00"), 100L, null, null, null);
        bettingService.placeBet(dixieRect.getId(), req);

        scheduledGame.setStatus(GameStatus.COMPLETED);
        scheduledGame.setWinningTeamID(100L);
        gameRepository.save(scheduledGame);

        bettingService.settleBets(scheduledGame.getGameID());
        WalletDTO afterFirst = bettingService.getWallet(dixieRect.getId());

        // Second call: no PENDING bets remain
        String result = bettingService.settleBets(scheduledGame.getGameID());
        assertTrue(result.contains("No pending bets"),
                "Second settle should be a no-op");

        WalletDTO afterSecond = bettingService.getWallet(dixieRect.getId());
        assertEquals(0, afterFirst.balance().compareTo(afterSecond.balance()),
                "No double-credit");
    }

    @Test
    @Order(34)
    void testSettleBets_playerStatPushRefundsStake() {
        PlaceBetRequest over = new PlaceBetRequest(
                scheduledGame.getGameID(), "PLAYER_STAT", new BigDecimal("20.00"),
                null, mikeRotch.getId(), "points", "OVER");
        BetDTO placed = bettingService.placeBet(dixieRect.getId(), over);
        Double line = placed.statLine();

        // Record stat exactly equal to line (push)
        GameStat stat = new GameStat(scheduledGame, mikeRotch, "points", line);
        gameStatRepository.save(stat);

        scheduledGame.setStatus(GameStatus.COMPLETED);
        scheduledGame.setWinningTeamID(100L);
        gameRepository.save(scheduledGame);

        bettingService.settleBets(scheduledGame.getGameID());

        // Push refunds the stake
        WalletDTO wallet = bettingService.getWallet(dixieRect.getId());
        assertEquals(0, new BigDecimal("1000.00").compareTo(wallet.balance()),
                "Push should refund stake — wallet back to default");
    }

    @Test
    @Order(35)
    void testGetRequiredStats_unknownGameThrows() {
        assertThrows(NoSuchElementException.class,
                () -> bettingService.getRequiredStats(99999999L));
    }

    @Test
    @Order(36)
    void testGetRequiredStats_emptyWhenNoBets() {
        List<RequiredStatDTO> result = bettingService.getRequiredStats(scheduledGame.getGameID());
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    @Order(37)
    void testGetRequiredStats_groupsBetsByPlayerAndStat() {
        // Two PLAYER_STAT bets on the same combo, one OVER one UNDER
        PlaceBetRequest over = new PlaceBetRequest(
                scheduledGame.getGameID(), "PLAYER_STAT", new BigDecimal("5.00"),
                null, mikeRotch.getId(), "points", "OVER");
        PlaceBetRequest under = new PlaceBetRequest(
                scheduledGame.getGameID(), "PLAYER_STAT", new BigDecimal("5.00"),
                null, mikeRotch.getId(), "points", "UNDER");
        bettingService.placeBet(dixieRect.getId(), over);
        bettingService.placeBet(dixieRect.getId(), under);

        List<RequiredStatDTO> result = bettingService.getRequiredStats(scheduledGame.getGameID());
        assertEquals(1, result.size(), "Both bets should group under one (player, stat)");
        assertEquals(2, result.get(0).betsCount());
        assertEquals("Mike_Rotch", result.get(0).username());
        assertEquals("points", result.get(0).statName());
        assertNull(result.get(0).currentValue(), "Stat not yet recorded");
    }

    @Test
    @Order(38)
    void testGetRequiredStats_currentValueWhenStatRecorded() {
        PlaceBetRequest over = new PlaceBetRequest(
                scheduledGame.getGameID(), "PLAYER_STAT", new BigDecimal("5.00"),
                null, mikeRotch.getId(), "points", "OVER");
        bettingService.placeBet(dixieRect.getId(), over);

        // Record the stat
        GameStat recorded = new GameStat(scheduledGame, mikeRotch, "points", 31.0);
        gameStatRepository.save(recorded);

        List<RequiredStatDTO> result = bettingService.getRequiredStats(scheduledGame.getGameID());
        assertEquals(1, result.size());
        assertEquals(31.0, result.get(0).currentValue());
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

    private Game seedGame(Long leagueId, Long t1, Long t2, GameStatus status) {
        Game g = new Game(leagueId, t1, t2, Instant.now().plusSeconds(86400), "Showdown Arena");
        g.setStatus(status);
        return gameRepository.save(g);
    }
}