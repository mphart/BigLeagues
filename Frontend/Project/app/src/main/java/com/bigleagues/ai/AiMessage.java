package com.bigleagues.ai;

public class AiMessage {
    private final String role;
    private String content;
    private boolean streaming;

    public AiMessage(String role, String content, boolean streaming) {
        this.role = role;
        this.content = content;
        this.streaming = streaming;
    }

    public String getRole() {
        return role;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public boolean isStreaming() {
        return streaming;
    }

    public void setStreaming(boolean streaming) {
        this.streaming = streaming;
    }
}
