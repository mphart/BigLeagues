package bigleagues.stats;
/**
 * A single stat entry for a player in a game.
 * Uses a key-value model so any sport's stats are supported without schema changes.
 * Example: statName="points", statValue=22
 *
 * @author Dylan Kramer
 */
import bigleagues.Games.Game;
import bigleagues.users.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "game_stats")
@Getter
@Setter
@NoArgsConstructor
public class GameStat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long statID;

    // Foreign key to games table
    @ManyToOne
    @JoinColumn(name = "gameID", nullable = false)
    private Game game;

    // Foreign key to users table — null means this is a game-level stat, not a player stat
    @ManyToOne
    @JoinColumn(name = "userID", nullable = true)
    private User user;

    // e.g. "points", "assists", "goals", "saves", "strikeouts" — anything
    @Column(nullable = false)
    private String statName;

    // Numeric value for the stat
    @Column(nullable = false)
    private Double statValue;

    public GameStat(Game game, User user, String statName, Double statValue) {
        this.game = game;
        this.user = user;
        this.statName = statName;
        this.statValue = statValue;
    }
}