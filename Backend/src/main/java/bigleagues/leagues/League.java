package bigleagues.leagues;

import java.util.ArrayList;
import java.util.List;

import bigleagues.users.User;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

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
  @ManyToOne()

  @OneToMany(mappedBy = "league", cascade = CascadeType.ALL, orphanRemoval = true)
  private List<LeagueMember> members = new ArrayList<>();

  public void addMember(User user, Permission permissions) {
    LeagueMember membership = new LeagueMember();
    membership.setUser(user);
    membership.setLeague(this);
    membership.setPermissionLevel(permissions);
    this.members.add(membership);
  }

  private User createdBy;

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
}
