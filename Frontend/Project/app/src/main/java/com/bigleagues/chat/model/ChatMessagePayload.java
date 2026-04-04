package com.bigleagues.chat.model;

public class ChatMessagePayload {
    private Long id;
    private String chatType;
    private Long roomId;
    private String username;
    private String content;
    private String sent;
    private String recipientUsername;

    public ChatMessagePayload() {
        // Needed for Gson
    }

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

    public void setId(Long id) {
        this.id = id;
    }

    public void setChatType(String chatType) {
        this.chatType = chatType;
    }

    public void setRoomId(Long roomId) {
        this.roomId = roomId;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public void setSent(String sent) {
        this.sent = sent;
    }

    public void setRecipientUsername(String recipientUsername) {
        this.recipientUsername = recipientUsername;
    }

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