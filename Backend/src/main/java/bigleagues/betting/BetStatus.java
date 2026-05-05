package bigleagues.betting;

/**
 * Lifecycle state of a single bet.
 *
 * PENDING  – game not yet completed, bet not yet settled.
 * WON      – bet was correct; winnings have been credited to the wallet.
 * LOST     – bet was incorrect; stake has already been deducted at placement time.
 * @author Dylan Kramer
 */
public enum BetStatus {
    PENDING,
    WON,
    LOST
}