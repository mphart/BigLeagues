package bigleagues.chat;
/**
 * Models the chat messages
 * @author Dylan Kramer
 */
import jakarta.persistence.*;
import lombok.*;
import java.util.Date;

@Entity
@Table(name = "chat_messages")
@Data
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    //"TEAM" or "LEAGUE"
    @Column(nullable = false)
    private String chatType;

    //teamId or leagueId depending on chat type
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

    @Column(nullable=true)
    private String recipientUsername; //null = broadcast, set= DM

    // for broadcast messages
    public ChatMessage(String chatType, Long roomId, String username, String content) {
        this.chatType = chatType;
        this.roomId = roomId;
        this.username = username;
        this.content = content;
    }

    //for DMs
    public ChatMessage(String chatType, Long roomId, String username, String content, String recipientUsername) {
        this.chatType = chatType;
        this.roomId = roomId;
        this.username = username;
        this.content = content;
        this.recipientUsername = username;
    }
}