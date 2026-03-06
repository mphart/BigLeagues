package bigleagues.leagues;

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
  public enum Sport {
    FOOTBALL,
    BASKETBALL,
    SOCCER,
    OTHER
  }

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @NotBlank(message = "name cannot be empty")
  @Column(unique = true, nullable = false)
  private String name;

  @ManyToOne()
  private User commissioner;
  @ManyToOne()
  private User createdBy;

  private int zipcode;
  private String state;
  private boolean ifActive = true;

  private Sport sport;

  public League(String name, User commissioner, User createdBy, int zipcode, String state, boolean ifActive,
      Sport sport) {
    this.name = name;
    this.commissioner = commissioner;
    this.createdBy = createdBy;
    this.zipcode = zipcode;
    this.state = state;
    this.ifActive = ifActive;
    this.sport = sport;
  }
}
