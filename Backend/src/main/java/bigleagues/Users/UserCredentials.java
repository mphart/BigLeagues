package bigleagues.Users;
/**
* UserCredentials class so we don't save a password in the users table.
* Idea is to have user info and password split for safety
* Uses OneToOne relation to associate
* @Author dylan kramer
 */
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "user_credentials")
@Getter
@Setter
public class UserCredentials {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Column(unique = true, nullable = false)
    private String username;

    @Column(nullable = false)
    private String passwordHash;
    //Owning side of OneToOne relation
    @OneToOne(optional = false)
    @JoinColumn(name = "user_id", unique = true, nullable = false)
    private User user;
}
