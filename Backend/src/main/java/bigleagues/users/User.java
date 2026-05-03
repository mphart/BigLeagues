package bigleagues.users;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.*;
import jakarta.persistence.*;
import lombok.*;
import bigleagues.auth.RefreshTokenEntity;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class User {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @NotBlank(message = "Username cannot be empty")
  @Column(unique = true, nullable = false)
  private String username;

  @JsonIgnore
  @OneToOne(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
  private Password password;

  public void setPassword(Password password) {
    this.password = password;
    if (password != null) {
      password.setUser(this);
    }
  }

  @NotBlank(message = "Email cannot be empty")
  @Email(regexp = "^[a-zA-Z0-9_!#$%&'*+/=?`{|}~^.-]+@[a-zA-Z0-9.-]+$", flags = Pattern.Flag.CASE_INSENSITIVE)
  @Column(unique = true, nullable = false)
  private String email;

  private String name;
  private int zipcode;
  private String state;
  private boolean ifActive = true;

  private Long permissions = 0L;

  @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
  private java.util.List<RefreshTokenEntity> refreshTokens;

  public User(String name, String username, String email, String state, int zipcode, Long permissions,
    Password password) {
    this.name = name;
    this.username = username;
    this.email = email;
    this.zipcode = zipcode;
    this.state = state;
    this.ifActive = true;
    this.permissions = permissions;
    this.password = password;
  }
}
