package bigleagues.betting;

/**
 * The two kinds of bets a user can place.
 *
 * TEAM_WIN   – predict which team wins the game.
 * PLAYER_STAT – predict whether a specific player's named stat will finish
 *               OVER or UNDER the generated line (e.g. "points > 22.5").
 *
 * @author Dylan Kramer
 */
public enum BetType {
    TEAM_WIN,
    PLAYER_STAT
}