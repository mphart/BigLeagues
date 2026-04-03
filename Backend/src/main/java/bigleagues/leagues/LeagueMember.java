package bigleagues.leagues;

import bigleagues.users.User;
import jakarta.persistence.*;
import lombok.*;

enum Permission {
  OWNER,
  MEMBER,
  REF,

};

@Entity
@Table(name = "league_members")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class LeagueMember {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne
  @JoinColumn(name = "league_id")
  private League league;

  @ManyToOne
  @JoinColumn(name = "user_id")
  private User user;

  @Column(nullable = false)
  @Enumerated(EnumType.ORDINAL)
  private Permission permissionLevel;
}
