package com.bigleagues.chat.model;

public class Message {
    private final Long id;
    private final String chatType;          // TEAM or LEAGUE
    private final Long roomId;              // teamId or leagueId
    private final String username;          // sender username
    private final String content;           // message text
    private final String sent;              // timestamp as String for now
    private final String recipientUsername; // null for room chat, set for DM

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

    public Long getId() {
        return id;
    }

    public String getChatType() {
        return chatType;
    }

    public Long getRoomId() {
        return roomId;
    }

    public String getUsername() {
        return username;
    }

    public String getContent() {
        return content;
    }

    public String getSent() {
        return sent;
    }

    public String getRecipientUsername() {
        return recipientUsername;
    }

    public boolean isDirectMessage() {
        return recipientUsername != null && !recipientUsername.trim().isEmpty();
    }

    public boolean isTeamChat() {
        return "TEAM".equalsIgnoreCase(chatType);
    }

    public boolean isLeagueChat() {
        return "LEAGUE".equalsIgnoreCase(chatType);
    }
}