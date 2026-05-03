package bigleagues.betting;

import bigleagues.Games.Game;
import bigleagues.users.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * A single wager placed by a user on a game.
 * Stake is deducted from the wallet at placement time. Winnings are credited
 * when the game is marked COMPLETED.
 *
 * @author Dylan Kramer
 */
@Entity
@Table(name = "bets")
@Getter
@Setter
@NoArgsConstructor
public class Bet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne
    @JoinColumn(name = "game_id", nullable = false)
    private Game game;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BetType betType;


    //ID of the team this user is predicting will win. Null for PLAYER_STAT bets. */
    @Column(nullable = true)
    private Long targetTeamId;

    //The player being bet on. Null for TEAM_WIN bets.
    @ManyToOne
    @JoinColumn(name = "target_player_id", nullable = true)
    private User targetPlayer;

    // e.g. "points", "assists", "goals". Null for TEAM_WIN bets.
    @Column(nullable = true)
    private String statName;

    // The over/under line at time of placement. Null for TEAM_WIN bets. */
    @Column(nullable = true)
    private Double statLine;

    // Whether the user is betting OVER or UNDER the line. Null for TEAM_WIN bets. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = true)
    private StatDirection statDirection;


    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BetStatus status;

    @Column(nullable = false)
    private Instant placedAt;

    @Column(nullable = true)
    private Instant settledAt;

    // How many BigBucks were credited back on settlement (0 if lost, stake+share if won). */
    @Column(nullable = true, precision = 14, scale = 2)
    private BigDecimal payout;

    public Bet(User user, Game game, BetType betType, BigDecimal amount) {
        this.user = user;
        this.game = game;
        this.betType = betType;
        this.amount = amount;
        this.status = BetStatus.PENDING;
        this.placedAt = Instant.now();
    }
}