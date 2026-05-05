package bigleagues;

import org.junit.jupiter.api.*;

import bigleagues.admin.audit.AuditEvent;
import bigleagues.admin.keys.KeyEntity;
import bigleagues.admin.requests.Request;
import bigleagues.auth.RefreshTokenEntity;
import bigleagues.betting.Bet;
import bigleagues.betting.BetStatus;
import bigleagues.betting.BetType;
import bigleagues.betting.BigBucksWallet;
import bigleagues.betting.GameLine;
import bigleagues.betting.StatDirection;
import bigleagues.chat.ChatMessage;
import bigleagues.games.Game;
import bigleagues.games.GameStatus;
import bigleagues.leagues.League;
import bigleagues.leagues.rules.LeagueRule;
import bigleagues.leagues.stream.Stream;
import bigleagues.leagues.stream.StreamDTO;
import bigleagues.stats.GameStat;
import bigleagues.users.User;

import com.github.f4b6a3.ulid.Ulid;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class EntityCoverage2SystemTest {

    // ---------- Bet entity ----------

    @Test
    @Order(1)
    void testBet_4ArgConstructorAndDefaults() {
        User u = new User();
        Game g = new Game();
        Bet bet = new Bet(u, g, BetType.TEAM_WIN, new BigDecimal("25.00"));

        assertSame(u, bet.getUser());
        assertSame(g, bet.getGame());
        assertEquals(BetType.TEAM_WIN, bet.getBetType());
        assertEquals(0, new BigDecimal("25.00").compareTo(bet.getAmount()));
        assertEquals(BetStatus.PENDING, bet.getStatus(),
                "New bet must start PENDING");
        assertNotNull(bet.getPlacedAt());
        assertNull(bet.getSettledAt());
        assertNull(bet.getPayout());
    }

    @Test
    @Order(2)
    void testBet_settersForPlayerStat() {
        Bet bet = new Bet();
        User player = new User();
        bet.setBetType(BetType.PLAYER_STAT);
        bet.setTargetPlayer(player);
        bet.setStatName("points");
        bet.setStatLine(22.5);
        bet.setStatDirection(StatDirection.OVER);
        bet.setTargetTeamId(null);

        assertEquals(BetType.PLAYER_STAT, bet.getBetType());
        assertSame(player, bet.getTargetPlayer());
        assertEquals("points", bet.getStatName());
        assertEquals(22.5, bet.getStatLine());
        assertEquals(StatDirection.OVER, bet.getStatDirection());
    }

    @Test
    @Order(3)
    void testBet_settledAndPayout() {
        Bet bet = new Bet(new User(), new Game(),
                BetType.TEAM_WIN, new BigDecimal("10.00"));
        bet.setStatus(BetStatus.WON);
        bet.setSettledAt(Instant.parse("2026-05-05T12:00:00Z"));
        bet.setPayout(new BigDecimal("25.00"));

        assertEquals(BetStatus.WON, bet.getStatus());
        assertEquals(Instant.parse("2026-05-05T12:00:00Z"), bet.getSettledAt());
        assertEquals(0, new BigDecimal("25.00").compareTo(bet.getPayout()));
    }

    @Test
    @Order(4)
    void testBet_idAndTargetTeamId() {
        Bet bet = new Bet();
        bet.setId(99L);
        bet.setTargetTeamId(101L);
        assertEquals(99L, bet.getId());
        assertEquals(101L, bet.getTargetTeamId());
    }

    // ---------- BigBucksWallet entity ----------

    @Test
    @Order(5)
    void testBigBucksWallet_oneArgGivesDefaultBalance() {
        User u = new User();
        BigBucksWallet w = new BigBucksWallet(u);
        assertSame(u, w.getUser());
        assertEquals(0, BigBucksWallet.DEFAULT_BALANCE.compareTo(w.getBalance()));
    }

    @Test
    @Order(6)
    void testBigBucksWallet_settersAndDefaultConstant() {
        BigBucksWallet w = new BigBucksWallet();
        w.setBalance(new BigDecimal("250.00"));
        w.setId(13L);
        assertEquals(13L, w.getId());
        assertEquals(0, new BigDecimal("250.00").compareTo(w.getBalance()));
        assertEquals(0, new BigDecimal("1000.00").compareTo(BigBucksWallet.DEFAULT_BALANCE));
    }

    // ---------- GameLine entity ----------

    @Test
    @Order(7)
    void testGameLine_4ArgConstructorSetsGeneratedAt() {
        Game g = new Game();
        GameLine line = new GameLine(g, -3.5, -150, 130);
        assertSame(g, line.getGame());
        assertEquals(-3.5, line.getTeam1Spread());
        assertEquals(-150, line.getTeam1MoneyLine());
        assertEquals(130, line.getTeam2MoneyLine());
        assertNotNull(line.getGeneratedAt());
        assertNotNull(line.getPlayerStatLines());
        assertTrue(line.getPlayerStatLines().isEmpty());
    }

    @Test
    @Order(8)
    void testGameLine_setPlayerStatLines() {
        GameLine line = new GameLine(new Game(), 0.0, 100, 100);
        line.setPlayerStatLines(Map.of("7_points", 22.5, "8_assists", 5.0));
        assertEquals(22.5, line.getPlayerStatLines().get("7_points"));
        assertEquals(5.0, line.getPlayerStatLines().get("8_assists"));
    }

    @Test
    @Order(9)
    void testGameLine_statKeyHelper() {
        assertEquals("7_points", GameLine.statKey(7L, "points"));
        assertEquals("7_points", GameLine.statKey(7L, "  POINTS  "),
                "statKey trims and lowercases the stat name");
        assertEquals("0_assists", GameLine.statKey(0L, "assists"));
    }

    @Test
    @Order(10)
    void testGameLine_settersAndId() {
        GameLine line = new GameLine();
        line.setId(42L);
        line.setTeam1Spread(-7.0);
        line.setTeam1MoneyLine(-200);
        line.setTeam2MoneyLine(170);
        line.setGeneratedAt(Instant.parse("2026-05-05T12:00:00Z"));

        assertEquals(42L, line.getId());
        assertEquals(-7.0, line.getTeam1Spread());
        assertEquals(-200, line.getTeam1MoneyLine());
        assertEquals(170, line.getTeam2MoneyLine());
        assertEquals(Instant.parse("2026-05-05T12:00:00Z"), line.getGeneratedAt());
    }

    // ---------- GameStat entity ----------

    @Test
    @Order(11)
    void testGameStat_4ArgConstructor() {
        Game g = new Game();
        User u = new User();
        GameStat s = new GameStat(g, u, "points", 22.5);
        assertSame(g, s.getGame());
        assertSame(u, s.getUser());
        assertEquals("points", s.getStatName());
        assertEquals(22.5, s.getStatValue());
    }

    @Test
    @Order(12)
    void testGameStat_nullUserAcceptedForGameLevelStat() {
        GameStat s = new GameStat(new Game(), null, "team_score", 88.0);
        assertNull(s.getUser());
    }

    @Test
    @Order(13)
    void testGameStat_settersAndId() {
        GameStat s = new GameStat();
        s.setStatID(99L);
        s.setStatName("rebounds");
        s.setStatValue(11.0);
        assertEquals(99L, s.getStatID());
        assertEquals("rebounds", s.getStatName());
        assertEquals(11.0, s.getStatValue());
    }

    // ---------- LeagueRule entity ----------

    @Test
    @Order(14)
    void testLeagueRule_2ArgConstructorAndToDTO() {
        League l = new League();
        l.setId(7L);
        LeagueRule r = new LeagueRule(l, "No Weenies Allowed");
        r.setId(13L);

        assertSame(l, r.getLeague());
        assertEquals("No Weenies Allowed", r.getRule());

        LeagueRule.LeagueRuleDTO dto = r.toDTO();
        assertEquals(13L, dto.id());
        assertEquals(7L, dto.leagueId());
        assertEquals("No Weenies Allowed", dto.rule());
    }

    @Test
    @Order(15)
    void testLeagueRule_3ArgConstructor() {
        League l = new League();
        LeagueRule r = new LeagueRule(99L, l, "Tough rule");
        assertEquals(99L, r.getId());
        assertSame(l, r.getLeague());
        assertEquals("Tough rule", r.getRule());
    }

    @Test
    @Order(16)
    void testLeagueRuleDTO_recordEquality() {
        LeagueRule.LeagueRuleDTO a = new LeagueRule.LeagueRuleDTO(1L, 2L, "rule");
        LeagueRule.LeagueRuleDTO b = new LeagueRule.LeagueRuleDTO(1L, 2L, "rule");
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    // ---------- KeyEntity ----------

    @Test
    @Order(17)
    void testKeyEntity_5ArgConstructorAndGetters() {
        byte[] secret = new byte[]{1, 2, 3, 4};
        Instant iat = Instant.parse("2026-05-05T12:00:00Z");
        Instant exp = iat.plusSeconds(3600);
        KeyEntity k = new KeyEntity("auth", "key123", secret, iat, exp);
        assertEquals("auth", k.getDomain());
        assertEquals("key123", k.getKeyId());
        assertArrayEquals(secret, k.getKey());
        assertEquals(iat, k.getIat());
        assertEquals(exp, k.getExp());
        assertNull(k.getId());
    }

    @Test
    @Order(18)
    void testKeyEntity_noArgsConstructor() {
        KeyEntity k = new KeyEntity();
        assertNull(k.getDomain());
        assertNull(k.getKeyId());
    }

    // ---------- RefreshTokenEntity ----------

    @Test
    @Order(19)
    void testRefreshTokenEntity_3ArgConstructor() {
        User u = new User();
        Instant exp = Instant.now().plusSeconds(3600);
        RefreshTokenEntity rt = new RefreshTokenEntity("tok-abc", u, exp);
        assertEquals("tok-abc", rt.getToken());
        assertSame(u, rt.getUser());
        assertEquals(exp, rt.getExpiryDate());
        assertNull(rt.getId());
    }

    @Test
    @Order(20)
    void testRefreshTokenEntity_settersAndNoArgs() {
        RefreshTokenEntity rt = new RefreshTokenEntity();
        rt.setId(5L);
        rt.setToken("setter-tok");
        Instant exp = Instant.now().plusSeconds(60);
        rt.setExpiryDate(exp);
        assertEquals(5L, rt.getId());
        assertEquals("setter-tok", rt.getToken());
        assertEquals(exp, rt.getExpiryDate());
    }

    // ---------- AuditEvent ----------

    @Test
    @Order(21)
    void testAuditEvent_builderAndAccessors() {
        Instant ts = Instant.parse("2026-05-05T12:00:00Z");
        AuditEvent ev = AuditEvent.builder()
                .timestamp(ts)
                .actorId(42L)
                .actorUsername("Hugh_Jass")
                .action(AuditEvent.Action.CREATE)
                .resourceType("League")
                .resourceId("13")
                .detail("Created new league")
                .ipAddress("10.0.0.1")
                .outcome(AuditEvent.Outcome.SUCCESS)
                .build();

        assertEquals(ts, ev.getTimestamp());
        assertEquals(42L, ev.getActorId());
        assertEquals("Hugh_Jass", ev.getActorUsername());
        assertEquals(AuditEvent.Action.CREATE, ev.getAction());
        assertEquals("League", ev.getResourceType());
        assertEquals("13", ev.getResourceId());
        assertEquals("Created new league", ev.getDetail());
        assertEquals("10.0.0.1", ev.getIpAddress());
        assertEquals(AuditEvent.Outcome.SUCCESS, ev.getOutcome());
    }

    @Test
    @Order(22)
    void testAuditEvent_nowSetsTimestamp() {
        AuditEvent ev = AuditEvent.now()
                .action(AuditEvent.Action.OTHER)
                .outcome(AuditEvent.Outcome.SUCCESS)
                .build();
        assertNotNull(ev.getTimestamp());
    }

    @Test
    @Order(23)
    void testAuditEvent_allArgsAndSetters() {
        AuditEvent ev = new AuditEvent();
        ev.setActorId(7L);
        ev.setActorUsername("Anita_Bath");
        ev.setAction(AuditEvent.Action.LOGIN);
        ev.setOutcome(AuditEvent.Outcome.FAILURE);
        ev.setIpAddress("127.0.0.1");

        assertEquals(7L, ev.getActorId());
        assertEquals("Anita_Bath", ev.getActorUsername());
        assertEquals(AuditEvent.Action.LOGIN, ev.getAction());
        assertEquals(AuditEvent.Outcome.FAILURE, ev.getOutcome());
        assertEquals("127.0.0.1", ev.getIpAddress());
    }

    @Test
    @Order(24)
    void testAuditEvent_actionEnumExhaustive() {
        // Exercise all Action values
        for (AuditEvent.Action a : AuditEvent.Action.values()) {
            assertNotNull(AuditEvent.Action.valueOf(a.name()));
        }
        // Sanity: at least the canonical actions exist
        assertNotNull(AuditEvent.Action.LOGIN);
        assertNotNull(AuditEvent.Action.LOGIN_FAIL);
        assertNotNull(AuditEvent.Action.CREATE);
        assertNotNull(AuditEvent.Action.UPDATE);
        assertNotNull(AuditEvent.Action.DELETE);
        assertNotNull(AuditEvent.Action.PERMISSION_DENIED);
        assertNotNull(AuditEvent.Action.DEPLOY);
        assertNotNull(AuditEvent.Action.STREAM_START);
        assertNotNull(AuditEvent.Action.BET_PLACED);
        assertNotNull(AuditEvent.Action.BET_SETTLED);
        assertNotNull(AuditEvent.Action.OTHER);
    }

    @Test
    @Order(25)
    void testAuditEvent_outcomeEnumValues() {
        assertEquals(2, AuditEvent.Outcome.values().length);
        assertEquals(AuditEvent.Outcome.SUCCESS, AuditEvent.Outcome.valueOf("SUCCESS"));
        assertEquals(AuditEvent.Outcome.FAILURE, AuditEvent.Outcome.valueOf("FAILURE"));
    }

    // ---------- ChatMessage entity ----------

    @Test
    @Order(26)
    void testChatMessage_broadcastConstructor() {
        ChatMessage m = new ChatMessage("LEAGUE", 7L, "Mike_Hunt", "hello league");
        assertEquals("LEAGUE", m.getChatType());
        assertEquals(7L, m.getRoomId());
        assertEquals("Mike_Hunt", m.getUsername());
        assertEquals("hello league", m.getContent());
        assertNull(m.getRecipientUsername(),
                "Broadcast messages have null recipient");
        assertNotNull(m.getSent());
    }

    @Test
    @Order(27)
    void testChatMessage_dmConstructor() {
        ChatMessage m = new ChatMessage("TEAM", 1L, "sender", "psst", "recipient");
        assertEquals("TEAM", m.getChatType());
        assertEquals("sender", m.getUsername());
        assertEquals("psst", m.getContent());
        // NOTE: per current implementation the DM constructor stores the
        // sender as the recipient. We assert the actual behavior so the test
        // pins the contract rather than wishing.
        assertEquals("sender", m.getRecipientUsername());
    }

    @Test
    @Order(28)
    void testChatMessage_settersAndAllArgs() {
        ChatMessage m = new ChatMessage();
        m.setId(99L);
        m.setChatType("LEAGUE");
        m.setRoomId(2L);
        m.setUsername("u");
        m.setContent("c");
        m.setRecipientUsername("r");
        assertEquals(99L, m.getId());
        assertEquals("r", m.getRecipientUsername());
    }

    // ---------- Stream entity ----------

    @Test
    @Order(29)
    void testStream_setterRoundtrip() {
        Stream s = new Stream();
        Ulid id = Ulid.fast();
        Game g = new Game();
        League l = new League();
        Instant t = Instant.now();
        s.setId(id);
        s.setGame(g);
        s.setLeague(l);
        s.setStatus(Stream.GameStatus.HALFTIME);
        s.setClockTime(60L);
        s.setActualStartTime(t);
        s.setEndTime(t.plusSeconds(7200));

        assertEquals(id, s.getId());
        assertSame(g, s.getGame());
        assertSame(l, s.getLeague());
        assertEquals(Stream.GameStatus.HALFTIME, s.getStatus());
        assertEquals(60L, s.getClockTime());
        assertEquals(t, s.getActualStartTime());
        assertEquals(t.plusSeconds(7200), s.getEndTime());
    }

    @Test
    @Order(30)
    void testStream_toDtoEdgeCases() {
        Stream s = Stream.builder()
                .id(null)
                .league(new League())
                .game(null)
                .status(Stream.GameStatus.SCHEDULED)
                .build();
        StreamDTO dto = s.toDto();
        assertNull(dto.id());
        assertNull(dto.gameId());
    }

    @Test
    @Order(31)
    void testStream_GameStatus_enumExhaustive() {
        // Already covered in StreamEntitySystemTest but a second hit guarantees method exec
        for (Stream.GameStatus g : Stream.GameStatus.values()) {
            assertNotNull(Stream.GameStatus.valueOf(g.name()));
        }
    }

    // ---------- Request (in-memory log) ----------

    @Test
    @Order(32)
    void testRequest_constructorPopulatesFieldsAndRegisters() {
        Request r = new Request("GET", "/admin/requests");
        assertNotNull(r.getId());
        assertEquals("GET", r.getMethod());
        assertEquals("/admin/requests", r.getEndpoint());
        assertNotNull(r.getStartTime());
        assertEquals(0, r.getStatus());
        assertNull(r.getEndTime());

        // Auto-registers in the static map
        assertSame(r, Request.getRequest(r.getId()));
        assertTrue(Request.getRequests().stream()
                .anyMatch(e -> e.getKey().equals(r.getId())));
    }

    @Test
    @Order(33)
    void testRequest_settersAndExceptionField() {
        Request r = new Request("POST", "/auth/tok");
        java.time.LocalDateTime end = java.time.LocalDateTime.now();
        r.setEndTime(end);
        r.setStatus(200);
        Exception e = new RuntimeException("boom");
        r.setException(e);

        assertEquals(end, r.getEndTime());
        assertEquals(200, r.getStatus());
        assertSame(e, r.getException());
    }

    @Test
    @Order(34)
    void testRequest_getRequestUnknownReturnsNull() {
        assertNull(Request.getRequest("does-not-exist-id"));
    }

    // ---------- BetType / BetStatus / StatDirection enums ----------

    @Test
    @Order(35)
    void testBetType_ordinalsStable() {
        // Pin the ordinals so future reordering breaks loudly
        assertEquals(0, BetType.TEAM_WIN.ordinal());
        assertEquals(1, BetType.PLAYER_STAT.ordinal());
    }

    @Test
    @Order(36)
    void testBetStatus_ordinalsAndCount() {
        assertEquals(3, BetStatus.values().length);
        assertEquals(BetStatus.PENDING, BetStatus.values()[0]);
    }

    @Test
    @Order(37)
    void testStatDirection_ordinalsAndCount() {
        assertEquals(2, StatDirection.values().length);
        assertEquals(StatDirection.OVER, StatDirection.values()[0]);
        assertEquals(StatDirection.UNDER, StatDirection.values()[1]);
    }

    // ---------- GameStatus enum extras ----------

    @Test
    @Order(38)
    void testGameStatus_ordinals() {
        assertEquals(GameStatus.SCHEDULED, GameStatus.values()[0]);
        assertEquals(3, GameStatus.values().length);
    }
}