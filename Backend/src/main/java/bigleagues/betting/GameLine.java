package bigleagues.betting;

import bigleagues.Games.Game;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * A randomised betting line for a single game. Generated once on first request
 * and persisted so it never changes after users have seen it.

 * @author Dylan Kramer
 */
@Entity
@Table(name = "game_lines")
@Getter
@Setter
@NoArgsConstructor
public class GameLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "game_id", nullable = false, unique = true)
    private Game game;

    // Team 1 point spread (negative = team 1 favoured).
    @Column(nullable = false)
    private Double team1Spread;

    // money line for team 1.
    @Column(nullable = false)
    private Integer team1MoneyLine;

    // money line for team 2.
    @Column(nullable = false)
    private Integer team2MoneyLine;

    // key = "userId_statName", value = the over/under line for that player stat.
    @ElementCollection
    @CollectionTable(name = "player_stat_lines",
            joinColumns = @JoinColumn(name = "game_line_id"))
    @MapKeyColumn(name = "stat_key")
    @Column(name = "line_value")
    private Map<String, Double> playerStatLines = new HashMap<>();

    @Column(nullable = false)
    private Instant generatedAt;

    public GameLine(Game game, Double team1Spread, Integer team1MoneyLine, Integer team2MoneyLine) {
        this.game = game;
        this.team1Spread = team1Spread;
        this.team1MoneyLine = team1MoneyLine;
        this.team2MoneyLine = team2MoneyLine;
        this.generatedAt = Instant.now();
    }
    public static String statKey(Long userId, String statName) {
        return userId + "_" + statName.toLowerCase().trim();
    }
}