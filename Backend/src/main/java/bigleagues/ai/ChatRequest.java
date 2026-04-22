package bigleagues.ai;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload sent by the Android client to /api/chat/stream.
 * @param conversationId stable identifier per user/session; same id = same memory.
 * @param message        what the user said (already transcribed by the phone).
 * @author Dylan Kramer
 * Format: {conversationId, message}
 */
public record ChatRequest(
        @NotBlank @Size(max = 128) String conversationId,
        @NotBlank @Size(max = 4000) String message
) {}
