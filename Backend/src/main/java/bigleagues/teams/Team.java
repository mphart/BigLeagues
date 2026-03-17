package bigleagues.teams;


import bigleagues.leagues.League;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "teams")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Team {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable=false)
    private String name;

    @Column(nullable=false)
    private String sport;

    @ManyToOne
    @JoinColumn(name="league_id")
    private League league;

    public Team(String name, String sport, League league) {
        this.name = name;
        this.sport = sport;
        this.league = league;
    }
}
