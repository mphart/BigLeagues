package bigleagues.chat;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    List<ChatMessage> findByChatTypeAndRoomIdOrderBySentAsc(String chatType, Long roomId);
    //filtered query to fetch saved DMs
    List<ChatMessage> findByChatTypeAndRoomIdAndRecipientUsernameIsNullOrderBySentAsc(String chatType, Long roomId);

}