package bigleagues.games;

/**
 * Sets up the games table in the database. LeagueID, Team1 and 2ID,  game status, time and location
 * @author Dylan Kramer
 */

import bigleagues.stats.GameStat;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.List;

@Entity
@Table(name = "games")
@Getter
@Setter
@NoArgsConstructor
public class Game {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long gameID;

  // Foreign key - WILL be @ManyToOne relation when Leagues are created
  @Column(nullable = true)
  private Long leagueID;

  // foreign keys - WILL become @ManyToOne relation when Team is created
  // First team playing a game
  @Column(nullable = true)
  private Long team1ID;
  // foreign keys - WILL become @ManyToOne relation when Team is created
  // Second team playing game
  @Column(nullable = true)
  private Long team2ID;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private GameStatus status; // SCHEDULED, IN_PROGRESS, COMPLETED

  // Send as military time and date "March 15th, 15:00"
  @Column(nullable = true)
  private Instant time;
  // EX: "State Gym, Iowa State University"
  @Column(nullable = true)
  private String location;
  // Foreign key- set when game status is COMPLETED
  @Column(nullable = true)
  private Long winningTeamID;

  @OneToMany(mappedBy = "game", cascade = CascadeType.ALL, orphanRemoval = true)
  private List<GameStat> gameStats;

  public Game(Long leagueID, Long team1ID, Long team2ID, Instant time, String location) {
    this.leagueID = leagueID;
    this.team1ID = team1ID;
    this.team2ID = team2ID;
    this.status = GameStatus.SCHEDULED;
    this.time = time;
    this.location = location;
  }

  public GameDTO toDTO() {
    return new GameDTO(
        this.getGameID(),
        this.getLeagueID(),
        this.getTeam1ID(),
        this.getTeam2ID(),
        this.getWinningTeamID(),
        this.getStatus().name(),
        this.getTime().toString(),
        this.getLocation());
  }
}
