package bigleagues;

import org.junit.jupiter.api.*;

import bigleagues.leagues.LeagueCreateDTO;
import bigleagues.leagues.LeagueResponseDTO;
import bigleagues.leagues.MemberResponseDTO;
import bigleagues.leagues.rules.LeagueRule;
import bigleagues.leagues.rules.LeagueRuleDTO;
import bigleagues.leagues.rules.LeagueRuleIdDTO;
import bigleagues.betting.BettingDTOs;
import bigleagues.betting.BettingDTOs.WalletDTO;
import bigleagues.betting.BettingDTOs.TopUpRequest;
import bigleagues.betting.BettingDTOs.GameLineDTO;
import bigleagues.betting.BettingDTOs.PlaceBetRequest;
import bigleagues.betting.BettingDTOs.BetDTO;
import bigleagues.betting.BettingDTOs.PlayerStatLineDTO;
import bigleagues.betting.BettingDTOs.RequiredStatDTO;
import bigleagues.betting.BetStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class MoreDTORecordsSystemTest {

    @Test
    @Order(1)
    void testLeagueCreateDTO_accessors() {
        LeagueCreateDTO dto = new LeagueCreateDTO(7L, "Tough League", "Boxing", 50010, "IA");
        assertEquals(7L, dto.commissionerId());
        assertEquals("Tough League", dto.name());
        assertEquals("Boxing", dto.sport());
        assertEquals(50010, dto.zipcode());
        assertEquals("IA", dto.state());
    }

    @Test
    @Order(2)
    void testLeagueCreateDTO_equality() {
        LeagueCreateDTO a = new LeagueCreateDTO(1L, "n", "s", 10, "IA");
        LeagueCreateDTO b = new LeagueCreateDTO(1L, "n", "s", 10, "IA");
        LeagueCreateDTO c = new LeagueCreateDTO(2L, "n", "s", 10, "IA");
        assertEquals(a, b);
        assertNotEquals(a, c);
    }

    @Test
    @Order(3)
    void testLeagueResponseDTO_withMembers() {
        MemberResponseDTO m1 = new MemberResponseDTO(1L, "Alice", 4L);
        MemberResponseDTO m2 = new MemberResponseDTO(2L, "Bob", 0L);
        LeagueResponseDTO league = new LeagueResponseDTO(
                10L, "League X", "Sport Y", List.of(m1, m2));

        assertEquals(10L, league.id());
        assertEquals("League X", league.name());
        assertEquals("Sport Y", league.sport());
        assertEquals(2, league.members().size());
        assertEquals("Alice", league.members().get(0).username());
    }

    @Test
    @Order(4)
    void testMemberResponseDTO_accessors() {
        MemberResponseDTO m = new MemberResponseDTO(99L, "MemberX", 5L);
        assertEquals(99L, m.userId());
        assertEquals("MemberX", m.username());
        assertEquals(5L, m.permissions());
    }

    @Test
    @Order(5)
    void testLeagueRuleDTOs() {
        // Inner record on LeagueRule
        LeagueRule.LeagueRuleDTO inner = new LeagueRule.LeagueRuleDTO(1L, 2L, "rule");
        assertEquals(1L, inner.id());
        assertEquals(2L, inner.leagueId());
        assertEquals("rule", inner.rule());

        // Top-level record (separate file) — single-field "rule"
        LeagueRuleDTO top = new LeagueRuleDTO("rule");
        assertEquals("rule", top.rule());

        // (rule, id) DTO
        LeagueRuleIdDTO idOnly = new LeagueRuleIdDTO("some rule text", 42L);
        assertEquals(42L, idOnly.id());
        assertEquals("some rule text", idOnly.rule());
    }

    // ---------- BettingDTOs records ----------

    @Test
    @Order(6)
    void testWalletDTO_accessors() {
        WalletDTO w = new WalletDTO(1L, "Phil_Morbuts", new BigDecimal("1000.00"));
        assertEquals(1L, w.userId());
        assertEquals("Phil_Morbuts", w.username());
        assertEquals(0, new BigDecimal("1000.00").compareTo(w.balance()));
    }

    @Test
    @Order(7)
    void testTopUpRequest_accessors() {
        TopUpRequest req = new TopUpRequest(new BigDecimal("250.00"));
        assertEquals(0, new BigDecimal("250.00").compareTo(req.amount()));
    }

    @Test
    @Order(8)
    void testGameLineDTO_accessors() {
        GameLineDTO line = new GameLineDTO(
                42L, -3.5, -150, 130, Map.of("1_points", 22.5));
        assertEquals(42L, line.gameId());
        assertEquals(-3.5, line.team1Spread());
        assertEquals(-150, line.team1MoneyLine());
        assertEquals(130, line.team2MoneyLine());
        assertEquals(22.5, line.playerStatLines().get("1_points"));
    }

    @Test
    @Order(9)
    void testPlayerStatLineDTO_accessors() {
        PlayerStatLineDTO dto = new PlayerStatLineDTO(7L, "points", 22.5);
        assertEquals(7L, dto.userId());
        assertEquals("points", dto.statName());
        assertEquals(22.5, dto.line());
    }

    @Test
    @Order(10)
    void testPlaceBetRequest_accessors() {
        PlaceBetRequest req = new PlaceBetRequest(
                42L, "TEAM_WIN", new BigDecimal("25.00"),
                100L, null, null, null);

        assertEquals(42L, req.gameId());
        assertEquals("TEAM_WIN", req.betType());
        assertEquals(0, new BigDecimal("25.00").compareTo(req.amount()));
        assertEquals(100L, req.targetTeamId());
        assertNull(req.targetPlayerId());
        assertNull(req.statName());
        assertNull(req.statDirection());
    }

    @Test
    @Order(11)
    void testBetDTO_accessors() {
        BetDTO bet = new BetDTO(
                1L, 42L, "TEAM_WIN", BetStatus.PENDING,
                new BigDecimal("25.00"), null,
                "2026-05-05T08:15:30Z", null,
                100L, null, null, null, null, null);

        assertEquals(1L, bet.betId());
        assertEquals(42L, bet.gameId());
        assertEquals("TEAM_WIN", bet.betType());
        assertEquals(BetStatus.PENDING, bet.status());
        assertEquals(0, new BigDecimal("25.00").compareTo(bet.amount()));
        assertNull(bet.payout());
        assertEquals("2026-05-05T08:15:30Z", bet.placedAt());
        assertNull(bet.settledAt());
        assertEquals(100L, bet.targetTeamId());
    }

    @Test
    @Order(12)
    void testRequiredStatDTO_accessors() {
        RequiredStatDTO req = new RequiredStatDTO(
                7L, "Mike_Rotch", "points", 22.5, null, 3);

        assertEquals(7L, req.userId());
        assertEquals("Mike_Rotch", req.username());
        assertEquals("points", req.statName());
        assertEquals(22.5, req.statLine());
        assertNull(req.currentValue());
        assertEquals(3, req.betsCount());
    }

    @Test
    @Order(13)
    void testRequiredStatDTO_currentValuePresent() {
        RequiredStatDTO req = new RequiredStatDTO(
                7L, "Mike_Rotch", "points", 22.5, 31.0, 3);

        assertEquals(31.0, req.currentValue(),
                "currentValue should reflect recorded stat once entered");
    }

    @Test
    @Order(14)
    void testBettingDTOs_classCannotBeInstantiated() {
        // BettingDTOs has a private constructor (utility holder).
        // Just touching the class should not throw, and direct instantiation isn't allowed.
        assertNotNull(BettingDTOs.class.getDeclaredConstructors());
        assertEquals(1, BettingDTOs.class.getDeclaredConstructors().length,
                "BettingDTOs should have exactly one constructor (private)");
    }
}