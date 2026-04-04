package com.bigleagues.chat.model;

/**
 * Data transfer object (DTO) for chat messages exchanged via WebSocket.
 * This class is designed to be easily serialized to and from JSON using Gson.
 */
public class ChatMessagePayload {
    private Long id;
    private String chatType;
    private Long roomId;
    private String username;
    private String content;
    private String sent;
    private String recipientUsername;

    /**
     * Default constructor required for Gson serialization/deserialization.
     */
    public ChatMessagePayload() {
        // Needed for Gson
    }

    /**
     * Constructs a new ChatMessagePayload with essential fields.
     * @param chatType The type of chat (e.g., "TEAM", "LEAGUE").
     * @param roomId The ID of the room.
     * @param username The username of the sender.
     * @param content The message content.
     * @param recipientUsername The recipient's username for DMs, or null.
     */
    public ChatMessagePayload(String chatType,
                              Long roomId,
                              String username,
                              String content,
                              String recipientUsername) {
        this.chatType = chatType;
        this.roomId = roomId;
        this.username = username;
        this.content = content;
        this.recipientUsername = recipientUsername;
    }

    /** @return The message ID. */
    public Long getId() {
        return id;
    }

    /** @return The chat type. */
    public String getChatType() {
        return chatType;
    }

    /** @return The room ID. */
    public Long getRoomId() {
        return roomId;
    }

    /** @return The sender's username. */
    public String getUsername() {
        return username;
    }

    /** @return The message content. */
    public String getContent() {
        return content;
    }

    /** @return The sent timestamp. */
    public String getSent() {
        return sent;
    }

    /** @return The recipient's username. */
    public String getRecipientUsername() {
        return recipientUsername;
    }

    /** @param id The message ID to set. */
    public void setId(Long id) {
        this.id = id;
    }

    /** @param chatType The chat type to set. */
    public void setChatType(String chatType) {
        this.chatType = chatType;
    }

    /** @param roomId The room ID to set. */
    public void setRoomId(Long roomId) {
        this.roomId = roomId;
    }

    /** @param username The sender's username to set. */
    public void setUsername(String username) {
        this.username = username;
    }

    /** @param content The message content to set. */
    public void setContent(String content) {
        this.content = content;
    }

    /** @param sent The sent timestamp to set. */
    public void setSent(String sent) {
        this.sent = sent;
    }

    /** @param recipientUsername The recipient's username to set. */
    public void setRecipientUsername(String recipientUsername) {
        this.recipientUsername = recipientUsername;
    }

    /**
     * Converts this payload into a {@link Message} domain object.
     * @return A new Message object populated with this payload's data.
     */
    public Message toMessage() {
        return new Message(
                id,
                chatType,
                roomId,
                username,
                content,
                sent,
                recipientUsername
        );
    }
}