package bigleagues.leagues;

import bigleagues.teams.Team;
import bigleagues.users.User;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import java.util.ArrayList;

import java.util.List;

@Entity
@Table(name = "leagues")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class League {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @NotBlank(message = "name cannot be empty")
  @Column(unique = true, nullable = false)
  private String name;

  @ManyToOne()
  private User commissioner;

  @OneToMany(mappedBy = "league", cascade = CascadeType.ALL, orphanRemoval = true)
  private List<LeagueMember> members = new ArrayList<>();

  public void addMember(User user, Permission permissions) {
    LeagueMember membership = new LeagueMember();
    membership.setUser(user);
    membership.setLeague(this);
    membership.setPermissionLevel(permissions);
    this.members.add(membership);
  }

  @ManyToOne
  private User createdBy;
  // Owning side of league and team relation
  @OneToMany(mappedBy = "league")
  private List<Team> teams;

  private int zipcode;
  private String state;
  private boolean ifActive = true;

  private String sport;

  public League(String name, User commissioner, User createdBy, int zipcode, String state, boolean ifActive,
      String sport) {
    this.name = name;
    this.commissioner = commissioner;
    this.createdBy = createdBy;
    this.zipcode = zipcode;
    this.state = state;
    this.ifActive = ifActive;
    this.sport = sport;
  }

  public LeagueDTO toDTO() {
    return new LeagueDTO(this.id, this.commissioner.getUsername(), this.commissioner.getId(), this.name, this.sport,
        this.zipcode, this.state);
  }
}
