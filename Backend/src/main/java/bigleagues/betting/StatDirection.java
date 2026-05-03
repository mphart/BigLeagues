package bigleagues.betting;

/**
 * Direction of a PLAYER_STAT bet relative to the generated line.
 *
 * OVER  – the player's final stat value will be strictly greater than the line.
 * UNDER – the player's final stat value will be strictly less than the line.
 *
 * If the stat lands exactly on the line the bet is a PUSH and the stake is
 * refunded (handled in BettingService.settleBets).
 *
 * @author Dylan Kramer
 */
public enum StatDirection {
    OVER,
    UNDER
}