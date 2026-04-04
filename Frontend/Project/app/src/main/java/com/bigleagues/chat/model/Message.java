package com.bigleagues.chat.model;

/**
 * Data model representing a chat message.
 * This class holds information about the message content, sender, recipient, and the context (room/type) it belongs to.
 */
public class Message {
    private final Long id;
    private final String chatType;          // TEAM or LEAGUE
    private final Long roomId;              // teamId or leagueId
    private final String username;          // sender username
    private final String content;           // message text
    private final String sent;              // timestamp as String for now
    private final String recipientUsername; // null for room chat, set for DM

    /**
     * Constructs a new Message object.
     * @param id Unique identifier for the message.
     * @param chatType The type of chat (e.g., "TEAM", "LEAGUE").
     * @param roomId The ID of the room (team or league) the message belongs to.
     * @param username The username of the sender.
     * @param content The text content of the message.
     * @param sent The timestamp when the message was sent.
     * @param recipientUsername The username of the recipient, if it's a direct message.
     */
    public Message(Long id,
                   String chatType,
                   Long roomId,
                   String username,
                   String content,
                   String sent,
                   String recipientUsername) {
        this.id = id;
        this.chatType = chatType;
        this.roomId = roomId;
        this.username = username;
        this.content = content;
        this.sent = sent;
        this.recipientUsername = recipientUsername;
    }

    /** @return The message ID. */
    public Long getId() {
        return id;
    }

    /** @return The chat type (TEAM, LEAGUE, etc.). */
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

    /** @return The sent timestamp string. */
    public String getSent() {
        return sent;
    }

    /** @return The recipient's username if DM, else null. */
    public String getRecipientUsername() {
        return recipientUsername;
    }

    /** @return True if this is a direct message, false otherwise. */
    public boolean isDirectMessage() {
        return recipientUsername != null && !recipientUsername.trim().isEmpty();
    }

    /** @return True if this is a team chat message. */
    public boolean isTeamChat() {
        return "TEAM".equalsIgnoreCase(chatType);
    }

    /** @return True if this is a league chat message. */
    public boolean isLeagueChat() {
        return "LEAGUE".equalsIgnoreCase(chatType);
    }
}