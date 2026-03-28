package com.example.androidexample;

public class ChatMessage {
    private String sender;
    private String message;
    private String time;
    private boolean isMine;
    private String type; // "chat" or "system"

    public ChatMessage(String sender, String message, String time, boolean isMine, String type) {
        this.sender = sender;
        this.message = message;
        this.time = time;
        this.isMine = isMine;
        this.type = type;
    }

    public String getSender() {
        return sender;
    }

    public String getMessage() {
        return message;
    }

    public String getTime() {
        return time;
    }

    public boolean isMine() {
        return isMine;
    }

    public String getType() {
        return type;
    }
}
