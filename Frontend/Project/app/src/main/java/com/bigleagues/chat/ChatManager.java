package com.bigleagues.chat;

import com.bigleagues.chat.model.Message;

import java.util.ArrayList;
import java.util.List;

/**
 * Singleton manager class for handling chat messages and notifying listeners of new messages.
 * This class acts as a central hub for dispatching messages received from the WebSocket service
 * to various UI components or other interested parties.
 */
public class ChatManager {

    private static ChatManager instance;

    /**
     * Gets the singleton instance of ChatManager.
     * @return The singleton instance.
     */
    public static ChatManager getInstance() {
        if (instance == null) {
            instance = new ChatManager();
        }
        return instance;
    }

    /**
     * Interface definition for a callback to be invoked when a new chat message is received.
     */
    public interface MessageListener {
        /**
         * Called when a new message is received.
         * @param message The received message object.
         */
        void onNewMessage(Message message);
    }

    private final List<MessageListener> listeners = new ArrayList<>();

    /**
     * Adds a listener to be notified of new messages.
     * @param listener The listener to add.
     */
    public void addListener(MessageListener listener) {
        listeners.add(listener);
    }

    /**
     * Removes a listener from receiving new message notifications.
     * @param listener The listener to remove.
     */
    public void removeListener(MessageListener listener) {
        listeners.remove(listener);
    }

    /**
     * Dispatches a new message to all registered listeners.
     * Usually called by {@link WebSocketService} when a message is received from the server.
     * @param message The message to dispatch.
     */
    public void dispatchMessage(Message message) {
        for (MessageListener listener : listeners) {
            listener.onNewMessage(message);
        }
    }
}