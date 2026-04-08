package bigleagues.chat;
/**
 * Repository for chat messages
 * @author Dylan Kramer
 */

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    List<ChatMessage> findByChatTypeAndRoomIdOrderBySentAsc(String chatType, Long roomId);
    //filtered query to fetch saved DMs
    List<ChatMessage> findByChatTypeAndRoomIdAndRecipientUsernameIsNullOrderBySentAsc(String chatType, Long roomId);

}