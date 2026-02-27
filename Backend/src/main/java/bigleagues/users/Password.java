package bigleagues.users;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "passwords")
@Getter
@Setter
@NoArgsConstructor
public class Password {
  @Id
  private Long id;

  @OneToOne(optional = false)
  @MapsId
  @JoinColumn(name = "user_id")
  private User user;

  @Column(nullable = false)
  private String password;
}
