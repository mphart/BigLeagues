package com.bigleagues.chat;

import com.bigleagues.chat.model.Message;

import java.util.ArrayList;
import java.util.List;

public class ChatManager {

    private static ChatManager instance;

    public static ChatManager getInstance() {
        if (instance == null) {
            instance = new ChatManager();
        }
        return instance;
    }

    // listeners
    public interface MessageListener {
        void onNewMessage(Message message);
    }

    private final List<MessageListener> listeners = new ArrayList<>();

    public void addListener(MessageListener listener) {
        listeners.add(listener);
    }

    public void removeListener(MessageListener listener) {
        listeners.remove(listener);
    }

    // called by WebSocketService
    public void dispatchMessage(Message message) {
        for (MessageListener listener : listeners) {
            listener.onNewMessage(message);
        }
    }
}