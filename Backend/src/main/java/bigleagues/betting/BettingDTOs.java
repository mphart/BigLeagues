package bigleagues.betting;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Data-transfer types for the betting API.
 *
 * @author Dylan Kramer
 */
public final class BettingDTOs {

    private BettingDTOs() {}

    /**
     * Wallet
     * Returned by GET /betting/wallet and POST /betting/wallet/topup.
     */
    public record WalletDTO(Long userId, String username, BigDecimal balance) {}

    /**
     * Body for POST /betting/wallet/topup.
     * amount – how many BigBucks to add (must be > 0).
     */
    public record TopUpRequest(BigDecimal amount) {}

    /**
     * Full betting line for a game, returned by GET /betting/lines/{gameId}.
     *
     * team1Spread     – from team 1's POV; negative means team 1 is favoured.
     * team1MoneyLine  – American ML for team 1 (e.g. -150 or +130).
     * team2MoneyLine  – American ML for team 2.
     * playerStatLines – map of "userId_statName" → generated over/under line.
     *                   Only includes combos that have been generated so far.
     */
    public record GameLineDTO(
            Long gameId,
            Double team1Spread,
            Integer team1MoneyLine,
            Integer team2MoneyLine,
            Map<String, Double> playerStatLines
    ) {}

    /**
     * Returned when a player-stat line is requested for a combo that had not
     * yet been generated, included inside the full GameLineDTO.
     */
    public record PlayerStatLineDTO(Long userId, String statName, Double line) {}

    /**
     * Body for POST /betting/bets.
     *
     * Required for all bets:
     *   gameId, betType, amount
     *
     * Required for TEAM_WIN:
     *   targetTeamId
     *
     * Required for PLAYER_STAT:
     *   targetPlayerId, statName, statDirection ("OVER" or "UNDER")
     */
    public record PlaceBetRequest(
            Long gameId,
            String betType,          // "TEAM_WIN" or "PLAYER_STAT"
            BigDecimal amount,

            // TEAM_WIN
            Long targetTeamId,

            // PLAYER_STAT
            Long targetPlayerId,
            String statName,
            String statDirection     // "OVER" or "UNDER"
    ) {}

    /**
     * Full bet detail returned by GET /betting/bets/me and nested in game summaries.
     */
    public record BetDTO(
            Long betId,
            Long gameId,
            String betType,
            BetStatus status,
            BigDecimal amount,
            BigDecimal payout,
            String placedAt,
            String settledAt,

            // TEAM_WIN fields (null for PLAYER_STAT)
            Long targetTeamId,

            // PLAYER_STAT fields (null for TEAM_WIN)
            Long targetPlayerId,
            String targetPlayerUsername,
            String statName,
            Double statLine,
            String statDirection
    ) {}


    /**
     * One entry in the mandatory-stats list for a game.
     * Tells the ref / admin exactly which stat they need to record for which
     * player so that all PENDING PLAYER_STAT bets on this game can be settled.
     *
     * currentValue – the value already recorded in game_stats if it exists,
     *                null if the stat has not been entered yet.
     * betsCount    – how many PENDING bets are waiting on this stat.
     */
    public record RequiredStatDTO(
            Long userId,
            String username,
            String statName,
            Double statLine,
            Double currentValue,
            int betsCount
    ) {}
}