package bigleagues.teams;

/**
 * This models a user thats part of a team to allow my chat websocket to lock down chats
 * to specific teams
 * @author Dylan Kramer
 */
import bigleagues.users.User;
import jakarta.persistence.*;
import lombok.*;

enum TeamPermission {
    OWNER,
    COACH,
    PLAYER,
};


@Entity
@Table(name= "team_members")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TeamMember {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name= "team_id", nullable=false)
    private Team team;

    @ManyToOne
    @JoinColumn(name= "user_id", nullable=false)
    private User user;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private TeamPermission permissionLevel;
}
