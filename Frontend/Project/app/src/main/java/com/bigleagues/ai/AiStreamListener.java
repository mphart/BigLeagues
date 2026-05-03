package com.bigleagues.ai;

public interface AiStreamListener {
    void onToken(String token);
    void onDone(String fullResponse);
    void onError(String message);
}
