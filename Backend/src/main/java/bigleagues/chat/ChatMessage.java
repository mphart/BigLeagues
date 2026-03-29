package bigleagues.chat;

import jakarta.persistence.*;
import lombok.*;
import java.util.Date;

@Entity
@Table(name = "chat_messages")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // "TEAM" or "LEAGUE"
    @Column(nullable = false)
    private String chatType;

    // teamId or leagueId depending on chatType
    @Column(nullable = false)
    private Long roomId;

    @Column(nullable = false)
    private String username;

    @Lob
    @Column(nullable = false)
    private String content;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(nullable = false)
    private Date sent = new Date();

    public ChatMessage(String chatType, Long roomId, String username, String content) {
        this.chatType = chatType;
        this.roomId = roomId;
        this.username = username;
        this.content = content;
    }
}