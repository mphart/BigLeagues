package bigleagues.Games;

/**
 * Sets up the games table in the database. LeagueID, Team1 and 2ID,  game status, time and location
 * @author Dylan Kramer
 */

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "games")
@Getter
@Setter
@NoArgsConstructor
public class Game {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    //Foreign key - WILL be @ManyToOne relation when Leagues are created
    @Column(nullable = true)
    private Long leagueID;

    //foreign keys - WILL become @ManyToOne relation when Team is created
    //First team playing a game
    @Column(nullable = true)
    private Long team1ID;
    //foreign keys - WILL become @ManyToOne relation when Team is created
    //Second team playing game
    @Column(nullable = true)
    private Long team2ID;

    @Column(nullable = true)
    private String status; //Scheduled? In-progress? Complete?

    //Storing time as plain-text: "March 15th, 6:00 PM"
    @Column(nullable = true)
    private String time;

    @Column(nullable = true)
    private String location;
}
