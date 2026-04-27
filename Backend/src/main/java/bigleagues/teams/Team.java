package bigleagues.teams;


import bigleagues.leagues.League;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import jakarta.persistence.CascadeType;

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

    @OneToMany(mappedBy = "team", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    private java.util.List<TeamMember> members;

    public TeamCreateDTO toDTO() {
        return new TeamCreateDTO(this.name, this.sport, this.league.getId());
    }

    public Team(String name, String sport, League league) {
        this.name = name;
        this.sport = sport;
        this.league = league;
    }
}
